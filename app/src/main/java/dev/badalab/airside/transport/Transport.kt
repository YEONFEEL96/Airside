package dev.badalab.airside.transport

import android.net.Uri
import java.io.File

interface Transport {
    fun startHosting(advertiseInfo: String)
    fun stopHosting()
    fun startDiscovery(localName: String, silent: Boolean = false)
    fun stopDiscovery()
    fun connectTo(endpointId: String)
    fun disconnect(endpointId: String)
    fun sendTo(endpointIds: List<String>, bytes: ByteArray)
    fun sendFileTo(endpointIds: List<String>, file: File): Long
    fun stop()
}

interface TransportListener {
    fun onStatus(message: String)
    fun onEndpointFound(endpointId: String, name: String)
    fun onEndpointLost(endpointId: String)
    fun onConnected(endpointId: String, remoteName: String)
    fun onConnectionFailed(endpointId: String, statusCode: Int)
    fun onDisconnected(endpointId: String)
    fun onBytesReceived(fromEndpointId: String, bytes: ByteArray)
    fun onTransferProgress(payloadId: Long, transferred: Long, total: Long)
    fun onFileReceived(fromEndpointId: String, payloadId: Long, uri: Uri)
    fun onTransferFailed(payloadId: Long)
}
