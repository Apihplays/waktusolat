package dev.hayyan.waktusolat.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.createBitmap
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxHeight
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
import dev.hayyan.waktusolat.MainActivity
import dev.hayyan.waktusolat.R
import dev.hayyan.waktusolat.data.MalayDate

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

/**
 * Type and spacing tuned to the widget's current height. `SizeMode.Exact` recomposes on
 * resize, so a short landscape cell gets smaller text instead of clipped rows, while a
 * widget the user makes taller can use larger, easier-to-read text.
 */
private data class WidgetMetrics(
    val verticalPadding: Dp,
    val headerHeight: Dp,
    val compactHeader: Boolean,
    val headerFontSize: TextUnit,
    val rowFontSize: TextUnit,
    val highlightedRowFontSize: TextUnit,
    val rowVerticalPadding: Dp,
    val timelineWidth: Dp,
    val dotSize: Dp,
    val watermarkWidth: Dp,
    val watermarkHeight: Dp,
)

private fun metricsFor(height: Dp): WidgetMetrics = when {
    // Around one 4x2 cell in landscape: keep five rows readable without clipping.
    height < 140.dp -> WidgetMetrics(
        verticalPadding = 4.dp,
        headerHeight = 20.dp,
        compactHeader = true,
        headerFontSize = 11.sp,
        rowFontSize = 12.sp,
        highlightedRowFontSize = 13.sp,
        rowVerticalPadding = 0.dp,
        timelineWidth = 12.dp,
        dotSize = 4.dp,
        watermarkWidth = 120.dp,
        watermarkHeight = 60.dp,
    )
    // The usual 4x2 portrait height.
    height < 200.dp -> WidgetMetrics(
        verticalPadding = 6.dp,
        headerHeight = 22.dp,
        compactHeader = false,
        headerFontSize = 12.sp,
        rowFontSize = 13.sp,
        highlightedRowFontSize = 14.sp,
        rowVerticalPadding = 0.dp,
        timelineWidth = 14.dp,
        dotSize = 5.dp,
        watermarkWidth = 160.dp,
        watermarkHeight = 80.dp,
    )
    // Resized taller (4x3 and above): give the extra space to the text.
    else -> WidgetMetrics(
        verticalPadding = 6.dp,
        headerHeight = 28.dp,
        compactHeader = false,
        headerFontSize = 14.sp,
        rowFontSize = 15.sp,
        highlightedRowFontSize = 16.sp,
        rowVerticalPadding = 1.dp,
        timelineWidth = 18.dp,
        dotSize = 7.dp,
        watermarkWidth = 210.dp,
        watermarkHeight = 105.dp,
    )
}

/** The tint that gives each prayer window its own light. */
private fun PrayerPhase.accentColor(): Color = when (this) {
    PrayerPhase.NIGHT -> Color(0xFF7484D8)
    PrayerPhase.MORNING -> Color(0xFFFFB26B)
    PrayerPhase.MIDDAY -> Color(0xFF5BC8B0)
    PrayerPhase.AFTERNOON -> Color(0xFFFFB300)
    PrayerPhase.DUSK -> Color(0xFFE08A9B)
}

private fun PrayerPhase.horizonColor(): Color = when (this) {
    PrayerPhase.NIGHT -> Color(0xFF9BA8F0)
    PrayerPhase.MORNING -> Color(0xFFFFD39E)
    PrayerPhase.MIDDAY -> Color(0xFF9BE0CF)
    PrayerPhase.AFTERNOON -> Color(0xFFFFD36B)
    PrayerPhase.DUSK -> Color(0xFFFFB0B8)
}

private fun PrayerPhase.headerLabel(): String = when (this) {
    PrayerPhase.NIGHT -> "MALAM"
    PrayerPhase.MORNING -> "PAGI"
    PrayerPhase.MIDDAY -> "TENGAH HARI"
    PrayerPhase.AFTERNOON -> "PETANG"
    PrayerPhase.DUSK -> "SENJA"
}

@Composable
private fun widgetSurface(context: Context): Color {
    val surface = GlanceTheme.colors.surface.getColor(context)
    val night = context.resources.configuration.uiMode and
        Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    return if (night && surface.luminance() > 0.5f) Color(0xFF171717) else surface
}

