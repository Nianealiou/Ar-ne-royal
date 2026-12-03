package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppOverlay
import com.example.theme.AreneRoyaleTheme
import com.example.ui.ArenaWebView
import com.example.ui.CreateGameScreen
import com.example.ui.GameViewModel
import com.example.ui.JoinGameScreen
import com.example.ui.LobbyScreen
import com.example.ui.ModesScreen
import com.example.ui.PauseOverlay
import com.example.ui.ResultsOverlay
import com.example.ui.SplashOverlay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }

        setContent {
            AreneRoyaleTheme {
                AreneRoyaleApp()
            }
        }
    }
}

@Composable
fun AreneRoyaleApp(viewModel: GameViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.overlay == AppOverlay.IN_GAME) {
        BackHandler {
            viewModel.pauseMatchFromBack()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Persistent 3D WebGL engine canvas + 60fps in-game touch controls
        ArenaWebView(
            controller = viewModel.webController,
            listener = viewModel,
            modifier = Modifier.fillMaxSize()
        )

        when (state.overlay) {
            AppOverlay.SPLASH -> SplashOverlay()
            AppOverlay.LOBBY -> LobbyScreen(
                state = state,
                onSelectTab = viewModel::selectLobbyTab,
                onRotateCharacter = viewModel::rotateLobbyCharacter,
                onPlaySolo = viewModel::startSoloMatch,
                onOpenModes = viewModel::openModes,
                onOpenCreateGame = viewModel::openCreateGame,
                onOpenJoinGame = viewModel::openJoinGame,
                onToggleSound = viewModel::toggleSound,
                onShowRenameDialog = viewModel::setRenameDialogVisible,
                onRenamePlayer = viewModel::updatePlayerName,
                onSelectCustomizeCategory = viewModel::selectCustomizeCategory,
                onSelectSettingsCategory = viewModel::selectSettingsCategory,
                onSelectWeaponCategory = viewModel::selectWeaponCategory,
                onUpdateConfig = viewModel::updateConfig
            )
            AppOverlay.MODES -> ModesScreen(
                config = state.config,
                onPickMode = viewModel::pickMode,
                onUpdateConfig = viewModel::updateConfig,
                onBack = viewModel::closeSubScreenToLobby
            )
            AppOverlay.CREATE_GAME -> CreateGameScreen(
                state = state,
                onRefreshIp = viewModel::refreshHostAddresses,
                onUpdateHostConfig = viewModel::updateHostConfig,
                onLaunchMatch = viewModel::launchHostedMatch,
                onBack = viewModel::leaveLanSessionAndReturnToLobby
            )
            AppOverlay.JOIN_GAME -> JoinGameScreen(
                state = state,
                onConnectIp = viewModel::joinLanByIp,
                onLeaveSession = viewModel::leaveLanSessionAndReturnToLobby,
                onBack = viewModel::closeSubScreenToLobby
            )
            AppOverlay.IN_GAME -> Unit
            AppOverlay.PAUSED -> PauseOverlay(
                onResume = viewModel::resumeMatch,
                onQuit = viewModel::quitMatchToLobby
            )
            AppOverlay.RESULTS -> {
                val res = state.lastResult
                if (res != null) {
                    ResultsOverlay(
                        result = res,
                        onReplay = viewModel::replayFromResults,
                        onReturnLobby = viewModel::returnToLobbyFromResults
                    )
                }
            }
        }
    }
}
