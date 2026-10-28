#!/usr/bin/env python3
"""Bounded, fail-closed candidate checks for a public Elthoria release.

This checker never reads source or archive contents as text.  It only enumerates
relative paths and ZIP metadata, then reports aggregate categories.  The
candidate manifest is a selection policy, not a legal, copyright, secret, or
provenance certification.
"""
from __future__ import annotations

import argparse
import fnmatch
import io
import json
import os
from collections import Counter
from dataclasses import dataclass, field
from pathlib import Path, PurePosixPath
from pathlib import PureWindowsPath
import stat
import sys
import zipfile
from typing import Any, Iterable, Mapping, Sequence

SCHEMA_VERSION = 1
FAILURE_KINDS = {
    "manifest-error",
    "scan-limit",
    "unsafe-path",
    "unresolved-provenance",
    "candidate-review-required",
    "artifact-review-required",
    "blocked-artifact-entry",
    "missing-candidate",
    "missing-artifact",
    "unreadable-artifact",
}


class ReleaseCheckError(ValueError):
    """Raised when the candidate manifest is malformed or unsafe."""


@dataclass
class Finding:
    kind: str
    category: str
    count: int = 1
    selector: str | None = None

    def key(self) -> tuple[str, str, str | None]:
        return self.kind, self.category, self.selector

    def as_dict(self) -> dict[str, Any]:
        # Deliberately omit concrete paths.  A finding can refer to private user
        # data, so only the safe manifest selector/category is exposed.
        value: dict[str, Any] = {
            "kind": self.kind,
            "category": self.category,
            "count": self.count,
        }
        if self.selector is not None:
            value["selector"] = self.selector
        return value


@dataclass
class AuditResult:
    selected: int = 0
    excluded: int = 0
    scanned: int = 0
    findings: list[Finding] = field(default_factory=list)
    selected_by_category: Counter[str] = field(default_factory=Counter)
    excluded_by_category: Counter[str] = field(default_factory=Counter)
    archive_metadata_by_category: dict[str, dict[str, int]] = field(default_factory=dict)

    def add(self, kind: str, category: str, *, count: int = 1, selector: str | None = None) -> None:
        if count <= 0:
            return
        key = (kind, category, selector)
        for finding in self.findings:
            if finding.key() == key:
                finding.count += count
                return
        self.findings.append(Finding(kind, category, count, selector))

    @property
    def ok(self) -> bool:
        return not any(finding.kind in FAILURE_KINDS for finding in self.findings)

    def summary(self) -> dict[str, Any]:
        return {
            "selected": self.selected,
            "excluded": self.excluded,
            "scanned": self.scanned,
            "findingCount": sum(finding.count for finding in self.findings),
            "failureCount": sum(
                finding.count
                for finding in self.findings
                if finding.kind in FAILURE_KINDS
            ),
            "selectedByCategory": dict(sorted(self.selected_by_category.items())),
            "excludedByCategory": dict(sorted(self.excluded_by_category.items())),
            "topLevelArchiveMetadataByCategory": dict(sorted(self.archive_metadata_by_category.items())),
        }

    def as_dict(self, *, manifest_name: str) -> dict[str, Any]:
        return {
            "ok": self.ok,
            "manifest": manifest_name,
            "summary": self.summary(),
            "findings": [finding.as_dict() for finding in self.findings],
        }


def _normalise_relative(value: str, *, label: str) -> str:
    if not isinstance(value, str) or not value:
        raise ReleaseCheckError(f"{label} must be a non-empty relative path or pattern")
    if "\\" in value or value.startswith("/"):
        raise ReleaseCheckError(f"{label} must use relative POSIX paths")
    path = PurePosixPath(value)
    if path.is_absolute() or any(part == ".." for part in path.parts):
        raise ReleaseCheckError(f"{label} may not escape the repository root")
    return str(path)


