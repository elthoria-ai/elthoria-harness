package ai.elthoria.mobile.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val TACTICAL_BIOMES = listOf("dungeon", "cave", "tavern", "wilderness", "ruins")

private fun parseTokenColor(hex: String?, kind: String): Color {
    if (!hex.isNullOrBlank() && hex.startsWith("#") && hex.length == 7) {
        val parsed = hex.substring(1).toLongOrNull(16)
        if (parsed != null) return Color(0xFF000000L or parsed)
    }
    return when (kind.uppercase()) {
        "CHARACTER", "PLAYER" -> Color(0xFF3B82F6)
        "MONSTER", "ENEMY" -> Color(0xFFEF4444)
        "NPC" -> Color(0xFF22C55E)
        else -> VttPalette.Gold
    }
}

private fun cellColor(ch: Char, biome: String): Color = when (ch) {
    '#' -> when (biome) {
        "wilderness" -> Color(0xFF1F3D2B)
        "tavern" -> Color(0xFF4A3423)
        "cave" -> Color(0xFF282420)
        else -> Color(0xFF1E2430)
    }
    'D' -> Color(0xFFA16207)
    '~' -> Color(0xFF1D4ED8)
    'T' -> Color(0xFF7F1D1D)
    'L' -> Color(0xFF854D0E)
    'S' -> Color(0xFF4C1D95)
    else -> when (biome) {
        "wilderness" -> Color(0xFF3E5C3B)
        "tavern" -> Color(0xFF6B4C35)
        "cave" -> Color(0xFF463F3A)
        else -> Color(0xFF333B4B)
    }
}

