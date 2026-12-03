package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CustomizeCategory
import com.example.data.GameCatalog
import com.example.data.GameConfig
import com.example.data.LanRole
import com.example.data.LobbyTab
import com.example.data.PlayerProfile
import com.example.data.SettingsCategory
import com.example.theme.ArcadeGold
import com.example.theme.CardViolet
import com.example.theme.DeepViolet
import com.example.theme.DeepVioletOverlay
import com.example.theme.ElectricCyan
import com.example.theme.NeonMagenta
import com.example.theme.RoyalViolet
import com.example.theme.SlotEmptyBg
import com.example.theme.SubtleBorder
import com.example.theme.SurfaceViolet
import com.example.theme.TextMuted
import com.example.theme.TextPrimary
import com.example.theme.TextSecondary

@Composable
fun LobbyScreen(
    state: GameUiState,
    onSelectTab: (LobbyTab) -> Unit,
    onRotateCharacter: (Float) -> Unit,
    onPlaySolo: () -> Unit,
    onOpenModes: () -> Unit,
    onOpenCreateGame: () -> Unit,
    onOpenJoinGame: () -> Unit,
    onToggleSound: () -> Unit,
    onShowRenameDialog: (Boolean) -> Unit,
    onRenamePlayer: (String) -> Unit,
    onSelectCustomizeCategory: (CustomizeCategory) -> Unit,
    onSelectSettingsCategory: (SettingsCategory) -> Unit,
    onSelectWeaponCategory: (Int) -> Unit,
    onUpdateConfig: (GameConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    if (state.lobbyTab != LobbyTab.PLAY) {
        BackHandler { onSelectTab(LobbyTab.PLAY) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color.Transparent, DeepVioletOverlay),
                    radius = 1200f
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Center drag area for rotating the 3D character in the lobby
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { _, dragAmount ->
                        onRotateCharacter(dragAmount)
                    }
                }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            LobbyTopBar(
                activeTab = state.lobbyTab,
                profile = state.profile,
                outfitColor = state.config.outfitColor,
                soundEnabled = state.config.soundEnabled,
                onSelectTab = onSelectTab,
                onToggleSound = onToggleSound,
                onClickProfile = { onShowRenameDialog(true) }
            )

            Spacer(Modifier.height(6.dp))

            when (state.lobbyTab) {
                LobbyTab.PLAY -> PlayLobbyBody(
                    state = state,
                    onPlaySolo = onPlaySolo,
                    onOpenModes = onOpenModes,
                    onOpenCreateGame = onOpenCreateGame,
                    onOpenJoinGame = onOpenJoinGame,
                    modifier = Modifier.weight(1f)
                )

                LobbyTab.CUSTOMIZE -> CustomizePanel(
                    state = state,
                    onSelectCategory = onSelectCustomizeCategory,
                    onSelectWeaponCategory = onSelectWeaponCategory,
                    onUpdateConfig = onUpdateConfig,
                    modifier = Modifier.weight(1f)
                )

                LobbyTab.SETTINGS -> SettingsPanel(
                    state = state,
                    onSelectCategory = onSelectSettingsCategory,
                    onUpdateConfig = onUpdateConfig,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (state.showRenameDialog) {
        RenamePlayerDialog(
            currentName = state.profile.name,
            onDismiss = { onShowRenameDialog(false) },
            onConfirm = onRenamePlayer
        )
    }
}

@Composable
private fun LobbyTopBar(
    activeTab: LobbyTab,
    profile: PlayerProfile,
    outfitColor: Int,
    soundEnabled: Boolean,
    onSelectTab: (LobbyTab) -> Unit,
    onToggleSound: () -> Unit,
    onClickProfile: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(listOf(DeepVioletOverlay, Color.Transparent)),
                shape = RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            LobbyTabButton(
                label = stringResource(R.string.tab_play),
                selected = activeTab == LobbyTab.PLAY,
                testTag = "tab_play",
                onClick = { onSelectTab(LobbyTab.PLAY) }
            )
            LobbyTabButton(
                label = stringResource(R.string.tab_customize),
                selected = activeTab == LobbyTab.CUSTOMIZE,
                testTag = "tab_customize",
                onClick = { onSelectTab(LobbyTab.CUSTOMIZE) }
            )
            LobbyTabButton(
                label = stringResource(R.string.tab_settings),
                selected = activeTab == LobbyTab.SETTINGS,
                testTag = "tab_settings",
                onClick = { onSelectTab(LobbyTab.SETTINGS) }
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onToggleSound,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("sound_toggle_button")
            ) {
                Icon(
                    imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    contentDescription = stringResource(R.string.cd_sound_toggle),
                    tint = if (soundEnabled) ElectricCyan else TextMuted
                )
            }

            Surface(
                color = CardViolet,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onClickProfile)
                    .testTag("profile_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF000000 or outfitColor.toLong()))
                            .border(2.dp, ArcadeGold, CircleShape)
                    )
                    Column(modifier = Modifier.widthIn(min = 84.dp, max = 140.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = profile.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.action_edit_pseudo),
                                tint = TextMuted,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.label_level_format, profile.level),
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                        LinearProgressIndicator(
                            progress = { profile.xpFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .padding(top = 2.dp),
                            color = ArcadeGold,
                            trackColor = DeepViolet
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LobbyTabButton(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    TextButton(
        onClick = onClick,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
        colors = ButtonDefaults.textButtonColors(
            contentColor = if (selected) ArcadeGold else TextSecondary
        )
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge
            )
            Spacer(Modifier.height(3.dp))
            Box(
                modifier = Modifier
                    .width(if (selected) 36.dp else 0.dp)
                    .height(3.dp)
                    .background(ArcadeGold, RoundedCornerShape(2.dp))
            )
        }
    }
}

@Composable
private fun PlayLobbyBody(
    state: GameUiState,
    onPlaySolo: () -> Unit,
    onOpenModes: () -> Unit,
    onOpenCreateGame: () -> Unit,
    onOpenJoinGame: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cfg = state.config
    val mode = GameCatalog.modes.getOrElse(cfg.modeIndex) { GameCatalog.modes.first() }
    val map = GameCatalog.maps.getOrElse(cfg.mapIndex) { GameCatalog.maps.first() }
    val squadSize = if (cfg.teamMode == 1) cfg.botCount.coerceIn(1, 4) else 1

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val compact = maxWidth < 680.dp

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            // Left column: Squad slots
            Column(
                modifier = Modifier
                    .width(if (compact) 168.dp else 200.dp)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Groups,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.label_squad),
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                }

                val lanPeers = state.lan.peers
                for (i in 0 until 4) {
                    val peer = lanPeers.getOrNull(i)
                    when {
                        peer != null -> SquadSlotCard(
                            name = peer.name,
                            subtitle = if (peer.isHost) stringResource(R.string.label_host) else stringResource(R.string.action_ready),
                            avatarColor = Color(0xFF000000 or peer.col.toLong()),
                            occupied = true
                        )
                        state.lan.role == LanRole.NONE && i == 0 -> SquadSlotCard(
                            name = state.profile.name,
                            subtitle = stringResource(R.string.action_ready),
                            avatarColor = Color(0xFF000000 or cfg.outfitColor.toLong()),
                            occupied = true
                        )
                        state.lan.role == LanRole.NONE && i < squadSize -> SquadSlotCard(
                            name = stringResource(R.string.label_bot_ally),
                            subtitle = stringResource(R.string.action_ready),
                            avatarColor = TextMuted,
                            occupied = true
                        )
                        else -> SquadSlotCard(
                            name = stringResource(R.string.label_free_slot),
                            subtitle = null,
                            avatarColor = Color.Transparent,
                            occupied = false
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }

            Spacer(Modifier.weight(1f))

            // Right column: Mode card + Play + Create Game + Join Game
            Column(
                modifier = Modifier
                    .width(if (compact) 252.dp else 290.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.End
            ) {
                // Mode selector card
                Surface(
                    color = CardViolet,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 68.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenModes)
                        .testTag("mode_selector_card")
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(map.topColor, map.skyColor, map.groundColor)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = stringResource(R.string.cd_mode_card),
                                tint = TextPrimary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.label_mode),
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan
                            )
                            Text(
                                text = mode.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${mode.categoryLabel} · ${map.name}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Primary Play button
                Button(
                    onClick = onPlaySolo,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("play_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArcadeGold,
                        contentColor = DeepViolet
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_play),
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp)
                    )
                }

                // Multiplayer action buttons explicitly requested: Créer une partie & Rejoindre une partie
                Button(
                    onClick = onOpenCreateGame,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("create_game_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = DeepViolet
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AddCircleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_create_game),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = onOpenJoinGame,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("join_game_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(2.dp, NeonMagenta),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = RoyalViolet.copy(alpha = 0.88f),
                        contentColor = TextPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Login,
                        contentDescription = null,
                        tint = NeonMagenta,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_join_game),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun SquadSlotCard(
    name: String,
    subtitle: String?,
    avatarColor: Color,
    occupied: Boolean
) {
    Surface(
        color = if (occupied) CardViolet else SlotEmptyBg,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (occupied) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(avatarColor)
                        .border(1.5.dp, ArcadeGold, CircleShape)
                )
            }
            Column {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (occupied) TextPrimary else TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                }
            }
        }
    }
}

@Composable
private fun RenamePlayerDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var draft by remember(currentName) { mutableStateOf(currentName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceViolet,
        titleContentColor = ArcadeGold,
        textContentColor = TextPrimary,
        title = {
            Text(
                text = stringResource(R.string.action_edit_pseudo),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.take(14) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pseudo_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(draft) },
                colors = ButtonDefaults.buttonColors(containerColor = ArcadeGold, contentColor = DeepViolet),
                modifier = Modifier.testTag("pseudo_confirm_button")
            ) {
                Text("OK", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = TextSecondary)
            }
        }
    )
}
