package dev.claralivia.launcher.obd

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import java.io.Closeable
import java.io.IOException
import java.util.UUID

/** A line to an ELM327 adapter: one command in, one answer out. */
interface ElmTransport : Closeable {
    val name: String

    @Throws(IOException::class)
    fun open()

    @Throws(IOException::class)
    fun request(command: String): String
}

@SuppressLint("MissingPermission")
class BluetoothElmTransport(private val device: BluetoothDevice) : ElmTransport {
    @Volatile private var socket: BluetoothSocket? = null

    override val name: String get() = device.name ?: device.address

    override fun open() {
        BluetoothAdapter.getDefaultAdapter()?.cancelDiscovery()
        // Some head units cannot pair with these adapters, so an unbonded device uses the insecure serial link.
        val link = if (device.bondState == BluetoothDevice.BOND_BONDED) {
            device.createRfcommSocketToServiceRecord(SERIAL_PORT_PROFILE)
        } else {
            device.createInsecureRfcommSocketToServiceRecord(SERIAL_PORT_PROFILE)
        }
        socket = link
        link.connect()
    }

    override fun request(command: String): String {
        val link = socket ?: throw IOException("link is closed")
        link.outputStream.apply {
            write("$command\r".toByteArray())
            flush()
        }
        val input = link.inputStream
        val answer = StringBuilder()
        val deadline = System.currentTimeMillis() + ANSWER_TIMEOUT_MS
        while (System.currentTimeMillis() < deadline) {
            if (input.available() == 0) {
                Thread.sleep(POLL_MS)
                continue
            }
            val next = input.read()
            if (next < 0 || next.toChar() == PROMPT) break
            answer.append(next.toChar())
        }
        return answer.toString()
    }

    override fun close() {
        try {
            socket?.close()
        } catch (_: IOException) {
            // Already closed.
        }
        socket = null
    }

    private companion object {
        val SERIAL_PORT_PROFILE: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
        const val ANSWER_TIMEOUT_MS = 4_000L
        const val POLL_MS = 15L
        const val PROMPT = '>'
    }
}

/** A pretend car, used by debug builds to work on the screens away from the vehicle. */
class SimulatedElmTransport : ElmTransport {
    private var openedAt = 0L

    override val name: String = "simulador"

    override fun open() {
        openedAt = System.currentTimeMillis()
    }

    override fun request(command: String): String {
        Thread.sleep(40)
        val wave = Math.sin((System.currentTimeMillis() - openedAt) / 2500.0)
        val rpm = ((2100 + 700 * wave) * 4).toInt()
        return when {
            command == "ATZ" -> "ELM327 v1.5"
            command == "ATRV" -> "13.9V"
            command.startsWith("AT") -> "OK"
            command == "0100" -> "41 00 BE 3F A8 13"
            command == "010C" -> "41 0C %02X %02X".format(rpm / 256, rpm % 256)
            command == "010D" -> "41 0D %02X".format((58 + 16 * wave).toInt())
            command == "0105" -> "41 05 82"
            command == "0110" -> "41 10 03 20"
            command == "0111" -> "41 11 40"
            command == "0101" -> "41 01 00 00 00 00"
            command == "03" -> "43 00"
            else -> "NO DATA"
        }
    }

    override fun close() = Unit
}
