package ai.elthoria.mobile.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

private val HEX_BIOMES = listOf("PLAINS", "FOREST", "HILLS", "MOUNTAIN", "SWAMP", "DESERT", "COAST", "OCEAN", "TUNDRA")

private fun hexTerrainColor(terrain: String): Color = when (terrain.uppercase()) {
    "OCEAN", "WATER" -> Color(0xFF1D4E89)
    "COAST" -> Color(0xFF2E7DAF)
    "PLAINS", "GRASSLAND" -> Color(0xFF5D8A48)
    "FOREST", "WOODS" -> Color(0xFF2D6A4F)
    "HILLS" -> Color(0xFF8C7A4B)
    "MOUNTAIN", "MOUNTAINS" -> Color(0xFF6B7280)
    "SWAMP", "MARSH" -> Color(0xFF3F5E4D)
    "DESERT" -> Color(0xFFC9A66B)
    "TUNDRA", "SNOW" -> Color(0xFF9CB4C9)
    "RUINS" -> Color(0xFF7C5E6B)
    else -> Color(0xFF4B6B4F)
}

private fun poiBadgeColor(poiType: String?): Color = when (poiType?.uppercase()) {
    "SETTLEMENT", "CITY", "TOWN" -> Color(0xFFFACC15)
    "DUNGEON" -> Color(0xFFEF4444)
    "RUINS" -> Color(0xFFA78BFA)
    "WATCHTOWER" -> Color(0xFF38BDF8)
    "SHRINE" -> Color(0xFF4ADE80)
    else -> Color(0xFFE0B861)
}

