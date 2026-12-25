package dev.badalab.airside

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.util.Base64
import android.util.Log
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.app.NotificationCompat
import dev.badalab.airside.db.MessageDao
import dev.badalab.airside.db.MessageDatabase
import dev.badalab.airside.db.MessageEntity
import dev.badalab.airside.transport.NearbyTransport
import dev.badalab.airside.transport.Transport
import dev.badalab.airside.transport.TransportListener
import dev.badalab.airside.ui.MentionHelper
import dev.badalab.airside.ui.SenderVisuals
import java.io.File
import java.security.KeyPair
import java.util.UUID
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject

enum class Stage {
    OOBE,
    LOBBY,
    HOST_SETUP,
    ROOM_LIST,
    CHAT,
}

enum class Role {
    NONE,
    HOST,
    GUEST,
}

enum class MsgKind {
    TEXT,
    IMAGE,
}

data class RoomInfo(
    val endpointId: String,
    val roomName: String,
    val hostNick: String,
    val hasPassword: Boolean,
    val roomId: String = "",
    val hostEpoch: Int = 0,
    val roomSalt: String = "",
)

data class ChatMessage(
    val id: String,
    val senderNick: String,
    val body: String,
    val timestamp: Long,
    val isMine: Boolean,
    val isSystem: Boolean = false,
    val kind: MsgKind = MsgKind.TEXT,
    val imagePath: String? = null,
    val progress: Float? = null,
    val failed: Boolean = false,
    val senderAvatar: String? = null,
    val localOnly: Boolean = false,
    val thumbBase64: String? = null,
)

data class MentionAlert(
    val messageId: String,
    val senderNick: String,
    val body: String,
    val senderAvatar: String? = null,
)

object ChatSession : TransportListener {
    private const val TAG = "AirsideChat"
    private const val KEY_OOBE_DONE = "oobe_done"
    private const val KEY_NICKNAME = "nickname"
    private const val KEY_AVATAR_ICON = "avatar_icon"
    private const val KEY_AVATAR_COLOR = "avatar_color"
    private const val MSG_CHANNEL = "messages"
    private const val MENTION_CHANNEL = "mentions"
    private const val MSG_NOTIFICATION_ID = 2
    private const val MENTION_NOTIFICATION_ID = 3
    private const val BACKFILL_MAX = 200

    private lateinit var appContext: Context
    private lateinit var transport: Transport
    private lateinit var dao: MessageDao

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private var uiVisible = false
    private var unreadCount = 0

    val stage = mutableStateOf(Stage.LOBBY)
    val role = mutableStateOf(Role.NONE)
    val status = mutableStateOf("")
    val nickname = mutableStateOf("")
    val avatarIcon = mutableStateOf(SenderVisuals.DEFAULT_ICON_ID)
    val avatarColorIndex = mutableStateOf(5)
    val roomNameInput = mutableStateOf("")
    val roomPasswordInput = mutableStateOf("")
    val rooms = mutableStateListOf<RoomInfo>()
    val currentRoomName = mutableStateOf("")
    val peers = mutableStateListOf<Pair<String, String>>()
    val participants = mutableStateListOf<String>()
    val participantAvatars = mutableStateMapOf<String, String>()
    val activeMentionAlert = mutableStateOf<MentionAlert?>(null)
    val encryptionFingerprint = mutableStateOf("")
    val messages = mutableStateListOf<ChatMessage>()

    private var roomKey: SecretKeySpec? = null
    private var joinKey: SecretKeySpec? = null
    private var pendingJoinPassword: String = ""
    private var roomSalt: String = ""
    private val peerEcdhPairs = mutableMapOf<String, KeyPair>()
    private val peerHandshakeKeys = mutableMapOf<String, SecretKeySpec>()
    private val pendingGuests = mutableMapOf<String, String>()
    private var joiningRoom: RoomInfo? = null
    private var hostEndpointId: String? = null
    private var connectingEndpointId: String? = null
    private var joinSince: Long = 0L
    private var roomClosed = false
    private var authFailed = false
    private var lastRoomName: String? = null
    private var lastHostNick: String? = null
    private var lastRoomId: String? = null
    private var reconnecting = false
    private var reconnectAttempts = 0
    private var deferredFailover = false
    private var roomId: String = ""
    private var hostEpoch: Int = 0
    private var roster: List<String> = emptyList()
    private var failoverJob: Job? = null
    private var reconnectRetryJob: Job? = null
    private var splitBrainWatchJob: Job? = null
    private var keepAliveJob: Job? = null
    private val seenMessageIds = HashSet<String>()
    private var currentRoomKey: String? = null
    private val payloadToMsg = mutableMapOf<Long, String>()
    private val pendingFileUris = mutableMapOf<Long, Pair<String, Uri>>()
    private val backfillTransferWaiters = mutableMapOf<Long, CompletableDeferred<Unit>>()
    private val backfillJobs = mutableMapOf<String, Job>()
    private val tempEncryptedFiles = mutableMapOf<Long, File>()

    fun init(context: Context) {
        if (::appContext.isInitialized) return
        appContext = context.applicationContext
        transport = NearbyTransport(appContext, this)
        dao = MessageDatabase.get(appContext).messages()
        val manager = appContext.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                MSG_CHANNEL,
                appContext.getString(R.string.notif_channel_messages),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        manager.createNotificationChannel(
            NotificationChannel(
                MENTION_CHANNEL,
                appContext.getString(R.string.notif_channel_mentions),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                enableVibration(true)
                description = appContext.getString(R.string.notif_channel_mentions_desc)
            },
        )
        val p = prefs()
        nickname.value = p.getString(KEY_NICKNAME, "") ?: ""
        avatarIcon.value = p.getString(KEY_AVATAR_ICON, SenderVisuals.DEFAULT_ICON_ID)
            ?: SenderVisuals.DEFAULT_ICON_ID
        avatarColorIndex.value = p.getInt(KEY_AVATAR_COLOR, 5)
            .coerceIn(0, SenderVisuals.PALETTE_SIZE - 1)
        if (!p.getBoolean(KEY_OOBE_DONE, false)) {
            stage.value = Stage.OOBE
        }
    }

    fun updateNickname(value: String) {
        nickname.value = value
        if (::appContext.isInitialized) {
            prefs().edit().putString(KEY_NICKNAME, value).apply()
        }
    }

    fun selectAvatarIcon(iconId: String) {
        avatarIcon.value = iconId
        if (::appContext.isInitialized) {
            prefs().edit().putString(KEY_AVATAR_ICON, iconId).apply()
        }
    }

    fun selectAvatarColor(index: Int) {
        val safe = index.coerceIn(0, SenderVisuals.PALETTE_SIZE - 1)
        avatarColorIndex.value = safe
        if (::appContext.isInitialized) {
            prefs().edit().putInt(KEY_AVATAR_COLOR, safe).apply()
        }
    }

    fun currentAvatarCode(): String =
        SenderVisuals.encodeAvatar(avatarIcon.value, avatarColorIndex.value)

