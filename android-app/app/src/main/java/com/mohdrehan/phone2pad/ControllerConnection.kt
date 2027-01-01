package com.mohdrehan.phone2pad

import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.net.ConnectException
import java.net.InetSocketAddress
import java.net.NoRouteToHostException
import java.net.Socket
import java.net.SocketTimeoutException
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.LinkedBlockingDeque
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

const val PHONE2PAD_PORT = 45820
private const val MAX_FRAME = 4096
private const val VERSION = 1
private class SlotsFullException : Exception()

data class ConnectionConfig(val host: String, val port: Int, val token: String) {
    fun isValid() = isLocalIpv4(host) && port in 1..65535 && token.matches(Regex("[0-9a-f]{32}"))
    companion object {
        private fun isLocalIpv4(address: String): Boolean {
            val fields = address.split('.')
            if (fields.size != 4 || fields.any { !it.matches(Regex("0|[1-9][0-9]{0,2}")) }) return false
            val octets = fields.map { it.toInt() }
            if (octets.any { it !in 0..255 }) return false
            return address == "127.0.0.1" || octets[0] == 10 ||
                (octets[0] == 172 && octets[1] in 16..31) ||
                (octets[0] == 192 && octets[1] == 168) ||
                (octets[0] == 169 && octets[1] == 254)
        }

        fun parsePairingText(text: String): ConnectionConfig? {
            val parts = text.trim().split('|')
            if (parts.size != 4 || parts[0] != "P2P1") return null
            val address = parts[1]
            if (!parts[2].matches(Regex("[1-9][0-9]{0,4}"))) return null
            val config = ConnectionConfig(address,parts[2].toIntOrNull() ?: 0,parts[3])
            return config.takeIf { it.isValid() }
        }
    }
}

data class InputSnapshot(
    val buttons: Set<ControllerButton> = emptySet(),
    val lx: Float = 0f, val ly: Float = 0f, val rx: Float = 0f, val ry: Float = 0f,
    val lt: Float = 0f, val rt: Float = 0f,
    val tiltX: Float = 0f, val tiltY: Float = 0f
)

internal fun InputSnapshot.hasContinuousInput(): Boolean =
    abs(lx) > 0.01f || abs(ly) > 0.01f || abs(rx) > 0.01f || abs(ry) > 0.01f ||
        lt > 0.01f || rt > 0.01f || abs(tiltX) > 0.01f || abs(tiltY) > 0.01f

internal fun InputSnapshot.requiresPromptFrame(previous: InputSnapshot): Boolean =
    previous.buttons != buttons || previous.hasContinuousInput() != hasContinuousInput()

internal object Wire {
    fun hex(bytes: ByteArray) = bytes.joinToString("") { "%02x".format(it.toInt() and 255) }
    fun nonce() = hex(ByteArray(16).also { SecureRandom().nextBytes(it) })
    fun sign(body: String, token: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(token.toByteArray(Charsets.US_ASCII), "HmacSHA256"))
        return hex(mac.doFinal(body.toByteArray(Charsets.UTF_8)))
    }

    fun encode(obj: JSONObject, token: String): ByteArray {
        val body = obj.toString()
        val data = (JSONObject().put("body", body).put("mac", sign(body, token)).toString() + "\n")
            .toByteArray(Charsets.UTF_8)
        require(data.size <= MAX_FRAME)
        return data
    }

    fun decode(line: String, token: String): JSONObject {
        val envelope = JSONObject(line)
        val body = envelope.getString("body")
        val signature = envelope.getString("mac")
        require(MessageDigest.isEqual(sign(body, token).toByteArray(), signature.toByteArray()))
        return JSONObject(body)
    }

    fun readLine(input: BufferedInputStream): String {
        val out = ByteArrayOutputStream()
        while (out.size() < MAX_FRAME) {
            val value = input.read()
            if (value == -1) throw EOFException()
            if (value == 10) return out.toString("UTF-8")
            out.write(value)
        }
        error("Frame too large")
    }
}

