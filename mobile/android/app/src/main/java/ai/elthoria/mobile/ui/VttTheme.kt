package ai.elthoria.mobile.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Elthoria VTT palette matching the web harness:
 * Obsidian-Slate & Burnished Gold (dark) / Vellum Parchment & Antique Bronze (light).
 */
object VttPalette {
    val ObsidianBg = Color(0xFF0B0E15)
    val ObsidianSurface = Color(0xFF131824)
    val ObsidianSurfaceElevated = Color(0xFF1A2030)
    val ObsidianMat = Color(0xFF0D1119)
    val Gold = Color(0xFFE0B861)
    val GoldMuted = Color(0xFFB8964C)
    val GoldBorder = Color(0x47C9A24B)
    val CrimsonCombat = Color(0xFFEF4444)
    val EmeraldHealthy = Color(0xFF22C55E)
    val AmberBloodied = Color(0xFFF59E0B)

    val VellumBg = Color(0xFFEBE3D3)
    val VellumSurface = Color(0xFFFAF6EE)
    val VellumSurfaceElevated = Color(0xFFF2EADB)
    val Bronze = Color(0xFF8C6218)
    val WalnutInk = Color(0xFF221C14)
    val WalnutMuted = Color(0xFF6C6050)
}

private val ElthoriaDarkColorScheme = darkColorScheme(
    primary = VttPalette.Gold,
    onPrimary = Color(0xFF1A1305),
    primaryContainer = Color(0xFF2B2415),
    onPrimaryContainer = VttPalette.Gold,
    secondary = Color(0xFF7DD3A8),
    onSecondary = Color(0xFF0B1F15),
    secondaryContainer = Color(0xFF1E2638),
    onSecondaryContainer = Color(0xFFEEF0F6),
    tertiary = Color(0xFF93C5FD),
    background = VttPalette.ObsidianBg,
    onBackground = Color(0xFFEEF0F6),
    surface = VttPalette.ObsidianSurface,
    onSurface = Color(0xFFEEF0F6),
    surfaceVariant = VttPalette.ObsidianSurfaceElevated,
    onSurfaceVariant = Color(0xFF98A2B8),
    outline = Color(0xFF473E2B),
    error = VttPalette.CrimsonCombat,
)

private val ElthoriaLightColorScheme = lightColorScheme(
    primary = VttPalette.Bronze,
    onPrimary = Color(0xFFFFFBF2),
    primaryContainer = Color(0xFFEDE0C4),
    onPrimaryContainer = Color(0xFF3E2A07),
    secondary = Color(0xFF1F7A4C),
    onSecondary = Color.White,
    secondaryContainer = VttPalette.VellumSurfaceElevated,
    onSecondaryContainer = VttPalette.WalnutInk,
    background = VttPalette.VellumBg,
    onBackground = VttPalette.WalnutInk,
    surface = VttPalette.VellumSurface,
    onSurface = VttPalette.WalnutInk,
    surfaceVariant = VttPalette.VellumSurfaceElevated,
    onSurfaceVariant = VttPalette.WalnutMuted,
    outline = Color(0xFFC5B18C),
    error = Color(0xFFB91C1C),
)

@Composable
fun ElthoriaVttTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) ElthoriaDarkColorScheme else ElthoriaLightColorScheme,
        content = content,
    )
}