@Composable
private fun rememberPhaseBackground(phase: PrayerPhase): ImageProvider {
    val context = LocalContext.current
    val surface = widgetSurface(context)
    // Keep the tint subtle on light surfaces and a little stronger in dark mode.
    val strength = if (surface.luminance() < 0.5f) 0.30f else 0.16f
    val bottom = lerp(surface, phase.accentColor(), strength)
    val middle = lerp(surface, bottom, 0.55f)
    val horizon = lerp(surface, phase.horizonColor(), strength * 0.7f)
    return remember(surface, middle, bottom, horizon) {
        ImageProvider(phaseBackground(surface, middle, bottom, horizon))
    }
}

private fun phaseBackground(top: Color, middle: Color, bottom: Color, horizon: Color): Bitmap {
    val width = 64
    val height = 256
    val bitmap = createBitmap(width, height)
    val canvas = Canvas(bitmap)
    val paint = Paint().apply {
        shader = LinearGradient(
            0f,
            0f,
            0f,
            height.toFloat(),
            intArrayOf(top.toArgb(), middle.toArgb(), bottom.toArgb()),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    paint.shader = RadialGradient(
        width * 0.72f,
        height * 0.82f,
        width * 0.95f,
        intArrayOf(
            horizon.copy(alpha = 0.28f).toArgb(),
            horizon.copy(alpha = 0f).toArgb(),
        ),
        floatArrayOf(0f, 1f),
        Shader.TileMode.CLAMP,
    )
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    return bitmap
}

@Composable
private fun faded(color: ColorProvider, alpha: Float): ColorProvider {
    val context = LocalContext.current
    return ColorProvider(color.getColor(context).copy(alpha = alpha))
}

@Composable
private fun WidgetBody(snapshot: WidgetSnapshot) {
    val height = LocalSize.current.height
    val metrics = metricsFor(height)
    val context = LocalContext.current
    val surface = widgetSurface(context)
    val background = if (snapshot.options.showTint) {
        GlanceModifier.background(
            rememberPhaseBackground(snapshot.phase),
            contentScale = ContentScale.FillBounds,
        )
    } else {
        GlanceModifier.background(ColorProvider(surface))
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .then(background)
            .cornerRadius(18.dp)
            .clickable(actionStartActivity<MainActivity>())
            .semantics {
                contentDescription =
                    "Waktu solat ${snapshot.dateLabel}, zon ${snapshot.zoneName}"
            },
        contentAlignment = Alignment.BottomStart,
    ) {
        // A soft mosque watermark behind the list; it sits in the empty middle
        // column so it never fights the right-aligned times.
        if (snapshot.options.showMosque) {
            val dark = surface.luminance() < 0.5f
            val watermarkAlpha = if (dark) 0.12f else 0.09f
            val watermarkTint =
                ColorProvider(GlanceTheme.colors.onSurfaceVariant.getColor(context))
            Image(
                provider = ImageProvider(R.drawable.widget_masjid_line),
                contentDescription = null,
                modifier = GlanceModifier
                    .width(metrics.watermarkWidth)
                    .height(metrics.watermarkHeight)
                    .padding(start = metrics.timelineWidth + 8.dp, bottom = 2.dp),
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.tint(watermarkTint),
                alpha = watermarkAlpha,
            )
        }

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = metrics.verticalPadding),
        ) {
            WidgetHeader(snapshot, metrics)
            Box(
                GlanceModifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .padding(horizontal = 6.dp)
                    .background(faded(GlanceTheme.colors.outline, 0.30f)),
            ) {}
            // Distribute remaining vertical space evenly across the five prayer rows so
            // different launcher cell heights never leave an empty gap below Isyak.
            snapshot.rows.forEach { row ->
                PrayerRowView(
                    row = row,
                    metrics = metrics,
                    showTint = snapshot.options.showTint,
                    modifier = GlanceModifier.defaultWeight(),
                )
            }
        }
    }
}

