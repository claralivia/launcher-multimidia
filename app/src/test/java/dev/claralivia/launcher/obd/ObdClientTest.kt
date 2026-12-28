package dev.claralivia.launcher.obd

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class ObdClientTest {
    @Test
    fun `connects to a car and publishes its readings`() {
        val received = CountDownLatch(1)
        var latest = ObdReading()
        val states = mutableListOf<ConnectionState>()
        val client = ObdClient(SimulatedElmTransport(), object : ObdClient.Listener {
            override fun onState(state: ConnectionState) {
                states.add(state)
            }

            override fun onReading(reading: ObdReading) {
                if (reading.coolantC == null) return
                latest = reading
                received.countDown()
            }
        })

        client.start()
        assertTrue(received.await(10, TimeUnit.SECONDS))
        client.stop()

        assertEquals(90, latest.coolantC)
        assertEquals(13.9, latest.volts!!, 0.001)
        assertEquals(ConnectionState.CONNECTED, states.last())
    }
}