    fun completeOobe() {
        prefs().edit().putBoolean(KEY_OOBE_DONE, true).apply()
        stage.value = Stage.LOBBY
    }

    private fun prefs(): SharedPreferences =
        appContext.getSharedPreferences("airside", Context.MODE_PRIVATE)

    fun dismissMentionAlert() {
        activeMentionAlert.value = null
    }

    fun hostNickname(): String? = when (role.value) {
        Role.HOST -> nickname.value.trim().ifEmpty { null }
        Role.GUEST -> peers.firstOrNull()?.second?.trim()?.ifEmpty { null }
        Role.NONE -> null
    }

    private fun syncParticipants() {
        val myNick = nickname.value.trim()
        val combined = LinkedHashSet<String>()
        peers.forEach { (_, nick) ->
            val trimmed = nick.trim()
            if (trimmed.isNotEmpty() && !trimmed.equals(myNick, ignoreCase = true)) {
                combined.add(trimmed)
            }
        }
        // Only guests merge the host-broadcast roster; for the host, connected `peers` is authoritative.
        if (role.value == Role.GUEST) {
            roster.forEach { nick ->
                val trimmed = nick.trim()
                if (trimmed.isNotEmpty() && !trimmed.equals(myNick, ignoreCase = true)) {
                    combined.add(trimmed)
                }
            }
        }
        participants.clear()
        participants.addAll(combined)
    }

    fun onUiVisible(visible: Boolean) {
        uiVisible = visible
        if (!visible) return

        unreadCount = 0
        if (::appContext.isInitialized) {
            val nm = appContext.getSystemService(NotificationManager::class.java)
            nm.cancel(MSG_NOTIFICATION_ID)
            nm.cancel(MENTION_NOTIFICATION_ID)
        }
        if (
            ::transport.isInitialized &&
            role.value == Role.GUEST &&
            stage.value == Stage.CHAT &&
            !roomClosed &&
            peers.isEmpty() &&
            reconnecting
        ) {
            Log.i(TAG, "foreground resume while reconnecting: refreshing discovery")
            reconnectAttempts = 0
            restartReconnectDiscovery()
            if (deferredFailover) {
                deferredFailover = false
                scheduleFailover(resumedFromBackground = true)
            }
        }
    }

    fun openHostSetup() {
        roomNameInput.value = appContext.getString(R.string.default_room_name, nickname.value)
        roomPasswordInput.value = ""
        stage.value = Stage.HOST_SETUP
    }

    fun backToLobby() {
        transport.stopDiscovery()
        rooms.clear()
        stage.value = Stage.LOBBY
        status.value = ""
        ConnectionService.stop(appContext)
    }

    fun startHosting() {
        val roomName = roomNameInput.value.trim().ifEmpty {
            appContext.getString(R.string.default_room_name, nickname.value)
        }
        val password = roomPasswordInput.value.trim()
        authFailed = false
        role.value = Role.HOST
        currentRoomName.value = roomName
        stage.value = Stage.CHAT
        loadHistory("$roomName@${nickname.value}")
        scope.launch {
            val newRoomId = UUID.randomUUID().toString().replace("-", "").take(8)
            val newSalt = Crypto.generateSalt()
            val newRoomKey = Crypto.generateRoomKey()
            val derivedJoinKey = if (password.isEmpty()) {
                null
            } else {
                withContext(Dispatchers.Default) {
                    Crypto.deriveJoinKey(roomName, password, newRoomId, newSalt)
                }
            }
            roomId = newRoomId
            roomSalt = newSalt
            roomKey = newRoomKey
            joinKey = derivedJoinKey
            encryptionFingerprint.value = Crypto.fingerprint(newRoomKey)
            hostEpoch = 1
            transport.startHosting(buildAdvertiseInfo(roomName))
            ConnectionService.start(appContext)
            startKeepAlive()
        }
    }

    private fun buildAdvertiseInfo(roomName: String): String =
        AdvertisePayload.encode(
            roomName = roomName,
            hostNick = nickname.value,
            hasPassword = joinKey != null,
            roomId = roomId,
            hostEpoch = hostEpoch,
        )

    fun startBrowsing() {
        role.value = Role.GUEST
        rooms.clear()
        stage.value = Stage.ROOM_LIST
        transport.startDiscovery(nickname.value)
        ConnectionService.start(appContext)
    }

    fun joinRoom(room: RoomInfo, password: String) {
        joiningRoom = room
        connectingEndpointId = room.endpointId
        roomClosed = false
        authFailed = false
        roomSalt = room.roomSalt
        if (room.roomId.isNotEmpty()) {
            roomId = room.roomId
        }
        pendingJoinPassword = if (room.hasPassword) password else ""
        joinKey = null
        status.value = appContext.getString(R.string.status_connecting_secure, room.roomName)
        scope.launch {
            joinSince = withContext(Dispatchers.IO) {
                dao.latestTs("${room.roomName}@${room.hostNick}") ?: 0L
            }
            transport.connectTo(room.endpointId)
        }
    }

    fun sendText(body: String) {
        val trimmed = body.trim()
        if (trimmed.isEmpty()) return
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val avatar = currentAvatarCode()
        seenMessageIds.add(id)
        val message = ChatMessage(
            id = id,
            senderNick = nickname.value,
            body = trimmed,
            timestamp = now,
            isMine = true,
            senderAvatar = avatar,
        )
        messages.add(message)
        persist(message)
        sendEnvelope(
            peers.map { it.first },
            encodeText(id, nickname.value, trimmed, now, avatar),
        )
    }

    fun sendImage(uri: Uri, sendOriginal: Boolean = false) {
        if (peers.isEmpty()) return
        scope.launch(Dispatchers.IO) {
            val file = if (sendOriginal) {
                ImageUtils.copyOriginal(appContext, uri)
            } else {
                ImageUtils.compressToCache(appContext, uri)
            }
            withContext(Dispatchers.Main) {
                if (file == null) {
                    status.value = appContext.getString(R.string.status_image_process_failed)
                    return@withContext
                }
                val id = UUID.randomUUID().toString()
                val now = System.currentTimeMillis()
                val avatar = currentAvatarCode()
                seenMessageIds.add(id)
                val message = ChatMessage(
                    id = id,
                    senderNick = nickname.value,
                    body = "",
                    timestamp = now,
                    isMine = true,
                    kind = MsgKind.IMAGE,
                    imagePath = file.absolutePath,
                    progress = 0f,
                    senderAvatar = avatar,
                )
                messages.add(message)
                persist(message)
                sendImageFile(
                    targets = peers.map { it.first },
                    msgId = id,
                    nick = nickname.value,
                    ts = now,
                    file = file,
                    avatar = avatar,
                )
            }
        }
    }