def _validate_selector(entry: Mapping[str, Any], *, section: str) -> dict[str, Any]:
    if not isinstance(entry, Mapping):
        raise ReleaseCheckError(f"{section} entries must be objects")
    pattern = _normalise_relative(entry.get("pattern"), label=f"{section}.pattern")
    category = entry.get("category")
    if not isinstance(category, str) or not category or any(ch.isspace() for ch in category):
        raise ReleaseCheckError(f"{section}.category must be a short non-empty token")
    reviewed = entry.get("reviewed", False)
    if not isinstance(reviewed, bool):
        raise ReleaseCheckError(f"{section}.reviewed must be a JSON boolean")
    if reviewed and any(token in pattern for token in "*?["):
        raise ReleaseCheckError(f"{section}.reviewed may not approve a wildcard selector")
    result = {
        "pattern": pattern,
        "category": category,
        "reviewed": reviewed,
    }
    if "provenance" in entry:
        provenance = entry["provenance"]
        if not isinstance(provenance, str) or not provenance:
            raise ReleaseCheckError(f"{section}.provenance must be a non-empty string")
        result["provenance"] = provenance
    if "reason" in entry:
        reason = entry["reason"]
        if not isinstance(reason, str) or not reason:
            raise ReleaseCheckError(f"{section}.reason must be a non-empty string")
        result["reason"] = reason
    return result


def load_manifest(path: Path) -> dict[str, Any]:
    try:
        raw = json.loads(path.read_text(encoding="utf-8"))
    except (OSError, UnicodeError, json.JSONDecodeError) as exc:
        raise ReleaseCheckError(f"cannot read manifest: {type(exc).__name__}") from exc
    if not isinstance(raw, Mapping):
        raise ReleaseCheckError("manifest root must be an object")
    if raw.get("schemaVersion") != SCHEMA_VERSION:
        raise ReleaseCheckError(f"schemaVersion must be {SCHEMA_VERSION}")
    release_id = raw.get("releaseId")
    if not isinstance(release_id, str) or not release_id:
        raise ReleaseCheckError("releaseId must be a non-empty string")
    if raw.get("selectionPolicy") != "explicit-candidate-manifest":
        raise ReleaseCheckError("selectionPolicy must be explicit-candidate-manifest")

    source = raw.get("source")
    if not isinstance(source, Mapping):
        raise ReleaseCheckError("source must be an object")
    scan_root = _normalise_relative(source.get("scanRoot", "."), label="source.scanRoot")
    max_files = source.get("maxFiles", 50000)
    if not isinstance(max_files, int) or isinstance(max_files, bool) or not 1 <= max_files <= 1_000_000:
        raise ReleaseCheckError("source.maxFiles must be an integer between 1 and 1000000")
    allow_raw = source.get("allow")
    exclude_raw = source.get("exclude")
    if not isinstance(allow_raw, list) or not isinstance(exclude_raw, list):
        raise ReleaseCheckError("source.allow and source.exclude must be arrays")
    allow = [_validate_selector(entry, section="source.allow") for entry in allow_raw]
    exclude = [_validate_selector(entry, section="source.exclude") for entry in exclude_raw]

    artifact = raw.get("artifact", {})
    if not isinstance(artifact, Mapping):
        raise ReleaseCheckError("artifact must be an object")
    required_artifacts_raw = artifact.get("requiredArtifacts", [])
    if not isinstance(required_artifacts_raw, list):
        raise ReleaseCheckError("artifact.requiredArtifacts must be an array")
    required_artifacts: list[str] = []
    for value in required_artifacts_raw:
        normalized = _normalise_relative(value, label="artifact.requiredArtifacts")
        if normalized == "." or any(token in normalized for token in "*?["):
            raise ReleaseCheckError("artifact.requiredArtifacts must contain exact safe paths")
        if normalized in required_artifacts:
            raise ReleaseCheckError("artifact.requiredArtifacts must not contain duplicates")
        required_artifacts.append(normalized)
    artifact_allow_raw = artifact.get("allow", [])
    distribution_allow_raw = artifact.get("distributionAllow", [])
    artifact_forbidden_raw = artifact.get("forbidden", [])
    if not all(isinstance(value, list) for value in (artifact_allow_raw, distribution_allow_raw, artifact_forbidden_raw)):
        raise ReleaseCheckError("artifact.allow, artifact.distributionAllow, and artifact.forbidden must be arrays")
    artifact_allow = [
        _validate_selector(entry, section="artifact.allow") for entry in artifact_allow_raw
    ]
    distribution_allow = [
        _validate_selector(entry, section="artifact.distributionAllow")
        for entry in distribution_allow_raw
    ]
    artifact_forbidden = [
        _validate_selector(entry, section="artifact.forbidden")
        for entry in artifact_forbidden_raw
    ]
    integer_limits: dict[str, int] = {}
    for key, default, upper in (
        ("maxEntries", 50000, 1_000_000),
        ("maxUncompressedBytes", 1_073_741_824, 10_737_418_240),
        ("maxNestedDepth", 2, 8),
        ("maxNestedJarBytes", 52_428_800, 524_288_000),
        ("maxNestedArchives", 512, 10_000),
        ("maxNestedEntries", 200_000, 5_000_000),
        ("maxNestedWork", 250_000, 5_000_000),
        ("maxNestedUncompressedBytes", 8_589_934_592, 107_374_182_400),
        ("maxNestedReadBytes", 536_870_912, 10_737_418_240),
    ):
        value = artifact.get(key, default)
        if not isinstance(value, int) or isinstance(value, bool) or not 0 <= value <= upper:
            raise ReleaseCheckError(f"artifact.{key} is outside its safe bound")
        integer_limits[key] = value

    return {
        "schemaVersion": SCHEMA_VERSION,
        "releaseId": release_id,
        "selectionPolicy": raw["selectionPolicy"],
        "source": {
            "scanRoot": scan_root,
            "maxFiles": max_files,
            "allow": allow,
            "exclude": exclude,
        },
        "artifact": {
            "requiredArtifacts": list(required_artifacts),
            "distributionAllow": distribution_allow,
            "allow": artifact_allow,
            "forbidden": artifact_forbidden,
            **integer_limits,
        },
    }


