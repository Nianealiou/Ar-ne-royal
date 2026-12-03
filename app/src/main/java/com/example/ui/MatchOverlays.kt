package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MatchResult
import com.example.theme.ArcadeGold
import com.example.theme.CrimsonAccent
import com.example.theme.DeepViolet
import com.example.theme.DeepVioletOverlay
import com.example.theme.ElectricCyan
import com.example.theme.NeonMagenta
import com.example.theme.RoyalViolet
import com.example.theme.SubtleBorder
import com.example.theme.SurfaceViolet
import com.example.theme.TextPrimary
import com.example.theme.TextSecondary

@Composable
fun SplashOverlay() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(DeepViolet, RoyalViolet, NeonMagenta.copy(alpha = 0.35f))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(28.dp)
    ) {
        Column(
            modifier = Modifier.align(Alignment.CenterStart),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "ARÈNE",
                style = MaterialTheme.typography.displayLarge,
                color = ArcadeGold
            )
            Surface(color = NeonMagenta, shape = RoundedCornerShape(4.dp)) {
                Text(
                    text = "ROYALE",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            LinearProgressIndicator(
                modifier = Modifier
                    .width(240.dp)
                    .height(6.dp),
                color = ElectricCyan,
                trackColor = SubtleBorder
            )
            Text(
                text = stringResource(R.string.label_loading_arena),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
fun PauseOverlay(
    onResume: () -> Unit,
    onQuit: () -> Unit
) {
    BackHandler(onBack = onResume)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepVioletOverlay)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = SurfaceViolet,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(2.dp, ElectricCyan),
            modifier = Modifier.widthIn(min = 280.dp, max = 360.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.label_pause_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = ArcadeGold
                )

                Button(
                    onClick = onResume,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("pause_resume_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = ArcadeGold, contentColor = DeepViolet),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(stringResource(R.string.action_resume), style = MaterialTheme.typography.titleLarge)
                }

                OutlinedButton(
                    onClick = onQuit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pause_quit_button"),
                    border = BorderStroke(1.5.dp, NeonMagenta),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(stringResource(R.string.action_quit_match), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun ResultsOverlay(
    result: MatchResult,
    onReplay: () -> Unit,
    onReturnLobby: () -> Unit
) {
    BackHandler(onBack = onReturnLobby)

    val mins = (result.durationSec / 60).toInt()
    val secs = (result.durationSec % 60).toInt().toString().padStart(2, '0')
    val rankText = if (result.respawn) {
        stringResource(if (result.win) R.string.label_match_won else R.string.label_match_lost)
    } else if (result.win) {
        "#1"
    } else {
        "#${result.alive + 1}"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepVioletOverlay)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = SurfaceViolet,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(2.dp, if (result.win) ArcadeGold else CrimsonAccent),
            modifier = Modifier
                .widthIn(min = 320.dp, max = 500.dp)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(if (result.win) R.string.label_victory else R.string.label_eliminated),
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (result.win) ArcadeGold else TextPrimary
                )
                Text(
                    text = rankText,
                    style = MaterialTheme.typography.titleLarge,
                    color = ElectricCyan
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ResultStatBox("${result.kills}", "éliminations", Modifier.weight(1f))
                    ResultStatBox("${result.alive}", "survivants", Modifier.weight(1f))
                    ResultStatBox("$mins:$secs", "temps", Modifier.weight(1f))
                    ResultStatBox("+${result.xpGain}", "XP", Modifier.weight(1f))
                }

                LinearProgressIndicator(
                    progress = { (result.xp.toFloat() / result.neededXp.coerceAtLeast(1)).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp),
                    color = ArcadeGold,
                    trackColor = DeepViolet
                )

                if (result.leveledUp > 0) {
                    Text(
                        text = "NIVEAU ${result.level} ATTEINT !",
                        style = MaterialTheme.typography.titleMedium,
                        color = ArcadeGold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onReplay,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("results_replay_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = ArcadeGold, contentColor = DeepViolet),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(stringResource(R.string.action_replay), style = MaterialTheme.typography.titleLarge)
                    }
                    OutlinedButton(
                        onClick = onReturnLobby,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("results_lobby_button"),
                        border = BorderStroke(1.5.dp, ElectricCyan),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(stringResource(R.string.action_lobby), style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultStatBox(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        color = RoyalViolet,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = ArcadeGold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}