    fun retryImage(messageId: String) {
        val index = messages.indexOfFirst { it.id == messageId }
        if (index < 0) return
        val oldMsg = messages[index]
        if (!oldMsg.isMine || oldMsg.kind != MsgKind.IMAGE || !oldMsg.failed) return
        if (peers.isEmpty()) {
            status.value = appContext.getString(R.string.status_no_peers_retry)
            return
        }
        val file = oldMsg.imagePath?.let { File(it) }
        if (file == null || !file.exists()) {
            status.value = appContext.getString(R.string.status_image_not_found)
            return
        }

        val newId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        seenMessageIds.add(newId)
        val retried = oldMsg.copy(
            id = newId,
            timestamp = now,
            progress = 0f,
            failed = false,
        )
        messages[index] = retried
        scope.launch(Dispatchers.IO) {
            dao.deleteById(messageId)
        }
        persist(retried)
        sendImageFile(
            targets = peers.map { it.first },
            msgId = newId,
            nick = retried.senderNick,
            ts = now,
            file = file,
            avatar = retried.senderAvatar,
        )
    }

    private fun sendImageFile(
        targets: List<String>,
        msgId: String,
        nick: String,
        ts: Long,
        file: File,
        avatar: String? = null,
        trackOnLocalMessage: Boolean = true,
    ) {
        scope.launch {
            sendImageFileNow(
                targets = targets,
                msgId = msgId,
                nick = nick,
                ts = ts,
                file = file,
                avatar = avatar,
                trackOnLocalMessage = trackOnLocalMessage,
                waitForCompletion = false,
            )
        }
    }

    private suspend fun sendImageFileNow(
        targets: List<String>,
        msgId: String,
        nick: String,
        ts: Long,
        file: File,
        avatar: String? = null,
        trackOnLocalMessage: Boolean = true,
        waitForCompletion: Boolean = false,
    ) {
        if (targets.isEmpty() || !file.exists()) return
        val key = roomKey
        val (payloadFile, thumbBase64) = withContext(Dispatchers.IO) {
            val thumb = ImageUtils.createTinyThumbnailBase64(file)
            val enc = if (key != null) {
                val uniqueTag = UUID.randomUUID().toString().take(6)
                val encFile = File(file.parentFile, "${file.nameWithoutExtension}_$uniqueTag.enc")
                Crypto.encryptFile(key, file, encFile)
                encFile
            } else {
                file
            }
            enc to thumb
        }
        val pid = transport.sendFileTo(targets, payloadFile)
        if (payloadFile != file) {
            tempEncryptedFiles[pid] = payloadFile
        }
        if (trackOnLocalMessage) {
            payloadToMsg[pid] = msgId
        }
        val waiter = if (waitForCompletion) {
            CompletableDeferred<Unit>().also { backfillTransferWaiters[pid] = it }
        } else {
            null
        }
        val meta = JSONObject()
            .put("type", "IMG")
            .put("id", msgId)
            .put("nick", nick)
            .put("ts", ts)
            .put("pid", pid)
            .apply {
                if (!avatar.isNullOrEmpty()) put("av", avatar)
                if (!thumbBase64.isNullOrEmpty()) put("th", thumbBase64)
            }
            .toString()
            .toByteArray(Charsets.UTF_8)
        sendEnvelope(targets, meta)
        if (waiter != null) {
            withTimeoutOrNull(15_000L) { waiter.await() }
            backfillTransferWaiters.remove(pid)
            tempEncryptedFiles.remove(pid)?.let { tmp ->
                withContext(Dispatchers.IO) { runCatching { tmp.delete() } }
            }
        }
    }

    /**
     * Relays an already roomKey-encrypted image file directly to other guests without
     * waiting for local decryption or performing redundant re-encryption.
     */
    private fun relayEncryptedImageFile(
        targets: List<String>,
        msgId: String,
        nick: String,
        ts: Long,
        encryptedFile: File,
        avatar: String?,
        thumbBase64: String?,
    ) {
        if (targets.isEmpty() || !encryptedFile.exists()) return
        val pid = transport.sendFileTo(targets, encryptedFile)
        tempEncryptedFiles[pid] = encryptedFile
        val meta = JSONObject()
            .put("type", "IMG")
            .put("id", msgId)
            .put("nick", nick)
            .put("ts", ts)
            .put("pid", pid)
            .apply {
                if (!avatar.isNullOrEmpty()) put("av", avatar)
                if (!thumbBase64.isNullOrEmpty()) put("th", thumbBase64)
            }
            .toString()
            .toByteArray(Charsets.UTF_8)
        sendEnvelope(targets, meta)
    }

    fun leave() {
        if (role.value == Role.HOST && peers.isNotEmpty()) {
            val closeBytes = JSONObject()
                .put("type", "CLOSE")
                .toString()
                .toByteArray(Charsets.UTF_8)
            sendEnvelope(peers.map { it.first }, closeBytes)
            scope.launch {
                delay(300L)
                finishLeave()
            }
            return
        }
        finishLeave()
    }

    private fun finishLeave() {
        stopKeepAlive()
        failoverJob?.cancel()
        failoverJob = null
        reconnectRetryJob?.cancel()
        reconnectRetryJob = null
        splitBrainWatchJob?.cancel()
        splitBrainWatchJob = null
        transport.stop()
        stage.value = Stage.LOBBY
        role.value = Role.NONE
        status.value = ""
        currentRoomName.value = ""
        rooms.clear()
        peers.clear()
        participants.clear()
        participantAvatars.clear()
        activeMentionAlert.value = null
        encryptionFingerprint.value = ""
        messages.clear()
        seenMessageIds.clear()
        pendingGuests.clear()
        peerEcdhPairs.clear()
        peerHandshakeKeys.clear()
        backfillJobs.values.forEach { it.cancel() }
        backfillJobs.clear()
        backfillTransferWaiters.values.forEach { it.complete(Unit) }
        backfillTransferWaiters.clear()
        tempEncryptedFiles.values.forEach { runCatching { it.delete() } }
        tempEncryptedFiles.clear()
        payloadToMsg.clear()
        pendingFileUris.clear()
        roomKey = null
        joinKey = null
        pendingJoinPassword = ""
        roomSalt = ""
        joiningRoom = null
        hostEndpointId = null
        connectingEndpointId = null
        lastRoomName = null
        lastHostNick = null
        lastRoomId = null
        roomId = ""
        hostEpoch = 0
        roster = emptyList()
        reconnecting = false
        reconnectAttempts = 0
        deferredFailover = false
        roomClosed = false
        authFailed = false
        joinSince = 0L
        currentRoomKey = null
        ConnectionService.stop(appContext)
    }

    override fun onStatus(message: String) {
        status.value = message
    }