def _pattern_parts(pattern: str) -> tuple[str, ...]:
    return tuple(PurePosixPath(pattern).parts)


def path_matches(path: str, pattern: str) -> bool:
    """Match path segments with a bounded glob supporting ** without slash leakage."""
    path_parts = tuple(part for part in PurePosixPath(path).parts if part not in ("", "."))
    pattern_parts = _pattern_parts(pattern)

    def visit(path_index: int, pattern_index: int) -> bool:
        if pattern_index == len(pattern_parts):
            return path_index == len(path_parts)
        token = pattern_parts[pattern_index]
        if token == "**":
            return visit(path_index, pattern_index + 1) or (
                path_index < len(path_parts) and visit(path_index + 1, pattern_index)
            )
        return (
            path_index < len(path_parts)
            and fnmatch.fnmatchcase(path_parts[path_index], token)
            and visit(path_index + 1, pattern_index + 1)
        )

    return visit(0, 0)


def _first_match(path: str, selectors: Sequence[Mapping[str, Any]]) -> Mapping[str, Any] | None:
    for selector in selectors:
        if path_matches(path, selector["pattern"]):
            return selector
    return None


def _excluded_tree_selector(path: str, selectors: Sequence[Mapping[str, Any]]) -> Mapping[str, Any] | None:
    for selector in selectors:
        pattern = selector["pattern"]
        if pattern.endswith("/**") and path_matches(path, pattern[:-3]):
            return selector
    return None


def _safe_category(path: str) -> str:
    suffix = PurePosixPath(path).suffix.lower()
    if suffix in {".mv", ".db", ".sql", ".trace", ".dump", ".backup", ".bak"}:
        return "database-or-backup-artifact"
    if suffix in {".png", ".jpg", ".jpeg", ".gif", ".webp", ".svg", ".woff", ".woff2", ".ttf", ".ico", ".bin", ".so", ".dylib", ".dll", ".class", ".jar", ".zip"}:
        return "binary-or-asset"
    if suffix in {".java", ".kt", ".js", ".ts", ".css", ".html", ".xml", ".properties", ".json", ".yaml", ".yml"}:
        return "source-or-configuration"
    if suffix in {".md", ".txt", ".csv", ".toml", ".ini"}:
        return "text-or-content"
    return "unknown-file-type"


