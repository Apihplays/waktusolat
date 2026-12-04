package dev.hayyan.waktusolat.data

import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * The only place that knows JAKIM's URL and wire format.
 *
 * If the endpoint moves or is discontinued, this file and [PrayerTimesParser] are the
 * only things that need to change.
 */
class JakimApi(private val client: OkHttpClient = defaultClient()) {

    /** One request returns every day of the current calendar year for [zone]. */
    fun fetchYear(zone: String): Result<ParsedTimes> = runCatching {
        val request = Request.Builder()
            .url(url(zone))
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code}")
            val body = response.body?.string().orEmpty()
            PrayerTimesParser.parse(body, zone).getOrThrow()
        }
    }

    companion object {
        private const val USER_AGENT = "WaktuSolatWidget/1.0 (personal)"

        const val BASE_URL = "https://www.e-solat.gov.my/index.php?r=esolatApi/takwimsolat"

        fun url(zone: String): String = "$BASE_URL&period=year&zone=$zone"

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }
}
