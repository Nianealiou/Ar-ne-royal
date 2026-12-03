package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.areneDataStore: DataStore<Preferences> by preferencesDataStore(name = "arene_royale_prefs")

class ProfileRepository(private val context: Context) {

    private object Keys {
        val NAME = stringPreferencesKey("player_name")
        val XP = intPreferencesKey("player_xp")
        val LEVEL = intPreferencesKey("player_level")
        val GAMES = intPreferencesKey("player_games")
        val WINS = intPreferencesKey("player_wins")
        val KILLS = intPreferencesKey("player_kills")

        val OUTFIT_COLOR = intPreferencesKey("cfg_col")
        val HELMET_COLOR = intPreferencesKey("cfg_hc")
        val CHAR_MODEL = stringPreferencesKey("cfg_char_model")
        val WEAPON_PRIMARY = intPreferencesKey("cfg_w0")
        val WEAPON_KNIFE = intPreferencesKey("cfg_kn")
        val THIRD_PERSON = intPreferencesKey("cfg_tp")
        val SENSITIVITY = floatPreferencesKey("cfg_sens")
        val FOV = intPreferencesKey("cfg_fov")
        val MAP_INDEX = intPreferencesKey("cfg_map")
        val MODE_INDEX = intPreferencesKey("cfg_mode")
        val TEAM_MODE = intPreferencesKey("cfg_team_mode")
        val BOT_COUNT = intPreferencesKey("cfg_bot_count")
        val RESPAWN = booleanPreferencesKey("cfg_respawn")

        val QUALITY = intPreferencesKey("st_quality")
        val SHADOWS = booleanPreferencesKey("st_shadows")
        val VIEW_DIST = intPreferencesKey("st_view_dist")
        val VOLUME = floatPreferencesKey("st_volume")
        val SOUND_ENABLED = booleanPreferencesKey("st_sound_enabled")
        val BUTTON_SCALE = floatPreferencesKey("st_button_scale")
        val BUTTON_OPACITY = floatPreferencesKey("st_button_opacity")
    }

    val savedState: Flow<Pair<PlayerProfile, GameConfig>> = context.areneDataStore.data.map { prefs ->
        val profile = PlayerProfile(
            name = prefs[Keys.NAME] ?: "Joueur",
            xp = prefs[Keys.XP] ?: 0,
            level = prefs[Keys.LEVEL] ?: 1,
            games = prefs[Keys.GAMES] ?: 0,
            wins = prefs[Keys.WINS] ?: 0,
            kills = prefs[Keys.KILLS] ?: 0
        )
        val config = GameConfig(
            outfitColor = prefs[Keys.OUTFIT_COLOR] ?: GameCatalog.outfitColors.first(),
            helmetColor = prefs[Keys.HELMET_COLOR] ?: GameCatalog.helmetColors.first(),
            charModel = prefs[Keys.CHAR_MODEL] ?: GameCatalog.skins.first().modelPath,
            primaryWeaponId = prefs[Keys.WEAPON_PRIMARY] ?: 6,
            knifeWeaponId = prefs[Keys.WEAPON_KNIFE] ?: 15,
            thirdPerson = prefs[Keys.THIRD_PERSON] ?: 1,
            sensitivity = prefs[Keys.SENSITIVITY] ?: 1.0f,
            fov = prefs[Keys.FOV] ?: 75,
            mapIndex = prefs[Keys.MAP_INDEX] ?: 0,
            modeIndex = prefs[Keys.MODE_INDEX] ?: 0,
            teamMode = prefs[Keys.TEAM_MODE] ?: 0,
            botCount = prefs[Keys.BOT_COUNT] ?: 5,
            respawn = prefs[Keys.RESPAWN] ?: false,
            quality = prefs[Keys.QUALITY] ?: 2,
            shadowsEnabled = prefs[Keys.SHADOWS] ?: true,
            viewDistance = prefs[Keys.VIEW_DIST] ?: 1,
            volume = prefs[Keys.VOLUME] ?: 0.8f,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            buttonScale = prefs[Keys.BUTTON_SCALE] ?: 1.0f,
            buttonOpacity = prefs[Keys.BUTTON_OPACITY] ?: 1.0f
        )
        profile to config
    }

    suspend fun saveProfile(profile: PlayerProfile) {
        context.areneDataStore.edit { prefs ->
            prefs[Keys.NAME] = profile.name
            prefs[Keys.XP] = profile.xp
            prefs[Keys.LEVEL] = profile.level
            prefs[Keys.GAMES] = profile.games
            prefs[Keys.WINS] = profile.wins
            prefs[Keys.KILLS] = profile.kills
        }
    }

    suspend fun saveConfig(config: GameConfig) {
        context.areneDataStore.edit { prefs ->
            prefs[Keys.OUTFIT_COLOR] = config.outfitColor
            prefs[Keys.HELMET_COLOR] = config.helmetColor
            prefs[Keys.CHAR_MODEL] = config.charModel
            prefs[Keys.WEAPON_PRIMARY] = config.primaryWeaponId
            prefs[Keys.WEAPON_KNIFE] = config.knifeWeaponId
            prefs[Keys.THIRD_PERSON] = config.thirdPerson
            prefs[Keys.SENSITIVITY] = config.sensitivity
            prefs[Keys.FOV] = config.fov
            prefs[Keys.MAP_INDEX] = config.mapIndex
            prefs[Keys.MODE_INDEX] = config.modeIndex
            prefs[Keys.TEAM_MODE] = config.teamMode
            prefs[Keys.BOT_COUNT] = config.botCount
            prefs[Keys.RESPAWN] = config.respawn
            prefs[Keys.QUALITY] = config.quality
            prefs[Keys.SHADOWS] = config.shadowsEnabled
            prefs[Keys.VIEW_DIST] = config.viewDistance
            prefs[Keys.VOLUME] = config.volume
            prefs[Keys.SOUND_ENABLED] = config.soundEnabled
            prefs[Keys.BUTTON_SCALE] = config.buttonScale
            prefs[Keys.BUTTON_OPACITY] = config.buttonOpacity
        }
    }
}
