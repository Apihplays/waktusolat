package dev.hayyan.waktusolat.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.prayerDataStore by preferencesDataStore(name = "waktusolat")

data class StoredPrayerState(
    val zone: String,
    val cached: PrayerYear?,
    val previous: PrayerYear?,
)

/**
 * Selected zone plus the cached year, both in one Preferences DataStore file.
 *
 * `prev_v1` keeps the blob that was current before the last write, so the widget still has
 * plausible times at a year boundary (or right after a zone change) while a fetch is pending.
 */
class PrayerStore(private val context: Context) {

    private object Keys {
        val zone = stringPreferencesKey("zone")
        val year = stringPreferencesKey("year_v1")
        val previous = stringPreferencesKey("prev_v1")
    }

    val zoneFlow: Flow<String> = context.prayerDataStore.data.map { it[Keys.zone] ?: Zones.DEFAULT }

    /**
     * Emits the selected zone together with any cached/previous year blobs that match it.
     * A zone change therefore invalidates the cache instead of showing another zone's times.
     */
    val stateFlow: Flow<StoredPrayerState> = context.prayerDataStore.data.map { prefs ->
        val zone = prefs[Keys.zone] ?: Zones.DEFAULT
        StoredPrayerState(
            zone = zone,
            cached = decodeForZone(prefs, Keys.year, zone),
            previous = decodeForZone(prefs, Keys.previous, zone),
        )
    }

    suspend fun zone(): String = zoneFlow.first()

    suspend fun setZone(code: String) {
        context.prayerDataStore.edit { it[Keys.zone] = code }
    }

    /**
     * The cached year, but only if it was fetched for the currently selected zone.
     */
    suspend fun cachedYear(): PrayerYear? = stateFlow.first().cached

    /** Last blob that was replaced — used only for a silent fallback render. */
    suspend fun previousYear(): PrayerYear? = stateFlow.first().previous

    suspend fun write(year: PrayerYear) {
        context.prayerDataStore.edit { prefs ->
            val existing = PrayerCache.decode(prefs[Keys.year])
            if (existing != null) prefs[Keys.previous] = PrayerCache.encode(existing)
            prefs[Keys.year] = PrayerCache.encode(year)
        }
    }

    private fun decodeForZone(
        prefs: Preferences,
        key: Preferences.Key<String>,
        zone: String,
    ): PrayerYear? = PrayerCache.decode(prefs[key])?.takeIf { it.zone == zone }
}
