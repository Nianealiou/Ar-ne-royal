package com.example.data

import androidx.compose.ui.graphics.Color
import org.json.JSONObject

data class ArenaMap(
    val index: Int,
    val name: String,
    val env: String,
    val skyColor: Color,
    val topColor: Color,
    val groundColor: Color
)

data class GameModePreset(
    val index: Int,
    val name: String,
    val badge: String,
    val description: String,
    val playersLabel: String,
    val categoryLabel: String,
    val teamMode: Int,
    val botParam: Int,
    val respawn: Boolean,
    val isCustom: Boolean = false
)

data class CharacterSkin(
    val name: String,
    val modelPath: String
)

data class WeaponInfo(
    val id: Int,
    val category: String,
    val name: String
)

object GameCatalog {
    val maps = listOf(
        ArenaMap(0, "Désert", "desert", Color(0xFFF0D9B0), Color(0xFF4A86C8), Color(0xFFC9A468)),
        ArenaMap(1, "Forêt", "forest", Color(0xFFCFE3D6), Color(0xFF5A94C8), Color(0xFF3A6A2C)),
        ArenaMap(2, "Ville", "city", Color(0xFFD4DAE0), Color(0xFF7090B4), Color(0xFF585C60)),
        ArenaMap(3, "Neige", "snow", Color(0xFFEAF2F8), Color(0xFF86ACD4), Color(0xFFE8EEF4))
    )

    val modes = listOf(
        GameModePreset(0, "Solo", "1", "Cinq adversaires, un seul survivant.", "6 joueurs", "Battle Royale", 0, 5, false),
        GameModePreset(1, "Duo", "2", "Deux équipes de deux. Ton allié est un bot.", "4 joueurs", "Battle Royale", 1, 2, false),
        GameModePreset(2, "Trio", "3", "Deux équipes de trois joueurs.", "6 joueurs", "Battle Royale", 1, 3, false),
        GameModePreset(3, "Escouade", "4", "Deux escouades de quatre.", "8 joueurs", "Battle Royale", 1, 4, false),
        GameModePreset(4, "Entraînement", "🎯", "Deux bots, réapparition sans fin.", "3 joueurs", "Entraînement", 0, 2, true),
        GameModePreset(5, "Personnalisée", "⚙", "Terrain, bots, équipes et règles au choix.", "2 à 9", "Personnalisée", 0, 4, true, isCustom = true)
    )

    val skins = listOf(
        CharacterSkin("Swat", "models/Male/Swat.glb"),
        CharacterSkin("Punk", "models/Male/Punk.glb"),
        CharacterSkin("Hoodie", "models/Male/Casual_Hoodie.glb"),
        CharacterSkin("Ouvrier", "models/Male/Worker.glb"),
        CharacterSkin("Punk féminin", "models/Female/Punk.glb"),
        CharacterSkin("Soldate", "models/Female/Soldier.glb")
    )

    val outfitColors = listOf(
        0x2F6FB5, 0x2E9E5B, 0xD9A21B, 0x8E44AD,
        0x333A40, 0x9B3030, 0xD8D4C8, 0x20252C,
        0x596B3C, 0x22A6A1, 0xC06B32, 0x6D477E
    )

    val helmetColors = listOf(
        0x3A3F2E, 0x1D1D1D, 0xB02A2A, 0xE0C040, 0xEEEEEE, 0x2A6A8A
    )

    val weaponCategories = listOf(
        "Pistolet", "Mitraillette", "Mitrailleuse", "Pompe", "Fusil", "Sniper", "Roquette", "Couteau"
    )

    val weapons = listOf(
        WeaponInfo(0, "Pistolet", "Pistolet"),
        WeaponInfo(1, "Pistolet", "Pistolet lourd"),
        WeaponInfo(2, "Pistolet", "Rafale"),
        WeaponInfo(20, "Pistolet", "Pistolet de détresse"),
        WeaponInfo(21, "Pistolet", "Pistolet à silex"),
        WeaponInfo(24, "Pistolet", "Pistolet artisanal"),
        WeaponInfo(25, "Pistolet", "Blaster sci-fi"),
        WeaponInfo(16, "Mitraillette", "Mitraillette à tambour"),
        WeaponInfo(17, "Mitrailleuse", "Mitrailleuse légère"),
        WeaponInfo(18, "Mitrailleuse", "Minigun"),
        WeaponInfo(3, "Pompe", "Pompe"),
        WeaponInfo(4, "Pompe", "Pompe tactique"),
        WeaponInfo(5, "Pompe", "Pompe lourde"),
        WeaponInfo(6, "Fusil", "Fusil d'assaut"),
        WeaponInfo(7, "Fusil", "Carabine"),
        WeaponInfo(8, "Fusil", "Fusil burst"),
        WeaponInfo(19, "Fusil", "Lance-flammes"),
        WeaponInfo(22, "Fusil", "Rayon rétro"),
        WeaponInfo(23, "Fusil", "Fusil plasma"),
        WeaponInfo(9, "Sniper", "Fusil de précision"),
        WeaponInfo(10, "Sniper", "Semi-auto sniper"),
        WeaponInfo(11, "Sniper", "Bolt lourd"),
        WeaponInfo(26, "Sniper", "Mousquet"),
        WeaponInfo(12, "Roquette", "Lance-roquettes"),
        WeaponInfo(13, "Roquette", "Lance-grenades"),
        WeaponInfo(14, "Couteau", "Couteau de combat"),
        WeaponInfo(15, "Couteau", "Hache")
    )
}

