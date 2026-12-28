package dev.claralivia.launcher.obd

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FuelEstimatorTest {
    @Test
    fun `converts air flow into fuel flow`() {
        assertEquals(0.74, FuelEstimator.litersPerHour(2.0), 0.01)
    }

    @Test
    fun `more manifold pressure means more air`() {
        assertTrue(FuelEstimator.airFromManifold(80, 30, 2000) > FuelEstimator.airFromManifold(40, 30, 2000))
    }
}
