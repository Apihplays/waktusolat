package dev.hayyan.waktusolat.widget

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Widget display choices. Defaults keep the current look. */
data class WidgetOptions(
    val showMosque: Boolean = true,
    val showTint: Boolean = true,
    val use12Hour: Boolean = false,
)

private val Context.widgetSettingsDataStore by preferencesDataStore(name = "widget_settings")

/** Global widget preferences; every widget shares them. */
class WidgetSettingsStore(context: Context) {

    private val appContext = context.applicationContext

    val optionsFlow: Flow<WidgetOptions> = appContext.widgetSettingsDataStore.data.map { prefs ->
        WidgetOptions(
            showMosque = prefs[Keys.showMosque] ?: true,
            showTint = prefs[Keys.showTint] ?: true,
            use12Hour = prefs[Keys.use12Hour] ?: false,
        )
    }

    suspend fun setShowMosque(enabled: Boolean) {
        appContext.widgetSettingsDataStore.edit { it[Keys.showMosque] = enabled }
    }

    suspend fun setShowTint(enabled: Boolean) {
        appContext.widgetSettingsDataStore.edit { it[Keys.showTint] = enabled }
    }

    suspend fun setUse12Hour(enabled: Boolean) {
        appContext.widgetSettingsDataStore.edit { it[Keys.use12Hour] = enabled }
    }

    private object Keys {
        val showMosque = booleanPreferencesKey("show_mosque")
        val showTint = booleanPreferencesKey("show_tint")
        val use12Hour = booleanPreferencesKey("use_12_hour")
    }
}
