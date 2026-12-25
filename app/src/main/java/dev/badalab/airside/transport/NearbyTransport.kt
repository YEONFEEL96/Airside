package dev.badalab.airside.transport

import android.bluetooth.BluetoothManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionOptions
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionType
import com.google.android.gms.nearby.connection.ConnectionsClient
import com.google.android.gms.nearby.connection.ConnectionsStatusCodes
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy
import dev.badalab.airside.R
import java.io.File

class NearbyTransport(
    context: Context,
    private val listener: TransportListener,
) : Transport {
    private val appContext = context.applicationContext
    private val client: ConnectionsClient = Nearby.getConnectionsClient(appContext)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val pendingNames = mutableMapOf<String, String>()
    private val pendingConnectIds = mutableSetOf<String>()
    private val incomingFiles = mutableMapOf<Long, Payload>()
    private val outgoingFileIds = mutableSetOf<Long>()
    private var localName: String = ""
    private var isAdvertising: Boolean = false
    private var isDiscovering: Boolean = false
    private var pendingHostTask: Runnable? = null
    private var pendingDiscoveryTask: Runnable? = null

    private val discoveryCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            listener.onEndpointFound(endpointId, info.endpointName)
        }

        override fun onEndpointLost(endpointId: String) {
            listener.onEndpointLost(endpointId)
        }
    }

    private val connectionCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            pendingNames[endpointId] = info.endpointName
            listener.onStatus(appContext.getString(R.string.status_auth_code, info.authenticationDigits))
            client.acceptConnection(endpointId, payloadCallback)
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            pendingConnectIds.remove(endpointId)
            val name = pendingNames.remove(endpointId) ?: "unknown"
            val code = result.status.statusCode
            if (code == ConnectionsStatusCodes.STATUS_OK) {
                listener.onConnected(endpointId, name)
            } else {
                Log.w(TAG, "onConnectionResult failed ep=$endpointId code=$code")
                listener.onStatus(appContext.getString(R.string.status_connect_failed, code))
                listener.onConnectionFailed(endpointId, code)
            }
        }

        override fun onDisconnected(endpointId: String) {
            pendingConnectIds.remove(endpointId)
            pendingNames.remove(endpointId)
            listener.onDisconnected(endpointId)
        }
    }

    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            Log.i(TAG, "onPayloadReceived from=$endpointId pid=${payload.id} type=${payload.type}")
            when (payload.type) {
                Payload.Type.BYTES -> {
                    payload.asBytes()?.let { listener.onBytesReceived(endpointId, it) }
                }
                Payload.Type.FILE -> {
                    incomingFiles[payload.id] = payload
                }
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {
            val pid = update.payloadId
            val isFile = incomingFiles.containsKey(pid) || outgoingFileIds.contains(pid)
            if (isFile) {
                Log.i(
                    TAG,
                    "transferUpdate pid=$pid status=${update.status} ${update.bytesTransferred}/${update.totalBytes}",
                )
            }
            when (update.status) {
                PayloadTransferUpdate.Status.SUCCESS -> {
                    outgoingFileIds.remove(pid)
                    val incoming = incomingFiles.remove(pid)
                    if (incoming != null) {
                        val uri = incoming.asFile()?.asUri()
                        if (uri != null) {
                            listener.onFileReceived(endpointId, pid, uri)
                        } else {
                            listener.onTransferFailed(pid)
                        }
                    } else if (isFile) {
                        listener.onTransferProgress(pid, update.totalBytes, update.totalBytes)
                    }
                }
                PayloadTransferUpdate.Status.FAILURE,
                PayloadTransferUpdate.Status.CANCELED,
                -> {
                    if (isFile) {
                        outgoingFileIds.remove(pid)
                        incomingFiles.remove(pid)
                        listener.onTransferFailed(pid)
                    }
                }
                PayloadTransferUpdate.Status.IN_PROGRESS -> {
                    if (isFile) {
                        listener.onTransferProgress(pid, update.bytesTransferred, update.totalBytes)
                    }
                }
            }
        }
    }

    override fun startHosting(advertiseInfo: String) {
        pendingHostTask?.let { mainHandler.removeCallbacks(it) }
        pendingHostTask = null

        if (!isBluetoothEnabled()) {
            listener.onStatus(appContext.getString(R.string.status_enable_bluetooth))
            return
        }

        if (isAdvertising) {
            client.stopAdvertising()
            isAdvertising = false
            val task = Runnable {
                doStartHosting(advertiseInfo, ConnectionType.DISRUPTIVE, allowFallback = true)
            }
            pendingHostTask = task
            mainHandler.postDelayed(task, RADIO_SETTLE_DELAY_MS)
        } else {
            doStartHosting(advertiseInfo, ConnectionType.DISRUPTIVE, allowFallback = true)
        }
    }

    private fun doStartHosting(advertiseInfo: String, connectionType: Int, allowFallback: Boolean) {
        val options = AdvertisingOptions.Builder()
            .setStrategy(Strategy.P2P_STAR)
            .setConnectionType(connectionType)
            .build()
        client.startAdvertising(advertiseInfo, SERVICE_ID, connectionCallback, options)
            .addOnSuccessListener {
                isAdvertising = true
                listener.onStatus(appContext.getString(R.string.status_room_opened))
            }
            .addOnFailureListener { ex ->
                isAdvertising = false
                val code = (ex as? ApiException)?.statusCode
                Log.w(TAG, "startAdvertising failed (type=$connectionType, code=$code)", ex)
                if (allowFallback && (code == ConnectionsStatusCodes.STATUS_RADIO_ERROR || code == ConnectionsStatusCodes.STATUS_ALREADY_ADVERTISING)) {
                    client.stopAdvertising()
                    val nextType = if (connectionType == ConnectionType.DISRUPTIVE) {
                        ConnectionType.BALANCED
                    } else {
                        ConnectionType.BALANCED
                    }
                    val retryTask = Runnable {
                        doStartHosting(advertiseInfo, nextType, allowFallback = false)
                    }
                    pendingHostTask = retryTask
                    mainHandler.postDelayed(retryTask, RETRY_DELAY_MS)
                } else if (code == ConnectionsStatusCodes.STATUS_RADIO_ERROR) {
                    listener.onStatus(appContext.getString(R.string.status_open_room_8007))
                } else {
                    listener.onStatus(appContext.getString(R.string.status_open_room_failed, ex.message ?: ""))
                }
            }
    }

    override fun stopHosting() {
        pendingHostTask?.let { mainHandler.removeCallbacks(it) }
        pendingHostTask = null
        if (isAdvertising) {
            client.stopAdvertising()
            isAdvertising = false
        }
    }

    override fun startDiscovery(localName: String, silent: Boolean) {
        this.localName = localName
        pendingDiscoveryTask?.let { mainHandler.removeCallbacks(it) }
        pendingDiscoveryTask = null

        if (!isBluetoothEnabled()) {
            if (!silent) listener.onStatus(appContext.getString(R.string.status_enable_bluetooth))
            return
        }

        if (isDiscovering) {
            client.stopDiscovery()
            isDiscovering = false
            val task = Runnable {
                doStartDiscovery(silent, allowRetry = true)
            }
            pendingDiscoveryTask = task
            mainHandler.postDelayed(task, RADIO_SETTLE_DELAY_MS)
        } else {
            doStartDiscovery(silent, allowRetry = true)
        }
    }

    private fun doStartDiscovery(silent: Boolean, allowRetry: Boolean) {
        val options = DiscoveryOptions.Builder()
            .setStrategy(Strategy.P2P_STAR)
            .build()
        client.startDiscovery(SERVICE_ID, discoveryCallback, options)
            .addOnSuccessListener {
                isDiscovering = true
                if (!silent) {
                    listener.onStatus(appContext.getString(R.string.status_searching_gates))
                }
            }
            .addOnFailureListener { ex ->
                isDiscovering = false
                val code = (ex as? ApiException)?.statusCode
                Log.w(TAG, "startDiscovery failed (code=$code)", ex)
                if (allowRetry && (code == ConnectionsStatusCodes.STATUS_RADIO_ERROR || code == ConnectionsStatusCodes.STATUS_ALREADY_DISCOVERING)) {
                    client.stopDiscovery()
                    val retryTask = Runnable {
                        doStartDiscovery(silent, allowRetry = false)
                    }
                    pendingDiscoveryTask = retryTask
                    mainHandler.postDelayed(retryTask, RETRY_DELAY_MS)
                } else if (!silent) {
                    if (code == ConnectionsStatusCodes.STATUS_RADIO_ERROR) {
                        listener.onStatus(appContext.getString(R.string.status_discover_8007))
                    } else {
                        listener.onStatus(appContext.getString(R.string.status_discover_failed, ex.message ?: ""))
                    }
                }
            }
    }

    override fun stopDiscovery() {
        pendingDiscoveryTask?.let { mainHandler.removeCallbacks(it) }
        pendingDiscoveryTask = null
        if (isDiscovering) {
            client.stopDiscovery()
            isDiscovering = false
        }
    }

    override fun connectTo(endpointId: String) {
        if (!pendingConnectIds.add(endpointId)) {
            Log.d(TAG, "connectTo skipped: already connecting to $endpointId")
            return
        }
        val options = ConnectionOptions.Builder()
            .setConnectionType(ConnectionType.DISRUPTIVE)
            .build()
        client.requestConnection(localName, endpointId, connectionCallback, options)
            .addOnFailureListener {
                pendingConnectIds.remove(endpointId)
                Log.w(TAG, "requestConnection failed ep=$endpointId", it)
                listener.onStatus(appContext.getString(R.string.status_connect_req_failed, it.message ?: ""))
                listener.onConnectionFailed(endpointId, -1)
            }
    }

    override fun disconnect(endpointId: String) {
        pendingConnectIds.remove(endpointId)
        pendingNames.remove(endpointId)
        client.disconnectFromEndpoint(endpointId)
    }

    override fun sendTo(endpointIds: List<String>, bytes: ByteArray) {
        if (endpointIds.isEmpty()) return
        Log.i(TAG, "sendTo targets=$endpointIds size=${bytes.size}")
        client.sendPayload(endpointIds, Payload.fromBytes(bytes))
            .addOnFailureListener { Log.e(TAG, "sendTo failed", it) }
    }

    override fun sendFileTo(endpointIds: List<String>, file: File): Long {
        val payload = Payload.fromFile(file)
        outgoingFileIds.add(payload.id)
        Log.i(TAG, "sendFileTo targets=$endpointIds pid=${payload.id} size=${file.length()}")
        if (endpointIds.isNotEmpty()) {
            client.sendPayload(endpointIds, payload)
                .addOnFailureListener { Log.e(TAG, "sendFileTo failed", it) }
        }
        return payload.id
    }

    override fun stop() {
        pendingHostTask?.let { mainHandler.removeCallbacks(it) }
        pendingHostTask = null
        pendingDiscoveryTask?.let { mainHandler.removeCallbacks(it) }
        pendingDiscoveryTask = null
        client.stopAdvertising()
        client.stopDiscovery()
        client.stopAllEndpoints()
        isAdvertising = false
        isDiscovering = false
        pendingNames.clear()
        pendingConnectIds.clear()
    }

    private fun isBluetoothEnabled(): Boolean = runCatching {
        val bm = appContext.getSystemService(BluetoothManager::class.java)
        bm?.adapter?.isEnabled ?: true
    }.getOrDefault(true)

    companion object {
        private const val TAG = "AirsideTransport"
        private const val SERVICE_ID = "dev.badalab.airside"
        private const val RADIO_SETTLE_DELAY_MS = 300L
        private const val RETRY_DELAY_MS = 600L
    }
}