def _archive_size_category(info: zipfile.ZipInfo) -> str:
    """Fixed diagnostic labels only; names do not establish provenance or safety."""
    if info.is_dir():
        return "directory"
    name = PurePosixPath(info.filename).name.lower()
    # Diagnose cross-build leakage without returning archive entry names.
    if info.filename.startswith("lib/arm64-v8a/"):
        return "android-build-temporary" if ".tmp" in name else "android-build-payload"
    if name.endswith(".class"):
        return "java-bytecode"
    if name.endswith((".jar", ".zip")):
        return "nested-archive"
    if name.endswith((".so", ".dylib", ".dll", ".a", ".lib")) or ".so." in name:
        if name.startswith(("libjnind4j", "jnind4j")):
            return "native-nd4j-jni"
        if name.startswith(("libnd4j", "nd4j")):
            return "native-nd4j"
        if name.startswith(("libopenblas", "openblas")):
            return "native-openblas"
        if name.startswith(("libllvm", "llvm")):
            return "native-llvm"
        return "native-other"
    return "other"


def _add_archive_metadata(target: AuditResult, category: str, values: Mapping[str, int]) -> None:
    totals = target.archive_metadata_by_category.setdefault(category, {
        "entries": 0, "compressedBytes": 0, "uncompressedBytes": 0,
        "maxEntryUncompressedBytes": 0,
    })
    for key in ("entries", "compressedBytes", "uncompressedBytes"):
        totals[key] += values[key]
    totals["maxEntryUncompressedBytes"] = max(
        totals["maxEntryUncompressedBytes"], values["maxEntryUncompressedBytes"],
    )


def _safe_scan_root(root: Path, scan_root: str) -> Path:
    candidate = root if scan_root in ("", ".") else root / scan_root
    try:
        candidate.resolve().relative_to(root.resolve())
    except ValueError as exc:
        raise ReleaseCheckError("source.scanRoot escapes the repository root") from exc
    if not candidate.exists() or not candidate.is_dir():
        raise ReleaseCheckError("source.scanRoot does not name a directory")
    return candidate


def check_source_tree(root: Path, manifest: Mapping[str, Any]) -> AuditResult:
    source = manifest["source"]
    allow = source["allow"]
    exclude = source["exclude"]
    scan_root = _safe_scan_root(root, source["scanRoot"])
    result = AuditResult()
    max_files = source["maxFiles"]
    matched_allow: set[str] = set()

    def unreadable_directory(_error: OSError) -> None:
        result.add("unresolved-provenance", "unreadable-source-directory", selector="source.scanRoot")

    for base, dirs, files in os.walk(scan_root, topdown=True, followlinks=False, onerror=unreadable_directory):
        base_path = Path(base)
        base_rel = base_path.relative_to(root).as_posix()
        if base_rel == ".":
            base_rel = ""
        for directory in list(dirs):
            candidate = base_path / directory
            relative = (Path(base_rel) / directory).as_posix() if base_rel else directory
            if candidate.is_symlink():
                dirs.remove(directory)
                result.scanned += 1
                result.add("unresolved-provenance", "symlink", selector="directory-entry")
                continue
            excluded = _excluded_tree_selector(relative, exclude)
            if excluded is not None:
                dirs.remove(directory)
                result.excluded += 1
                result.excluded_by_category[excluded["category"]] += 1

        for filename in files:
            result.scanned += 1
            if result.scanned > max_files:
                result.add("scan-limit", "source-file-count", selector="source.maxFiles")
                return result
            candidate = base_path / filename
            relative = (Path(base_rel) / filename).as_posix() if base_rel else filename
            relative = relative.replace(os.sep, "/")
            if candidate.is_symlink():
                result.add("unresolved-provenance", "symlink", selector="file-entry")
                continue
            excluded = _first_match(relative, exclude)
            if excluded is not None:
                result.excluded += 1
                result.excluded_by_category[excluded["category"]] += 1
                continue
            selected = _first_match(relative, allow)
            if selected is None:
                result.add("unresolved-provenance", _safe_category(relative), selector="unmatched-source-entry")
                continue
            result.selected += 1
            result.selected_by_category[selected["category"]] += 1
            matched_allow.add(selected["pattern"])
            if not selected["reviewed"]:
                result.add(
                    "candidate-review-required",
                    selected["category"],
                    selector=selected["pattern"],
                )

    for selector in allow:
        pattern = selector["pattern"]
        if not any(token in pattern for token in "*?[") and pattern not in matched_allow:
            result.add("missing-candidate", "candidate-file", selector=pattern)
    return result


