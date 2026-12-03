package com.example.network

import android.util.Log
import com.example.data.GameConfig
import com.example.data.LanPeer
import com.example.data.LanRole
import com.example.data.LanSessionState
import com.example.data.PlayerProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

sealed interface LanEvent {
    data class MatchStart(
        val seed: Long,
        val mapIndex: Int,
        val teamMode: Int,
        val botCount: Int,
        val respawn: Boolean,
        val localId: String,
        val localTeam: Int,
        val peers: List<LanPeer>
    ) : LanEvent

    data class PeerStates(val peers: List<LanPeer>) : LanEvent
    data class RemoteShot(val shotJson: String) : LanEvent
    data class RemoteDamage(val damage: Int, val attackerX: Float, val attackerZ: Float) : LanEvent
}

class LanMultiplayerManager {

    companion object {
        private const val TAG = "LanMultiplayer"
        const val DEFAULT_PORT = 19450
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _session = MutableStateFlow(LanSessionState())
    val session: StateFlow<LanSessionState> = _session.asStateFlow()

    private val _events = MutableSharedFlow<LanEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<LanEvent> = _events.asSharedFlow()

    private var serverSocket: ServerSocket? = null
    private var serverJob: Job? = null
    private val clientSockets = ConcurrentHashMap<String, ClientConnection>()
    private val peersMap = ConcurrentHashMap<String, LanPeer>()

    private var clientSocket: Socket? = null
    private var clientWriter: BufferedWriter? = null
    private var clientJob: Job? = null

    private var hostId: String = ""
    private var lastStateBroadcastMs = 0L

    private class ClientConnection(
        val peerId: String,
        val socket: Socket,
        val writer: BufferedWriter
    ) {
        fun send(line: String) {
            try {
                synchronized(writer) {
                    writer.write(line)
                    writer.write("\n")
                    writer.flush()
                }
            } catch (_: Exception) {
            }
        }

        fun close() {
            try {
                socket.close()
            } catch (_: Exception) {
            }
        }
    }

    fun startHosting(profile: PlayerProfile, config: GameConfig) {
        stopAll()
        val myId = "host-${UUID.randomUUID().toString().take(6)}"
        hostId = myId

        serverJob = scope.launch {
            try {
                val srv = ServerSocket()
                srv.reuseAddress = true
                try {
                    srv.bind(InetSocketAddress(DEFAULT_PORT))
                } catch (_: Exception) {
                    srv.bind(InetSocketAddress(0))
                }
                serverSocket = srv
                val boundPort = srv.localPort
                val addrs = findAllLocalIpv4s()
                val primary = addrs.firstOrNull() ?: "192.168.43.1"

                val hostPeer = LanPeer(
                    id = myId,
                    name = profile.name,
                    isHost = true,
                    col = config.outfitColor,
                    hc = config.helmetColor,
                    weapon = config.primaryWeaponId,
                    team = 0
                )
                peersMap.clear()
                peersMap[myId] = hostPeer

                _session.value = LanSessionState(
                    role = LanRole.HOST,
                    localId = myId,
                    primaryAddress = primary,
                    localAddresses = addrs,
                    port = boundPort,
                    isConnected = true,
                    statusMessage = "Salon ouvert sur le port $boundPort",
                    peers = listOf(hostPeer),
                    hostMapIndex = config.mapIndex,
                    hostTeamMode = config.teamMode,
                    hostBotFill = 3,
                    maxHumanPlayers = 6
                )

                while (isActive && !srv.isClosed) {
                    val sock = try {
                        srv.accept()
                    } catch (_: Exception) {
                        break
                    }
                    sock.tcpNoDelay = true
                    launch { handleIncomingClient(sock) }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Host error", e)
                _session.update {
                    it.copy(errorMessage = "Impossible d'ouvrir le salon : ${e.localizedMessage ?: "erreur réseau"}")
                }
            }
        }
    }

    fun refreshLocalAddresses() {
        if (_session.value.role != LanRole.HOST) return
        scope.launch {
            val addrs = findAllLocalIpv4s()
            val primary = addrs.firstOrNull() ?: "192.168.43.1"
            _session.update { it.copy(primaryAddress = primary, localAddresses = addrs) }
        }
    }

    fun updateHostSettings(mapIndex: Int, teamMode: Int, botFill: Int, maxHumans: Int) {
        _session.update {
            it.copy(
                hostMapIndex = mapIndex,
                hostTeamMode = teamMode,
                hostBotFill = botFill.coerceIn(0, 8),
                maxHumanPlayers = maxHumans.coerceIn(2, 8)
            )
        }
        reassignTeams()
        broadcastRoomState()
    }

    private fun reassignTeams() {
        val tm = _session.value.hostTeamMode
        var idx = 0
        peersMap.keys.sorted().forEach { id ->
            val p = peersMap[id] ?: return@forEach
            val newTeam = if (tm == 1) idx % 2 else idx
            peersMap[id] = p.copy(team = newTeam)
            idx++
        }
        _session.update { it.copy(peers = peersMap.values.toList().sortedByDescending { p -> p.isHost }) }
    }

    private fun handleIncomingClient(sock: Socket) {
        var assignedId: String? = null
        try {
            val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
            val writer = BufferedWriter(OutputStreamWriter(sock.getOutputStream()))

            while (true) {
                val line = reader.readLine() ?: break
                if (line.isBlank()) continue
                val msg = JSONObject(line)
                when (msg.optString("type")) {
                    "JOIN" -> {
                        if (peersMap.size >= _session.value.maxHumanPlayers) {
                            writer.write(JSONObject().apply {
                                put("type", "REJECT")
                                put("reason", "Le salon est complet")
                            }.toString() + "\n")
                            writer.flush()
                            break
                        }
                        val peerId = "p-${UUID.randomUUID().toString().take(6)}"
                        assignedId = peerId
                        val team = if (_session.value.hostTeamMode == 1) peersMap.size % 2 else peersMap.size
                        val peer = LanPeer(
                            id = peerId,
                            name = msg.optString("name", "Joueur").take(14),
                            isHost = false,
                            col = msg.optInt("col", 0x36E2FF),
                            hc = msg.optInt("hc", 0x1D1D1D),
                            weapon = msg.optInt("weapon", 6),
                            team = team
                        )
                        val conn = ClientConnection(peerId, sock, writer)
                        clientSockets[peerId] = conn
                        peersMap[peerId] = peer
                        conn.send(JSONObject().apply {
                            put("type", "WELCOME")
                            put("peerId", peerId)
                            put("hostAddress", _session.value.primaryAddress)
                        }.toString())
                        updatePeersState()
                        broadcastRoomState()
                    }
                    "STATE" -> {
                        val pid = assignedId ?: continue
                        val cur = peersMap[pid] ?: continue
                        peersMap[pid] = cur.copy(
                            x = msg.optDouble("x", cur.x.toDouble()).toFloat(),
                            y = msg.optDouble("y", cur.y.toDouble()).toFloat(),
                            z = msg.optDouble("z", cur.z.toDouble()).toFloat(),
                            yaw = msg.optDouble("yaw", cur.yaw.toDouble()).toFloat(),
                            hp = msg.optInt("hp", cur.hp),
                            st = msg.optInt("st", cur.st),
                            aim = msg.optBoolean("aim", cur.aim),
                            phase = msg.optString("phase", cur.phase),
                            weapon = msg.optInt("weapon", cur.weapon)
                        )
                        maybeBroadcastPeerStates()
                    }
                    "SHOT" -> {
                        val pid = assignedId ?: continue
                        val shotObj = msg.optJSONObject("shot") ?: continue
                        relayShotFrom(pid, shotObj)
                    }
                }
            }
        } catch (_: Exception) {
        } finally {
            assignedId?.let { id ->
                clientSockets.remove(id)?.close()
                peersMap.remove(id)
                updatePeersState()
                broadcastRoomState()
            }
        }
    }

    private fun updatePeersState() {
        val list = peersMap.values.toList().sortedByDescending { it.isHost }
        _session.update { it.copy(peers = list) }
    }

    private fun broadcastRoomState() {
        val s = _session.value
        val arr = JSONArray()
        peersMap.values.forEach { arr.put(it.toJson()) }
        val payload = JSONObject().apply {
            put("type", "ROOM_STATE")
            put("mapIndex", s.hostMapIndex)
            put("teamMode", s.hostTeamMode)
            put("botFill", s.hostBotFill)
            put("peers", arr)
        }.toString()
        clientSockets.values.forEach { it.send(payload) }
    }

    fun launchHostMatch(config: GameConfig) {
        val s = _session.value
        if (s.role != LanRole.HOST) return
        val seed = Random.nextInt(1000, 999999).toLong()
        val peers = peersMap.values.toList()
        val arr = JSONArray()
        peers.forEach { arr.put(it.toJson()) }

        val startMsg = JSONObject().apply {
            put("type", "MATCH_START")
            put("seed", seed)
            put("mapIndex", s.hostMapIndex)
            put("teamMode", s.hostTeamMode)
            put("botCount", s.hostBotFill)
            put("respawn", config.respawn)
            put("peers", arr)
        }.toString()

        clientSockets.values.forEach { it.send(startMsg) }
        val hostTeam = peersMap[hostId]?.team ?: 0
        _events.tryEmit(
            LanEvent.MatchStart(
                seed = seed,
                mapIndex = s.hostMapIndex,
                teamMode = s.hostTeamMode,
                botCount = s.hostBotFill,
                respawn = config.respawn,
                localId = hostId,
                localTeam = hostTeam,
                peers = peers
            )
        )
    }

    fun joinByIp(ipInput: String, profile: PlayerProfile, config: GameConfig) {
        val parsed = parseHostIp(ipInput)
        if (parsed == null) {
            _session.update {
                it.copy(errorMessage = "Adresse IP invalide (exemple : 192.168.43.1)")
            }
            return
        }
        stopAll()
        val (host, port) = parsed
        _session.value = LanSessionState(
            role = LanRole.CLIENT,
            primaryAddress = host,
            port = port,
            statusMessage = "Connexion à $host:$port…",
            isConnected = false
        )

        clientJob = scope.launch {
            try {
                val sock = Socket()
                sock.tcpNoDelay = true
                sock.connect(InetSocketAddress(host, port), 5000)
                clientSocket = sock
                val writer = BufferedWriter(OutputStreamWriter(sock.getOutputStream()))
                val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
                clientWriter = writer

                val joinJson = JSONObject().apply {
                    put("type", "JOIN")
                    put("name", profile.name)
                    put("col", config.outfitColor)
                    put("hc", config.helmetColor)
                    put("weapon", config.primaryWeaponId)
                }.toString()
                synchronized(writer) {
                    writer.write(joinJson)
                    writer.write("\n")
                    writer.flush()
                }

                while (isActive && !sock.isClosed) {
                    val line = reader.readLine() ?: break
                    if (line.isBlank()) continue
                    handleServerMessage(JSONObject(line))
                }
                if (_session.value.role == LanRole.CLIENT) {
                    _session.update { it.copy(isConnected = false, errorMessage = "Connexion perdue avec l'hôte") }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Client connection failed", e)
                _session.update {
                    it.copy(
                        isConnected = false,
                        errorMessage = "Impossible de joindre $host:$port. Vérifie que tu es connecté au Wi-Fi de l'hôte et que son salon est ouvert."
                    )
                }
            }
        }
    }

    private fun handleServerMessage(msg: JSONObject) {
        when (msg.optString("type")) {
            "WELCOME" -> {
                val pid = msg.optString("peerId")
                _session.update {
                    it.copy(
                        localId = pid,
                        isConnected = true,
                        errorMessage = null,
                        statusMessage = "Connecté au salon — en attente de l'hôte"
                    )
                }
            }
            "REJECT" -> {
                _session.update {
                    it.copy(isConnected = false, errorMessage = msg.optString("reason", "Connexion refusée"))
                }
            }
            "ROOM_STATE" -> {
                val arr = msg.optJSONArray("peers") ?: JSONArray()
                val peers = buildList {
                    for (i in 0 until arr.length()) add(LanPeer.fromJson(arr.getJSONObject(i)))
                }
                _session.update {
                    it.copy(
                        hostMapIndex = msg.optInt("mapIndex", it.hostMapIndex),
                        hostTeamMode = msg.optInt("teamMode", it.hostTeamMode),
                        hostBotFill = msg.optInt("botFill", it.hostBotFill),
                        peers = peers
                    )
                }
            }
            "MATCH_START" -> {
                val arr = msg.optJSONArray("peers") ?: JSONArray()
                val peers = buildList {
                    for (i in 0 until arr.length()) add(LanPeer.fromJson(arr.getJSONObject(i)))
                }
                val myId = _session.value.localId
                val myTeam = peers.firstOrNull { it.id == myId }?.team ?: 0
                _events.tryEmit(
                    LanEvent.MatchStart(
                        seed = msg.optLong("seed", 1337L),
                        mapIndex = msg.optInt("mapIndex", 0),
                        teamMode = msg.optInt("teamMode", 0),
                        botCount = msg.optInt("botCount", 3),
                        respawn = msg.optBoolean("respawn", false),
                        localId = myId,
                        localTeam = myTeam,
                        peers = peers
                    )
                )
            }
            "PEER_STATES" -> {
                val arr = msg.optJSONArray("peers") ?: JSONArray()
                val peers = buildList {
                    for (i in 0 until arr.length()) add(LanPeer.fromJson(arr.getJSONObject(i)))
                }
                _events.tryEmit(LanEvent.PeerStates(peers))
            }
            "REMOTE_SHOT" -> {
                val shot = msg.optJSONObject("shot") ?: return
                _events.tryEmit(LanEvent.RemoteShot(shot.toString()))
            }
            "REMOTE_HIT" -> {
                val dmg = msg.optInt("dmg", 10)
                val ax = msg.optDouble("ax", 0.0).toFloat()
                val az = msg.optDouble("az", 0.0).toFloat()
                _events.tryEmit(LanEvent.RemoteDamage(dmg, ax, az))
            }
        }
    }

    fun sendLocalPlayerState(stateJson: String) {
        val s = _session.value
        if (!s.isConnected) return
        try {
            val obj = JSONObject(stateJson)
            if (s.role == LanRole.HOST) {
                val cur = peersMap[hostId] ?: return
                peersMap[hostId] = cur.copy(
                    x = obj.optDouble("x", cur.x.toDouble()).toFloat(),
                    y = obj.optDouble("y", cur.y.toDouble()).toFloat(),
                    z = obj.optDouble("z", cur.z.toDouble()).toFloat(),
                    yaw = obj.optDouble("yaw", cur.yaw.toDouble()).toFloat(),
                    hp = obj.optInt("hp", cur.hp),
                    st = obj.optInt("st", cur.st),
                    aim = obj.optBoolean("aim", cur.aim),
                    phase = obj.optString("phase", cur.phase),
                    weapon = obj.optInt("weapon", cur.weapon)
                )
                maybeBroadcastPeerStates()
            } else if (s.role == LanRole.CLIENT) {
                obj.put("type", "STATE")
                sendClientLine(obj.toString())
            }
        } catch (_: Exception) {
        }
    }

    fun sendLocalShot(shotJson: String) {
        val s = _session.value
        if (!s.isConnected) return
        try {
            val shotObj = JSONObject(shotJson)
            if (s.role == LanRole.HOST) {
                relayShotFrom(hostId, shotObj)
            } else if (s.role == LanRole.CLIENT) {
                sendClientLine(JSONObject().apply {
                    put("type", "SHOT")
                    put("shot", shotObj)
                }.toString())
            }
        } catch (_: Exception) {
        }
    }

    private fun relayShotFrom(senderId: String, shotObj: JSONObject) {
        val shotPayload = JSONObject().apply {
            put("type", "REMOTE_SHOT")
            put("shot", shotObj)
        }.toString()
        clientSockets.forEach { (id, conn) ->
            if (id != senderId) conn.send(shotPayload)
        }
        if (senderId != hostId) {
            _events.tryEmit(LanEvent.RemoteShot(shotObj.toString()))
        }

        val hitObj = shotObj.optJSONObject("hit") ?: return
        val targetId = hitObj.optString("targetId")
        val dmg = hitObj.optInt("dmg", 15)
        val attacker = peersMap[senderId]
        val ax = attacker?.x ?: 0f
        val az = attacker?.z ?: 0f
        if (targetId == hostId) {
            _events.tryEmit(LanEvent.RemoteDamage(dmg, ax, az))
        } else {
            clientSockets[targetId]?.send(JSONObject().apply {
                put("type", "REMOTE_HIT")
                put("dmg", dmg)
                put("ax", ax.toDouble())
                put("az", az.toDouble())
            }.toString())
        }
    }

    private fun maybeBroadcastPeerStates() {
        val now = System.currentTimeMillis()
        if (now - lastStateBroadcastMs < 55L) return
        lastStateBroadcastMs = now

        val list = peersMap.values.toList()
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        val payload = JSONObject().apply {
            put("type", "PEER_STATES")
            put("peers", arr)
        }.toString()
        clientSockets.values.forEach { it.send(payload) }
        _events.tryEmit(LanEvent.PeerStates(list))
    }

    private fun sendClientLine(line: String) {
        val w = clientWriter ?: return
        scope.launch {
            try {
                synchronized(w) {
                    w.write(line)
                    w.write("\n")
                    w.flush()
                }
            } catch (_: Exception) {
            }
        }
    }

    fun stopAll() {
        serverJob?.cancel()
        serverJob = null
        try {
            serverSocket?.close()
        } catch (_: Exception) {
        }
        serverSocket = null

        clientSockets.values.forEach { it.close() }
        clientSockets.clear()
        peersMap.clear()

        clientJob?.cancel()
        clientJob = null
        try {
            clientSocket?.close()
        } catch (_: Exception) {
        }
        clientSocket = null
        clientWriter = null

        _session.value = LanSessionState()
    }

    private fun findAllLocalIpv4s(): List<String> {
        val candidates = mutableListOf<Pair<Int, String>>()
        try {
            val ifaces = NetworkInterface.getNetworkInterfaces() ?: return emptyList()
            for (iface in ifaces) {
                if (!iface.isUp || iface.isLoopback) continue
                val ifaceName = iface.name.lowercase()
                val addrs = iface.inetAddresses
                for (addr in addrs) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        if (ip.startsWith("127.")) continue
                        val priority = when {
                            ifaceName.startsWith("ap") || ifaceName.startsWith("softap") || ifaceName.startsWith("swlan") -> 0
                            ip.startsWith("192.168.43.") || ip.startsWith("192.168.137.") || ip.startsWith("172.20.10.") -> 1
                            ifaceName.startsWith("wlan") -> 2
                            ip.startsWith("192.168.") -> 3
                            else -> 4
                        }
                        candidates += priority to ip
                    }
                }
            }
        } catch (_: Exception) {
        }
        return candidates.sortedBy { it.first }.map { it.second }.distinct()
    }

    private fun parseHostIp(raw: String): Pair<String, Int>? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val parts = trimmed.split(":")
        val host = parts.getOrNull(0)?.trim().orEmpty()
        val port = if (parts.size > 1) parts[1].trim().toIntOrNull() ?: return null else DEFAULT_PORT
        if (port !in 1..65535) return null
        val octets = host.split(".")
        if (octets.size != 4 || octets.any { it.toIntOrNull() !in 0..255 }) return null
        return host to port
    }
}
