package ai.elthoria.mobile.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun VttHudRibbon(
    dashboard: VttDashboardModel,
    onAdjustHeroHp: (Int) -> Unit,
    onOpenHeroEditor: () -> Unit = {},
    onToggleCombat: () -> Unit,
    onNextTurn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val gold = MaterialTheme.colorScheme.primary
    val borderCol = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Campaign & Pathfinder 1e Crest
            HudPillCard(borderColor = borderCol) {
                Icon(Icons.Filled.Shield, contentDescription = null, tint = gold, modifier = Modifier.size(16.dp))
                Column {
                    Text(
                        dashboard.systemName.uppercase(),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = gold,
                        letterSpacing = 0.8.sp,
                    )
                    Text(
                        dashboard.campaignName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Hero Vitality Card with quick HP -/+ taps
            HudPillCard(borderColor = borderCol) {
                Icon(
                    Icons.Filled.Favorite,
                    contentDescription = null,
                    tint = if (dashboard.heroActive) VttPalette.EmeraldHealthy else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
                if (dashboard.heroActive) {
                    val hpFrac = if (dashboard.heroMaxHp > 0) {
                        (dashboard.heroCurrentHp.toFloat() / dashboard.heroMaxHp.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    val hpBarColor = when {
                        hpFrac <= 0.25f -> VttPalette.CrimsonCombat
                        hpFrac <= 0.50f -> VttPalette.AmberBloodied
                        else -> VttPalette.EmeraldHealthy
                    }
                    Column {
                        Text(
                            "${dashboard.heroName} · ${dashboard.heroSubtitle}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            modifier = Modifier.clickable { onOpenHeroEditor() },
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(46.dp)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color.White.copy(alpha = 0.14f)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(hpFrac)
                                        .height(5.dp)
                                        .background(hpBarColor),
                                )
                            }
                            Text(
                                "${dashboard.heroCurrentHp}/${dashboard.heroMaxHp} HP · AC ${dashboard.heroAc}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "−",
                                fontWeight = FontWeight.Bold,
                                color = VttPalette.CrimsonCombat,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable { onAdjustHeroHp(-1) }
                                    .padding(horizontal = 4.dp),
                            )
                            Text(
                                "+",
                                fontWeight = FontWeight.Bold,
                                color = VttPalette.EmeraldHealthy,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable { onAdjustHeroHp(1) }
                                    .padding(horizontal = 4.dp),
                            )
                        }
                    }
                } else {
                    Column(modifier = Modifier.clickable { onOpenHeroEditor() }) {
                        Text("PARTY HERO", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = gold)
                        Text(
                            "Tap to create hero",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // World Week & Scene Beacon
            HudPillCard(borderColor = borderCol) {
                Icon(Icons.Filled.Explore, contentDescription = null, tint = gold, modifier = Modifier.size(16.dp))
                Column {
                    Text(
                        if (dashboard.worldActive) "WK ${dashboard.worldWeek} · ${dashboard.worldSeason.uppercase()}" else "WORLD & SCENE",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = gold,
                    )
                    Text(
                        buildString {
                            append(dashboard.sceneTitle)
                            if (dashboard.mapHex.isNotBlank()) append(" [Hex ${dashboard.mapHex}]")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Combat / Initiative Tracker Pill
            val combatBorder = if (dashboard.combatActive) VttPalette.CrimsonCombat else borderCol
            HudPillCard(
                borderColor = combatBorder,
                bgColor = if (dashboard.combatActive) VttPalette.CrimsonCombat.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
            ) {
                Icon(
                    if (dashboard.combatActive) Icons.Filled.LocalFireDepartment else Icons.Filled.NightsStay,
                    contentDescription = null,
                    tint = if (dashboard.combatActive) VttPalette.CrimsonCombat else VttPalette.EmeraldHealthy,
                    modifier = Modifier.size(16.dp),
                )
                Column(modifier = Modifier.clickable { onToggleCombat() }) {
                    Text(
                        if (dashboard.combatActive) "INITIATIVE ACTIVE" else "TABLE PACE",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (dashboard.combatActive) VttPalette.CrimsonCombat else gold,
                    )
                    Text(
                        if (dashboard.combatActive) {
                            "Rd ${dashboard.combatRound} · T${dashboard.combatTurn} ${dashboard.currentActor}"
                        } else {
                            "Exploration (tap to fight)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
                if (dashboard.combatActive) {
                    Spacer(Modifier.width(4.dp))
                    OutlinedButton(
                        onClick = onNextTurn,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        border = BorderStroke(1.dp, VttPalette.CrimsonCombat),
                        modifier = Modifier.height(26.dp),
                    ) {
                        Icon(Icons.Filled.SkipNext, contentDescription = "Next turn", modifier = Modifier.size(14.dp))
                        Text("Next", fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun HudPillCard(
    borderColor: Color,
    bgColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            content()
        }
    }
}

@Composable
fun PolyhedralDiceTray(
    onSendRollToGm: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val diceSides = listOf(4, 6, 8, 10, 12, 20, 100)
    var modifierVal by remember { mutableIntStateOf(0) }
    var lastRoll by remember { mutableStateOf<MobileDiceRoll?>(null) }
    val gold = MaterialTheme.colorScheme.primary

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Casino, contentDescription = null, tint = gold, modifier = Modifier.size(16.dp))
                diceSides.forEach { sides ->
                    val isD20 = sides == 20
                    OutlinedButton(
                        onClick = { lastRoll = VttPlayParsers.rollDie(sides, modifierVal) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        border = BorderStroke(1.dp, if (isD20) gold else MaterialTheme.colorScheme.outline),
                        colors = if (isD20) {
                            ButtonDefaults.outlinedButtonColors(
                                containerColor = gold.copy(alpha = 0.16f),
                                contentColor = gold,
                            )
                        } else ButtonDefaults.outlinedButtonColors(),
                        modifier = Modifier.height(28.dp),
                    ) {
                        Text(
                            "d$sides",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Spacer(Modifier.width(4.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    ) {
                        Text(
                            "−",
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { modifierVal = (modifierVal - 1).coerceAtLeast(-20) }
                                .padding(horizontal = 6.dp),
                        )
                        Text(
                            if (modifierVal >= 0) "+$modifierVal" else "$modifierVal",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "+",
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { modifierVal = (modifierVal + 1).coerceAtMost(30) }
                                .padding(horizontal = 6.dp),
                        )
                    }
                }
            }

            lastRoll?.let { roll ->
                val badgeColor = when {
                    roll.isCritSuccess -> Color(0xFFEAB308)
                    roll.isCritFail -> VttPalette.CrimsonCombat
                    else -> gold
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            roll.expression,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            "= ${roll.total}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = badgeColor,
                        )
                        if (roll.isCritSuccess) {
                            Text(
                                "NAT 20",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF1A1203),
                                modifier = Modifier
                                    .background(Color(0xFFEAB308), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        } else if (roll.isCritFail) {
                            Text(
                                "NAT 1",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier
                                    .background(VttPalette.CrimsonCombat, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { onSendRollToGm(roll.chatMessage()) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.height(26.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Send to GM", fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun HeroSheetDialog(
    dashboard: VttDashboardModel,
    onDismiss: () -> Unit,
    onSaveHero: (name: String, ancestry: String, className: String, level: Int, maxHp: Int, currentHp: Int, ac: Int) -> Unit,
) {
    var name by remember { mutableStateOf(dashboard.heroName.ifBlank { "Aric Vance" }) }
    var ancestry by remember { mutableStateOf("Human") }
    var className by remember { mutableStateOf("Fighter") }
    var levelText by remember { mutableStateOf("3") }
    var maxHpText by remember { mutableStateOf((if (dashboard.heroMaxHp > 0) dashboard.heroMaxHp else 28).toString()) }
    var currentHpText by remember { mutableStateOf((if (dashboard.heroMaxHp > 0) dashboard.heroCurrentHp else 28).toString()) }
    var acText by remember { mutableStateOf((if (dashboard.heroAc > 0) dashboard.heroAc else 17).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pathfinder 1e Hero Sheet", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Hero Name") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = ancestry, onValueChange = { ancestry = it }, label = { Text("Ancestry") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = className, onValueChange = { className = it }, label = { Text("Class") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = levelText, onValueChange = { levelText = it }, label = { Text("Lv") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = acText, onValueChange = { acText = it }, label = { Text("AC") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = currentHpText, onValueChange = { currentHpText = it }, label = { Text("Curr HP") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = maxHpText, onValueChange = { maxHpText = it }, label = { Text("Max HP") }, modifier = Modifier.weight(1f), singleLine = true)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val lv = levelText.toIntOrNull()?.coerceIn(1, 20) ?: 3
                val mhp = maxHpText.toIntOrNull()?.coerceAtLeast(1) ?: 28
                val chp = currentHpText.toIntOrNull()?.coerceIn(0, mhp) ?: mhp
                val ac = acText.toIntOrNull()?.coerceIn(1, 60) ?: 17
                onSaveHero(name.trim().ifBlank { "Aric Vance" }, ancestry.trim().ifBlank { "Human" }, className.trim().ifBlank { "Fighter" }, lv, mhp, chp, ac)
            }) { Text("Save Hero") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
