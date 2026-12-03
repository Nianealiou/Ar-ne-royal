package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameCatalog
import com.example.data.GameConfig
import com.example.data.LanPeer
import com.example.theme.ActiveModeViolet
import com.example.theme.ArcadeGold
import com.example.theme.DangerRed
import com.example.theme.DeepViolet
import com.example.theme.ElectricCyan
import com.example.theme.NeonMagenta
import com.example.theme.RoyalViolet
import com.example.theme.SubtleBorder
import com.example.theme.SurfaceViolet
import com.example.theme.TextMuted
import com.example.theme.TextPrimary
import com.example.theme.TextSecondary
import com.example.theme.VictoryGreen

@Composable
fun ModesScreen(
    config: GameConfig,
    onPickMode: (Int) -> Unit,
    onUpdateConfig: (GameConfig) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val selectedMode = GameCatalog.modes.getOrElse(config.modeIndex) { GameCatalog.modes.first() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DeepViolet, RoyalViolet)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("modes_back_button"),
                border = BorderStroke(1.dp, SubtleBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back)
                )
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_back))
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(R.string.action_choose_mode),
                style = MaterialTheme.typography.headlineMedium,
                color = ArcadeGold
            )
            Spacer(Modifier.weight(1f))
        }

        Spacer(Modifier.height(10.dp))

        LazyRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 4.dp)
        ) {
            items(GameCatalog.modes) { mode ->
                val isSelected = mode.index == config.modeIndex
                Surface(
                    color = if (isSelected) ActiveModeViolet else RoyalViolet,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(2.dp, if (isSelected) ArcadeGold else ElectricCyan.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .width(172.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onPickMode(mode.index) }
                        .testTag("mode_card_${mode.index}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(NeonMagenta.copy(alpha = 0.5f), ElectricCyan.copy(alpha = 0.4f))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.badge,
                                style = MaterialTheme.typography.displayLarge,
                                color = ArcadeGold
                            )
                        }
                        Column {
                            Text(mode.name, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Text(
                                mode.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "${mode.categoryLabel} · ${mode.playersLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(ArcadeGold)
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isSelected) "Sélectionné" else "Choisir",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = DeepViolet
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Map & Custom options strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(R.string.label_terrain),
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GameCatalog.maps.forEach { map ->
                        ChipButton(
                            label = map.name,
                            selected = config.mapIndex == map.index,
                            testTag = "map_chip_${map.index}",
                            onClick = { onUpdateConfig(config.copy(mapIndex = map.index)) }
                        )
                    }
                }
            }

            if (selectedMode.isCustom) {
                Column {
                    Text("Bots / Équipes / Règle", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(2, 4, 6, 8).forEach { count ->
                            ChipButton(
                                label = "$count",
                                selected = config.botCount == count,
                                testTag = "custom_bots_$count",
                                onClick = { onUpdateConfig(config.copy(botCount = count)) }
                            )
                        }
                        ChipButton(
                            label = if (config.teamMode == 1) "Équipes" else "Solo",
                            selected = config.teamMode == 1,
                            testTag = "custom_team_toggle",
                            onClick = { onUpdateConfig(config.copy(teamMode = if (config.teamMode == 1) 0 else 1)) }
                        )
                        ChipButton(
                            label = if (config.respawn) "Réapparition" else "Mort définitive",
                            selected = config.respawn,
                            testTag = "custom_respawn_toggle",
                            onClick = { onUpdateConfig(config.copy(respawn = !config.respawn)) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CreateGameScreen(
    state: GameUiState,
    onRefreshIp: () -> Unit,
    onUpdateHostConfig: (mapIndex: Int, teamMode: Int, botFill: Int, maxHumans: Int) -> Unit,
    onLaunchMatch: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val lan = state.lan
    val clipboard = LocalClipboardManager.current
    var copiedBanner by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DeepViolet, RoyalViolet)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("create_back_button"),
                border = BorderStroke(1.dp, SubtleBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_disconnect))
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.action_create_game),
                style = MaterialTheme.typography.headlineMedium,
                color = ArcadeGold
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = if (copiedBanner) "IP copiée !" else stringResource(R.string.label_host_port, lan.port),
                style = MaterialTheme.typography.labelLarge,
                color = ElectricCyan
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left: Hotspot IP display + Host match settings
            Surface(
                color = SurfaceViolet,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.label_hotspot_host_guide),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(RoyalViolet)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.label_host_ip),
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan
                            )
                            Text(
                                text = if (lan.port == 19450) {
                                    lan.primaryAddress.ifEmpty { "192.168.43.1" }
                                } else {
                                    "${lan.primaryAddress.ifEmpty { "192.168.43.1" }}:${lan.port}"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = ArcadeGold,
                                modifier = Modifier.testTag("host_ip_text")
                            )
                            val extra = lan.localAddresses.drop(1)
                            if (extra.isNotEmpty()) {
                                Text(
                                    text = stringResource(R.string.label_other_ips, extra.joinToString(", ")),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted
                                )
                            }
                        }
                        IconButton(
                            onClick = onRefreshIp,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("host_refresh_ip_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.cd_refresh),
                                tint = TextSecondary
                            )
                        }
                        IconButton(
                            onClick = {
                                val textToCopy = if (lan.port == 19450) lan.primaryAddress else "${lan.primaryAddress}:${lan.port}"
                                clipboard.setText(AnnotatedString(textToCopy))
                                copiedBanner = true
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("copy_host_ip_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy_code),
                                tint = ElectricCyan
                            )
                        }
                    }

                    Text(stringResource(R.string.label_terrain), style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GameCatalog.maps.forEach { map ->
                            ChipButton(
                                label = map.name,
                                selected = lan.hostMapIndex == map.index,
                                testTag = "host_map_${map.index}",
                                onClick = {
                                    onUpdateHostConfig(map.index, lan.hostTeamMode, lan.hostBotFill, lan.maxHumanPlayers)
                                }
                            )
                        }
                    }

                    Text("Règles", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ChipButton(
                            label = "Chacun pour tous",
                            selected = lan.hostTeamMode == 0,
                            testTag = "host_mode_ffa",
                            onClick = {
                                onUpdateHostConfig(lan.hostMapIndex, 0, lan.hostBotFill, lan.maxHumanPlayers)
                            }
                        )
                        ChipButton(
                            label = "Équipes",
                            selected = lan.hostTeamMode == 1,
                            testTag = "host_mode_teams",
                            onClick = {
                                onUpdateHostConfig(lan.hostMapIndex, 1, lan.hostBotFill, lan.maxHumanPlayers)
                            }
                        )
                    }

                    Text(stringResource(R.string.label_bots_fill), style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0, 2, 4, 6).forEach { bots ->
                            ChipButton(
                                label = if (bots == 0) "Aucun bot" else "+$bots bots",
                                selected = lan.hostBotFill == bots,
                                testTag = "host_bots_$bots",
                                onClick = {
                                    onUpdateHostConfig(lan.hostMapIndex, lan.hostTeamMode, bots, lan.maxHumanPlayers)
                                }
                            )
                        }
                    }

                    if (lan.errorMessage != null) {
                        Text(lan.errorMessage, color = DangerRed, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            // Right: Connected players + Launch match button
            Surface(
                color = SurfaceViolet,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier
                    .weight(0.9f)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.label_connected_players, lan.peers.size),
                        style = MaterialTheme.typography.titleMedium,
                        color = ElectricCyan
                    )

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(lan.peers) { peer ->
                            PeerRowCard(peer = peer)
                        }
                    }

                    Button(
                        onClick = onLaunchMatch,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("launch_host_match_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ArcadeGold,
                            contentColor = DeepViolet
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_launch_match),
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun JoinGameScreen(
    state: GameUiState,
    onConnectIp: (String) -> Unit,
    onLeaveSession: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val lan = state.lan
    var ipAddressInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DeepViolet, RoyalViolet)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = if (lan.isConnected) onLeaveSession else onBack,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("join_back_button"),
                border = BorderStroke(1.dp, SubtleBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(if (lan.isConnected) R.string.action_disconnect else R.string.action_back))
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.action_join_game),
                style = MaterialTheme.typography.headlineMedium,
                color = NeonMagenta
            )
        }

        Spacer(Modifier.height(10.dp))

        if (lan.isConnected) {
            Surface(
                color = SurfaceViolet,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Hôte : ${lan.primaryAddress}:${lan.port}",
                                style = MaterialTheme.typography.titleLarge,
                                color = ArcadeGold
                            )
                            Text(
                                text = stringResource(R.string.label_waiting_host),
                                style = MaterialTheme.typography.bodyLarge,
                                color = ElectricCyan
                            )
                        }
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            color = ArcadeGold,
                            strokeWidth = 3.dp
                        )
                    }

                    Text(
                        text = stringResource(R.string.label_connected_players, lan.peers.size),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(lan.peers) { peer ->
                            PeerRowCard(peer = peer)
                        }
                    }
                }
            }
        } else {
            Surface(
                color = SurfaceViolet,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SubtleBorder),
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Wifi, contentDescription = null, tint = ElectricCyan)
                        Text(
                            text = stringResource(R.string.label_hotspot_join_guide),
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextSecondary
                        )
                    }

                    OutlinedTextField(
                        value = ipAddressInput,
                        onValueChange = { ipAddressInput = it },
                        singleLine = true,
                        label = {
                            Text(
                                text = stringResource(R.string.label_enter_host_ip),
                                color = ElectricCyan
                            )
                        },
                        placeholder = {
                            Text(
                                text = "192.168.43.1",
                                color = TextMuted
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricCyan,
                            unfocusedBorderColor = SubtleBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("join_address_input")
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ChipButton(
                            label = "Hotspot Android (192.168.43.1)",
                            selected = ipAddressInput == "192.168.43.1",
                            testTag = "preset_hotspot_ip",
                            onClick = { ipAddressInput = "192.168.43.1" }
                        )
                    }

                    Button(
                        onClick = { onConnectIp(ipAddressInput) },
                        enabled = ipAddressInput.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("join_connect_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonMagenta,
                            contentColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.action_connect),
                            style = MaterialTheme.typography.titleLarge
                        )
                    }

                    if (lan.statusMessage.isNotEmpty()) {
                        Text(lan.statusMessage, color = ElectricCyan, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (lan.errorMessage != null) {
                        Text(lan.errorMessage, color = DangerRed, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun PeerRowCard(peer: LanPeer) {
    Surface(
        color = RoyalViolet,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF000000 or peer.col.toLong()))
                    .border(1.5.dp, ArcadeGold, CircleShape)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(peer.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(
                    text = if (peer.isHost) stringResource(R.string.label_host) else "Équipe ${peer.team + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (peer.isHost) ArcadeGold else ElectricCyan
                )
            }
            Text(
                text = stringResource(R.string.action_ready),
                style = MaterialTheme.typography.labelSmall,
                color = VictoryGreen
            )
        }
    }
}

@Composable
fun ChipButton(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) ArcadeGold else RoyalViolet,
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) DeepViolet else TextPrimary
            )
        }
    }
}