    override fun onEndpointFound(endpointId: String, name: String) {
        val json = runCatching { JSONObject(name) }.getOrNull() ?: return
        val room = RoomInfo(
            endpointId = endpointId,
            roomName = json.optString("room", appContext.getString(R.string.unnamed_room)),
            hostNick = json.optString("nick", "unknown"),
            hasPassword = json.optBoolean("pw", false),
            roomId = json.optString("rid", ""),
            hostEpoch = json.optInt("ep", 0),
            roomSalt = json.optString("salt", ""),
        )

        // Split-brain guard: a newly promoted host watches briefly for an older/winning host
        if (role.value == Role.HOST && stage.value == Stage.CHAT && splitBrainWatchJob?.isActive == true) {
            if (isSameRoom(room) && FailoverPolicy.shouldStepDownTo(hostEpoch, nickname.value, room.hostEpoch, room.hostNick)) {
                Log.i(
                    TAG,
                    "split-brain detected: stepping down (ep=$hostEpoch, nick=${nickname.value}) -> host=${room.hostNick} (ep=${room.hostEpoch})",
                )
                stepDownAndJoin(room)
            }
            return
        }

        if (!reconnecting || stage.value != Stage.CHAT) {
            rooms.removeAll { it.endpointId == endpointId }
            rooms.add(room)
            return
        }

        if (isSameRoom(room)) {
            if (connectingEndpointId != null) {
                Log.d(TAG, "reconnect: already connecting to $connectingEndpointId, ignoring ${room.endpointId}")
                return
            }
            Log.i(TAG, "reconnect: found room (host=${room.hostNick}, ep=${room.hostEpoch}), connecting")
            joiningRoom = room
            if (room.roomSalt.isNotEmpty()) {
                roomSalt = room.roomSalt
            }
            connectingEndpointId = endpointId
            reconnectRetryJob?.cancel()
            transport.connectTo(endpointId)
        }
    }

    private fun isSameRoom(room: RoomInfo): Boolean {
        val targetRid = lastRoomId?.ifEmpty { null } ?: roomId.ifEmpty { null }
        if (targetRid != null) {
            return room.roomId == targetRid
        }
        return room.roomName == lastRoomName && room.hostNick == lastHostNick
    }

    override fun onEndpointLost(endpointId: String) {
        rooms.removeAll { it.endpointId == endpointId }
    }

    override fun onConnected(endpointId: String, remoteName: String) {
        if (connectingEndpointId == endpointId) {
            connectingEndpointId = null
        }
        when (role.value) {
            Role.HOST -> {
                pendingGuests[endpointId] = remoteName
                initiateKeyExchange(endpointId)
            }
            Role.GUEST -> {
                hostEndpointId = endpointId
                initiateKeyExchange(endpointId)
            }
            Role.NONE -> Unit
        }
    }

    private fun initiateKeyExchange(endpointId: String) {
        val kp = Crypto.generateEphemeralKeyPair()
        peerEcdhPairs[endpointId] = kp
        val keyxJson = JSONObject()
            .put("type", "KEYX")
            .put("pub", Crypto.encodePublicKey(kp))
        if (role.value == Role.HOST) {
            keyxJson.put("salt", roomSalt)
            keyxJson.put("rid", roomId)
            keyxJson.put("room", currentRoomName.value)
        }
        val keyx = keyxJson.toString().toByteArray(Charsets.UTF_8)
        transport.sendTo(listOf(endpointId), keyx)
    }

    private fun sendHandshakeEnvelope(endpointId: String, handshakeKey: SecretKeySpec, innerBytes: ByteArray) {
        val encoded = Base64.encodeToString(Crypto.encrypt(handshakeKey, innerBytes), Base64.NO_WRAP)
        val wrapped = JSONObject()
            .put("eh", encoded)
            .toString()
            .toByteArray(Charsets.UTF_8)
        transport.sendTo(listOf(endpointId), wrapped)
    }

    override fun onConnectionFailed(endpointId: String, statusCode: Int) {
        if (connectingEndpointId == endpointId) {
            connectingEndpointId = null
        }
        if (role.value == Role.GUEST && stage.value == Stage.CHAT && reconnecting && !roomClosed) {
            scheduleReconnectRetry()
        }
    }

    override fun onDisconnected(endpointId: String) {
        if (connectingEndpointId == endpointId) {
            connectingEndpointId = null
        }
        peerEcdhPairs.remove(endpointId)
        peerHandshakeKeys.remove(endpointId)
        when (role.value) {
            Role.HOST -> {
                backfillJobs.remove(endpointId)?.cancel()
                pendingGuests.remove(endpointId)
                val nick = peers.firstOrNull { it.first == endpointId }?.second
                peers.removeAll { it.first == endpointId }
                syncParticipants()
                if (nick != null) {
                    broadcastSystem(
                        body = appContext.getString(R.string.sys_user_left, nick),
                        event = "LEFT",
                        arg = nick,
                    )
                    broadcastRoster()
                }
            }
            Role.GUEST -> {
                if (endpointId == hostEndpointId) {
                    peers.clear()
                    syncParticipants()
                    hostEndpointId = null
                    when {
                        roomClosed -> status.value = appContext.getString(R.string.status_room_closed)
                        stage.value == Stage.CHAT -> handleHostLoss()
                        !authFailed -> status.value = appContext.getString(R.string.status_disconnected)
                    }
                }
            }
            Role.NONE -> Unit
        }
    }

