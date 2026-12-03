package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppOverlay
import com.example.data.CustomizeCategory
import com.example.data.GameCatalog
import com.example.data.GameConfig
import com.example.data.LanPeer
import com.example.data.LanRole
import com.example.data.LanSessionState
import com.example.data.LobbyTab
import com.example.data.MatchResult
import com.example.data.PlayerProfile
import com.example.data.ProfileRepository
import com.example.data.SettingsCategory
import com.example.network.LanEvent
import com.example.network.LanMultiplayerManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

data class GameUiState(
    val engineReady: Boolean = false,
    val overlay: AppOverlay = AppOverlay.SPLASH,
    val lobbyTab: LobbyTab = LobbyTab.PLAY,
    val customizeCategory: CustomizeCategory = CustomizeCategory.OUTFIT,
    val settingsCategory: SettingsCategory = SettingsCategory.GRAPHICS,
    val selectedWeaponCategoryIndex: Int = 4, // Fusil
    val profile: PlayerProfile = PlayerProfile(),
    val config: GameConfig = GameConfig(),
    val lastResult: MatchResult? = null,
    val lan: LanSessionState = LanSessionState(),
    val isInMultiplayerMatch: Boolean = false,
    val showRenameDialog: Boolean = false
)

class GameViewModel(application: Application) : AndroidViewModel(application), EngineBridgeListener {