@Composable
private fun WidgetHeader(snapshot: WidgetSnapshot, metrics: WidgetMetrics) {
    val context = LocalContext.current
    val surfaceIsLight = widgetSurface(context).luminance() > 0.5f
    val headerColor = if (snapshot.options.showTint) {
        ColorProvider(
            (if (surfaceIsLight) Color(0xFF1C1B1F) else Color.White).copy(alpha = 0.82f),
        )
    } else {
        GlanceTheme.colors.onSurfaceVariant
    }
    val phaseColor = if (snapshot.options.showTint) {
        ColorProvider(if (surfaceIsLight) Color(0xFF8B1A2B) else Color(0xFFFFB0B8))
    } else {
        GlanceTheme.colors.primary
    }
    val dateLabel = if (metrics.compactHeader) {
        MalayDate.formatCompact(snapshot.date)
    } else {
        snapshot.dateLabel
    }
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(metrics.headerHeight)
            .padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = snapshot.zoneLabel,
            modifier = GlanceModifier.defaultWeight(),
            style = TextStyle(
                color = headerColor,
                fontSize = metrics.headerFontSize,
                fontWeight = FontWeight.Medium,
            ),
            maxLines = 1,
        )
        Text(
            text = snapshot.phase.headerLabel(),
            modifier = GlanceModifier.padding(horizontal = 4.dp),
            style = TextStyle(
                color = phaseColor,
                fontSize = metrics.headerFontSize,
                fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
        )
        Text(
            text = dateLabel,
            style = TextStyle(
                color = headerColor,
                fontSize = metrics.headerFontSize,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun PrayerRowView(
    row: PrayerRow,
    metrics: WidgetMetrics,
    showTint: Boolean,
    modifier: GlanceModifier = GlanceModifier,
) {
    val context = LocalContext.current
    val surfaceIsLight = widgetSurface(context).luminance() > 0.5f
    val labelColor: ColorProvider =
        when {
            row.highlighted -> GlanceTheme.colors.onPrimaryContainer
            showTint -> ColorProvider(if (surfaceIsLight) Color(0xFF1C1B1F) else Color.White)
            else -> GlanceTheme.colors.onSurface
        }
    val rowFontSize = if (row.highlighted) {
        metrics.highlightedRowFontSize
    } else {
        metrics.rowFontSize
    }
    val horizontalPadding = if (row.highlighted) 4.dp else 2.dp

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The rail stays outside the highlight pill so the rounded corner never
        // clips the line or the active dot.
        PrayerTimeline(state = row.state, metrics = metrics)
        val contentModifier = GlanceModifier
            .defaultWeight()
            .fillMaxHeight()
            .then(
                if (row.highlighted) {
                    GlanceModifier
                        .background(GlanceTheme.colors.primaryContainer)
                        .cornerRadius(12.dp)
                } else {
                    // Explicitly clear a previous highlight when RemoteViews are reused.
                    GlanceModifier.background(ColorProvider(Color.Transparent))
                },
            )
            .padding(
                start = horizontalPadding,
                end = if (row.highlighted) 8.dp else 6.dp,
                top = metrics.rowVerticalPadding,
                bottom = metrics.rowVerticalPadding,
            )
        Row(
            modifier = contentModifier,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = row.label,
                modifier = GlanceModifier.defaultWeight(),
                style = TextStyle(
                    color = labelColor,
                    fontSize = rowFontSize,
                    fontWeight = if (row.highlighted) FontWeight.Bold else FontWeight.Medium,
                ),
                maxLines = 1,
            )
            Text(
                text = row.time,
                modifier = GlanceModifier.padding(start = 6.dp),
                style = TextStyle(
                    color = labelColor,
                    fontSize = rowFontSize,
                    fontWeight = if (row.highlighted) FontWeight.Bold else FontWeight.Medium,
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PrayerTimeline(state: PrayerRowState, metrics: WidgetMetrics) {
    val lineAlpha = when (state) {
        PrayerRowState.NEXT -> 0.55f
        PrayerRowState.PAST -> 0.30f
        PrayerRowState.UPCOMING -> 0.18f
        PrayerRowState.UNKNOWN -> 0.20f
    }
    val dotAlpha = when (state) {
        PrayerRowState.NEXT -> 1f
        PrayerRowState.PAST -> 0.70f
        PrayerRowState.UPCOMING -> 0.42f
        PrayerRowState.UNKNOWN -> 0.55f
    }
    val lineColor = if (state == PrayerRowState.NEXT) {
        faded(GlanceTheme.colors.primary, lineAlpha)
    } else {
        faded(GlanceTheme.colors.onSurfaceVariant, lineAlpha)
    }
    val dotColor = if (state == PrayerRowState.NEXT) {
        GlanceTheme.colors.primary
    } else {
        faded(GlanceTheme.colors.onSurfaceVariant, dotAlpha)
    }
    val dotSize = if (state == PrayerRowState.NEXT) metrics.dotSize + 2.dp else metrics.dotSize

    Box(
        modifier = GlanceModifier.width(metrics.timelineWidth).fillMaxHeight(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            GlanceModifier
                .width(1.dp)
                .fillMaxHeight()
                .background(lineColor),
        ) {}
        Box(
            GlanceModifier
                .width(dotSize)
                .height(dotSize)
                .background(dotColor)
                .cornerRadius(dotSize / 2f),
        ) {}
    }
}
