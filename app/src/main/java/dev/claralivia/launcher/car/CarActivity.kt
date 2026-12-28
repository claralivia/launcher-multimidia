package dev.claralivia.launcher.car

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.view.WindowManager
import dev.claralivia.launcher.BuildConfig
import dev.claralivia.launcher.R
import dev.claralivia.launcher.app
import dev.claralivia.launcher.core.enterImmersiveMode
import dev.claralivia.launcher.home.HomeActivity
import dev.claralivia.launcher.obd.ConnectionState
import dev.claralivia.launcher.ui.Section
import dev.claralivia.launcher.ui.withNavigationRail

/** "My car": live OBD2 readings, stored fault codes and the choice of adapter. */
class CarActivity : Activity(), DashboardView.Listener {
    private lateinit var dashboard: DashboardView
    private lateinit var picker: ScannerPicker
    private val onCarChanged: () -> Unit = { dashboard.invalidate() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (BuildConfig.DEBUG && intent.getBooleanExtra(HomeActivity.EXTRA_SIMULATE, false)) app.obd.useSimulator()
        dashboard = DashboardView(this, app.obd, this)
        picker = ScannerPicker(this) { device ->
            app.obd.select(device)
            dashboard.invalidate()
        }
        setContentView(withNavigationRail(Section.CAR, dashboard))
    }

    override fun onResume() {
        super.onResume()
        enterImmersiveMode()
        app.obd.observe(onCarChanged)
    }

    override fun onPause() {
        app.obd.removeObserver(onCarChanged)
        super.onPause()
    }

    override fun onDestroy() {
        picker.release()
        super.onDestroy()
    }

    override fun onChooseScanner() = picker.show(app.obd.bluetooth, app.obd.bondedDevices())

    override fun onDisconnect() {
        app.obd.disable()
        dashboard.invalidate()
    }

    override fun onReadFaults() {
        if (app.obd.state != ConnectionState.CONNECTED) return showFaults(getString(R.string.faults_need_car))
        dashboard.isReadingFaults = true
        app.obd.readTroubleCodes { codes ->
            dashboard.isReadingFaults = false
            if (isFinishing) return@readTroubleCodes
            showFaults(
                when {
                    codes == null -> getString(R.string.faults_unreadable)
                    codes.isEmpty() -> getString(R.string.faults_none)
                    else -> codes.joinToString("\n\n") { "$it — ${DtcCatalog.describe(it)}" }
                },
            )
        }
    }

    private fun showFaults(message: String) {
        AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(R.string.faults_title)
            .setMessage(message)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }
}
