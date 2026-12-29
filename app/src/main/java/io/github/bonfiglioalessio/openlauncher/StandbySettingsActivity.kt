package io.github.bonfiglioalessio.openlauncher

import android.app.Activity
import android.content.Intent
import android.os.Bundle

/** Trampoline launched from Android's Screen Saver gear icon to open StandBy settings in [MainActivity]. */
class StandbySettingsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(MainActivity.EXTRA_OPEN_STANDBY_SETTINGS, true)
            },
        )
        finish()
    }
}
