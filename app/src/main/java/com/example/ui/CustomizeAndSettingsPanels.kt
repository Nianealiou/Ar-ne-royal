package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CustomizeCategory
import com.example.data.GameCatalog
import com.example.data.GameConfig
import com.example.data.SettingsCategory
import com.example.theme.ArcadeGold
import com.example.theme.DeepViolet
import com.example.theme.DeepVioletOverlay
import com.example.theme.ElectricCyan
import com.example.theme.RoyalViolet
import com.example.theme.SubtleBorder
import com.example.theme.TextPrimary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizePanel(
    state: GameUiState,
    onSelectCategory: (CustomizeCategory) -> Unit,
    onSelectWeaponCategory: (Int) -> Unit,
    onUpdateConfig: (GameConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    val cfg = state.config
    Row(
        modifier = modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .width(140.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CategoryTab(
                label = "Tenue",
                selected = state.customizeCategory == CustomizeCategory.OUTFIT,
                testTag = "cust_tab_outfit",
                onClick = { onSelectCategory(CustomizeCategory.OUTFIT) }
            )
            CategoryTab(
                label = "Casque",
                selected = state.customizeCategory == CustomizeCategory.HELMET,
                testTag = "cust_tab_helmet",
                onClick = { onSelectCategory(CustomizeCategory.HELMET) }
            )
            CategoryTab(
                label = "Arme",
                selected = state.customizeCategory == CustomizeCategory.WEAPON,
                testTag = "cust_tab_weapon",
                onClick = { onSelectCategory(CustomizeCategory.WEAPON) }
            )
            CategoryTab(
                label = "Caméra",
                selected = state.customizeCategory == CustomizeCategory.CAMERA,
                testTag = "cust_tab_camera",
                onClick = { onSelectCategory(CustomizeCategory.CAMERA) }
            )
        }

        Spacer(Modifier.weight(1f))

        Surface(
            color = DeepVioletOverlay,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, SubtleBorder),
            modifier = Modifier
                .width(340.dp)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (state.customizeCategory) {
                    CustomizeCategory.OUTFIT -> {
                        Text("Modèle du personnage", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GameCatalog.skins.forEachIndexed { idx, skin ->
                                ChipButton(
                                    label = skin.name,
                                    selected = cfg.charModel == skin.modelPath,
                                    testTag = "skin_$idx",
                                    onClick = { onUpdateConfig(cfg.copy(charModel = skin.modelPath)) }
                                )
                            }
                        }

                        Text("Couleur de la tenue", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GameCatalog.outfitColors.forEachIndexed { idx, hex ->
                                ColorSwatch(
                                    color = Color(0xFF000000 or hex.toLong()),
                                    selected = cfg.outfitColor == hex,
                                    testTag = "outfit_color_$idx",
                                    onClick = { onUpdateConfig(cfg.copy(outfitColor = hex)) }
                                )
                            }
                        }
                    }

                    CustomizeCategory.HELMET -> {
                        Text("Couleur du casque", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GameCatalog.helmetColors.forEachIndexed { idx, hex ->
                                ColorSwatch(
                                    color = Color(0xFF000000 or hex.toLong()),
                                    selected = cfg.helmetColor == hex,
                                    testTag = "helmet_color_$idx",
                                    onClick = { onUpdateConfig(cfg.copy(helmetColor = hex)) }
                                )
                            }
                        }
                    }

                    CustomizeCategory.WEAPON -> {
                        Text("Catégorie", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GameCatalog.weaponCategories.forEachIndexed { idx, cat ->
                                ChipButton(
                                    label = cat,
                                    selected = state.selectedWeaponCategoryIndex == idx,
                                    testTag = "weapon_cat_$idx",
                                    onClick = { onSelectWeaponCategory(idx) }
                                )
                            }
                        }

                        val activeCat = GameCatalog.weaponCategories.getOrElse(state.selectedWeaponCategoryIndex) { "Fusil" }
                        Text("Arme de départ", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GameCatalog.weapons.filter { it.category == activeCat }.forEach { w ->
                                val isSelected = w.id == cfg.primaryWeaponId || w.id == cfg.knifeWeaponId
                                ChipButton(
                                    label = w.name,
                                    selected = isSelected,
                                    testTag = "weapon_id_${w.id}",
                                    onClick = {
                                        val next = if (w.category == "Couteau") {
                                            cfg.copy(knifeWeaponId = w.id)
                                        } else {
                                            cfg.copy(primaryWeaponId = w.id)
                                        }
                                        onUpdateConfig(next)
                                    }
                                )
                            }
                        }
                    }

                    CustomizeCategory.CAMERA -> {
                        Text("Vue en partie", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ChipButton(
                                label = "Vue FPS",
                                selected = cfg.thirdPerson == 0,
                                testTag = "camera_fps",
                                onClick = { onUpdateConfig(cfg.copy(thirdPerson = 0)) }
                            )
                            ChipButton(
                                label = "Vue 3ᵉ",
                                selected = cfg.thirdPerson == 1,
                                testTag = "camera_tps",
                                onClick = { onUpdateConfig(cfg.copy(thirdPerson = 1)) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsPanel(
    state: GameUiState,
    onSelectCategory: (SettingsCategory) -> Unit,
    onUpdateConfig: (GameConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    val cfg = state.config
    Row(
        modifier = modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .width(140.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CategoryTab(
                label = "Graphismes",
                selected = state.settingsCategory == SettingsCategory.GRAPHICS,
                testTag = "set_tab_graphics",
                onClick = { onSelectCategory(SettingsCategory.GRAPHICS) }
            )
            CategoryTab(
                label = "Audio",
                selected = state.settingsCategory == SettingsCategory.AUDIO,
                testTag = "set_tab_audio",
                onClick = { onSelectCategory(SettingsCategory.AUDIO) }
            )
            CategoryTab(
                label = "Commandes",
                selected = state.settingsCategory == SettingsCategory.CONTROLS,
                testTag = "set_tab_controls",
                onClick = { onSelectCategory(SettingsCategory.CONTROLS) }
            )
        }

        Spacer(Modifier.weight(1f))

        Surface(
            color = DeepVioletOverlay,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, SubtleBorder),
            modifier = Modifier
                .width(340.dp)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (state.settingsCategory) {
                    SettingsCategory.GRAPHICS -> {
                        Text("Résolution", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Basse", "Moyenne", "Haute").forEachIndexed { idx, label ->
                                ChipButton(
                                    label = label,
                                    selected = cfg.quality == idx,
                                    testTag = "gfx_quality_$idx",
                                    onClick = { onUpdateConfig(cfg.copy(quality = idx)) }
                                )
                            }
                        }

                        Text("Ombres", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ChipButton(
                                label = "Activées",
                                selected = cfg.shadowsEnabled,
                                testTag = "gfx_shadows_on",
                                onClick = { onUpdateConfig(cfg.copy(shadowsEnabled = true)) }
                            )
                            ChipButton(
                                label = "Désactivées",
                                selected = !cfg.shadowsEnabled,
                                testTag = "gfx_shadows_off",
                                onClick = { onUpdateConfig(cfg.copy(shadowsEnabled = false)) }
                            )
                        }

                        Text("Distance d'affichage", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Courte", "Moyenne", "Longue").forEachIndexed { idx, label ->
                                ChipButton(
                                    label = label,
                                    selected = cfg.viewDistance == idx,
                                    testTag = "gfx_dist_$idx",
                                    onClick = { onUpdateConfig(cfg.copy(viewDistance = idx)) }
                                )
                            }
                        }
                    }

                    SettingsCategory.AUDIO -> {
                        Text("Volume (${(cfg.volume * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        Slider(
                            value = cfg.volume,
                            onValueChange = { onUpdateConfig(cfg.copy(volume = it)) },
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(thumbColor = ArcadeGold, activeTrackColor = ArcadeGold),
                            modifier = Modifier.testTag("audio_volume_slider")
                        )

                        Text("Sons", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ChipButton(
                                label = "Activés",
                                selected = cfg.soundEnabled,
                                testTag = "audio_on",
                                onClick = { onUpdateConfig(cfg.copy(soundEnabled = true)) }
                            )
                            ChipButton(
                                label = "Coupés",
                                selected = !cfg.soundEnabled,
                                testTag = "audio_off",
                                onClick = { onUpdateConfig(cfg.copy(soundEnabled = false)) }
                            )
                        }
                    }

                    SettingsCategory.CONTROLS -> {
                        Text(
                            text = "Sensibilité (${String.format("%.1f", cfg.sensitivity)})",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                        Slider(
                            value = cfg.sensitivity,
                            onValueChange = { onUpdateConfig(cfg.copy(sensitivity = it)) },
                            valueRange = 0.4f..2.0f,
                            colors = SliderDefaults.colors(thumbColor = ArcadeGold, activeTrackColor = ArcadeGold),
                            modifier = Modifier.testTag("controls_sens_slider")
                        )

                        Text("Champ de vision (${cfg.fov}°)", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        Slider(
                            value = cfg.fov.toFloat(),
                            onValueChange = { onUpdateConfig(cfg.copy(fov = it.toInt())) },
                            valueRange = 60f..100f,
                            colors = SliderDefaults.colors(thumbColor = ArcadeGold, activeTrackColor = ArcadeGold),
                            modifier = Modifier.testTag("controls_fov_slider")
                        )

                        Text("Taille des boutons (${(cfg.buttonScale * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        Slider(
                            value = cfg.buttonScale,
                            onValueChange = { onUpdateConfig(cfg.copy(buttonScale = it)) },
                            valueRange = 0.7f..1.3f,
                            colors = SliderDefaults.colors(thumbColor = ArcadeGold, activeTrackColor = ArcadeGold),
                            modifier = Modifier.testTag("controls_scale_slider")
                        )

                        Text("Opacité des boutons (${(cfg.buttonOpacity * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        Slider(
                            value = cfg.buttonOpacity,
                            onValueChange = { onUpdateConfig(cfg.copy(buttonOpacity = it)) },
                            valueRange = 0.3f..1.0f,
                            colors = SliderDefaults.colors(thumbColor = ArcadeGold, activeTrackColor = ArcadeGold),
                            modifier = Modifier.testTag("controls_opacity_slider")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryTab(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) ArcadeGold else RoyalViolet,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) DeepViolet else TextPrimary
            )
        }
    }
}

@Composable
private fun ColorSwatch(
    color: Color,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 3.dp else 1.5.dp,
                color = if (selected) TextPrimary else SubtleBorder,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .testTag(testTag)
    )
}
