package com.example.connectivity

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket

/**
 * Embedded HTTP server on 127.0.0.1 serving the LuAZ-969M Web Dashboard (assets/web/index.html)
 * and live /api/telemetry JSON for external browsers (Chrome) and local WebView fallback.
 */
class LocalWebDashboardServer(
    private val context: Context,
    private val scope: CoroutineScope,
    private val telemetryJsonProvider: () -> String,
    private val onSwitchToNativeRequest: () -> Unit,
    private val onToggleSystemBars: () -> Unit = {}
) {
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null

    @Volatile
    var port: Int = 8765
        private set

    fun start(): Int {
        if (serverSocket != null && serverSocket?.isClosed == false) return port
        acceptJob?.cancel()
        acceptJob = scope.launch(Dispatchers.IO) {
            val socket = runCatching {
                ServerSocket(8765, 16, InetAddress.getByName("127.0.0.1"))
            }.getOrElse {
                runCatching { ServerSocket(0, 16, InetAddress.getByName("127.0.0.1")) }.getOrNull()
            } ?: return@launch

            serverSocket = socket
            port = socket.localPort

            while (isActive && !socket.isClosed) {
                val client = runCatching { socket.accept() }.getOrNull() ?: break
                launch(Dispatchers.IO) { runCatching { handleClient(client) } }
            }
        }
        return port
    }

    fun getUrl(): String = "http://127.0.0.1:$port/"

    fun stop() {
        acceptJob?.cancel()
        acceptJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    private fun handleClient(client: Socket) {
        client.use { sock ->
            sock.soTimeout = 3000
            val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
            val requestLine = reader.readLine() ?: return
            val parts = requestLine.split(" ")
            val path = parts.getOrNull(1)?.substringBefore("?") ?: "/"

            while (true) {
                val h = reader.readLine() ?: break
                if (h.isEmpty()) break
            }

            val out = sock.getOutputStream()
            when (path) {
                "/api/telemetry" -> {
                    val json = telemetryJsonProvider().toByteArray(Charsets.UTF_8)
                    writeResponse(out, "200 OK", "application/json; charset=utf-8", json)
                }
                "/api/native" -> {
                    onSwitchToNativeRequest()
                    val ok = """{"ok":true}""".toByteArray(Charsets.UTF_8)
                    writeResponse(out, "200 OK", "application/json; charset=utf-8", ok)
                }
                "/api/toggle_bars" -> {
                    onToggleSystemBars()
                    val ok = """{"ok":true}""".toByteArray(Charsets.UTF_8)
                    writeResponse(out, "200 OK", "application/json; charset=utf-8", ok)
                }
                else -> {
                    val html = loadHtmlAsset()
                    writeResponse(out, "200 OK", "text/html; charset=utf-8", html)
                }
            }
        }
    }

    @Volatile
    private var cachedHtml: ByteArray? = null

    private fun loadHtmlAsset(): ByteArray {
        cachedHtml?.let { return it }
        return runCatching {
            context.assets.open("web/index.html").use { it.readBytes() }.also { cachedHtml = it }
        }.getOrElse {
            "<html><body style='background:#0A0B0D;color:#F5B82E;font-family:sans-serif'><h2>LuAZ-969M Web Dashboard</h2></body></html>"
                .toByteArray(Charsets.UTF_8)
        }
    }

    private fun writeResponse(out: OutputStream, status: String, contentType: String, body: ByteArray) {
        val header = buildString {
            append("HTTP/1.1 $status\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: ${body.size}\r\n")
            append("Cache-Control: no-store\r\n")
            append("Access-Control-Allow-Origin: *\r\n")
            append("Connection: close\r\n\r\n")
        }.toByteArray(Charsets.US_ASCII)
        out.write(header)
        out.write(body)
        out.flush()
    }
}
