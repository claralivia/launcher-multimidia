package dev.claralivia.launcher.obd

import dev.claralivia.launcher.core.Logger
import java.io.IOException

/**
 * Polls the car on its own thread and reconnects by itself when the link drops (engine off, adapter unplugged).
 * Slow-changing values are read less often than speed and RPM, and parameters the car does not support are dropped.
 */
class ObdClient(
    private val transport: ElmTransport,
    private val listener: Listener,
) {
    interface Listener {
        fun onState(state: ConnectionState)
        fun onReading(reading: ObdReading)
    }

    @Volatile private var running = false
    @Volatile private var codesRequest: ((List<String>?) -> Unit)? = null
    private var worker: Thread? = null

    private var hasMassAirFlow = true
    private var hasManifoldPressure = true
    private var hasThrottle = true

    val adapterName: String get() = transport.name

    fun start() {
        running = true
        worker = Thread(::run, "obd-client").also { it.start() }
    }

    fun stop() {
        running = false
        transport.close()
        worker?.interrupt()
        worker = null
    }

    /** Asks for the stored trouble codes; [callback] gets null when they cannot be read. */
    fun readTroubleCodes(callback: (List<String>?) -> Unit) {
        codesRequest = callback
    }

    private fun run() {
        var backoff = FIRST_RETRY_MS
        while (running) {
            try {
                listener.onState(ConnectionState.CONNECTING)
                transport.open()
                initializeAdapter()
                backoff = FIRST_RETRY_MS
                poll()
            } catch (_: InterruptedException) {
                return
            } catch (e: IOException) {
                if (!running) return
                Logger.warn("adapter unreachable: ${e.message}")
                answerCodesRequest(null)
                listener.onState(ConnectionState.ADAPTER_UNREACHABLE)
                listener.onReading(ObdReading())
            } finally {
                transport.close()
            }
            if (!running) return
            try {
                Thread.sleep(backoff)
            } catch (_: InterruptedException) {
                return
            }
            backoff = (backoff * 2).coerceAtMost(MAX_RETRY_MS)
        }
    }

    private fun initializeAdapter() {
        var answered = false
        for (command in INIT_COMMANDS) {
            val answer = transport.request(command).uppercase()
            answered = answered || "ELM" in answer || "OK" in answer
            Thread.sleep(100)
        }
        if (!answered) throw IOException("adapter did not answer")
    }

    private fun poll() {
        while (running) {
            waitForCar()
            readWhileCarAnswers()
        }
    }

    /** With the ignition off the engine computer is silent, so it is probed without hurry. */
    private fun waitForCar() {
        listener.onState(ConnectionState.WAITING_FOR_CAR)
        listener.onReading(ObdReading())
        while (running && query("0100", 4) == null && query("010C", 2) == null) Thread.sleep(PROBE_MS)
        if (running) listener.onState(ConnectionState.CONNECTED)
    }

    private fun readWhileCarAnswers() {
        var reading = ObdReading()
        var lastAnswer = System.currentTimeMillis()
        var cycle = 0
        while (running) {
            val speed = query("010D", 1)?.get(0)
            val rpm = query("010C", 2)?.let { (it[0] * 256 + it[1]) / 4 }
            reading = reading.copy(speedKmh = speed, rpm = rpm)

            val now = System.currentTimeMillis()
            if (speed != null || rpm != null) lastAnswer = now
            else if (now - lastAnswer > SILENCE_LIMIT_MS) return

            if (cycle % SLOW_EVERY == 0) reading = readSlowValues(reading)
            if (cycle % CHECK_ENGINE_EVERY == 0) {
                query("0101", 1)?.let { reading = reading.copy(checkEngine = it[0] and 0x80 != 0) }
            }
            if (codesRequest != null) answerCodesRequest(ElmParser.troubleCodes(transport.request("03")))

            cycle++
            listener.onReading(reading)
            Thread.sleep(CYCLE_MS)
        }
    }

    private fun readSlowValues(reading: ObdReading): ObdReading {
        var throttle = reading.throttlePercent
        if (hasThrottle) {
            throttle = query("0111", 1)?.let { it[0] * 100 / 255 }
            hasThrottle = throttle != null
        }
        return reading.copy(
            coolantC = query("0105", 1)?.let { it[0] - 40 },
            volts = ElmParser.voltage(transport.request("ATRV")),
            fuelLitersPerHour = fuelFlow(reading.rpm),
            throttlePercent = throttle,
        )
    }

    /** Prefers the MAF sensor; small engines often lack it, so manifold pressure is the fallback. */
    private fun fuelFlow(rpm: Int?): Double? {
        if (hasMassAirFlow) {
            val flow = query("0110", 2)?.let { (it[0] * 256 + it[1]) / 100.0 }
            if (flow != null) return FuelEstimator.litersPerHour(flow)
            hasMassAirFlow = false
        }
        if (!hasManifoldPressure || rpm == null) return null
        val pressure = query("010B", 1)?.get(0)
        val temperature = query("010F", 1)?.let { it[0] - 40 }
        if (pressure == null || temperature == null) {
            hasManifoldPressure = false
            return null
        }
        return FuelEstimator.litersPerHour(FuelEstimator.airFromManifold(pressure, temperature, rpm))
    }

    /** Sends a mode 01 request, such as "010C", and returns its data bytes. */
    private fun query(command: String, size: Int): IntArray? =
        ElmParser.data(transport.request(command), "41" + command.substring(2), size)

    private fun answerCodesRequest(codes: List<String>?) {
        val callback = codesRequest ?: return
        codesRequest = null
        callback(codes)
    }

    private companion object {
        val INIT_COMMANDS = listOf("ATZ", "ATE0", "ATL0", "ATS0", "ATH0", "ATSP0")
        const val FIRST_RETRY_MS = 4_000L
        const val MAX_RETRY_MS = 16_000L
        const val PROBE_MS = 1_500L
        const val SILENCE_LIMIT_MS = 10_000L
        const val CYCLE_MS = 150L
        const val SLOW_EVERY = 5
        const val CHECK_ENGINE_EVERY = 150
    }
}
