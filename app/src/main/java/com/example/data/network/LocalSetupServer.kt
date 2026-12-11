package com.example.data.network

import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import kotlin.concurrent.thread

/**
 * Minimal local HTTP server for entering provider credentials from a phone
 * browser (shown as QR code on TV). Listens only on the LAN address.
 */
class LocalSetupServer(
    private val port: Int = 8899,
    private val onSubmit: (Map<String, String>) -> Unit
) {
    @Volatile
    private var running = false
    private var socket: ServerSocket? = null

    val url: String?
        get() = localIpv4Address()?.let { "http://$it:$port/" }

    fun start() {
        if (running) return
        running = true
        thread(isDaemon = true, name = "local-setup-server") {
            runCatching {
                val server = ServerSocket(port)
                socket = server
                while (running) {
                    val client = runCatching { server.accept() }.getOrNull() ?: break
                    thread(isDaemon = true) { handle(client) }
                }
            }
        }
    }

    fun stop() {
        running = false
        runCatching { socket?.close() }
    }

    private fun handle(client: Socket) {
        client.use { sock ->
            val reader = sock.getInputStream().bufferedReader()
            val requestLine = reader.readLine().orEmpty()
            val parts = requestLine.split(" ")
            val method = parts.getOrNull(0).orEmpty()
            val path = parts.getOrNull(1).orEmpty()
            val headers = mutableMapOf<String, String>()
            while (true) {
                val line = reader.readLine() ?: break
                if (line.isBlank()) break
                val idx = line.indexOf(':')
                if (idx > 0) headers[line.substring(0, idx).trim().lowercase()] = line.substring(idx + 1).trim()
            }
            val length = headers["content-length"]?.toIntOrNull() ?: 0
            val body = if (length > 0) {
                val chars = CharArray(length)
                var readTotal = 0
                while (readTotal < length) {
                    val read = reader.read(chars, readTotal, length - readTotal)
                    if (read < 0) break
                    readTotal += read
                }
                String(chars, 0, readTotal)
            } else {
                ""
            }

            val (code, html) = when {
                method == "GET" -> 200 to formHtml()
                method == "POST" && path.startsWith("/setup") -> {
                    onSubmit(parseForm(body))
                    200 to successHtml()
                }
                else -> 404 to "Not found"
            }
            val bytes = html.toByteArray(Charsets.UTF_8)
            val reason = if (code == 200) "OK" else "Not Found"
            val out = sock.getOutputStream()
            val header = "HTTP/1.1 $code $reason\r\nContent-Type: text/html; charset=utf-8\r\n" +
                "Content-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
            out.write(header.toByteArray(Charsets.UTF_8))
            out.write(bytes)
            out.flush()
        }
    }

    private fun parseForm(body: String): Map<String, String> =
        body.split("&").mapNotNull { part ->
            val idx = part.indexOf('=')
            if (idx <= 0) null else {
                URLDecoder.decode(part.substring(0, idx), "UTF-8") to
                    URLDecoder.decode(part.substring(idx + 1), "UTF-8")
            }
        }.toMap()

    private fun formHtml(): String = """
        <!doctype html>
        <html><head><meta charset="utf-8"><title>HomeTV Einrichtung</title>
        <style>body{font-family:sans-serif;background:#0b1226;color:#fff;padding:24px;max-width:480px;margin:auto}
        label{display:block;margin-top:14px}input,select{width:100%;padding:10px;margin-top:4px;border-radius:8px;border:1px solid #335;background:#131c38;color:#fff;box-sizing:border-box}
        button{margin-top:20px;padding:12px 20px;border-radius:8px;border:0;background:#1663ff;color:#fff;font-size:16px;width:100%}</style></head>
        <body><h1>HomeTV Einrichtung</h1>
        <p>Diese Seite ist nur in deinem lokalen Netzwerk erreichbar. Nach dem Absenden startet der Import auf dem Fernseher.</p>
        <form method="post" action="/setup">
        <label>Anbietername<input name="name" required value="Mein IPTV"></label>
        <label>Typ<select name="type"><option value="m3u">M3U-URL</option><option value="xtream">Xtream Codes</option><option value="stalker">Stalker Portal</option></select></label>
        <label>URL / Server<input name="url" required placeholder="http://..."></label>
        <label>Benutzername (Xtream)<input name="username"></label>
        <label>Passwort (Xtream)<input name="password" type="password"></label>
        <label>MAC-Adresse (Stalker)<input name="mac" placeholder="00:1A:79:XX:XX:XX"></label>
        <label>XMLTV EPG-URL (optional)<input name="epg"></label>
        <button type="submit">Importieren</button>
        </form></body></html>
    """.trimIndent()

    private fun successHtml(): String = """
        <!doctype html><html><head><meta charset="utf-8"><title>HomeTV</title>
        <style>body{font-family:sans-serif;background:#0b1226;color:#fff;padding:24px;text-align:center}</style></head>
        <body><h1>Fertig!</h1><p>Der Import läuft jetzt auf dem Fernseher. Dieses Fenster kannst du schließen.</p></body></html>
    """.trimIndent()

    companion object {
        fun localIpv4Address(): String? {
            return runCatching {
                val interfaces = NetworkInterface.getNetworkInterfaces()
                for (iface in interfaces) {
                    if (!iface.isUp || iface.isLoopback || iface.isVirtual) continue
                    val name = iface.name.lowercase()
                    if (!(name.startsWith("wlan") || name.startsWith("eth") || name.startsWith("ap"))) continue
                    for (addr in iface.inetAddresses) {
                        if (addr is Inet4Address && !addr.isLoopbackAddress) {
                            return@runCatching addr.hostAddress
                        }
                    }
                }
                null
            }.getOrNull()
        }
    }
}
