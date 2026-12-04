package dev.hayyan.waktusolat

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import dev.hayyan.waktusolat.ui.WaktuSolatTheme
import dev.hayyan.waktusolat.widget.PrayerWidget
import dev.hayyan.waktusolat.ui.ZonePickerScreen
import dev.hayyan.waktusolat.work.SyncScheduler
import kotlinx.coroutines.launch

/** The whole app: one zone picker screen. The widget does the actual showing. */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SyncScheduler.ensureScheduled(applicationContext)
        // Opening the app also repaints the widget, so a fresh install shows the current
        // layout instead of waiting for the next midnight/prayer alarm.
        lifecycleScope.launch { PrayerWidget.refreshAll(applicationContext) }
        setContent {
            WaktuSolatTheme {
                ZonePickerScreen()
            }
        }
    }
}