class ControllerClient(
    private val config: ConnectionConfig,
    private val controller: ControllerType,
    private val onStatus: (String) -> Unit
) : AutoCloseable {
    private val running = AtomicBoolean(false)
    private val connected = AtomicBoolean(false)
    private val latest = AtomicReference(InputSnapshot())
    private val queue = LinkedBlockingDeque<InputSnapshot>(128)
    private val socket = AtomicReference<Socket?>(null)
    private val main = Handler(Looper.getMainLooper())
    private var worker: Thread? = null

    private fun status(text: String) {
        main.post { if (running.get()) onStatus(text) }
    }

    fun publish(state: InputSnapshot) {
        val previous = latest.getAndSet(state)
        if (previous != state && connected.get() && state.requiresPromptFrame(previous)) {
            if (!queue.offerLast(state)) {
                queue.clear()
                queue.offerLast(state)
            }
        }
    }

    fun start() {
        if (!config.isValid() || !running.compareAndSet(false, true)) return
        worker = Thread({ runLoop() }, "phone2pad-connection").apply { isDaemon = true; start() }
    }

    private fun runLoop() {
        status("Connecting…")
        while (running.get()) {
            var stage = "connect"
            try {
                Socket().use { conn ->
                    socket.set(conn)
                    if (!running.get()) return
                    conn.tcpNoDelay = true
                    conn.connect(InetSocketAddress(config.host, config.port), 4000)
                    stage = "pair"
                    conn.soTimeout = 4000
                    conn.keepAlive = true
                    val input = BufferedInputStream(conn.getInputStream())
                    val output = conn.getOutputStream()
                    val challenge = JSONObject(Wire.readLine(input))
                    val session = challenge.getString("nonce")
                    require(challenge.getString("type") == "challenge" && challenge.getInt("v") == VERSION)
                    require(session.matches(Regex("[0-9a-f]{32}")))
                    val clientNonce = Wire.nonce()
                    output.write(Wire.encode(JSONObject().put("type", "hello").put("v", VERSION)
                        .put("session", session).put("clientNonce", clientNonce), config.token))
                    output.flush()
                    val welcome = Wire.decode(Wire.readLine(input), config.token)
                    require(welcome.getInt("v") == VERSION &&
                        welcome.getString("session") == session && welcome.getString("clientNonce") == clientNonce)
                    // The rejection is HMAC-verified and bound to this handshake.
                    if (welcome.optString("type") == "reject" && welcome.optString("reason") == "slots_full")
                        throw SlotsFullException()
                    require(welcome.getString("type") == "welcome")
                    val slot = welcome.getInt("slot")
                    require(slot in 1..4)
                    stage = "stream"
                    conn.soTimeout = 2500
                    queue.clear()
                    connected.set(true)
                    status("Connected • Player $slot")
                    var seq = 0L
                    var lastStatus = 0L
                    while (running.get()) {
                        // Preserve button/active-input transitions, but coalesce continuous movement
                        // to the newest position so slow acknowledgements cannot build joystick lag.
                        val waitMillis = if (latest.get().hasContinuousInput()) 16L else 33L
                        val state = queue.pollFirst(waitMillis, TimeUnit.MILLISECONDS) ?: latest.get()
                        val body = JSONObject().put("type", "state").put("v", VERSION)
                            .put("session", session).put("seq", seq).put("controller", controller.name)
                            .put("buttons", JSONArray(state.buttons.map { it.name }.sorted()))
                            .put("lx", state.lx.toDouble()).put("ly", state.ly.toDouble())
                            .put("rx", state.rx.toDouble()).put("ry", state.ry.toDouble())
                            .put("lt", state.lt.toDouble()).put("rt", state.rt.toDouble())
                            .put("tiltX", state.tiltX.toDouble()).put("tiltY", state.tiltY.toDouble())
                        val started = System.nanoTime()
                        output.write(Wire.encode(body, config.token))
                        output.flush()
                        val ack = Wire.decode(Wire.readLine(input), config.token)
                        require(ack.getString("type") == "ack" && ack.getInt("v") == VERSION &&
                            ack.getString("session") == session && ack.getLong("seq") == seq)
                        val now = System.nanoTime()
                        if (now - lastStatus >= 1_000_000_000) {
                            status("Player $slot • RTT ${(now-started)/1_000_000} ms")
                            lastStatus = now
                        }
                        seq++
                    }
                }
            } catch (_: InterruptedException) {
                return
            } catch (error: Exception) {
                val message = when (stage) {
                    "connect" -> when {
                        config.host == "127.0.0.1" -> "USB relay unavailable • check cable and receiver"
                        error is ConnectException -> "PC refused connection • check receiver/IP"
                        error is NoRouteToHostException -> "No route to PC • check Wi-Fi/IP"
                        error is SocketTimeoutException -> "PC not responding • check Wi-Fi/IP/firewall"
                        else -> "Cannot reach PC • check Wi-Fi/IP"
                    }
                    "pair" -> when (error) {
                        is SlotsFullException -> "All player slots occupied • retrying"
                        is SocketTimeoutException -> "PC reached, pairing timed out • retrying"
                        else -> "Pairing rejected • scan the current PC QR"
                    }
                    else -> "Connection interrupted • retrying"
                }
                status(message)
            } finally {
                connected.set(false)
                socket.set(null)
                queue.clear()
            }
            if (running.get()) {
                try { Thread.sleep(1800) } catch (_: InterruptedException) { return }
            }
        }
    }

    override fun close() {
        running.set(false)
        connected.set(false)
        queue.clear()
        try { socket.getAndSet(null)?.close() } catch (_: Exception) {}
        worker?.interrupt()
    }
}