    override fun onBytesReceived(fromEndpointId: String, bytes: ByteArray) {
        val outer = runCatching { JSONObject(String(bytes, Charsets.UTF_8)) }.getOrNull() ?: return

        // 1. Ephemeral ECDH public key exchange (plaintext public key + host salt/rid)
        if (outer.optString("type") == "KEYX") {
            val peerPub = outer.optString("pub")
            if (peerPub.isEmpty()) return
            val myPair = peerEcdhPairs.remove(fromEndpointId) ?: Crypto.generateEphemeralKeyPair()

            if (role.value == Role.GUEST) {
                val receivedSalt = outer.optString("salt")
                val receivedRid = outer.optString("rid")
                val receivedRoomName = outer.optString("room")
                if (receivedSalt.isNotEmpty()) roomSalt = receivedSalt
                if (receivedRid.isNotEmpty()) roomId = receivedRid
                val effectiveRoomName = receivedRoomName.ifEmpty {
                    joiningRoom?.roomName ?: lastRoomName.orEmpty()
                }
                val pwToUse = pendingJoinPassword
                val needsPassword = joiningRoom?.hasPassword == true && joinKey == null
                scope.launch {
                    val effectiveJoinKey = if (needsPassword) {
                        withContext(Dispatchers.Default) {
                            Crypto.deriveJoinKey(effectiveRoomName, pwToUse, roomId, roomSalt)
                        }.also {
                            joinKey = it
                            pendingJoinPassword = ""
                        }
                    } else {
                        joinKey
                    }
                    val hsKey = Crypto.deriveHandshakeKey(myPair.private, peerPub, effectiveJoinKey, roomSalt)
                    if (hsKey == null) {
                        status.value = appContext.getString(R.string.status_key_exchange_failed)
                        return@launch
                    }
                    peerHandshakeKeys[fromEndpointId] = hsKey
                    val since = maxOf(joinSince, messages.maxOfOrNull { it.timestamp } ?: 0L)
                    val auth = JSONObject()
                        .put("type", "AUTH")
                        .put("since", since)
                        .toString()
                        .toByteArray(Charsets.UTF_8)
                    sendHandshakeEnvelope(fromEndpointId, hsKey, auth)
                }
                return
            }

            val hsKey = Crypto.deriveHandshakeKey(myPair.private, peerPub, joinKey, roomSalt)
            if (hsKey == null) {
                if (role.value == Role.HOST && pendingGuests.containsKey(fromEndpointId)) {
                    rejectGuest(fromEndpointId)
                }
                return
            }
            peerHandshakeKeys[fromEndpointId] = hsKey
            return
        }

        // 2. Plaintext AUTH_FAIL rejection from Host
        if (outer.optString("type") == "AUTH_FAIL") {
            peerEcdhPairs.remove(fromEndpointId)
            peerHandshakeKeys.remove(fromEndpointId)
            authFailed = true
            status.value = appContext.getString(R.string.status_wrong_password)
            joiningRoom = null
            hostEndpointId = null
            connectingEndpointId = null
            joinKey = null
            pendingJoinPassword = ""
            return
        }

        // 3. Handshake-encrypted envelope (ECDH + optional password HKDF key)
        if (outer.has("eh")) {
            val hsKey = peerHandshakeKeys[fromEndpointId] ?: return
            val encrypted = runCatching { Base64.decode(outer.optString("eh"), Base64.NO_WRAP) }.getOrNull() ?: return
            val decrypted = Crypto.decrypt(hsKey, encrypted)
            if (decrypted == null) {
                if (role.value == Role.HOST && pendingGuests.containsKey(fromEndpointId)) {
                    rejectGuest(fromEndpointId)
                }
                return
            }
            val inner = runCatching { JSONObject(String(decrypted, Charsets.UTF_8)) }.getOrNull() ?: return
            when (inner.optString("type")) {
                "AUTH" -> {
                    if (role.value == Role.HOST) {
                        val since = inner.optLong("since", Long.MAX_VALUE)
                        val pendingNick = pendingGuests.remove(fromEndpointId)
                        peerHandshakeKeys.remove(fromEndpointId)
                        if (pendingNick != null) {
                            admitGuest(fromEndpointId, pendingNick, hsKey)
                            backfill(fromEndpointId, since)
                        } else if (peers.any { it.first == fromEndpointId }) {
                            backfill(fromEndpointId, since)
                        }
                    }
                }
                "AUTH_OK" -> {
                    peerHandshakeKeys.remove(fromEndpointId)
                    val rk = Crypto.decodeKey(inner.optString("rk"))
                    if (rk == null) {
                        status.value = appContext.getString(R.string.status_crypto_exchange_failed)
                        return
                    }
                    roomKey = rk
                    encryptionFingerprint.value = Crypto.fingerprint(rk)
                    val receivedSalt = inner.optString("salt")
                    if (receivedSalt.isNotEmpty()) {
                        roomSalt = receivedSalt
                    }
                    handleAuthOk(inner.optInt("ep", 0))
                }
            }
            return
        }

        // 4. Room-encrypted envelope (always-on AES-256-GCM for both public & private rooms)
        if (!outer.has("e")) {
            Log.w(TAG, "Dropped unencrypted frame from $fromEndpointId")
            return
        }
        val key = roomKey ?: return
        val encrypted = runCatching { Base64.decode(outer.optString("e"), Base64.NO_WRAP) }.getOrNull() ?: return
        val decrypted = Crypto.decrypt(key, encrypted) ?: return
        val inner = runCatching { JSONObject(String(decrypted, Charsets.UTF_8)) }.getOrNull() ?: return

        when (inner.optString("type")) {
            "PING" -> {
                val pong = JSONObject().put("type", "PONG").toString().toByteArray(Charsets.UTF_8)
                sendEnvelope(listOf(fromEndpointId), pong)
            }
            "PONG" -> Unit
            "ROSTER" -> {
                if (role.value == Role.GUEST) {
                    val order = inner.optJSONArray("order")
                    if (order != null) {
                        roster = (0 until order.length()).map { order.optString(it) }
                        syncParticipants()
                    }
                    val rid = inner.optString("rid").takeIf { it.isNotEmpty() }
                    if (rid != null) {
                        roomId = rid
                        lastRoomId = rid
                    }
                    val ep = inner.optInt("ep", 0)
                    if (ep > 0) {
                        hostEpoch = ep
                    }
                }
            }
            "TEXT" -> handleText(fromEndpointId, inner, isSystem = false)
            "SYS" -> handleText(fromEndpointId, inner, isSystem = true)
            "IMG" -> handleImageMeta(fromEndpointId, inner)
            "CLOSE" -> {
                if (role.value == Role.GUEST) {
                    roomClosed = true
                    failoverJob?.cancel()
                    reconnectRetryJob?.cancel()
                    reconnecting = false
                    deferredFailover = false
                    addSystemMessage(appContext.getString(R.string.sys_host_closed))
                    status.value = appContext.getString(R.string.status_room_closed)
                }
            }
        }
    }

    private fun backfill(endpointId: String, since: Long) {
        if (since == Long.MAX_VALUE) return
        val missed = messages
            .filter { it.timestamp > since && !it.failed && !it.localOnly }
            .sortedBy { it.timestamp }
            .takeLast(BACKFILL_MAX)
        if (missed.isEmpty()) return
        Log.i(TAG, "backfill ${missed.size} messages since=$since to $endpointId")

        backfillJobs.remove(endpointId)?.cancel()
        backfillJobs[endpointId] = scope.launch {
            // Pass 1: Send all text/system messages immediately in chronological order
            for (m in missed) {
                if (m.kind != MsgKind.TEXT) continue
                if (peers.none { it.first == endpointId }) return@launch
                val payload = JSONObject()
                    .put("type", if (m.isSystem) "SYS" else "TEXT")
                    .put("id", m.id)
                    .put("nick", m.senderNick)
                    .put("body", m.body)
                    .put("ts", m.timestamp)
                    .apply { if (!m.senderAvatar.isNullOrEmpty()) put("av", m.senderAvatar) }
                    .toString()
                    .toByteArray(Charsets.UTF_8)
                sendEnvelope(listOf(endpointId), payload)
            }

            // Pass 2: Send images strictly oldest -> newest, awaiting each file transfer
            // so Nearby Connections never reverses file order (LIFO).
            for (m in missed) {
                if (m.kind != MsgKind.IMAGE) continue
                if (peers.none { it.first == endpointId }) return@launch
                val path = m.imagePath ?: continue
                val file = File(path)
                if (!file.exists()) continue
                sendImageFileNow(
                    targets = listOf(endpointId),
                    msgId = m.id,
                    nick = m.senderNick,
                    ts = m.timestamp,
                    file = file,
                    avatar = m.senderAvatar,
                    trackOnLocalMessage = false,
                    waitForCompletion = true,
                )
            }
            backfillJobs.remove(endpointId)
        }
    }

