package dev.claralivia.launcher.obd

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.Context
import android.os.Handler
import android.os.Looper
import dev.claralivia.launcher.BuildConfig
import dev.claralivia.launcher.core.Logger

/**
 * The single OBD2 connection, shared by the screens. It is optional: Bluetooth is not touched until an adapter is chosen.
 * The link is released a few seconds after the last observer leaves, since an adapter only serves one device at a time.
 * Every method and notification runs on the main thread.
 */
class ObdRepository(context: Context) {
    private val preferences = context.getSharedPreferences("obd", Context.MODE_PRIVATE)
    private val main = Handler(Looper.getMainLooper())
    private val observers = LinkedHashSet<() -> Unit>()
    private var client: ObdClient? = null
    private var simulated = false

    var reading = ObdReading()
        private set
    var state: ConnectionState? = null
        private set

    val adapterName: String? get() = client?.adapterName
    val bluetooth: BluetoothAdapter? get() = BluetoothAdapter.getDefaultAdapter()
    val isEnabled: Boolean get() = preferences.getBoolean(KEY_ENABLED, false)

    @SuppressLint("MissingPermission")
    fun bondedDevices(): List<BluetoothDevice> =
        try {
            bluetooth?.takeIf { it.isEnabled }?.bondedDevices?.toList().orEmpty()
        } catch (e: SecurityException) {
            Logger.warn("cannot list bonded devices", e)
            emptyList()
        }

    fun observe(observer: () -> Unit) {
        observers.add(observer)
        main.removeCallbacks(release)
        if (client == null && (isEnabled || simulated)) connect()
        observer()
    }

    fun removeObserver(observer: () -> Unit) {
        observers.remove(observer)
        if (observers.isEmpty()) {
            main.removeCallbacks(release)
            main.postDelayed(release, RELEASE_DELAY_MS)
        }
    }

    fun select(device: BluetoothDevice) {
        preferences.edit().putBoolean(KEY_ENABLED, true).putString(KEY_ADDRESS, device.address).apply()
        disconnect()
        connect()
    }

    fun disable() {
        preferences.edit().putBoolean(KEY_ENABLED, false).apply()
        disconnect()
        notifyObservers()
    }

    fun useSimulator() {
        if (!BuildConfig.DEBUG) return
        simulated = true
        disconnect()
        connect()
    }

    fun readTroubleCodes(callback: (List<String>?) -> Unit) {
        val active = client
        if (active == null || state != ConnectionState.CONNECTED) callback(null)
        else active.readTroubleCodes { codes -> main.post { callback(codes) } }
    }

    private val release = Runnable { if (observers.isEmpty()) disconnect() }

    private fun disconnect() {
        client?.stop()
        client = null
        reading = ObdReading()
        state = null
    }

    private fun connect() {
        val transport = transport() ?: return notifyObservers()
        var created: ObdClient? = null
        // Callbacks of a replaced client are ignored.
        val listener = object : ObdClient.Listener {
            override fun onState(state: ConnectionState) {
                main.post { if (client === created) update { this@ObdRepository.state = state } }
            }

            override fun onReading(reading: ObdReading) {
                main.post { if (client === created) update { this@ObdRepository.reading = reading } }
            }
        }
        created = ObdClient(transport, listener)
        client = created
        created.start()
    }

    /** The saved adapter does not need to be paired, see [BluetoothElmTransport]. */
    private fun transport(): ElmTransport? {
        if (simulated) return SimulatedElmTransport()
        val address = preferences.getString(KEY_ADDRESS, null) ?: return null
        val adapter = bluetooth?.takeIf { it.isEnabled } ?: return null
        return BluetoothElmTransport(adapter.getRemoteDevice(address))
    }

    private fun update(change: () -> Unit) {
        change()
        notifyObservers()
    }

    private fun notifyObservers() = observers.toList().forEach { it() }

    private companion object {
        const val KEY_ENABLED = "on"
        const val KEY_ADDRESS = "addr"
        const val RELEASE_DELAY_MS = 5_000L
    }
}
