package dev.claralivia.launcher.voice

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import dev.claralivia.launcher.home.HomeActivity

/**
 * Entry point of the steering-wheel voice button and the system assistant intents. It has no screen: it brings the
 * home screen forward with the listening panel open.
 */
class AssistActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startActivity(
            Intent(this, HomeActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(HomeActivity.EXTRA_LISTEN, true),
        )
        finish()
    }
}
