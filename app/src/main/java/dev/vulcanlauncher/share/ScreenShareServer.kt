package dev.vulcanlauncher.share

import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

internal const val MAX_CLIPBOARD_BYTES = 64 * 1024
internal const val MAX_REQUEST_HEAD_BYTES = 16 * 1024
internal const val MAX_STREAM_VIEWERS = 2
private const val MJPEG_BOUNDARY = "minipadframe"
private const val WAIT_FOR_FRAME_MS = 500L

internal fun newShareToken(): String {
    val bytes = ByteArray(16)
    SecureRandom().nextBytes(bytes)
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
}

internal fun shareUrl(host: String, port: Int, token: String): String = "http://$host:$port/t/$token/"

/**
 * Every non-loopback IPv4 address the tablet has right now, as viewer URLs for [port]/[token]. Site-local (Wi-Fi/LAN)
 * addresses come first. Nothing leaves the device; these are only the addresses a browser on the same network can use.
 */
internal fun localShareUrls(port: Int, token: String): List<String> {
    val found = ArrayList<String>()
    runCatching {
        val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching
        while (interfaces.hasMoreElements()) {
            val nif = interfaces.nextElement()
            if (!nif.isUp || nif.isLoopback) continue
            val addresses = nif.inetAddresses
            while (addresses.hasMoreElements()) {
                val address = addresses.nextElement() as? Inet4Address ?: continue
                if (!address.isSiteLocalAddress) continue
                val host = address.hostAddress ?: continue
                found += host
            }
        }
    }
        .onFailure {}
    return found.distinct().sorted().map { shareUrl(it, port, token) }
}

/** Accepts only browser `Host` headers for an IP-literal URL or localhost (blocks DNS-rebinding hostnames). */
internal fun allowedViewerHost(hostHeader: String?): Boolean {
    val value = hostHeader?.trim()?.lowercase() ?: return false
    val colon = value.lastIndexOf(':')
    val host = if (colon >= 0) value.substring(0, colon) else value
    if (colon >= 0) {
        val port = value.substring(colon + 1).toIntOrNull() ?: return false
        if (port !in 1..65535) return false
    }
    if (host == "localhost") return true
    val parts = host.split('.')
    if (parts.size != 4) return false
    return parts.all { part ->
        part.isNotEmpty() && part.length <= 3 && part.all { it in '0'..'9' } && (part.toIntOrNull() ?: 256) in 0..255
    }
}

internal data class HttpRequestLine(val method: String, val path: String) {
    companion object {
        fun parse(line: String): HttpRequestLine? {
            val parts = line.trim().split(' ')
            if (parts.size < 2) return null
            val method = parts[0].uppercase()
            if (method != "GET" && method != "POST") return null
            val path = parts[1].substringBefore('?').substringBefore('#')
            if (!path.startsWith("/")) return null
            return HttpRequestLine(method, path)
        }
    }
}

/**
 * Local Wi-Fi screen-share server. Listens on an ephemeral port while the user's sharing session is active, serves a
 * small self-contained viewer page and MJPEG stream under a random per-session token, and exchanges clipboard text. No
 * Android APIs here so the HTTP logic can be unit-tested on the JVM.
 */