    override fun onTransferProgress(payloadId: Long, transferred: Long, total: Long) {
        if (total > 0 && transferred >= total) {
            backfillTransferWaiters.remove(payloadId)?.complete(Unit)
            tempEncryptedFiles.remove(payloadId)?.let { tmp ->
                scope.launch(Dispatchers.IO) { runCatching { tmp.delete() } }
            }
        }
        val msgId = payloadToMsg[payloadId] ?: return
        val progress = if (total > 0) transferred.toFloat() / total else 0f
        updateMessage(msgId) { msg ->
            msg.copy(progress = if (progress >= 1f && msg.imagePath != null) null else progress)
        }
    }

    override fun onFileReceived(fromEndpointId: String, payloadId: Long, uri: Uri) {
        val msgId = payloadToMsg[payloadId]
        if (msgId == null) {
            pendingFileUris[payloadId] = fromEndpointId to uri
        } else {
            resolveIncomingFile(fromEndpointId, payloadId, msgId, uri)
        }
    }

    override fun onTransferFailed(payloadId: Long) {
        backfillTransferWaiters.remove(payloadId)?.complete(Unit)
        tempEncryptedFiles.remove(payloadId)?.let { tmp ->
            scope.launch(Dispatchers.IO) { runCatching { tmp.delete() } }
        }
        val msgId = payloadToMsg.remove(payloadId) ?: return
        pendingFileUris.remove(payloadId)
        updateMessage(msgId) { it.copy(progress = null, failed = true) }
    }

    private fun handleHostLoss() {
        // Never promote immediately (even for index 0): always search for the existing host first.
        startReconnect(forceRestart = true)
        scheduleFailover(resumedFromBackground = false)
    }

    private fun scheduleFailover(resumedFromBackground: Boolean) {
        val myIndex = roster.indexOf(nickname.value)
        val delayMs = FailoverPolicy.failoverDelayMs(myIndex, resumedFromBackground) ?: return

        failoverJob?.cancel()
        failoverJob = scope.launch {
            delay(delayMs)
            // If a reconnect attempt is actively in flight, give it a brief extra window.
            if (connectingEndpointId != null) {
                delay(4_000L)
            }
            if (role.value != Role.GUEST || stage.value != Stage.CHAT || roomClosed || peers.isNotEmpty()) {
                return@launch
            }
            if (!uiVisible) {
                Log.i(TAG, "failover deferred while app is in background/screen-off (index=$myIndex)")
                deferredFailover = true
                return@launch
            }
            if (
                FailoverPolicy.shouldPromoteNow(
                    role = role.value,
                    stage = stage.value,
                    roomClosed = roomClosed,
                    peersEmpty = peers.isEmpty(),
                    uiVisible = uiVisible,
                    connecting = connectingEndpointId != null,
                )
            ) {
                Log.i(TAG, "failover: promoting self (index=$myIndex, nextEpoch=${hostEpoch + 1})")
                promoteToHost()
            }
        }
    }

    private fun promoteToHost() {
        failoverJob?.cancel()
        reconnectRetryJob?.cancel()
        deferredFailover = false
        reconnecting = false
        reconnectAttempts = 0
        hostEndpointId = null
        connectingEndpointId = null
        pendingGuests.clear()
        hostEpoch = maxOf(hostEpoch, 1) + 1
        role.value = Role.HOST
        transport.stopDiscovery()
        transport.startHosting(buildAdvertiseInfo(currentRoomName.value))
        startSplitBrainWatch()
        startKeepAlive()
        addSystemMessage(appContext.getString(R.string.sys_host_promoted, nickname.value), localOnly = false)
        status.value = appContext.getString(R.string.status_room_reopened)
    }

    private fun startSplitBrainWatch() {
        splitBrainWatchJob?.cancel()
        splitBrainWatchJob = scope.launch {
            transport.startDiscovery(nickname.value, silent = true)
            delay(FailoverPolicy.SPLIT_BRAIN_WATCH_MS)
            if (role.value == Role.HOST && stage.value == Stage.CHAT) {
                transport.stopDiscovery()
            }
        }
    }

    private fun stepDownAndJoin(winnerRoom: RoomInfo) {
        splitBrainWatchJob?.cancel()
        failoverJob?.cancel()
        reconnectRetryJob?.cancel()
        val existingPeers = peers.map { it.first }
        existingPeers.forEach { transport.disconnect(it) }
        peers.clear()
        pendingGuests.clear()
        peerEcdhPairs.clear()
        peerHandshakeKeys.clear()
        transport.stopHosting()
        role.value = Role.GUEST
        reconnecting = true
        deferredFailover = false
        joiningRoom = winnerRoom
        if (winnerRoom.roomSalt.isNotEmpty()) {
            roomSalt = winnerRoom.roomSalt
        }
        connectingEndpointId = winnerRoom.endpointId
        status.value = appContext.getString(R.string.status_rejoining_original)
        transport.connectTo(winnerRoom.endpointId)
    }

    private fun startReconnect(forceRestart: Boolean = false) {
        val alreadyReconnecting = reconnecting
        if (!alreadyReconnecting) {
            reconnecting = true
            reconnectAttempts = 0
            addSystemMessage(appContext.getString(R.string.sys_host_lost_reconnecting))
            status.value = appContext.getString(R.string.status_reconnecting)
        }
        if (!alreadyReconnecting || forceRestart) {
            restartReconnectDiscovery()
        }
    }

    private fun restartReconnectDiscovery() {
        reconnectRetryJob?.cancel()
        transport.startDiscovery(nickname.value, silent = true)
    }

    private fun scheduleReconnectRetry() {
        reconnectRetryJob?.cancel()
        reconnectAttempts++
        val waitMs = FailoverPolicy.reconnectRetryDelayMs(reconnectAttempts)
        Log.i(TAG, "scheduling reconnect retry #$reconnectAttempts in ${waitMs}ms")
        reconnectRetryJob = scope.launch {
            delay(waitMs)
            if (role.value == Role.GUEST && stage.value == Stage.CHAT && reconnecting && !roomClosed && peers.isEmpty()) {
                transport.startDiscovery(nickname.value, silent = true)
            }
        }
    }

    private fun startKeepAlive() {
        if (keepAliveJob?.isActive == true) return
        keepAliveJob = scope.launch {
            while (isActive) {
                delay(FailoverPolicy.KEEP_ALIVE_INTERVAL_MS)
                if (stage.value != Stage.CHAT || roomClosed) continue
                val targets = peers.map { it.first }
                if (targets.isEmpty()) continue
                val ping = JSONObject().put("type", "PING").toString().toByteArray(Charsets.UTF_8)
                sendEnvelope(targets, ping)
            }
        }
    }

    private fun stopKeepAlive() {
        keepAliveJob?.cancel()
        keepAliveJob = null
    }

