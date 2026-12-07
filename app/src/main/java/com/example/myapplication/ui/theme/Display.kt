package com.example.myapplication

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

/**
 * Display size. Phones set to a large "display size" or "font size" squeeze the layouts, so the app
 * measures the screen and scales itself to a standard phone width.
 *   0 = Fit to screen (recommended)   1 = Smaller   2 = Phone default (no change)
 */
object DisplayPrefs {
    private const val FILE = "wz_display"
    var mode by mutableStateOf(0)
        private set
    private var loaded = false

    fun load(ctx: Context) {
        if (loaded) return
        loaded = true
        mode = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getInt("mode", 0)
    }

    fun set(ctx: Context, m: Int) {
        mode = m
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putInt("mode", m).apply()
    }
}

private val LocalFitApplied = staticCompositionLocalOf { false }

/** Wrap the whole app once. Safe to nest: only the outermost call scales. */
@Composable
fun FitScreen(content: @Composable () -> Unit) {
    if (LocalFitApplied.current) { content(); return }
    val ctx = LocalContext.current
    remember { DisplayPrefs.load(ctx); true }
    val base = LocalDensity.current
    val widthDp = LocalConfiguration.current.screenWidthDp.toFloat()
    val fit = (widthDp / 392f).coerceIn(0.7f, 1f)
    val k = when (DisplayPrefs.mode) {
        0 -> fit
        1 -> (fit * 0.9f).coerceAtLeast(0.65f)
        else -> 1f
    }
    val font = if (DisplayPrefs.mode == 2) base.fontScale else minOf(base.fontScale, 1f)
    CompositionLocalProvider(
        LocalFitApplied provides true,
        LocalDensity provides Density(base.density * k, font)
    ) { content() }
}

/** Put this on the Settings page: DisplaySizeCard() */
@Composable
fun DisplaySizeCard() {
    val ctx = LocalContext.current
    WzCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("Display size", fontWeight = FontWeight.Bold)
            Text(
                "Pick how the app fits your screen. Fit to screen shrinks the layout on phones set to a large display or font size.",
                style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
            )
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                WzChip("Fit to screen", DisplayPrefs.mode == 0) { DisplayPrefs.set(ctx, 0) }
                WzChip("Smaller", DisplayPrefs.mode == 1) { DisplayPrefs.set(ctx, 1) }
                WzChip("Phone default", DisplayPrefs.mode == 2) { DisplayPrefs.set(ctx, 2) }
            }
        }
    }
}
