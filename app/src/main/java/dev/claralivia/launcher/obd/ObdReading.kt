package dev.claralivia.launcher.obd

/** One snapshot of the car. A null field means the engine computer did not answer that parameter. */
data class ObdReading(
    val speedKmh: Int? = null,
    val rpm: Int? = null,
    val coolantC: Int? = null,
    val volts: Double? = null,
    /** Estimated fuel flow, in litres per hour. */
    val fuelLitersPerHour: Double? = null,
    /** True while the check-engine light is on. */
    val checkEngine: Boolean? = null,
    /** Throttle position, 0..100 %. */
    val throttlePercent: Int? = null,
)

enum class ConnectionState {
    /** Opening the Bluetooth serial link. */
    CONNECTING,

    /** The adapter answers but the car does not (ignition off). */
    WAITING_FOR_CAR,
    CONNECTED,

    /** The adapter cannot be reached; the client keeps retrying. */
    ADAPTER_UNREACHABLE,
}
