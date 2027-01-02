package dev.vulcanlauncher.share

import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.Socket
import java.net.URL
import java.util.Collections
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenShareServerTest {
    @Test
    fun requestLineAcceptsOnlyGetAndPostPaths() {
        assertEquals(HttpRequestLine("GET", "/t/abc/"), HttpRequestLine.parse("GET /t/abc/?x=1 HTTP/1.1"))
        assertEquals(HttpRequestLine("POST", "/t/abc/clipboard"), HttpRequestLine.parse("post /t/abc/clipboard"))
        assertNull(HttpRequestLine.parse("DELETE /t/abc/"))
        assertNull(HttpRequestLine.parse("GET"))
        assertNull(HttpRequestLine.parse("GET relative/path"))
        assertNull(HttpRequestLine.parse(""))
    }

    @Test
    fun tokensAreRandomUrlSafeSessionValues() {
        val a = newShareToken()
        val b = newShareToken()
        assertEquals(22, a.length)
        assertTrue(a.matches(Regex("[A-Za-z0-9_-]+")))
        assertFalse(a == b)
    }

    @Test
    fun shareUrlUsesLocalTokenPath() {
        assertEquals("http://192.168.1.20:8080/t/abc_DEF-123/", shareUrl("192.168.1.20", 8080, "abc_DEF-123"))
    }

    @Test
    fun hostHeaderAllowsOnlyIpLiteralsAndLocalhost() {
        assertTrue(allowedViewerHost("192.168.1.20:8080"))
        assertTrue(allowedViewerHost("127.0.0.1:4567"))
        assertTrue(allowedViewerHost("10.0.0.2"))
        assertTrue(allowedViewerHost("LOCALHOST:8080"))
        assertFalse(allowedViewerHost(null))
        assertFalse(allowedViewerHost(""))
        assertFalse(allowedViewerHost("evil.example:8080"))
        assertFalse(allowedViewerHost("192.168.1.20.evil.example"))
        assertFalse(allowedViewerHost("192.168.1.20:0"))
        assertFalse(allowedViewerHost("192.168.1.300:8080"))
        assertFalse(allowedViewerHost("192.168.1.20:http"))
    }

    @Test
    fun rejectsForeignHostHeader() {
        val server = ScreenShareServer(onBrowserClipboard = {})
        server.start()
        try {
            Socket("127.0.0.1", server.port).use { socket ->
                socket.soTimeout = 2000
                socket
                    .getOutputStream()
                    .write(
                        "GET /t/${server.token}/ HTTP/1.1\r\nHost: rebind.example\r\nConnection: close\r\n\r\n"
                            .toByteArray(Charsets.US_ASCII),
                    )
                socket.getOutputStream().flush()
                val response = socket.getInputStream().bufferedReader(Charsets.UTF_8).readText()
                assertTrue(response.startsWith("HTTP/1.1 403 Forbidden"))
                assertFalse(response.contains("Nexora Launcher Screen Share"))
            }
        } finally {
            server.close()
        }
    }

    @Test
    fun servesViewerAndClipboardOnlyUnderSessionToken() {
        val received = Collections.synchronizedList(ArrayList<String>())
        val server = ScreenShareServer(onBrowserClipboard = { received += it })
        server.start()
        try {
            val base = "http://127.0.0.1:${server.port}"
            val session = "$base/t/${server.token}"

            val viewer = get("$session/")
            assertEquals(200, viewer.first)
            assertTrue(viewer.second.contains("Nexora Launcher Screen Share"))
            assertTrue(viewer.second.contains("src=\"stream\""))

            assertEquals(404, get("$base/").first)
            assertEquals(404, get("$base/t/wrong/").first)
            assertEquals(404, get("$session/clipboard/extra").first)

            val post = post("$session/clipboard", "hello from browser ✓".toByteArray(Charsets.UTF_8))
            assertEquals(200, post)
            assertEquals(listOf("hello from browser ✓"), received.toList())

            server.publishTabletClipboard("from tablet")
            val clip = get("$session/clipboard")
            assertEquals(200, clip.first)
            assertEquals("from tablet", clip.second)

            val before = received.size
            val tooBig = post("$session/clipboard", ByteArray(MAX_CLIPBOARD_BYTES + 1))
            assertEquals(413, tooBig)
            assertEquals(before, received.size)
        } finally {
            server.close()
        }
    }

    @Test
    fun newViewerDoesNotReceiveAStaleFrame() {
        val server = ScreenShareServer(onBrowserClipboard = {})
        server.start()
        try {
            server.publishFrame(byteArrayOf(1, 2, 3, 4))
            Socket("127.0.0.1", server.port).use { socket ->
                socket.soTimeout = 250
                val output = "GET /t/${server.token}/stream HTTP/1.1\r\nHost: 127.0.0.1\r\nConnection: close\r\n\r\n"
                socket.getOutputStream().write(output.toByteArray(Charsets.US_ASCII))
                socket.getOutputStream().flush()
                val input = socket.getInputStream()
                val headerText = StringBuilder()
                while (!headerText.contains("\r\n\r\n")) headerText.append(input.read().toChar())
                assertTrue(headerText.contains("multipart/x-mixed-replace"))
                var timedOut = false
                try {
                    input.read()
                } catch (_: java.net.SocketTimeoutException) {
                    timedOut = true
                }
                assertTrue("Stale frame was sent before a fresh capture", timedOut)

                val fresh = byteArrayOf(5, 6, 7, 8)
                server.publishFrame(fresh)
                socket.soTimeout = 2000
                val received = ByteArrayOutputStream()
                while (!received.toString("ISO-8859-1").contains("Content-Length: ${fresh.size}")) {
                    val b = input.read()
                    if (b < 0) break
                    received.write(b)
                }
                socket.close()
            }
        } finally {
            server.close()
        }
    }

    @Test
    fun streamRegistersAndReleasesBrowserViewer() {
        val counts = Collections.synchronizedList(ArrayList<Int>())
        val server = ScreenShareServer(onBrowserClipboard = {}, onViewersChanged = { counts += it })
        server.start()
        try {
            val socket = Socket("127.0.0.1", server.port)
            socket.use { s ->
                val request =
                    "GET /t/${server.token}/stream HTTP/1.1\r\n" + "Host: 127.0.0.1\r\n" + "Connection: close\r\n\r\n"
                s.getOutputStream().write(request.toByteArray(Charsets.US_ASCII))
                s.getOutputStream().flush()
                assertTrue(waitUntil { server.hasViewers() })
                server.publishFrame(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte()))
                s.soTimeout = 3000
                val buffer = ByteArray(512)
                val out = ByteArrayOutputStream()
                val input = s.getInputStream()
                while (!out.toString("UTF-8").contains("--minipadframe")) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    out.write(buffer, 0, n)
                }
                val response = out.toString("UTF-8")
                assertTrue(response.startsWith("HTTP/1.1 200 OK"))
                assertTrue(response.contains("multipart/x-mixed-replace; boundary=minipadframe"))
                assertTrue(response.contains("Content-Type: image/jpeg"))
            }
            assertTrue(waitUntil { counts.contains(0) && !server.hasViewers() })
            assertEquals(listOf(1, 0), counts.toList())
        } finally {
            server.close()
        }
    }

    private fun get(url: String): Pair<Int, String> {
        val c = URL(url).openConnection() as HttpURLConnection
        return try {
            c.connectTimeout = 2000
            c.readTimeout = 2000
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            code to body
        } finally {
            c.disconnect()
        }
    }

    private fun post(url: String, body: ByteArray): Int {
        val c = URL(url).openConnection() as HttpURLConnection
        return try {
            c.connectTimeout = 2000
            c.readTimeout = 2000
            c.requestMethod = "POST"
            c.doOutput = true
            c.setRequestProperty("Content-Type", "text/plain; charset=utf-8")
            c.setFixedLengthStreamingMode(body.size)
            c.outputStream.use { it.write(body) }
            val code = c.responseCode
            (if (code in 200..299) c.inputStream else c.errorStream)?.use { it.readBytes() }
            code
        } finally {
            c.disconnect()
        }
    }

    private fun waitUntil(condition: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + 3_000
        while (System.currentTimeMillis() < deadline) {
            if (condition()) return true
            Thread.sleep(10)
        }
        return condition()
    }
}