@Composable
fun TacticalBattlemapCanvasWorkspace(
    board: TacticalBoardModel?,
    onGenerateBoard: (biome: String) -> Unit,
    onMoveToken: (subjectId: String, x: Int, y: Int) -> Unit,
    onToggleFog: () -> Unit,
    onCalibrateBoard: () -> Unit,
    onSnapBoardPhoto: () -> Unit = {},
    onDescribeActionToGm: (String) -> Unit,
    statusNote: String?,
    modifier: Modifier = Modifier,
) {
    var selectedBiome by remember { mutableStateOf("dungeon") }
    var scale by remember(board?.boardId) { mutableFloatStateOf(1f) }
    var pan by remember(board?.boardId) { mutableStateOf(Offset(24f, 24f)) }
    var selectedTokenId by remember(board?.boardId) { mutableStateOf<String?>(null) }
    var selectedCell by remember(board?.boardId) { mutableStateOf<Pair<Int, Int>?>(null) }
    var showGridLines by remember { mutableStateOf(true) }

    val gold = MaterialTheme.colorScheme.primary
    val cellSizeBase = 48f
    val selectedToken = board?.tokens?.firstOrNull { it.id == selectedTokenId }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Biome chips & quick Tactical Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TACTICAL_BIOMES.forEach { biome ->
                FilterChip(
                    selected = selectedBiome == biome,
                    onClick = { selectedBiome = biome },
                    label = { Text(biome.replaceFirstChar { it.uppercase() }, fontSize = 11.sp) },
                )
            }
            Button(
                onClick = { onGenerateBoard(selectedBiome) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier.height(34.dp),
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Generate", fontSize = 12.sp)
            }
            if (board != null) {
                OutlinedButton(
                    onClick = onToggleFog,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp),
                ) {
                    Icon(
                        if (board.fogOfWarEnabled) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (board.fogOfWarEnabled) "Fog On" else "Fog Off", fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = { showGridLines = !showGridLines },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp),
                ) {
                    Icon(Icons.Filled.GridOn, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Grid", fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = { scale = 1f; pan = Offset(24f, 24f) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp),
                ) {
                    Icon(Icons.Filled.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(14.dp))
                }
                OutlinedButton(
                    onClick = onCalibrateBoard,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp),
                ) {
                    Text(if (board.calibrated) "Calibrated" else "Calibrate", fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = onSnapBoardPhoto,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp),
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Snap Board", fontSize = 11.sp)
                }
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

        // Interactive 5-ft Tactical Battlemap Canvas
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = VttPalette.ObsidianMat,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            if (board == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(24.dp),
                    ) {
                        Icon(Icons.Filled.GridOn, contentDescription = null, tint = gold, modifier = Modifier.size(44.dp))
                        Text(
                            "5-ft Tactical Battlemap",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = gold,
                        )
                        Text(
                            "Generate a playable dungeon, cave, tavern, wilderness, or ruins battlemap with Fog of War, token movement, and Pathfinder 5/10/5 ft distance rulers.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF98A2B8),
                        )
                        Button(onClick = { onGenerateBoard(selectedBiome) }) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Generate ${selectedBiome.replaceFirstChar { it.uppercase() }} Map")
                        }
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                            .pointerInput(board.boardId) {
                                detectTransformGestures { _, drag, zoom, _ ->
                                    scale = (scale * zoom).coerceIn(0.45f, 3.0f)
                                    pan += drag
                                }
                            }
                            .pointerInput(board.boardId, board.tokens, selectedTokenId) {
                                detectTapGestures { tap ->
                                    val cellPx = cellSizeBase * scale
                                    val gx = ((tap.x - pan.x) / cellPx).toInt()
                                    val gy = ((tap.y - pan.y) / cellPx).toInt()
                                    if (gx !in 0 until board.width || gy !in 0 until board.height) return@detectTapGestures

                                    val tappedToken = board.tokens.firstOrNull { it.x == gx && it.y == gy }
                                    if (tappedToken != null) {
                                        selectedTokenId = if (selectedTokenId == tappedToken.id) null else tappedToken.id
                                        selectedCell = gx to gy
                                    } else {
                                        selectedCell = gx to gy
                                        val activeTok = board.tokens.firstOrNull { it.id == selectedTokenId }
                                        if (activeTok != null) {
                                            // Tap destination while token selected -> move directly if traversable
                                            val rowStr = board.cells.getOrNull(gy)
                                            val ch = rowStr?.getOrNull(gx) ?: '.'
                                            if (ch != '#') {
                                                onMoveToken(activeTok.id, gx, gy)
                                            }
                                        }
                                    }
                                }
                            },
                    ) {
                        val cellPx = cellSizeBase * scale
                        for (y in 0 until board.height) {
                            val rowStr = board.cells.getOrNull(y) ?: ""
                            for (x in 0 until board.width) {
                                val left = pan.x + x * cellPx
                                val top = pan.y + y * cellPx
                                if (left > size.width || top > size.height || left + cellPx < 0 || top + cellPx < 0) continue

                                val ch = rowStr.getOrNull(x) ?: '.'
                                drawRect(
                                    color = cellColor(ch, board.biome),
                                    topLeft = Offset(left, top),
                                    size = Size(cellPx, cellPx),
                                )

                                // Feature accents (doors, loot, traps, stairs)
                                if (ch == 'D') {
                                    drawRect(
                                        color = Color(0xFFF59E0B),
                                        topLeft = Offset(left + cellPx * 0.2f, top + cellPx * 0.35f),
                                        size = Size(cellPx * 0.6f, cellPx * 0.3f),
                                    )
                                } else if (ch == 'L' || ch == 'S' || ch == 'T') {
                                    val dotColor = when (ch) {
                                        'L' -> Color(0xFFFACC15)
                                        'S' -> Color(0xFFC084FC)
                                        else -> Color(0xFFF87171)
                                    }
                                    drawCircle(
                                        color = dotColor,
                                        radius = cellPx * 0.18f,
                                        center = Offset(left + cellPx * 0.5f, top + cellPx * 0.5f),
                                    )
                                }

                                // Fog of War shroud for unrevealed cells
                                if (board.fogOfWarEnabled && !board.revealedCells.contains("$x,$y")) {
                                    drawRect(
                                        color = Color(0xDD070A10),
                                        topLeft = Offset(left, top),
                                        size = Size(cellPx, cellPx),
                                    )
                                }

                                if (showGridLines) {
                                    drawRect(
                                        color = Color(0x2AE0B861),
                                        topLeft = Offset(left, top),
                                        size = Size(cellPx, cellPx),
                                        style = Stroke(width = 1f),
                                    )
                                }

                                if (selectedCell == (x to y)) {
                                    drawRect(
                                        color = VttPalette.Gold,
                                        topLeft = Offset(left + 1.5f, top + 1.5f),
                                        size = Size(cellPx - 3f, cellPx - 3f),
                                        style = Stroke(width = 2.5f),
                                    )
                                }
                            }
                        }

                        // Draw Pathfinder 5/10/5 movement ruler line from selected token to selected cell
                        if (selectedToken != null && selectedCell != null
                            && (selectedToken.x != selectedCell!!.first || selectedToken.y != selectedCell!!.second)
                        ) {
                            val fromCenter = Offset(
                                pan.x + (selectedToken.x + 0.5f) * cellPx,
                                pan.y + (selectedToken.y + 0.5f) * cellPx,
                            )
                            val toCenter = Offset(
                                pan.x + (selectedCell!!.first + 0.5f) * cellPx,
                                pan.y + (selectedCell!!.second + 0.5f) * cellPx,
                            )
                            val distFt = VttPlayParsers.distance5105Feet(
                                selectedToken.x, selectedToken.y,
                                selectedCell!!.first, selectedCell!!.second,
                            )
                            val legal = distFt <= selectedToken.speedFeet
                            drawLine(
                                color = if (legal) VttPalette.Gold else VttPalette.CrimsonCombat,
                                start = fromCenter,
                                end = toCenter,
                                strokeWidth = 4f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)),
                            )
                        }

                        // Draw Tokens (respecting fog of war for non-player tokens)
                        for (tok in board.tokens) {
                            if (board.fogOfWarEnabled && !tok.kind.equals("CHARACTER", ignoreCase = true)
                                && !board.revealedCells.contains("${tok.x},${tok.y}")
                            ) {
                                continue
                            }
                            val cx = pan.x + (tok.x + 0.5f) * cellPx
                            val cy = pan.y + (tok.y + 0.5f) * cellPx
                            val radius = cellPx * 0.38f
                            val isSel = tok.id == selectedTokenId
                            val tokenColor = parseTokenColor(tok.colorHex, tok.kind)

                            if (isSel) {
                                drawCircle(
                                    color = VttPalette.Gold.copy(alpha = 0.35f),
                                    radius = radius * 1.32f,
                                    center = Offset(cx, cy),
                                )
                            }
                            drawCircle(color = Color(0xFF0B0E15), radius = radius + 2f, center = Offset(cx, cy))
                            drawCircle(color = tokenColor, radius = radius, center = Offset(cx, cy))
                            drawCircle(
                                color = if (isSel) VttPalette.Gold else Color.White.copy(alpha = 0.8f),
                                radius = radius,
                                center = Offset(cx, cy),
                                style = Stroke(width = if (isSel) 3.5f else 1.8f),
                            )
                        }
                    }

                    // Top-left board telemetry plaque
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xCC111622),
                        border = BorderStroke(1.dp, VttPalette.GoldBorder),
                    ) {
                        Text(
                            "${board.name} · ${board.width}×${board.height} · 5 ft/sq",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = VttPalette.Gold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }

        // Bottom Token / Tile Telemetry & Quick GM Action Bar
        if (board != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val headline = when {
                            selectedToken != null -> {
                                val distInfo = selectedCell?.let { (cx, cy) ->
                                    if (cx != selectedToken.x || cy != selectedToken.y) {
                                        " · ${VttPlayParsers.distance5105Feet(selectedToken.x, selectedToken.y, cx, cy)} ft"
                                    } else ""
                                } ?: ""
                                "${selectedToken.name} (${selectedToken.x},${selectedToken.y}) · Spd ${selectedToken.speedFeet} ft$distInfo"
                            }
                            selectedCell != null -> {
                                val (cx, cy) = selectedCell!!
                                val room = board.rooms.firstOrNull {
                                    cx in it.x until (it.x + it.width) && cy in it.y until (it.y + it.height)
                                }
                                "Tile ($cx,$cy)" + (room?.let { " · ${it.name}" } ?: "")
                            }
                            else -> "Tap a token to select, then tap any floor square to move (5/10/5 ft)"
                        }
                        Text(headline, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "Tokens: ${board.tokens.joinToString(", ") { "${it.name} (${it.x},${it.y})" }}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val msg = selectedToken?.let { tok ->
                                "On battlemap '${board.name}', ${tok.name} is at square (${tok.x}, ${tok.y}). What do I see around me?"
                            } ?: "Describe the current tactical situation on '${board.name}'."
                            onDescribeActionToGm(msg)
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(30.dp),
                    ) {
                        Icon(Icons.Filled.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Ask GM", fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