    private fun rejectGuest(endpointId: String) {
        val nick = pendingGuests.remove(endpointId)
        peerEcdhPairs.remove(endpointId)
        peerHandshakeKeys.remove(endpointId)
        val failBytes = JSONObject()
            .put("type", "AUTH_FAIL")
            .toString()
            .toByteArray(Charsets.UTF_8)
        transport.sendTo(listOf(endpointId), failBytes)
        transport.disconnect(endpointId)
        status.value = appContext.getString(
            R.string.status_guest_auth_failed,
            nick ?: appContext.getString(R.string.guest_fallback),
        )
    }

    private fun admitGuest(endpointId: String, nick: String, handshakeKey: SecretKeySpec) {
        val activeRoomKey = roomKey ?: return
        peers.removeAll { it.second == nick || it.first == endpointId }
        peers.add(endpointId to nick)
        syncParticipants()
        val okBytes = JSONObject()
            .put("type", "AUTH_OK")
            .put("room", currentRoomName.value)
            .put("ep", hostEpoch)
            .put("rk", Crypto.encodeKey(activeRoomKey))
            .put("salt", roomSalt)
            .toString()
            .toByteArray(Charsets.UTF_8)
        sendHandshakeEnvelope(endpointId, handshakeKey, okBytes)
        broadcastSystem(
            body = appContext.getString(R.string.sys_user_joined, nick),
            event = "JOIN",
            arg = nick,
        )
        broadcastRoster()
        status.value = ""
    }

    private fun broadcastRoster() {
        val rosterBytes = JSONObject()
            .put("type", "ROSTER")
            .put("order", JSONArray(peers.map { it.second }))
            .put("rid", roomId)
            .put("ep", hostEpoch)
            .toString()
            .toByteArray(Charsets.UTF_8)
        sendEnvelope(peers.map { it.first }, rosterBytes)
    }

    private fun sendEnvelope(targets: List<String>, innerBytes: ByteArray) {
        if (targets.isEmpty()) return
        val key = roomKey ?: run {
            Log.w(TAG, "sendEnvelope skipped: roomKey not initialized")
            return
        }
        val encoded = Base64.encodeToString(Crypto.encrypt(key, innerBytes), Base64.NO_WRAP)
        val bytes = JSONObject().put("e", encoded).toString().toByteArray(Charsets.UTF_8)
        transport.sendTo(targets, bytes)
    }

    private fun handleAuthOk(receivedEpoch: Int) {
        if (role.value != Role.GUEST) return
        val room = joiningRoom ?: return
        failoverJob?.cancel()
        reconnectRetryJob?.cancel()
        deferredFailover = false
        reconnectAttempts = 0
        connectingEndpointId = null
        currentRoomName.value = room.roomName
        lastRoomName = room.roomName
        lastHostNick = room.hostNick
        if (room.roomId.isNotEmpty()) {
            roomId = room.roomId
            lastRoomId = room.roomId
        }
        val effectiveEpoch = maxOf(receivedEpoch, room.hostEpoch)
        if (effectiveEpoch > 0) {
            hostEpoch = effectiveEpoch
        }
        peers.clear()
        peers.add(room.endpointId to room.hostNick)
        syncParticipants()
        transport.stopDiscovery()
        rooms.clear()
        status.value = ""
        startKeepAlive()
        if (reconnecting) {
            reconnecting = false
            addSystemMessage(appContext.getString(R.string.sys_reconnected))
        } else {
            stage.value = Stage.CHAT
            loadHistory("${room.roomName}@${room.hostNick}")
            addSystemMessage(appContext.getString(R.string.sys_entered_room, room.roomName))
        }
    }

    private fun loadHistory(roomKey: String) {
        currentRoomKey = roomKey
        scope.launch {
            val history = withContext(Dispatchers.IO) { dao.forRoom(roomKey) }
            val existingIds = messages.map { it.id }.toSet()
            val restored = history
                .filter { !existingIds.contains(it.id) && seenMessageIds.add(it.id) }
                .map { entity ->
                    ChatMessage(
                        id = entity.id,
                        senderNick = entity.senderNick,
                        body = entity.body,
                        timestamp = entity.ts,
                        isMine = entity.isMine,
                        isSystem = entity.isSystem,
                        kind = if (entity.kind == "IMAGE") MsgKind.IMAGE else MsgKind.TEXT,
                        imagePath = entity.imagePath,
                        failed = entity.failed || (entity.kind == "IMAGE" && entity.imagePath == null),
                        senderAvatar = entity.senderAvatar,
                    )
                }
            for (m in restored) {
                insertMessageSorted(m)
            }
        }
    }

    private fun insertMessageSorted(message: ChatMessage) {
        val idx = MessageOrdering.insertionIndex(
            existingTimestamps = messages.map { it.timestamp },
            newTimestamp = message.timestamp,
        )
        messages.add(idx, message)
    }

    private fun persist(message: ChatMessage) {
        val roomKey = currentRoomKey ?: return
        val entity = MessageEntity(
            id = message.id,
            roomKey = roomKey,
            senderNick = message.senderNick,
            body = message.body,
            ts = message.timestamp,
            isMine = message.isMine,
            isSystem = message.isSystem,
            kind = message.kind.name,
            imagePath = message.imagePath,
            failed = message.failed,
            senderAvatar = message.senderAvatar,
        )
        scope.launch(Dispatchers.IO) {
            dao.upsert(entity)
        }
    }

    private fun handleText(fromEndpointId: String, json: JSONObject, isSystem: Boolean) {
        if (role.value == Role.HOST && peers.none { it.first == fromEndpointId }) return
        val id = json.optString("id")
        if (id.isEmpty() || !seenMessageIds.add(id)) return

        val rawBody = json.optString("body")
        val resolvedBody = if (isSystem) {
            val ev = json.optString("ev")
            val arg = json.optString("arg")
            when {
                ev == "JOIN" && arg.isNotEmpty() -> appContext.getString(R.string.sys_user_joined, arg)
                ev == "LEFT" && arg.isNotEmpty() -> appContext.getString(R.string.sys_user_left, arg)
                ev == "PROMOTED" && arg.isNotEmpty() -> appContext.getString(R.string.sys_host_promoted, arg)
                else -> rawBody
            }
        } else {
            rawBody
        }

        val message = ChatMessage(
            id = id,
            senderNick = json.optString("nick", "unknown"),
            body = resolvedBody,
            timestamp = json.optLong("ts"),
            isMine = false,
            isSystem = isSystem,
            senderAvatar = json.optString("av").ifEmpty { null },
        )
        if (!isSystem && !message.senderAvatar.isNullOrEmpty()) {
            participantAvatars[message.senderNick] = message.senderAvatar
        }
        insertMessageSorted(message)
        persist(message)
        if (!isSystem) {
            val isMentioned = MentionHelper.mentionsMe(message.body, nickname.value)
            if (isMentioned && uiVisible) {
                activeMentionAlert.value = MentionAlert(
                    messageId = message.id,
                    senderNick = message.senderNick,
                    body = message.body,
                    senderAvatar = message.senderAvatar,
                )
            }
            maybeNotify(message.senderNick, message.body, isMention = isMentioned)
        }
        if (role.value == Role.HOST) {
            val others = peers.map { it.first }.filter { it != fromEndpointId }
            sendEnvelope(others, json.toString().toByteArray(Charsets.UTF_8))
        }
    }

