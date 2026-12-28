package dev.claralivia.launcher.obd

/** Fuel flow estimate for a 1.0 L three-cylinder running Brazilian gasoline (E27). */
object FuelEstimator {
    private const val AIR_FUEL_RATIO = 13.0
    private const val FUEL_GRAMS_PER_LITER = 750.0
    private const val DISPLACEMENT_M3 = 0.998e-3
    private const val VOLUMETRIC_EFFICIENCY = 0.80
    private const val AIR_GAS_CONSTANT = 287.0

    fun litersPerHour(airGramsPerSecond: Double): Double =
        airGramsPerSecond / AIR_FUEL_RATIO / FUEL_GRAMS_PER_LITER * 3600.0

    /** Speed-density air mass flow, for engines without a MAF sensor. */
    fun airFromManifold(pressureKpa: Int, intakeTempC: Int, rpm: Int): Double {
        val volumePerSecond = DISPLACEMENT_M3 * rpm / 120.0 * VOLUMETRIC_EFFICIENCY
        return pressureKpa * 1000.0 * volumePerSecond / (AIR_GAS_CONSTANT * (intakeTempC + 273.15)) * 1000.0
    }
}