data class PlayerProfile(
    val name: String = "Joueur",
    val xp: Int = 0,
    val level: Int = 1,
    val games: Int = 0,
    val wins: Int = 0,
    val kills: Int = 0
) {
    val neededXp: Int get() = 200 + level * 120
    val xpFraction: Float get() = (xp.toFloat() / neededXp.coerceAtLeast(1)).coerceIn(0f, 1f)
}

data class GameConfig(
    val outfitColor: Int = GameCatalog.outfitColors.first(),
    val helmetColor: Int = GameCatalog.helmetColors.first(),
    val charModel: String = GameCatalog.skins.first().modelPath,
    val primaryWeaponId: Int = 6,
    val knifeWeaponId: Int = 15,
    val thirdPerson: Int = 1,
    val sensitivity: Float = 1.0f,
    val fov: Int = 75,
    val mapIndex: Int = 0,
    val modeIndex: Int = 0,
    val teamMode: Int = 0,
    val botCount: Int = 5,
    val respawn: Boolean = false,
    val quality: Int = 2,
    val shadowsEnabled: Boolean = true,
    val viewDistance: Int = 1,
    val volume: Float = 0.8f,
    val soundEnabled: Boolean = true,
    val buttonScale: Float = 1.0f,
    val buttonOpacity: Float = 1.0f
) {
    fun toEngineJson(playerName: String): String = JSONObject().apply {
        put("playerName", playerName)
        put("col", outfitColor)
        put("hc", helmetColor)
        put("charModel", charModel)
        put("w0", primaryWeaponId)
        put("kn", knifeWeaponId)
        put("tp", thirdPerson)
        put("sens", sensitivity.toDouble())
        put("fov", fov)
        put("sel", mapIndex)
        put("cur", modeIndex)
        put("MODE", teamMode)
        put("N", botCount)
        put("RESP", if (respawn) 1 else 0)
        put("q", quality)
        put("sh", if (shadowsEnabled) 1 else 0)
        put("d", viewDistance)
        put("vol", volume.toDouble())
        put("soundEnabled", soundEnabled)
        put("bs", buttonScale.toDouble())
        put("bo", buttonOpacity.toDouble())
    }.toString()
}

data class MatchResult(
    val win: Boolean,
    val kills: Int,
    val alive: Int,
    val durationSec: Double,
    val respawn: Boolean,
    val xpGain: Int,
    val xp: Int,
    val level: Int,
    val leveledUp: Int,
    val neededXp: Int
)

enum class LobbyTab {
    PLAY, CUSTOMIZE, SETTINGS
}

enum class AppOverlay {
    SPLASH, LOBBY, MODES, CREATE_GAME, JOIN_GAME, IN_GAME, PAUSED, RESULTS
}

enum class CustomizeCategory {
    OUTFIT, HELMET, WEAPON, CAMERA
}

enum class SettingsCategory {
    GRAPHICS, AUDIO, CONTROLS
}

data class LanPeer(
    val id: String,
    val name: String,
    val isHost: Boolean,
    val col: Int,
    val hc: Int,
    val weapon: Int,
    val team: Int,
    val x: Float = 0f,
    val y: Float = 48f,
    val z: Float = 0f,
    val yaw: Float = 0f,
    val hp: Int = 100,
    val st: Int = 0,
    val aim: Boolean = false,
    val phase: String = "play"
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("isHost", isHost)
        put("col", col)
        put("hc", hc)
        put("weapon", weapon)
        put("team", team)
        put("x", x.toDouble())
        put("y", y.toDouble())
        put("z", z.toDouble())
        put("yaw", yaw.toDouble())
        put("hp", hp)
        put("st", st)
        put("aim", aim)
        put("phase", phase)
    }

    companion object {
        fun fromJson(obj: JSONObject): LanPeer = LanPeer(
            id = obj.optString("id", ""),
            name = obj.optString("name", "Joueur"),
            isHost = obj.optBoolean("isHost", false),
            col = obj.optInt("col", 0x36E2FF),
            hc = obj.optInt("hc", 0x1D1D1D),
            weapon = obj.optInt("weapon", 6),
            team = obj.optInt("team", 0),
            x = obj.optDouble("x", 0.0).toFloat(),
            y = obj.optDouble("y", 48.0).toFloat(),
            z = obj.optDouble("z", 0.0).toFloat(),
            yaw = obj.optDouble("yaw", 0.0).toFloat(),
            hp = obj.optInt("hp", 100),
            st = obj.optInt("st", 0),
            aim = obj.optBoolean("aim", false),
            phase = obj.optString("phase", "play")
        )
    }
}

enum class LanRole {
    NONE, HOST, CLIENT
}

data class LanSessionState(
    val role: LanRole = LanRole.NONE,
    val localId: String = "",
    val primaryAddress: String = "",
    val localAddresses: List<String> = emptyList(),
    val port: Int = 19450,
    val isConnected: Boolean = false,
    val statusMessage: String = "",
    val errorMessage: String? = null,
    val peers: List<LanPeer> = emptyList(),
    val hostMapIndex: Int = 0,
    val hostTeamMode: Int = 0,
    val hostBotFill: Int = 3,
    val maxHumanPlayers: Int = 6
)
