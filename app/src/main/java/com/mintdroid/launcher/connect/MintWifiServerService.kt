package com.mintdroid.launcher.connect

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Environment
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.mintdroid.launcher.MainActivity
import com.mintdroid.launcher.MintDroidApp
import com.mintdroid.launcher.R
import com.mintdroid.launcher.system.SystemStatusManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStream
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

class MintWifiServerService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val executor = Executors.newCachedThreadPool()
    private val validTokens = ConcurrentHashMap.newKeySet<String>()

    @Volatile
    private var serverSocket: ServerSocket? = null

    @Volatile
    private var running = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopServer()
            stopSelf()
            return START_NOT_STICKY
        }

        val ip = SystemStatusManager.getLocalIpv4Address() ?: "0.0.0.0"
        val notification = buildNotification(ip, MintConnectBus.state.value.port)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        if (!running) {
            startServer()
        }
        return START_STICKY
    }

    private fun buildNotification(ip: String, port: Int): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, MintWifiServerService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, MintDroidApp.CHANNEL_MINT_CONNECT)
            .setSmallIcon(R.drawable.ic_mint_fg)
            .setContentTitle("Mint Connect Active")
            .setContentText("Wi-Fi Pairing URL: http://$ip:$port")
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, "Stop Server", stopIntent)
            .build()
    }

    private fun startServer() {
        running = true
        validTokens.clear()
        val ip = SystemStatusManager.getLocalIpv4Address() ?: "0.0.0.0"
        MintConnectBus.updateState {
            it.copy(
                isServerRunning = true,
                ipAddress = ip,
                pairedClients = 0
            )
        }
        MintConnectBus.logEvent("Wi-Fi Server started at http://$ip:${MintConnectBus.state.value.port}")

        scope.launch {
            try {
                val ss = ServerSocket(MintConnectBus.state.value.port)
                serverSocket = ss
                while (running && !ss.isClosed) {
                    val client = ss.accept()
                    executor.submit { handleClient(client) }
                }
            } catch (e: Exception) {
                if (running) {
                    MintConnectBus.logEvent("Server error: ${e.message}")
                }
            } finally {
                running = false
                MintConnectBus.updateState { it.copy(isServerRunning = false) }
            }
        }
    }

    private fun stopServer() {
        running = false
        runCatching { serverSocket?.close() }
        serverSocket = null
        validTokens.clear()
        MintConnectBus.updateState {
            it.copy(isServerRunning = false, pairedClients = 0)
        }
        MintConnectBus.logEvent("Wi-Fi Server stopped")
    }

    override fun onDestroy() {
        stopServer()
        executor.shutdownNow()
        scope.cancel()
        super.onDestroy()
    }

    private fun handleClient(socket: Socket) {
        socket.use { sock ->
            sock.soTimeout = 15000
            val input = BufferedInputStream(sock.getInputStream())
            val output = sock.getOutputStream()

            val requestLine = readLine(input) ?: return
            val parts = requestLine.split(" ")
            if (parts.size < 2) return
            val method = parts[0].uppercase()
            val rawTarget = parts[1]

            val headers = HashMap<String, String>()
            while (true) {
                val line = readLine(input) ?: break
                if (line.isEmpty()) break
                val colon = line.indexOf(':')
                if (colon > 0) {
                    val key = line.substring(0, colon).trim().lowercase()
                    val value = line.substring(colon + 1).trim()
                    headers[key] = value
                }
            }

            if (method == "OPTIONS") {
                sendResponse(output, 204, "text/plain", ByteArray(0))
                return
            }

            val qIdx = rawTarget.indexOf('?')
            val path = if (qIdx >= 0) rawTarget.substring(0, qIdx) else rawTarget
            val queryStr = if (qIdx >= 0) rawTarget.substring(qIdx + 1) else ""
            val query = parseQuery(queryStr)
            val contentLength = headers["content-length"]?.toIntOrNull() ?: 0
            val authToken = headers["x-mint-token"] ?: query["token"]

            when {
                method == "GET" && path == "/" -> {
                    sendResponse(output, 200, "text/html; charset=utf-8", WEB_DASHBOARD_HTML.toByteArray(StandardCharsets.UTF_8))
                }

                method == "POST" && path == "/api/pair" -> {
                    val body = readExactBytes(input, contentLength.coerceAtMost(8192))
                    val json = runCatching { JSONObject(String(body, StandardCharsets.UTF_8)) }.getOrNull()
                    val pin = json?.optString("pin", "") ?: ""
                    if (pin == MintConnectBus.state.value.pairingPin && pin.isNotBlank()) {
                        val token = UUID.randomUUID().toString()
                        validTokens.add(token)
                        MintConnectBus.updateState { it.copy(pairedClients = validTokens.size) }
                        MintConnectBus.logEvent("Paired new browser client (${sock.inetAddress.hostAddress})")
                        MintConnectBus.emitToast("Mint Connect", "Device paired from ${sock.inetAddress.hostAddress}")
                        val resp = JSONObject().put("ok", true).put("token", token).toString()
                        sendResponse(output, 200, "application/json", resp.toByteArray())
                    } else {
                        val resp = JSONObject().put("ok", false).put("error", "Invalid PIN").toString()
                        sendResponse(output, 403, "application/json", resp.toByteArray())
                    }
                }

                !isAuthorized(authToken) -> {
                    val resp = JSONObject().put("ok", false).put("error", "Unauthorized").toString()
                    sendResponse(output, 401, "application/json", resp.toByteArray())
                }

                method == "GET" && path == "/api/status" -> {
                    val sys = SystemStatusManager.collectStatus(this)
                    val bus = MintConnectBus.state.value
                    val json = JSONObject()
                        .put("device", "${Build.MANUFACTURER} ${Build.MODEL}")
                        .put("android", Build.VERSION.RELEASE)
                        .put("battery", sys.batteryPercent)
                        .put("charging", sys.isCharging)
                        .put("ssid", sys.wifi.ssid)
                        .put("ip", sys.wifi.ipAddress)
                        .put("screenSharing", bus.isScreenSharing)
                        .put("allowAppLaunch", bus.allowAppLaunchFromWeb)
                    sendResponse(output, 200, "application/json", json.toString().toByteArray())
                }

                method == "GET" && path == "/api/files" -> {
                    val root = Environment.getExternalStorageDirectory()
                    val reqPath = query["path"]?.takeIf { it.isNotBlank() } ?: root.absolutePath
                    val targetDir = File(reqPath).canonicalFile
                    if (!targetDir.exists() || !targetDir.isDirectory) {
                        sendJsonError(output, 404, "Directory not found")
                        return
                    }
                    val arr = JSONArray()
                    val children = targetDir.listFiles()?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() })) ?: emptyList()
                    for (f in children) {
                        arr.put(
                            JSONObject()
                                .put("name", f.name)
                                .put("path", f.absolutePath)
                                .put("isDir", f.isDirectory)
                                .put("size", if (f.isDirectory) 0L else f.length())
                        )
                    }
                    val resp = JSONObject()
                        .put("cwd", targetDir.absolutePath)
                        .put("parent", targetDir.parentFile?.absolutePath ?: "")
                        .put("items", arr)
                    sendResponse(output, 200, "application/json", resp.toString().toByteArray())
                }

                method == "GET" && path == "/api/download" -> {
                    val filePath = query["path"] ?: ""
                    val file = File(filePath)
                    if (!file.exists() || !file.isFile) {
                        sendJsonError(output, 404, "File not found")
                        return
                    }
                    val header = buildString {
                        append("HTTP/1.1 200 OK\r\n")
                        append("Content-Type: application/octet-stream\r\n")
                        append("Content-Disposition: attachment; filename=\"${file.name.replace("\"", "_")}\"\r\n")
                        append("Content-Length: ${file.length()}\r\n")
                        append("Access-Control-Allow-Origin: *\r\n")
                        append("Connection: close\r\n\r\n")
                    }
                    output.write(header.toByteArray(StandardCharsets.US_ASCII))
                    FileInputStream(file).use { fis ->
                        val buf = ByteArray(16384)
                        while (true) {
                            val read = fis.read(buf)
                            if (read <= 0) break
                            output.write(buf, 0, read)
                        }
                    }
                    output.flush()
                    MintConnectBus.logEvent("Sent file: ${file.name}")
                }

                method == "POST" && path == "/api/upload" -> {
                    val rawName = query["name"] ?: "upload_${System.currentTimeMillis()}.bin"
                    val safeName = File(rawName).name.replace(Regex("[^a-zA-Z0-9._\\- ()]"), "_")
                    val baseDownload = File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                        "MintConnect"
                    )
                    if (!baseDownload.exists()) baseDownload.mkdirs()

                    val targetDir = query["dir"]?.let { File(it) }?.takeIf { it.exists() && it.isDirectory && it.canWrite() }
                        ?: baseDownload
                    val outFile = File(targetDir, safeName)

                    FileOutputStream(outFile).use { fos ->
                        var remaining = contentLength.toLong()
                        val buf = ByteArray(16384)
                        while (remaining > 0) {
                            val toRead = minOf(buf.size.toLong(), remaining).toInt()
                            val n = input.read(buf, 0, toRead)
                            if (n <= 0) break
                            fos.write(buf, 0, n)
                            remaining -= n
                        }
                    }
                    MintConnectBus.logEvent("Received file: ${outFile.name} (${outFile.length()} B)")
                    MintConnectBus.emitToast("File Received", "Saved ${outFile.name} to ${targetDir.name}")
                    val resp = JSONObject().put("ok", true).put("savedPath", outFile.absolutePath).toString()
                    sendResponse(output, 200, "application/json", resp.toByteArray())
                }

                method == "POST" && path == "/api/notify" -> {
                    val body = readExactBytes(input, contentLength.coerceAtMost(16384))
                    val json = runCatching { JSONObject(String(body, StandardCharsets.UTF_8)) }.getOrNull()
                    val title = json?.optString("title", "From PC") ?: "From PC"
                    val message = json?.optString("message", "") ?: ""
                    if (message.isNotBlank()) {
                        MintConnectBus.emitToast(title, message)
                        MintConnectBus.logEvent("PC Message [$title]: $message")
                    }
                    sendResponse(output, 200, "application/json", """{"ok":true}""".toByteArray())
                }

                method == "GET" && path == "/api/apps" -> {
                    val arr = JSONArray()
                    for (app in MintConnectBus.cachedApps) {
                        arr.put(JSONObject().put("label", app.label).put("packageName", app.packageName))
                    }
                    sendResponse(output, 200, "application/json", JSONObject().put("apps", arr).toString().toByteArray())
                }

                method == "POST" && path == "/api/launch" -> {
                    if (!MintConnectBus.state.value.allowAppLaunchFromWeb) {
                        sendJsonError(output, 403, "Remote app launch disabled in Mint Connect")
                        return
                    }
                    val body = readExactBytes(input, contentLength.coerceAtMost(4096))
                    val json = runCatching { JSONObject(String(body, StandardCharsets.UTF_8)) }.getOrNull()
                    val pkg = json?.optString("packageName", "") ?: ""
                    if (pkg.isNotBlank()) {
                        MintConnectBus.emitLaunchApp(pkg)
                        MintConnectBus.logEvent("Launched app from PC: $pkg")
                    }
                    sendResponse(output, 200, "application/json", """{"ok":true}""".toByteArray())
                }

                method == "GET" && path == "/api/screen.jpg" -> {
                    val bus = MintConnectBus.state.value
                    val frame = MintConnectBus.latestScreenJpeg
                    if (!bus.isScreenSharing || frame == null) {
                        sendJsonError(output, 409, "Screen sharing not active")
                        return
                    }
                    sendResponse(output, 200, "image/jpeg", frame)
                }

                else -> sendJsonError(output, 404, "Endpoint not found")
            }
        }
    }

    private fun isAuthorized(token: String?): Boolean {
        return !token.isNullOrBlank() && validTokens.contains(token)
    }

    private fun sendJsonError(output: OutputStream, code: Int, message: String) {
        val body = JSONObject().put("ok", false).put("error", message).toString().toByteArray()
        sendResponse(output, code, "application/json", body)
    }

    private fun sendResponse(output: OutputStream, statusCode: Int, contentType: String, body: ByteArray) {
        val statusText = when (statusCode) {
            200 -> "OK"
            204 -> "No Content"
            401 -> "Unauthorized"
            403 -> "Forbidden"
            404 -> "Not Found"
            409 -> "Conflict"
            else -> "Error"
        }
        val headers = buildString {
            append("HTTP/1.1 $statusCode $statusText\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: ${body.size}\r\n")
            append("Cache-Control: no-store\r\n")
            append("Access-Control-Allow-Origin: *\r\n")
            append("Access-Control-Allow-Headers: Content-Type, X-Mint-Token\r\n")
            append("Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n")
            append("Connection: close\r\n\r\n")
        }
        output.write(headers.toByteArray(StandardCharsets.US_ASCII))
        if (body.isNotEmpty()) output.write(body)
        output.flush()
    }

    private fun readLine(input: BufferedInputStream): String? {
        val baos = ByteArrayOutputStream()
        while (true) {
            val b = input.read()
            if (b == -1) {
                return if (baos.size() == 0) null else baos.toString("UTF-8")
            }
            if (b == '\n'.code) break
            if (b != '\r'.code) baos.write(b)
        }
        return baos.toString("UTF-8")
    }

    private fun readExactBytes(input: BufferedInputStream, length: Int): ByteArray {
        if (length <= 0) return ByteArray(0)
        val out = ByteArray(length)
        var offset = 0
        while (offset < length) {
            val n = input.read(out, offset, length - offset)
            if (n <= 0) break
            offset += n
        }
        return if (offset == length) out else out.copyOf(offset)
    }

    private fun parseQuery(queryStr: String): Map<String, String> {
        if (queryStr.isBlank()) return emptyMap()
        val map = HashMap<String, String>()
        for (pair in queryStr.split("&")) {
            val idx = pair.indexOf('=')
            if (idx > 0) {
                val k = runCatching { URLDecoder.decode(pair.substring(0, idx), "UTF-8") }.getOrDefault("")
                val v = runCatching { URLDecoder.decode(pair.substring(idx + 1), "UTF-8") }.getOrDefault("")
                if (k.isNotEmpty()) map[k] = v
            }
        }
        return map
    }

    companion object {
        const val ACTION_STOP = "com.mintdroid.launcher.STOP_WIFI_SERVER"
        private const val NOTIFICATION_ID = 2001

        private val WEB_DASHBOARD_HTML = """<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width,initial-scale=1" />
<title>Mint Connect — Linux Mint Web Dashboard</title>
<style>
:root{--bg:#1c1e1c;--panel:#262926;--card:#2f332f;--mint:#87cf3e;--text:#f0f2f0;--muted:#a4aca4;--border:#444844;}
*{box-sizing:border-box;font-family:system-ui,-apple-system,Segoe UI,Roboto,sans-serif;}
body{margin:0;background:var(--bg);color:var(--text);min-height:100vh;}
header{background:var(--panel);border-bottom:2px solid var(--mint);padding:12px 20px;display:flex;align-items:center;justify-content:space-between;}
.brand{display:flex;align-items:center;gap:10px;font-weight:700;font-size:18px;}
.leaf{width:28px;height:28px;border-radius:50%;background:var(--mint);color:#111;display:grid;place-items:center;font-weight:900;}
.container{max-width:1100px;margin:20px auto;padding:0 16px;}
.card{background:var(--card);border:1px solid var(--border);border-radius:10px;padding:18px;margin-bottom:16px;}
.grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(320px,1fr));gap:16px;}
input,button{padding:9px 12px;border-radius:6px;border:1px solid var(--border);background:#1b1d1b;color:var(--text);font-size:14px;}
button{background:var(--mint);color:#121a0a;font-weight:700;cursor:pointer;border:none;}
button.sec{background:#3c403c;color:var(--text);}
.file-row{display:flex;justify-content:space-between;align-items:center;padding:8px 10px;border-bottom:1px solid #393d39;cursor:pointer;}
.file-row:hover{background:#383c38;}
.muted{color:var(--muted);font-size:13px;}
.hidden{display:none;}
img.screen{width:100%;max-height:480px;object-fit:contain;background:#111;border-radius:8px;border:1px solid var(--border);}
</style>
</head>
<body>
<header>
  <div class="brand"><div class="leaf">LM</div>Mint Connect Dashboard</div>
  <div id="statusBadge" class="muted">Not paired</div>
</header>
<div class="container">
  <div id="pairCard" class="card" style="max-width:420px;margin:40px auto;">
    <h2 style="margin-top:0">Pair with MintDroid</h2>
    <p class="muted">Enter the 6-digit PIN shown in the <b>Mint Connect</b> window on your Android device.</p>
    <div style="display:flex;gap:8px;">
      <input id="pinInput" type="text" maxlength="6" placeholder="6-digit PIN" style="flex:1;letter-spacing:3px;text-align:center;font-size:18px;" />
      <button onclick="pair()">Connect</button>
    </div>
    <p id="pairErr" style="color:#ff6b6b;font-size:13px;"></p>
  </div>

  <div id="dashboard" class="hidden">
    <div class="grid">
      <div class="card">
        <h3 style="margin-top:0">Device Status</h3>
        <div id="deviceStats" class="muted">Loading...</div>
        <hr style="border-color:#3c403c;margin:14px 0;">
        <h4>Send Notification / Clipboard to Desktop</h4>
        <div style="display:flex;gap:8px;">
          <input id="msgInput" type="text" placeholder="Message or URL to send..." style="flex:1;" />
          <button onclick="sendMsg()">Send</button>
        </div>
      </div>

      <div class="card">
        <h3 style="margin-top:0">Screen Mirroring (Consented)</h3>
        <p id="screenHint" class="muted">Checking status...</p>
        <img id="screenImg" class="screen hidden" alt="Live Screen" />
      </div>
    </div>

    <div class="card">
      <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;">
        <h3 style="margin:0">Nemo Web File Transfer</h3>
        <div style="display:flex;gap:8px;align-items:center;">
          <input id="uploadFile" type="file" />
          <button onclick="uploadSelected()">Upload to Device</button>
        </div>
      </div>
      <div style="margin:10px 0;display:flex;gap:8px;align-items:center;">
        <button class="sec" onclick="goUp()">Up</button>
        <span id="cwdLabel" class="muted">/sdcard</span>
      </div>
      <div id="fileList" style="max-height:360px;overflow:auto;"></div>
    </div>

    <div class="card">
      <h3 style="margin-top:0">Installed Android Apps</h3>
      <div id="appsList" style="display:flex;flex-wrap:wrap;gap:8px;"></div>
    </div>
  </div>
</div>
<script>
let token = sessionStorage.getItem('mint_token') || '';
let cwd = '';
let parentDir = '';
let screenTimer = null;

if (token) { showDashboard(); }

async function pair() {
  const pin = document.getElementById('pinInput').value.trim();
  const res = await fetch('/api/pair', {
    method: 'POST',
    headers: {'Content-Type':'application/json'},
    body: JSON.stringify({pin})
  });
  const data = await res.json();
  if (data.ok) {
    token = data.token;
    sessionStorage.setItem('mint_token', token);
    showDashboard();
  } else {
    document.getElementById('pairErr').textContent = data.error || 'Pairing failed';
  }
}

function showDashboard() {
  document.getElementById('pairCard').classList.add('hidden');
  document.getElementById('dashboard').classList.remove('hidden');
  refreshStatus();
  loadFiles('');
  loadApps();
  setInterval(refreshStatus, 4000);
}

async function api(url, opts={}) {
  opts.headers = Object.assign({}, opts.headers || {}, {'X-Mint-Token': token});
  const r = await fetch(url, opts);
  if (r.status === 401) {
    sessionStorage.removeItem('mint_token');
    location.reload();
  }
  return r;
}

async function refreshStatus() {
  const r = await api('/api/status');
  const s = await r.json();
  document.getElementById('statusBadge').textContent = s.device + ' • ' + s.ip;
  document.getElementById('deviceStats').innerHTML =
    `<b>Model:</b> ${'$'}{s.device} (Android ${'$'}{s.android})<br>` +
    `<b>Wi-Fi:</b> ${'$'}{s.ssid} (${'$'}{s.ip})<br>` +
    `<b>Battery:</b> ${'$'}{s.battery}% ${'$'}{s.charging ? '⚡ Charging' : ''}`;

  const img = document.getElementById('screenImg');
  const hint = document.getElementById('screenHint');
  if (s.screenSharing) {
    hint.textContent = 'Live screen sharing active (user-consented).';
    img.classList.remove('hidden');
    if (!screenTimer) {
      screenTimer = setInterval(() => {
        img.src = '/api/screen.jpg?token=' + encodeURIComponent(token) + '&t=' + Date.now();
      }, 220);
    }
  } else {
    hint.textContent = 'Screen sharing is OFF. Tap "Start Screen Mirror" in Mint Connect on your phone.';
    img.classList.add('hidden');
    if (screenTimer) { clearInterval(screenTimer); screenTimer = null; }
  }
}

async function loadFiles(path) {
  const r = await api('/api/files?path=' + encodeURIComponent(path));
  const data = await r.json();
  cwd = data.cwd; parentDir = data.parent;
  document.getElementById('cwdLabel').textContent = cwd;
  const el = document.getElementById('fileList');
  el.innerHTML = '';
  for (const item of data.items) {
    const row = document.createElement('div');
    row.className = 'file-row';
    row.innerHTML = `<span>${'$'}{item.isDir ? '📁' : '📄'} ${'$'}{item.name}</span><span class="muted">${'$'}{item.isDir ? 'Folder' : formatBytes(item.size)}</span>`;
    row.onclick = () => {
      if (item.isDir) loadFiles(item.path);
      else window.open('/api/download?path=' + encodeURIComponent(item.path) + '&token=' + encodeURIComponent(token));
    };
    el.appendChild(row);
  }
}

function goUp() { if (parentDir) loadFiles(parentDir); }

async function uploadSelected() {
  const input = document.getElementById('uploadFile');
  if (!input.files.length) return;
  const file = input.files[0];
  await api('/api/upload?name=' + encodeURIComponent(file.name) + '&dir=' + encodeURIComponent(cwd), {
    method: 'POST',
    body: file
  });
  input.value = '';
  loadFiles(cwd);
}

async function sendMsg() {
  const input = document.getElementById('msgInput');
  if (!input.value.trim()) return;
  await api('/api/notify', {
    method: 'POST',
    headers: {'Content-Type':'application/json'},
    body: JSON.stringify({title: 'Mint Connect PC', message: input.value.trim()})
  });
  input.value = '';
}

async function loadApps() {
  const r = await api('/api/apps');
  const data = await r.json();
  const el = document.getElementById('appsList');
  el.innerHTML = '';
  for (const app of data.apps) {
    const btn = document.createElement('button');
    btn.className = 'sec';
    btn.textContent = app.label;
    btn.onclick = () => api('/api/launch', {
      method: 'POST',
      headers: {'Content-Type':'application/json'},
      body: JSON.stringify({packageName: app.packageName})
    });
    el.appendChild(btn);
  }
}

function formatBytes(b) {
  if (b < 1024) return b + ' B';
  if (b < 1048576) return (b/1024).toFixed(1) + ' KB';
  return (b/1048576).toFixed(1) + ' MB';
}
</script>
</body>
</html>"""
    }
}