def _safe_zip_name(name: str) -> str | None:
    if not isinstance(name, str) or not name or "\x00" in name or "\\" in name or name.startswith("/"):
        return None
    windows_path = PureWindowsPath(name)
    if windows_path.drive or windows_path.root:
        return None
    parts = name.split("/")
    if parts and parts[-1] == "":
        parts.pop()
    if any(part in {"", ".", ".."} for part in parts):
        return None
    return "/".join(parts) if parts else None


def _zip_info_is_symlink(info: zipfile.ZipInfo) -> bool:
    unix_mode = (info.external_attr >> 16) & 0xFFFF
    return stat.S_ISLNK(unix_mode)


@dataclass
class _ArchiveScanBudget:
    nested_archives: int = 0
    nested_entries: int = 0
    nested_work: int = 0
    nested_uncompressed_bytes: int = 0
    nested_read_bytes: int = 0


def _merge_result(target: AuditResult, source: AuditResult) -> None:
    target.selected += source.selected
    target.excluded += source.excluded
    target.scanned += source.scanned
    target.selected_by_category.update(source.selected_by_category)
    target.excluded_by_category.update(source.excluded_by_category)
    for category, values in source.archive_metadata_by_category.items():
        _add_archive_metadata(target, category, values)
    for finding in source.findings:
        target.add(
            finding.kind,
            finding.category,
            count=finding.count,
            selector=finding.selector,
        )


def _scan_zip(
    archive: zipfile.ZipFile,
    manifest: Mapping[str, Any],
    result: AuditResult,
    *,
    depth: int,
    budget: _ArchiveScanBudget | None = None,
) -> None:
    config = manifest["artifact"]
    if budget is None:
        budget = _ArchiveScanBudget()
    infos = archive.infolist()
    if len(infos) > config["maxEntries"]:
        result.add("scan-limit", "archive-entry-count", selector="artifact.maxEntries")
        return
    # Diagnose oversize outer archives from bounded metadata, not payload reads.
    # Nested bytes are already represented by their outer entry; avoid double counting
    # and do not add diagnostic work outside the nested scan budgets.
    if depth == 0:
        for info in infos:
            size = max(0, info.file_size)
            _add_archive_metadata(result, _archive_size_category(info), {
                "entries": 1, "compressedBytes": max(0, info.compress_size),
                "uncompressedBytes": size, "maxEntryUncompressedBytes": size,
            })
    total_size = sum(max(0, info.file_size) for info in infos)
    if total_size > config["maxUncompressedBytes"]:
        result.add("scan-limit", "archive-uncompressed-size", selector="artifact.maxUncompressedBytes")
        return
    if depth > 0:
        if budget.nested_entries + len(infos) > config["maxNestedEntries"]:
            result.add("scan-limit", "nested-entry-count", selector="artifact.maxNestedEntries")
            return
        if budget.nested_uncompressed_bytes + total_size > config["maxNestedUncompressedBytes"]:
            result.add(
                "scan-limit",
                "nested-uncompressed-size",
                selector="artifact.maxNestedUncompressedBytes",
            )
            return
        budget.nested_entries += len(infos)
        budget.nested_uncompressed_bytes += total_size
    seen: set[str] = set()
    for info in infos:
        if depth > 0:
            budget.nested_work += 1
            if budget.nested_work > config["maxNestedWork"]:
                result.add("scan-limit", "nested-scan-work", selector="artifact.maxNestedWork")
                return
        safe_name = _safe_zip_name(info.filename)
        if safe_name is None:
            result.add("unsafe-path", "archive-entry-path", selector="artifact-entry")
            continue
        if safe_name in seen:
            result.add("blocked-artifact-entry", "duplicate-archive-entry", selector="artifact-entry")
            continue
        seen.add(safe_name)
        result.scanned += 1
        if info.flag_bits & 0x1:
            result.add("unreadable-artifact", "encrypted-artifact-entry", selector="artifact-entry")
            continue
        if _zip_info_is_symlink(info):
            result.add("unsafe-path", "archive-symlink", selector="artifact-entry")
            continue
        if info.is_dir():
            continue
        forbidden = _first_match(safe_name, config["forbidden"])
        if forbidden is not None:
            result.add("blocked-artifact-entry", forbidden["category"], selector=forbidden["pattern"])
        else:
            selected = _first_match(safe_name, config["allow"])
            if selected is None:
                result.add("unresolved-provenance", _safe_category(safe_name), selector="unmatched-artifact-entry")
            elif not selected["reviewed"]:
                result.add("artifact-review-required", selected["category"], selector=selected["pattern"])

        if not safe_name.lower().endswith(".jar"):
            continue
        file_size = max(0, info.file_size)
        if depth >= config["maxNestedDepth"]:
            result.add("scan-limit", "nested-depth", selector="artifact.maxNestedDepth")
            continue
        if file_size > config["maxNestedJarBytes"]:
            result.add("scan-limit", "nested-jar-size", selector="artifact.maxNestedJarBytes")
            continue
        if budget.nested_archives >= config["maxNestedArchives"]:
            result.add("scan-limit", "nested-archive-count", selector="artifact.maxNestedArchives")
            continue
        if budget.nested_read_bytes + file_size > config["maxNestedReadBytes"]:
            result.add("scan-limit", "nested-read-bytes", selector="artifact.maxNestedReadBytes")
            continue
        budget.nested_archives += 1
        budget.nested_read_bytes += file_size
        try:
            nested_bytes = archive.read(info)
            with zipfile.ZipFile(io.BytesIO(nested_bytes)) as nested:
                _scan_zip(nested, manifest, result, depth=depth + 1, budget=budget)
        except (OSError, RuntimeError, ValueError, zipfile.BadZipFile, zipfile.LargeZipFile):
            result.add("unreadable-artifact", "nested-jar", selector="nested-jar-entry")