    private val repository = ProfileRepository(application)
    val lanManager = LanMultiplayerManager()
    val webController = ArenaWebViewController()

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val (profile, config) = repository.savedState.first()
            _uiState.update { it.copy(profile = profile, config = config) }
            if (_uiState.value.engineReady) {
                webController.applyConfig(config.toEngineJson(profile.name))
            }
        }

        // Splash fallback guarantee so UI is never stuck if WebGL takes extra time
        viewModelScope.launch {
            delay(1800)
            _uiState.update { cur ->
                if (cur.overlay == AppOverlay.SPLASH) cur.copy(engineReady = true, overlay = AppOverlay.LOBBY)
                else cur.copy(engineReady = true)
            }
        }

        viewModelScope.launch {
            lanManager.session.collect { lanSession ->
                _uiState.update { it.copy(lan = lanSession) }
            }
        }

        viewModelScope.launch {
            lanManager.events.collect { ev ->
                when (ev) {
                    is LanEvent.MatchStart -> startLanMatchInEngine(ev)
                    is LanEvent.PeerStates -> {
                        val arr = JSONArray()
                        ev.peers.forEach { arr.put(it.toJson()) }
                        webController.updateRemotePeers(arr.toString())
                    }
                    is LanEvent.RemoteShot -> webController.spawnRemoteShot(ev.shotJson)
                    is LanEvent.RemoteDamage -> webController.applyRemoteDamage(ev.damage, ev.attackerX, ev.attackerZ)
                }
            }
        }
    }

    override fun onEngineReady() {
        viewModelScope.launch {
            val cur = _uiState.value
            webController.applyConfig(cur.config.toEngineJson(cur.profile.name))
            _uiState.update {
                it.copy(
                    engineReady = true,
                    overlay = if (it.overlay == AppOverlay.SPLASH) AppOverlay.LOBBY else it.overlay
                )
            }
        }
    }

    fun selectLobbyTab(tab: LobbyTab) {
        _uiState.update { it.copy(lobbyTab = tab, overlay = AppOverlay.LOBBY) }
        val offset = if (tab == LobbyTab.PLAY) 0f else 1.3f
        webController.setLobbyOffset(offset)
    }

    fun selectCustomizeCategory(cat: CustomizeCategory) {
        _uiState.update { it.copy(customizeCategory = cat) }
    }

    fun selectSettingsCategory(cat: SettingsCategory) {
        _uiState.update { it.copy(settingsCategory = cat) }
    }

    fun selectWeaponCategory(index: Int) {
        _uiState.update { it.copy(selectedWeaponCategoryIndex = index) }
    }

    fun rotateLobbyCharacter(dx: Float) {
        webController.rotateLobby(dx)
    }

    fun openModes() {
        _uiState.update { it.copy(overlay = AppOverlay.MODES) }
    }

    fun openCreateGame() {
        val state = _uiState.value
        _uiState.update { it.copy(overlay = AppOverlay.CREATE_GAME) }
        if (state.lan.role != LanRole.HOST) {
            lanManager.startHosting(state.profile, state.config)
        } else {
            lanManager.refreshLocalAddresses()
        }
    }

    fun openJoinGame() {
        _uiState.update { it.copy(overlay = AppOverlay.JOIN_GAME) }
    }

    fun closeSubScreenToLobby() {
        val cur = _uiState.value
        _uiState.update { it.copy(overlay = AppOverlay.LOBBY) }
        val offset = if (cur.lobbyTab == LobbyTab.PLAY) 0f else 1.3f
        webController.setLobbyOffset(offset)
    }

    fun leaveLanSessionAndReturnToLobby() {
        lanManager.stopAll()
        _uiState.update { it.copy(overlay = AppOverlay.LOBBY, isInMultiplayerMatch = false) }
    }

    fun refreshHostAddresses() {
        lanManager.refreshLocalAddresses()
    }

    fun joinLanByIp(ipInput: String) {
        val cur = _uiState.value
        lanManager.joinByIp(ipInput, cur.profile, cur.config)
    }

    fun updateHostConfig(mapIndex: Int, teamMode: Int, botFill: Int, maxHumans: Int) {
        lanManager.updateHostSettings(mapIndex, teamMode, botFill, maxHumans)
    }

    fun launchHostedMatch() {
        lanManager.launchHostMatch(_uiState.value.config)
    }

    fun startSoloMatch() {
        val cur = _uiState.value
        val payload = JSONObject().apply {
            put("multiplayer", false)
            put("config", JSONObject(cur.config.toEngineJson(cur.profile.name)))
        }.toString()
        _uiState.update { it.copy(overlay = AppOverlay.IN_GAME, isInMultiplayerMatch = false) }
        webController.startMatch(payload)
    }

    private fun startLanMatchInEngine(ev: LanEvent.MatchStart) {
        val cur = _uiState.value
        val updatedCfg = cur.config.copy(
            mapIndex = ev.mapIndex,
            teamMode = ev.teamMode,
            botCount = ev.botCount,
            respawn = ev.respawn
        )
        val peersArr = JSONArray()
        ev.peers.forEach { peersArr.put(it.toJson()) }
        val payload = JSONObject().apply {
            put("multiplayer", true)
            put("seed", ev.seed)
            put("localId", ev.localId)
            put("localTeam", ev.localTeam)
            put("peers", peersArr)
            put("config", JSONObject(updatedCfg.toEngineJson(cur.profile.name)))
        }.toString()

        _uiState.update {
            it.copy(
                config = updatedCfg,
                overlay = AppOverlay.IN_GAME,
                isInMultiplayerMatch = true
            )
        }
        webController.startMatch(payload)
    }

    fun pickMode(modeIndex: Int) {
        val preset = GameCatalog.modes.getOrNull(modeIndex) ?: return
        val curCfg = _uiState.value.config
        val newCfg = if (preset.isCustom) {
            curCfg.copy(modeIndex = preset.index)
        } else {
            curCfg.copy(
                modeIndex = preset.index,
                teamMode = preset.teamMode,
                botCount = preset.botParam,
                respawn = preset.respawn
            )
        }
        updateConfig(newCfg)
        if (!preset.isCustom) {
            _uiState.update { it.copy(overlay = AppOverlay.LOBBY) }
        }
    }

    fun updateConfig(newConfig: GameConfig) {
        _uiState.update { it.copy(config = newConfig) }
        webController.applyConfig(newConfig.toEngineJson(_uiState.value.profile.name))
        viewModelScope.launch { repository.saveConfig(newConfig) }
    }

    fun setRenameDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showRenameDialog = visible) }
    }

    fun updatePlayerName(newName: String) {
        val clean = newName.trim().take(14).ifEmpty { "Joueur" }
        val updated = _uiState.value.profile.copy(name = clean)
        _uiState.update { it.copy(profile = updated, showRenameDialog = false) }
        webController.applyConfig(_uiState.value.config.toEngineJson(clean))
        viewModelScope.launch { repository.saveProfile(updated) }
    }

    fun toggleSound() {
        val cfg = _uiState.value.config
        updateConfig(cfg.copy(soundEnabled = !cfg.soundEnabled))
    }

    fun pauseMatchFromBack() {
        if (_uiState.value.overlay == AppOverlay.IN_GAME) {
            webController.pauseFromBack()
        }
    }

    fun resumeMatch() {
        _uiState.update { it.copy(overlay = AppOverlay.IN_GAME) }
        webController.resumeMatch()
    }

    fun quitMatchToLobby() {
        val wasMp = _uiState.value.isInMultiplayerMatch
        if (wasMp) lanManager.stopAll()
        _uiState.update {
            it.copy(
                overlay = AppOverlay.LOBBY,
                lobbyTab = LobbyTab.PLAY,
                isInMultiplayerMatch = false
            )
        }
        webController.quitToLobby()
    }

    fun replayFromResults() {
        if (_uiState.value.isInMultiplayerMatch && _uiState.value.lan.role == LanRole.HOST) {
            launchHostedMatch()
        } else {
            startSoloMatch()
        }
    }

    fun returnToLobbyFromResults() {
        _uiState.update {
            it.copy(
                overlay = AppOverlay.LOBBY,
                lobbyTab = LobbyTab.PLAY,
                lastResult = null
            )
        }
        webController.setLobbyOffset(0f)
    }

    override fun onMatchPause() {
        viewModelScope.launch {
            _uiState.update { it.copy(overlay = AppOverlay.PAUSED) }
        }
    }

    override fun onMatchQuit() {
        viewModelScope.launch {
            quitMatchToLobby()
        }
    }

    override fun onMatchEnd(resultJson: String) {
        viewModelScope.launch {
            try {
                val obj = JSONObject(resultJson)
                val res = MatchResult(
                    win = obj.optBoolean("win", false),
                    kills = obj.optInt("kills", 0),
                    alive = obj.optInt("alive", 0),
                    durationSec = obj.optDouble("durationSec", 0.0),
                    respawn = obj.optBoolean("respawn", false),
                    xpGain = obj.optInt("xpGain", 60),
                    xp = obj.optInt("xp", 0),
                    level = obj.optInt("level", 1),
                    leveledUp = obj.optInt("leveledUp", 0),
                    neededXp = obj.optInt("neededXp", 320)
                )
                val curProfile = _uiState.value.profile
                val updatedProfile = curProfile.copy(
                    xp = res.xp,
                    level = res.level,
                    games = curProfile.games + 1,
                    wins = curProfile.wins + if (res.win) 1 else 0,
                    kills = curProfile.kills + res.kills
                )
                repository.saveProfile(updatedProfile)
                _uiState.update {
                    it.copy(
                        profile = updatedProfile,
                        lastResult = res,
                        overlay = AppOverlay.RESULTS
                    )
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(overlay = AppOverlay.LOBBY) }
            }
        }
    }

    override fun onLocalPlayerState(stateJson: String) {
        lanManager.sendLocalPlayerState(stateJson)
    }

    override fun onLocalShot(shotJson: String) {
        lanManager.sendLocalShot(shotJson)
    }

    override fun onCleared() {
        lanManager.stopAll()
        super.onCleared()
    }
}