    private fun maybeNotify(senderNick: String, preview: String, isMention: Boolean = false) {
        if (uiVisible) return
        unreadCount++
        val openApp = PendingIntent.getActivity(
            appContext,
            if (isMention) 2 else 1,
            Intent(appContext, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val roomTitle = currentRoomName.value.ifEmpty { "Airside" }
        val manager = appContext.getSystemService(NotificationManager::class.java)

        if (isMention) {
            val mentionNotif = NotificationCompat.Builder(appContext, MENTION_CHANNEL)
                .setSmallIcon(android.R.drawable.stat_notify_chat)
                .setContentTitle(appContext.getString(R.string.mention_alert_title, senderNick))
                .setContentText(preview)
                .setSubText(roomTitle)
                .setStyle(NotificationCompat.BigTextStyle().bigText(preview))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setAutoCancel(true)
                .setContentIntent(openApp)
                .build()
            manager.notify(MENTION_NOTIFICATION_ID, mentionNotif)
            return
        }

        val notification = NotificationCompat.Builder(appContext, MSG_CHANNEL)
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle(roomTitle)
            .setContentText("$senderNick: $preview")
            .setNumber(unreadCount)
            .setAutoCancel(true)
            .setContentIntent(openApp)
            .build()
        manager.notify(MSG_NOTIFICATION_ID, notification)
    }

    private fun handleImageMeta(fromEndpointId: String, json: JSONObject) {
        Log.i(TAG, "handleImageMeta from=$fromEndpointId json=$json")
        if (role.value == Role.HOST && peers.none { it.first == fromEndpointId }) {
            Log.w(TAG, "handleImageMeta: unauthed sender, dropped")
            return
        }
        val id = json.optString("id")
        if (id.isEmpty() || !json.has("pid") || !seenMessageIds.add(id)) {
            Log.w(TAG, "handleImageMeta: invalid or duplicate (id=$id)")
            return
        }
        val pid = json.getLong("pid")
        payloadToMsg[pid] = id
        val message = ChatMessage(
            id = id,
            senderNick = json.optString("nick", "unknown"),
            body = "",
            timestamp = json.optLong("ts"),
            isMine = false,
            kind = MsgKind.IMAGE,
            progress = 0f,
            senderAvatar = json.optString("av").ifEmpty { null },
            thumbBase64 = json.optString("th").ifEmpty { null },
        )
        if (!message.senderAvatar.isNullOrEmpty()) {
            participantAvatars[message.senderNick] = message.senderAvatar
        }
        insertMessageSorted(message)
        persist(message)
        maybeNotify(message.senderNick, appContext.getString(R.string.notif_sent_photo))
        pendingFileUris.remove(pid)?.let { (sender, uri) ->
            resolveIncomingFile(sender, pid, id, uri)
        }
    }

    private fun resolveIncomingFile(fromEndpointId: String, payloadId: Long, msgId: String, uri: Uri) {
        Log.i(TAG, "resolveIncomingFile pid=$payloadId msgId=$msgId uri=$uri")
        scope.launch {
            val key = roomKey
            val raw = withContext(Dispatchers.IO) {
                ImageUtils.copyIncoming(appContext, uri, "enc_$msgId")
            }
            if (raw == null) {
                payloadToMsg.remove(payloadId)
                updateMessage(msgId) { it.copy(progress = null, failed = true) }
                return@launch
            }

            // Host zero-reencryption relay: forward the already-encrypted file immediately
            // in parallel with local decryption so other guests get it with minimum latency.
            var relayedRaw = false
            if (role.value == Role.HOST && key != null) {
                val msg = messages.firstOrNull { it.id == msgId }
                val others = peers.map { it.first }.filter { it != fromEndpointId }
                if (msg != null && others.isNotEmpty()) {
                    relayEncryptedImageFile(
                        targets = others,
                        msgId = msgId,
                        nick = msg.senderNick,
                        ts = msg.timestamp,
                        encryptedFile = raw,
                        avatar = msg.senderAvatar,
                        thumbBase64 = msg.thumbBase64,
                    )
                    relayedRaw = true
                }
            }

            val file = withContext(Dispatchers.IO) {
                if (key != null) {
                    val dec = File(raw.parentFile, "dec_$msgId.img")
                    val ok = Crypto.decryptFile(key, raw, dec)
                    if (!relayedRaw) raw.delete()
                    if (ok) dec else null
                } else {
                    raw
                }
            }

            payloadToMsg.remove(payloadId)
            if (file == null) {
                updateMessage(msgId) { it.copy(progress = null, failed = true) }
                return@launch
            }
            updateMessage(msgId) { it.copy(imagePath = file.absolutePath, progress = null) }
        }
    }

    private fun updateMessage(id: String, transform: (ChatMessage) -> ChatMessage) {
        val index = messages.indexOfFirst { it.id == id }
        if (index >= 0) {
            val updated = transform(messages[index])
            messages[index] = updated
            persist(updated)
        }
    }

    private fun broadcastSystem(body: String, event: String? = null, arg: String? = null) {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        seenMessageIds.add(id)
        val message = ChatMessage(
            id = id,
            senderNick = "",
            body = body,
            timestamp = now,
            isMine = false,
            isSystem = true,
        )
        messages.add(message)
        persist(message)
        val sysBytes = JSONObject()
            .put("type", "SYS")
            .put("id", id)
            .put("nick", "")
            .put("body", body)
            .put("ts", now)
            .apply {
                if (!event.isNullOrEmpty()) put("ev", event)
                if (!arg.isNullOrEmpty()) put("arg", arg)
            }
            .toString()
            .toByteArray(Charsets.UTF_8)
        sendEnvelope(peers.map { it.first }, sysBytes)
    }

    private fun addSystemMessage(body: String, localOnly: Boolean = true) {
        val message = ChatMessage(
            id = UUID.randomUUID().toString(),
            senderNick = "",
            body = body,
            timestamp = System.currentTimeMillis(),
            isMine = false,
            isSystem = true,
            localOnly = localOnly,
        )
        seenMessageIds.add(message.id)
        messages.add(message)
        persist(message)
    }

    private fun encodeText(
        id: String,
        nick: String,
        body: String,
        ts: Long,
        avatar: String? = null,
    ): ByteArray =
        JSONObject()
            .put("type", "TEXT")
            .put("id", id)
            .put("nick", nick)
            .put("body", body)
            .put("ts", ts)
            .apply { if (!avatar.isNullOrEmpty()) put("av", avatar) }
            .toString()
            .toByteArray(Charsets.UTF_8)
}