@Composable
fun HexAtlasCanvasWorkspace(
    hexMap: HexMapModel?,
    onGenerateWorld: () -> Unit,
    onUpdateHex: (q: Int, r: Int, terrain: String?, explored: Boolean?) -> Unit,
    onOpenBattlemapForHex: (HexTileModel) -> Unit,
    onAskGmAboutHex: (HexTileModel) -> Unit,
    onAdvanceWeek: () -> Unit,
    onOracleCheck: () -> Unit,
    statusNote: String?,
    modifier: Modifier = Modifier,
) {
    var scale by remember(hexMap?.mapId) { mutableFloatStateOf(1f) }
    var pan by remember(hexMap?.mapId) { mutableStateOf(Offset(40f, 40f)) }
    var selectedHex by remember(hexMap?.mapId) { mutableStateOf<HexTileModel?>(null) }
    val gold = MaterialTheme.colorScheme.primary
    val baseRadius = 32f
    val hexW = sqrt(3f) * baseRadius
    val rowStep = 1.5f * baseRadius

    // Keep selectedHex synced after updates
    val resolvedSelected = selectedHex?.let { sel ->
        hexMap?.tiles?.firstOrNull { it.q == sel.q && it.r == sel.r } ?: sel
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Top Atlas Action Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = onGenerateWorld,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier.height(34.dp),
            ) {
                Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(if (hexMap == null) "Generate World" else "New World", fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = { scale = 1f; pan = Offset(40f, 40f) },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.height(34.dp),
            ) {
                Icon(Icons.Filled.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Recenter", fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = onAdvanceWeek,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.height(34.dp),
            ) {
                Text("+1 Week", fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = onOracleCheck,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.height(34.dp),
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Fate Oracle", fontSize = 12.sp)
            }
        }

        if (!statusNote.isNullOrBlank()) {
            Text(
                statusNote,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Interactive Hex World Canvas
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = VttPalette.ObsidianMat,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            if (hexMap == null || hexMap.tiles.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(24.dp),
                    ) {
                        Icon(Icons.Filled.Explore, contentDescription = null, tint = gold, modifier = Modifier.size(44.dp))
                        Text(
                            "Hex World Atlas",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = gold,
                        )
                        Text(
                            "Generate a procedural Pathfinder 1e realm with biomes, settlements, factions, and dungeons — rendered natively with touch pan & zoom.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF98A2B8),
                        )
                        Button(onClick = onGenerateWorld) {
                            Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Generate World Atlas")
                        }
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                            .pointerInput(hexMap.mapId) {
                                detectTransformGestures { _, drag, zoom, _ ->
                                    scale = (scale * zoom).coerceIn(0.45f, 3.0f)
                                    pan += drag
                                }
                            }
                            .pointerInput(hexMap.mapId, hexMap.tiles) {
                                detectTapGestures { tap ->
                                    val wx = (tap.x - pan.x) / scale
                                    val wy = (tap.y - pan.y) / scale
                                    var closest: HexTileModel? = null
                                    var bestDist = baseRadius * 1.15f
                                    for (tile in hexMap.tiles) {
                                        val cx = tile.q * hexW + (if (tile.r % 2 != 0) hexW * 0.5f else 0f) + hexW
                                        val cy = tile.r * rowStep + baseRadius * 1.4f
                                        val d = hypot(wx - cx, wy - cy)
                                        if (d < bestDist) {
                                            bestDist = d
                                            closest = tile
                                        }
                                    }
                                    if (closest != null) selectedHex = closest
                                }
                            },
                    ) {
                        val rScaled = baseRadius * scale
                        for (tile in hexMap.tiles) {
                            val cx = pan.x + (tile.q * hexW + (if (tile.r % 2 != 0) hexW * 0.5f else 0f) + hexW) * scale
                            val cy = pan.y + (tile.r * rowStep + baseRadius * 1.4f) * scale
                            if (cx < -rScaled * 2 || cx > size.width + rScaled * 2 || cy < -rScaled * 2 || cy > size.height + rScaled * 2) {
                                continue
                            }
                            val path = Path()
                            for (i in 0 until 6) {
                                val angle = ((60 * i - 30) * PI / 180.0)
                                val vx = cx + (rScaled * cos(angle)).toFloat()
                                val vy = cy + (rScaled * sin(angle)).toFloat()
                                if (i == 0) path.moveTo(vx, vy) else path.lineTo(vx, vy)
                            }
                            path.close()

                            val baseColor = hexTerrainColor(tile.terrain)
                            val fill = if (tile.explored) baseColor else baseColor.copy(alpha = 0.55f)
                            drawPath(path = path, color = fill)

                            val isSelected = resolvedSelected?.q == tile.q && resolvedSelected.r == tile.r
                            drawPath(
                                path = path,
                                color = if (isSelected) VttPalette.Gold else Color(0x55E0B861),
                                style = Stroke(width = if (isSelected) 3.5f else 1.2f),
                            )

                            // POI / Settlement marker dot
                            if (!tile.poiType.isNullOrBlank()) {
                                val badgeCol = poiBadgeColor(tile.poiType)
                                drawCircle(
                                    color = Color(0xCC0B0E15),
                                    radius = (rScaled * 0.34f).coerceAtLeast(4f),
                                    center = Offset(cx, cy),
                                )
                                drawCircle(
                                    color = badgeCol,
                                    radius = (rScaled * 0.24f).coerceAtLeast(3f),
                                    center = Offset(cx, cy),
                                )
                            }
                        }
                    }

                    // Top-left map title plaque overlay
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xCC111622),
                        border = BorderStroke(1.dp, VttPalette.GoldBorder),
                    ) {
                        Text(
                            "${hexMap.title} · ${hexMap.width}×${hexMap.height} (${hexMap.hexScaleMiles} mi/hex)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = VttPalette.Gold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }

        // Bottom Hex Inspector Card
        resolvedSelected?.let { hex ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, gold.copy(alpha = 0.55f)),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                hex.name ?: "${hex.terrain.lowercase().replaceFirstChar { it.uppercase() }} Hex",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = gold,
                            )
                            Text(
                                buildString {
                                    append("Hex (${hex.q}, ${hex.r}) · ${hex.terrain}")
                                    if (!hex.region.isNullOrBlank()) append(" · ${hex.region}")
                                    if (!hex.faction.isNullOrBlank()) append(" · ${hex.faction}")
                                },
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            if (hex.explored) "EXPLORED" else "UNCHARTED",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (hex.explored) VttPalette.EmeraldHealthy else gold,
                        )
                    }
                    if (!hex.description.isNullOrBlank()) {
                        Text(hex.description, style = MaterialTheme.typography.bodySmall)
                    }
                    // Terrain quick-cycle + actions
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Button(
                            onClick = { onOpenBattlemapForHex(hex) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(30.dp),
                        ) {
                            Icon(Icons.Filled.GridOn, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (hex.linkedBoardId != null) "Open Battlemap" else "Create Battlemap", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = { onAskGmAboutHex(hex) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(30.dp),
                        ) {
                            Icon(Icons.Filled.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Explore in GM Chat", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = { onUpdateHex(hex.q, hex.r, null, !hex.explored) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(30.dp),
                        ) {
                            Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (hex.explored) "Hide" else "Explore", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                val nextIdx = (HEX_BIOMES.indexOf(hex.terrain) + 1) % HEX_BIOMES.size
                                onUpdateHex(hex.q, hex.r, HEX_BIOMES[nextIdx], null)
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(30.dp),
                        ) {
                            Text("Biome ↻", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}