internal class ScreenShareServer(
    private val onBrowserClipboard: (String) -> Unit,
    private val onViewersChanged: ((Int) -> Unit)? = null,
) : AutoCloseable {
    val token: String = newShareToken()

    private val running = AtomicBoolean(true)
    private val streamViewers = AtomicInteger(0)
    private val serverSocket =
        ServerSocket().apply {
            reuseAddress = true
            bind(InetSocketAddress(0))
        }
    val port: Int
        get() = serverSocket.localPort

    private val acceptThread =
        Thread(::acceptLoop, "minipad-share-http").apply {
            isDaemon = true
        }
    private val frameLock = ReentrantLock()
    private val frameChanged = frameLock.newCondition()
    private var latestFrame: ByteArray? = null
    private var frameVersion = 0L
    @Volatile private var latestTabletClipboard = ""

    fun start() {
        acceptThread.start()
    }

    fun publishFrame(jpeg: ByteArray) {
        frameLock.withLock {
            latestFrame = jpeg
            frameVersion++
            frameChanged.signalAll()
        }
    }

    fun publishTabletClipboard(text: String) {
        latestTabletClipboard = text
    }

    fun hasViewers(): Boolean = streamViewers.get() > 0

    private fun acceptLoop() {
        while (running.get()) {
            val client =
                try {
                    serverSocket.accept()
                } catch (_: Exception) {
                    if (!running.get()) return
                    continue
                }
            Thread({ handle(client) }, "minipad-share-client")
                .apply {
                    isDaemon = true
                }
                .start()
        }
    }

    private fun handle(client: Socket) {
        client.use { socket ->
            runCatching {
                socket.soTimeout = 8_000
                val input = BufferedInputStream(socket.getInputStream())
                val output = socket.getOutputStream()
                val (firstLine, headers) = readHead(input) ?: return
                val request = HttpRequestLine.parse(firstLine) ?: return
                if (!allowedViewerHost(headers["host"])) {
                    respond(output, 403, "text/plain; charset=utf-8", "Forbidden")
                    return
                }
                val base = "/t/$token/"
                when {
                    request.method == "GET" && request.path == base ->
                        respond(output, 200, "text/html; charset=utf-8", VIEWER_HTML)
                    request.method == "GET" && request.path == "${base}stream" -> stream(socket, input, output)
                    request.method == "GET" && request.path == "${base}clipboard" ->
                        respond(output, 200, "text/plain; charset=utf-8", latestTabletClipboard)
                    request.method == "POST" && request.path == "${base}clipboard" ->
                        readBrowserClipboard(input, output, headers)
                    else -> respond(output, 404, "text/plain; charset=utf-8", "Not found")
                }
            }
        }
    }

    private fun readBrowserClipboard(input: InputStream, output: java.io.OutputStream, headers: Map<String, String>) {
        val length = headers["content-length"]?.toIntOrNull()
        if (length == null || length < 0) {
            respond(output, 411, "text/plain; charset=utf-8", "Length required")
            return
        }
        if (length > MAX_CLIPBOARD_BYTES) {
            respond(output, 413, "text/plain; charset=utf-8", "Too large")
            return
        }
        val bytes = ByteArray(length)
        var read = 0
        while (read < length) {
            val n = input.read(bytes, read, length - read)
            if (n < 0) return
            read += n
        }
        onBrowserClipboard(String(bytes, Charsets.UTF_8))
        respond(output, 200, "text/plain; charset=utf-8", "ok")
    }

    private fun stream(socket: Socket, input: InputStream, output: java.io.OutputStream) {
        val count = streamViewers.incrementAndGet()
        if (count > MAX_STREAM_VIEWERS) {
            streamViewers.decrementAndGet()
            respond(output, 503, "text/plain; charset=utf-8", "Too many viewers")
            return
        }
        if (count == 1) onViewersChanged?.let { runCatching { it(count) } }
        try {
            // Short read timeout so a closed browser tab is noticed within one frame wait even if the screen is idle.
            socket.soTimeout = 1
            val head =
                "HTTP/1.1 200 OK\r\n" +
                    "Content-Type: multipart/x-mixed-replace; boundary=$MJPEG_BOUNDARY\r\n" +
                    "Cache-Control: no-store, no-cache, must-revalidate\r\n" +
                    "Pragma: no-cache\r\n" +
                    "Connection: close\r\n\r\n"
            output.write(head.toByteArray(Charsets.US_ASCII))
            output.flush()
            // Start after whatever frame the last viewer left behind: a new viewer only sees frames captured for it.
            var version = frameLock.withLock { frameVersion }
            while (running.get()) {
                val next = awaitFrame(version)
                if (next == null) {
                    if (viewerClosed(input)) break
                    continue
                }
                version = next.first
                val bytes = next.second
                val part =
                    "--$MJPEG_BOUNDARY\r\n" + "Content-Type: image/jpeg\r\n" + "Content-Length: ${bytes.size}\r\n\r\n"
                output.write(part.toByteArray(Charsets.US_ASCII))
                output.write(bytes)
                output.write("\r\n".toByteArray(Charsets.US_ASCII))
                output.flush()
            }
        } catch (_: Exception) {
            // The viewer closed the tab or the session ended.
        } finally {
            val left = streamViewers.decrementAndGet()
            if (left == 0) {
                frameLock.withLock { latestFrame = null }
                onViewersChanged?.let { runCatching { it(0) } }
            }
        }
    }

    /** True once the browser closed its end: a timed-out read means still connected, EOF/error means gone. */
    private fun viewerClosed(input: InputStream): Boolean =
        try {
            input.read() < 0
        } catch (_: java.net.SocketTimeoutException) {
            false
        } catch (_: Exception) {
            true
        }

    private fun awaitFrame(afterVersion: Long): Pair<Long, ByteArray>? {
        frameLock.withLock {
            if (running.get() && frameVersion <= afterVersion) {
                try {
                    frameChanged.await(WAIT_FOR_FRAME_MS, TimeUnit.MILLISECONDS)
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                    return null
                }
            }
            val frame = latestFrame ?: return null
            return if (frameVersion > afterVersion && running.get()) frameVersion to frame else null
        }
    }

    private fun readHead(input: InputStream): Pair<String, Map<String, String>>? {
        val buf = ByteArrayOutputStream()
        val end = byteArrayOf('\r'.code.toByte(), '\n'.code.toByte(), '\r'.code.toByte(), '\n'.code.toByte())
        var matched = 0
        while (buf.size() < MAX_REQUEST_HEAD_BYTES) {
            val value = input.read()
            if (value < 0) return null
            buf.write(value)
            val b = value.toByte()
            if (b == end[matched]) {
                matched++
                if (matched == end.size) break
            } else {
                matched = if (b == end[0]) 1 else 0
            }
        }
        if (buf.size() >= MAX_REQUEST_HEAD_BYTES) return null
        val lines = buf.toString("UTF-8").split("\r\n")
        val first = lines.firstOrNull() ?: return null
        val headers = LinkedHashMap<String, String>()
        for (line in lines.drop(1)) {
            val colon = line.indexOf(':')
            if (colon <= 0) continue
            headers[line.substring(0, colon).trim().lowercase()] = line.substring(colon + 1).trim()
        }
        return first to headers
    }

    private fun respond(output: java.io.OutputStream, code: Int, type: String, body: String) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        val head =
            "HTTP/1.1 $code ${statusText(code)}\r\n" +
                "Content-Type: $type\r\n" +
                "Content-Length: ${bytes.size}\r\n" +
                "Cache-Control: no-store\r\n" +
                "X-Content-Type-Options: nosniff\r\n" +
                "Referrer-Policy: no-referrer\r\n" +
                "Connection: close\r\n\r\n"
        output.write(head.toByteArray(Charsets.US_ASCII))
        output.write(bytes)
        output.flush()
    }

    private fun statusText(code: Int) =
        when (code) {
            200 -> "OK"
            403 -> "Forbidden"
            404 -> "Not Found"
            411 -> "Length Required"
            413 -> "Payload Too Large"
            503 -> "Service Unavailable"
            else -> "Error"
        }

    override fun close() {
        if (!running.compareAndSet(true, false)) return
        runCatching { serverSocket.close() }
        frameLock.withLock { frameChanged.signalAll() }
    }
}