def _check_distribution_files(
    path: Path, manifest: Mapping[str, Any], result: AuditResult,
) -> tuple[list[Path], set[str]] | None:
    """Collect archives in the same bounded walk used to audit distribution entries."""
    config = manifest["artifact"]
    selectors = config.get("distributionAllow", [])
    archives: list[Path] = []
    relative_files: set[str] = set()
    count = 0
    walk_failed = False

    def unreadable_directory(_error: OSError) -> None:
        nonlocal walk_failed
        walk_failed = True
        result.add("unreadable-artifact", "distribution-directory", selector="distribution-entry")

    for base, dirs, filenames in os.walk(path, topdown=True, followlinks=False, onerror=unreadable_directory):
        if walk_failed:
            return None
        # Count directories and symlinks as work, even though they cannot be archives.
        count += len(dirs) + len(filenames)
        if count > config["maxEntries"]:
            result.add("scan-limit", "distribution-entry-count", selector="artifact.maxEntries")
            return None
        base_path = Path(base)
        for directory in list(dirs):
            candidate = base_path / directory
            if candidate.is_symlink():
                dirs.remove(directory)
                result.add("unsafe-path", "distribution-symlink", selector="distribution-entry")
        for filename in filenames:
            candidate = base_path / filename
            try:
                mode = candidate.lstat().st_mode
            except OSError:
                result.add("unreadable-artifact", "distribution-file", selector="distribution-entry")
                return None
            if stat.S_ISLNK(mode):
                result.add("unsafe-path", "distribution-symlink", selector="distribution-entry")
                continue
            if not stat.S_ISREG(mode):
                result.add("unsafe-path", "distribution-special-file", selector="distribution-entry")
                continue
            relative = candidate.relative_to(path).as_posix()
            if candidate.suffix.lower() in {".jar", ".zip"}:
                archives.append(candidate)
            forbidden = _first_match(relative, config["forbidden"])
            if forbidden is not None:
                result.add("blocked-artifact-entry", forbidden["category"], selector=forbidden["pattern"])
                continue
            selected = _first_match(relative, selectors)
            if selected is None:
                result.add("unresolved-provenance", _safe_category(relative), selector="unmatched-distribution-entry")
            else:
                relative_files.add(relative)
                if not selected["reviewed"]:
                    result.add("artifact-review-required", selected["category"], selector=selected["pattern"])

    if walk_failed:
        return None
    return sorted(archives), set(config["requiredArtifacts"]) - relative_files


