<#
.SYNOPSIS
    Elthoria Harness Installer for Windows.

.DESCRIPTION
    Downloads, verifies (SHA-256), and installs the self-contained Elthoria Harness
    distribution into %USERPROFILE%\.elthoria (never modifying %USERPROFILE%\.kompile)
    and adds %USERPROFILE%\.elthoria\bin to your user PATH.

.EXAMPLE
    irm https://raw.githubusercontent.com/elthoria-ai/elthoria-harness/main/install.ps1 | iex

.EXAMPLE
    & ([scriptblock]::Create((irm https://raw.githubusercontent.com/elthoria-ai/elthoria-harness/main/install.ps1))) -Version 0.1.1

.EXAMPLE
    & ([scriptblock]::Create((irm https://raw.githubusercontent.com/elthoria-ai/elthoria-harness/main/install.ps1))) -Channel prerelease -NoModifyPath
#>
[CmdletBinding()]
param(
    [string]$Version = $env:ELTHORIA_VERSION,
    [string]$Channel = $(if ($env:ELTHORIA_CHANNEL) { $env:ELTHORIA_CHANNEL } else { "stable" }),
    [switch]$Stable,
    [switch]$Prerelease,
    [string]$Dir = $(if ($env:ELTHORIA_INSTALL_DIR) { $env:ELTHORIA_INSTALL_DIR } else { Join-Path $env:USERPROFILE ".elthoria" }),
    [string]$Url = $env:ELTHORIA_BASE_URL,
    [switch]$NoModifyPath
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"
$ProgressPreference = "SilentlyContinue"

$GitHubRepo = "elthoria-ai/elthoria-harness"

if ($Stable -and $Prerelease) {
    throw "Cannot combine -Stable and -Prerelease."
}
$ResolvedChannel = if ($Prerelease) { "prerelease" } elseif ($Stable) { "stable" } else { $Channel.Trim().ToLowerInvariant() }
if ($ResolvedChannel -ne "stable" -and $ResolvedChannel -ne "prerelease") {
    throw "Unsupported channel '$ResolvedChannel' (expected stable or prerelease)."
}

function Write-Step([string]$Message) {
    Write-Host ""
    Write-Host "==> $Message" -ForegroundColor Cyan
}

function Write-Info([string]$Message) {
    Write-Host "  $Message"
}

function Get-GitHubHeaders {
    $headers = @{
        "User-Agent" = "elthoria-installer/1.0"
        "Accept"     = "application/vnd.github+json"
    }
    $token = if ($env:GITHUB_TOKEN) { $env:GITHUB_TOKEN } elseif ($env:GH_TOKEN) { $env:GH_TOKEN } else { "" }
    if (-not [string]::IsNullOrWhiteSpace($token)) {
        $headers["Authorization"] = "Bearer $($token.Trim())"
    }
    return $headers
}

function Resolve-LatestVersion {
    if (-not [string]::IsNullOrWhiteSpace($Version)) {
        $v = $Version.Trim() -replace '^v', ''
        if ($v -notmatch '^[A-Za-z0-9][A-Za-z0-9._-]*$') {
            throw "Invalid version: $v"
        }
        return $v
    }
    $apiUrl = "https://api.github.com/repos/$GitHubRepo/releases?per_page=50"
    $releases = Invoke-RestMethod -Uri $apiUrl -Headers (Get-GitHubHeaders) -ErrorAction Stop
    foreach ($release in $releases) {
        if ($release.draft) { continue }
        $tag = [string]$release.tag_name
        if ($tag -match '^v?([0-9]+(?:\.[0-9]+)*(?:-[A-Za-z0-9][A-Za-z0-9._-]*)?)$') {
            $ver = $Matches[1]
            $isPre = [bool]$release.prerelease -or $ver.Contains("-")
            if ($ResolvedChannel -eq "stable" -and $isPre) { continue }
            return $ver
        }
    }
    throw "No Elthoria Harness release found on channel '$ResolvedChannel'. Try -Channel prerelease or -Version."
}

function Get-Download([string]$SourceUrl, [string]$DestPath) {
    if ($SourceUrl.StartsWith("file://", [System.StringComparison]::OrdinalIgnoreCase)) {
        $localPath = ([Uri]$SourceUrl).LocalPath
        Copy-Item -LiteralPath $localPath -Destination $DestPath -Force
    }
    else {
        Invoke-WebRequest -Uri $SourceUrl -OutFile $DestPath -Headers @{ "User-Agent" = "elthoria-installer/1.0" } -UseBasicParsing
    }
}

Write-Step "Resolving Elthoria Harness release ($ResolvedChannel channel)"
$ResolvedVersion = Resolve-LatestVersion
$ArchiveName = "elthoria-harness-$ResolvedVersion-any.zip"
$DownloadBase = if (-not [string]::IsNullOrWhiteSpace($Url)) {
    $Url.TrimEnd('/')
} else {
    "https://github.com/$GitHubRepo/releases/download/v$ResolvedVersion"
}

$TempDir = Join-Path ([System.IO.Path]::GetTempPath()) ("elthoria-install-" + [System.Guid]::NewGuid().ToString("N"))
New-Item -ItemType Directory -Path $TempDir -Force | Out-Null

try {
    $ArchivePath = Join-Path $TempDir $ArchiveName
    $ShaPath = "$ArchivePath.sha256"

    Write-Step "Downloading Elthoria Harness $ResolvedVersion"
    Write-Info "Source: $DownloadBase/$ArchiveName"
    Get-Download "$DownloadBase/$ArchiveName" $ArchivePath
    Get-Download "$DownloadBase/$ArchiveName.sha256" $ShaPath

    Write-Step "Verifying SHA-256 checksum"
    $Expected = ((Get-Content -LiteralPath $ShaPath -Raw).Trim() -split '\s+')[0].ToLowerInvariant()
    $Actual = (Get-FileHash -LiteralPath $ArchivePath -Algorithm SHA256).Hash.ToLowerInvariant()
    if ($Actual -ne $Expected) {
        throw "SHA-256 mismatch for ${ArchiveName}: expected $Expected, got $Actual"
    }
    Write-Info "Checksum verified"

    Write-Step "Installing into $Dir"
    $ExtractDir = Join-Path $TempDir "extract"
    Expand-Archive -LiteralPath $ArchivePath -DestinationPath $ExtractDir -Force
    $SourceRoot = Join-Path $ExtractDir "elthoria-harness-$ResolvedVersion-any"
    if (-not (Test-Path -LiteralPath $SourceRoot -PathType Container)) {
        throw "Archive missing expected root directory elthoria-harness-$ResolvedVersion-any"
    }

    $ComponentRoot = Join-Path $Dir "components\elthoria"
    $CurrentDir = Join-Path $ComponentRoot "current"
    $BinDir = Join-Path $Dir "bin"
    New-Item -ItemType Directory -Path $ComponentRoot -Force | Out-Null
    New-Item -ItemType Directory -Path $BinDir -Force | Out-Null

    if (Test-Path -LiteralPath $CurrentDir) {
        Remove-Item -LiteralPath $CurrentDir -Recurse -Force
    }
    Copy-Item -Path $SourceRoot -Destination $CurrentDir -Recurse -Force

    $ServerWrapper = Join-Path $BinDir "elthoria-server.cmd"
    "@echo off`r`ncall `"$CurrentDir\bin\elthoria-server.cmd`" %*`r`n" | Set-Content -LiteralPath $ServerWrapper -Encoding ASCII

    if (-not $NoModifyPath) {
        $CurrentUserPath = [Environment]::GetEnvironmentVariable("Path", "User")
        $Entries = if ($CurrentUserPath) { $CurrentUserPath -split ';' | Where-Object { $_ -ne '' } } else { @() }
        if ($Entries -notcontains $BinDir) {
            $NewPath = ($Entries + $BinDir) -join ';'
            [Environment]::SetEnvironmentVariable("Path", $NewPath, "User")
            Write-Info "Added $BinDir to User PATH"
        }
    }

    Write-Step "Installed Elthoria Harness $ResolvedVersion"
    Write-Info "Location:  $CurrentDir"
    Write-Info "Binaries:  $BinDir"
    Write-Host ""
    Write-Host "Open a new terminal and run:" -ForegroundColor Green
    Write-Host "  elthoria-server --transport stdio --port 0"
}
finally {
    if (Test-Path -LiteralPath $TempDir) {
        Remove-Item -LiteralPath $TempDir -Recurse -Force -ErrorAction SilentlyContinue
    }
}
