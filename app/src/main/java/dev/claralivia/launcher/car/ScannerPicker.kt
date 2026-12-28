package dev.claralivia.launcher.car

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.widget.ArrayAdapter
import android.widget.Toast
import dev.claralivia.launcher.R
import dev.claralivia.launcher.core.Logger

/**
 * Finds and pairs the OBD2 adapter inside the app, because the head unit's own Bluetooth screen only pairs phones.
 * When pairing fails the adapter is still selected, and the connection is opened without a bond.
 */
@SuppressLint("MissingPermission")
class ScannerPicker(private val activity: Activity, private val onSelected: (BluetoothDevice) -> Unit) {
    private val devices = ArrayList<BluetoothDevice>()
    private var names: ArrayAdapter<String>? = null
    private var dialog: AlertDialog? = null
    private var pairing: BluetoothDevice? = null
    private var pinAttempt = 0
    private var registered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val device = intent.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE)
            when (intent.action) {
                BluetoothAdapter.ACTION_DISCOVERY_FINISHED ->
                    dialog?.setTitle(if (devices.isEmpty()) R.string.scanner_none else R.string.scanner_pick)
                BluetoothDevice.ACTION_FOUND -> device?.let(::add)
                BluetoothDevice.ACTION_PAIRING_REQUEST -> if (device != null && device == pairing) {
                    device.setPin(PINS[pinAttempt].toByteArray())
                    if (isOrderedBroadcast) abortBroadcast()
                }
                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> if (device != null && device == pairing) {
                    onBondChanged(device, intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.BOND_NONE))
                }
            }
        }
    }

    fun show(bluetooth: BluetoothAdapter?, known: List<BluetoothDevice>) {
        if (bluetooth == null || !bluetooth.isEnabled) {
            builder()
                .setTitle(R.string.scanner_title)
                .setMessage(if (bluetooth == null) R.string.bluetooth_unavailable else R.string.bluetooth_off)
                .setPositiveButton(R.string.close, null)
                .show()
            return
        }
        register()
        devices.clear()
        val list = ArrayAdapter<String>(activity, android.R.layout.simple_list_item_1)
        names = list
        dialog = builder()
            .setTitle(R.string.scanner_searching)
            .setAdapter(list) { _, index -> pick(bluetooth, devices[index]) }
            .setNegativeButton(R.string.close, null)
            .setOnDismissListener { bluetooth.cancelDiscovery() }
            .show()
        known.forEach(::add)
        bluetooth.cancelDiscovery()
        bluetooth.startDiscovery()
    }

    fun release() {
        if (registered) activity.unregisterReceiver(receiver)
        registered = false
    }

    private fun register() {
        if (registered) return
        registered = true
        val filter = IntentFilter(BluetoothDevice.ACTION_FOUND).apply {
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_PAIRING_REQUEST)
            priority = IntentFilter.SYSTEM_HIGH_PRIORITY - 1
        }
        activity.registerReceiver(receiver, filter)
    }

    /** Devices whose name looks like an OBD adapter go to the top. */
    private fun add(device: BluetoothDevice) {
        val name = device.name ?: return
        if (devices.any { it.address == device.address }) return
        val position = if (SCANNER_NAMES.any { it in name.uppercase() }) 0 else devices.size
        devices.add(position, device)
        names?.insert(name, position)
    }

    private fun pick(bluetooth: BluetoothAdapter, device: BluetoothDevice) {
        bluetooth.cancelDiscovery()
        if (device.bondState == BluetoothDevice.BOND_BONDED) return onSelected(device)
        pairing = device
        pinAttempt = 0
        note(R.string.scanner_pairing)
        device.createBond()
    }

    private fun onBondChanged(device: BluetoothDevice, state: Int) {
        if (state == BluetoothDevice.BOND_BONDED) {
            pairing = null
            onSelected(device)
        } else if (state == BluetoothDevice.BOND_NONE) {
            if (++pinAttempt < PINS.size) {
                device.createBond()
            } else {
                pairing = null
                Logger.warn("pairing failed, connecting without a bond")
                note(R.string.scanner_without_pairing)
                onSelected(device)
            }
        }
    }

    private fun builder() = AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)

    private fun note(message: Int) = Toast.makeText(activity, message, Toast.LENGTH_LONG).show()

    private companion object {
        val PINS = listOf("1234", "0000")
        val SCANNER_NAMES = listOf("OBD", "ELM", "V-LINK", "VLINK", "VGATE", "KONNWEI", "SCAN")
    }
}