def check_artifact(path: Path, manifest: Mapping[str, Any]) -> AuditResult:
    result = AuditResult()
    try:
        mode = path.lstat().st_mode
    except OSError:
        result.add("unreadable-artifact", "artifact-path", selector="artifact-path")
        return result
    if stat.S_ISLNK(mode):
        result.add("unsafe-path", "artifact-symlink", selector="artifact-path")
        return result
    if stat.S_ISDIR(mode):
        collected = _check_distribution_files(path, manifest, result)
        if collected is None:
            return result
        files, missing = collected
    elif stat.S_ISREG(mode):
        files, missing = [path], set()
    else:
        result.add("unsafe-path", "artifact-special-file", selector="artifact-path")
        return result
    for name in sorted(missing):
        result.add("missing-artifact", "required-artifact", selector=name)
    if not files:
        result.add("missing-artifact", "archive", selector="artifact-path")
        return result
    budget = _ArchiveScanBudget()
    for candidate in files:
        try:
            with zipfile.ZipFile(candidate) as archive:
                _scan_zip(archive, manifest, result, depth=0, budget=budget)
        except (OSError, zipfile.BadZipFile, zipfile.LargeZipFile):
            result.add("unreadable-artifact", "archive", selector="artifact-file")
    return result


def _combine(manifest_result: AuditResult, artifact_result: AuditResult) -> AuditResult:
    _merge_result(manifest_result, artifact_result)
    return manifest_result


def _display(result: AuditResult, *, manifest_name: str, as_json: bool) -> None:
    payload = result.as_dict(manifest_name=manifest_name)
    if as_json:
        print(json.dumps(payload, sort_keys=True, indent=2))
        return
    state = "PASS" if result.ok else "FAIL"
    print(f"{state} candidate release check: {manifest_name}")
    for key, value in result.summary().items():
        if key.endswith("ByCategory"):
            continue
        print(f"  {key}: {value}")
    if result.archive_metadata_by_category:
        print("  top-level archive metadata (declared sizes, not validation):")
        for category, values in sorted(result.archive_metadata_by_category.items()):
            print(f"    - {category}: {values}")
    if result.findings:
        print("  findings (safe categories only):")
        for finding in result.findings:
            selector = f" [{finding.selector}]" if finding.selector else ""
            print(f"    - {finding.kind}: {finding.category} x{finding.count}{selector}")


def parse_args(argv: Sequence[str]) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path, default=Path("."), help="repository root to audit")
    parser.add_argument("--manifest", type=Path, required=True, help="candidate manifest JSON")
    parser.add_argument(
        "--artifact",
        type=Path,
        action="append",
        default=[],
        help="optional dist directory or JAR/ZIP; repeat to inspect multiple artifacts",
    )
    parser.add_argument(
        "--artifact-only",
        action="store_true",
        help="skip source-tree checks and inspect only the supplied distribution artifacts",
    )
    parser.add_argument("--json", action="store_true", help="emit machine-readable safe output")
    return parser.parse_args(argv)


def main(argv: Sequence[str] | None = None) -> int:
    args = parse_args(argv if argv is not None else sys.argv[1:])
    try:
        manifest = load_manifest(args.manifest)
        if args.artifact_only and not args.artifact:
            raise ReleaseCheckError("--artifact-only requires at least one --artifact")
        result = AuditResult() if args.artifact_only else check_source_tree(args.root, manifest)
        for artifact in args.artifact:
            _merge_result(result, check_artifact(artifact, manifest))
        _display(result, manifest_name=args.manifest.name, as_json=args.json)
        return 0 if result.ok else 2
    except ReleaseCheckError as exc:
        payload = {
            "ok": False,
            "manifest": args.manifest.name,
            "summary": {"findingCount": 1, "failureCount": 1},
            "findings": [{"kind": "manifest-error", "category": "invalid-manifest", "count": 1}],
        }
        if args.json:
            print(json.dumps(payload, sort_keys=True, indent=2))
        else:
            print("FAIL candidate release check: invalid manifest")
            print(f"  reason: {exc}")
        return 2


if __name__ == "__main__":
    raise SystemExit(main())