/** Self-contained browser viewer page, served only on the local network. No external assets or scripts. */
private val VIEWER_HTML =
    """
    <!doctype html>
    <html lang="en">
    <head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Nexora Launcher Screen Share</title>
    <style>
      :root { color-scheme: dark; }
      * { box-sizing: border-box; }
      body { margin: 0; padding: 24px; background: #0d1016; color: #f4f6fa;
             font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; }
      main { max-width: 920px; margin: 0 auto; }
      header { display: flex; align-items: center; justify-content: space-between; gap: 16px; margin-bottom: 16px; }
      h1 { font-size: 20px; font-weight: 600; margin: 0; letter-spacing: -0.01em; }
      #status { color: #9aa4b2; font-size: 13px; }
      .card { background: #171b23; border: 1px solid #2a3140; border-radius: 20px; padding: 12px;
              box-shadow: 0 18px 50px rgba(0, 0, 0, 0.35); }
      .screen { display: block; width: 100%; height: auto; border-radius: 14px; background: #05070a; }
      .panel { margin-top: 16px; padding: 18px; background: #171b23; border: 1px solid #2a3140;
               border-radius: 20px; }
      label { display: block; font-size: 14px; font-weight: 600; margin-bottom: 10px; }
      textarea { width: 100%; min-height: 92px; resize: vertical; border-radius: 12px; border: 1px solid #343c4c;
                 background: #0f131a; color: #f4f6fa; padding: 12px; font: 15px/1.4 inherit; outline: none; }
      textarea:focus { border-color: #0a84ff; }
      .actions { display: flex; flex-wrap: wrap; gap: 10px; margin-top: 12px; }
      button { border: 0; border-radius: 999px; padding: 10px 18px; font: 600 14px inherit; cursor: pointer;
               background: #0a84ff; color: white; }
      button.secondary { background: #2a3140; color: #f4f6fa; }
      .hint { margin: 12px 0 0; color: #9aa4b2; font-size: 13px; line-height: 1.5; }
    </style>
    </head>
    <body>
    <main>
      <header>
        <h1>Nexora Launcher Screen Share</h1>
        <span id="status">Connecting...</span>
      </header>
      <div class="card">
        <img id="screen" class="screen" src="stream" alt="Live Nexora Launcher screen">
      </div>
      <div class="panel">
        <label for="clip">Clipboard between this browser and the tablet</label>
        <textarea id="clip" placeholder="Type or paste text here, then send it to the tablet."></textarea>
        <div class="actions">
          <button onclick="sendClip()">Send to tablet</button>
          <button class="secondary" onclick="fetchClip()">Load from tablet</button>
        </div>
        <p class="hint">Local Wi-Fi only. Keep this page open while Nexora Launcher Screen Share is running.
        Anyone with this link on the same network can view the screen and exchange clipboard text.
        Traffic is unencrypted, so use a Wi-Fi network you trust.</p>
      </div>
    </main>
    <script>
      var statusEl = document.getElementById('status');
      var clipEl = document.getElementById('clip');
      function say(text) { statusEl.textContent = text; }
      function sendClip() {
        fetch('clipboard', {
          method: 'POST',
          headers: { 'Content-Type': 'text/plain;charset=utf-8' },
          body: clipEl.value
        }).then(function (r) {
          say(r.ok ? 'Clipboard sent to tablet' : 'Could not send clipboard');
        }).catch(function () { say('Connection lost'); });
      }
      function fetchClip() {
        fetch('clipboard', { cache: 'no-store' }).then(function (r) {
          if (!r.ok) throw new Error('bad response');
          return r.text();
        }).then(function (text) {
          if (!text) { say('No clipboard sent from tablet yet'); return; }
          clipEl.value = text;
          say('Loaded clipboard from tablet');
        }).catch(function () { say('Could not read tablet clipboard'); });
      }
      var screenEl = document.getElementById('screen');
      screenEl.addEventListener('load', function () { say('Live'); });
      screenEl.addEventListener('error', function () { say('Stream ended'); });
    </script>
    </body>
    </html>
    """
        .trimIndent()
