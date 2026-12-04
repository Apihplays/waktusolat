package dev.hayyan.waktusolat.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.updateAll
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.material3.ColorProviders
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.glance.appwidget.cornerRadius
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import dev.hayyan.waktusolat.MainActivity

/**
 * The 4x2 home-screen widget: five prayer rows, next one highlighted, Material You colours.
 *
 * `minSdk 33` means dynamic colour is always available, so there is no fallback palette.
 */
class PrayerWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = WidgetSnapshots.load(context)
        val colors = ColorProviders(
            light = dynamicLightColorScheme(context),
            dark = dynamicDarkColorScheme(context),
        )
        provideContent {
            // Observe DataStore and refresh ticks inside provideContent: provideGlance only runs
            // once per active Glance session, so a one-shot load before provideContent stays
            // stale across zone changes until the process is killed.
            val snapshot by remember { WidgetSnapshots.observe(context) }.collectAsState(initial = initial)
            GlanceTheme(colors = colors) {
                WidgetBody(snapshot)
            }
        }
    }

    companion object {
        /**
         * Bumps the in-process refresh tick before calling [updateAll] so active Glance
         * sessions also recompute time-dependent fields (next prayer / date) even when
         * DataStore itself did not change.
         */
        suspend fun refreshAll(context: Context) {
            WidgetSnapshots.requestRefresh()
            PrayerWidget().updateAll(context)
        }
    }
}

@Composable
private fun WidgetBody(snapshot: WidgetSnapshot) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clickable(actionStartActivity<MainActivity>())
            .semantics {
                contentDescription =
                    "Waktu solat ${snapshot.dateLabel}, zon ${snapshot.zoneName}"
            },
    ) {
        WidgetHeader(snapshot)
        snapshot.rows.forEach { row -> PrayerRowView(row) }
    }
}

@Composable
private fun WidgetHeader(snapshot: WidgetSnapshot) {
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(16.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = snapshot.zoneLabel,
            modifier = GlanceModifier.defaultWeight(),
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            ),
            maxLines = 1,
        )
        Text(
            text = snapshot.dateLabel,
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = 11.sp,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun PrayerRowView(row: PrayerRow) {
    val container: ColorProvider =
        if (row.highlighted) GlanceTheme.colors.primaryContainer else GlanceTheme.colors.surface
    val labelColor: ColorProvider =
        if (row.highlighted) GlanceTheme.colors.onPrimaryContainer else GlanceTheme.colors.onSurface

    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(20.dp)
            .background(container)
            .cornerRadius(if (row.highlighted) 6.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (row.highlighted) {
            // 2 dp leading accent so the active row reads even without colour.
            Box(
                GlanceModifier
                    .width(2.dp)
                    .height(14.dp)
                    .background(GlanceTheme.colors.primary)
                    .cornerRadius(1.dp),
            ) {}
        }
        Text(
            text = row.label,
            modifier = GlanceModifier.defaultWeight().padding(horizontal = 4.dp),
            style = TextStyle(
                color = labelColor,
                fontSize = 12.sp,
                fontWeight = if (row.highlighted) FontWeight.Bold else FontWeight.Medium,
            ),
            maxLines = 1,
        )
        Text(
            text = row.time,
            modifier = GlanceModifier.padding(horizontal = 6.dp),
            style = TextStyle(
                color = labelColor,
                fontSize = 12.sp,
                fontWeight = if (row.highlighted) FontWeight.Bold else FontWeight.Medium,
            ),
            maxLines = 1,
        )
    }
}
