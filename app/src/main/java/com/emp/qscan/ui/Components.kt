package com.emp.qscan.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.Button
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import kotlin.math.roundToInt

/** The one action of a screen: full width, 64dp for a gloved thumb, dips on press so the tap is felt. */
@Composable
internal fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, tween(100), label = "press")
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.extraSmall,
        interactionSource = source,
        modifier = modifier.fillMaxWidth().heightIn(min = 64.dp).graphicsLayer { scaleX = scale; scaleY = scale },
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}

/** Screen margin: 24dp, and clear of a camera cutout in landscape. */
@Composable
internal fun Modifier.gutter() = windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).padding(horizontal = 24.dp)

/** Screen root for screens with a [HeroField]: the field draws under the status bar, so only the bottom is kept clear. */
@Composable
internal fun Modifier.belowHero() = windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))

/**
 * A full-width field of the Noctua beige at the top of a screen. It carries the one thing the screen is about,
 * set in the colour for text on it. Draws under the status bar, whose icons are switched to match.
 */
@Composable
internal fun HeroField(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    StatusBarIcons(onLightField = MaterialTheme.colorScheme.secondaryContainer.luminance() > 0.5f)
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSecondaryContainer) {
        Column(modifier.fillMaxWidth().background(MaterialTheme.colorScheme.secondaryContainer).statusBarsPadding().gutter(), content = content)
    }
}

/** Keeps the status bar in the field colour while a scrolled [HeroField] slides under it, so the icons stay readable. */
@Composable
internal fun StatusBarScrim(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(MaterialTheme.colorScheme.secondaryContainer))
}

/** Dark status bar icons on a light field and light icons on a dark one, undone when the screen leaves. */
@Composable
private fun StatusBarIcons(onLightField: Boolean) {
    val view = LocalView.current
    val window = view.context.activity()?.window ?: return
    DisposableEffect(onLightField) {
        val bars = WindowCompat.getInsetsController(window, view)
        val before = bars.isAppearanceLightStatusBars
        bars.isAppearanceLightStatusBars = onLightField
        onDispose { bars.isAppearanceLightStatusBars = before }
    }
}

private tailrec fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}

/** Big display text stops growing at 1.3x: at 2x a task name or a shelf code would be wider than the screen. */
@Composable
internal fun CappedFontScale(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    // Below the cap the system scale is left alone, so Android 14's non-linear scaling stays.
    if (density.fontScale <= 1.3f) content()
    else CompositionLocalProvider(LocalDensity provides Density(density.density, 1.3f), content = content)
}

private const val MODULES = 25

/** Square modules of a version 2 QR-code-like grid: finders, timing lines, an alignment square and fixed filler. Art, not a readable code. */
private val MATRIX = BooleanArray(MODULES * MODULES).also { m ->
    val fixed = BooleanArray(MODULES * MODULES)
    fun set(r: Int, c: Int, v: Boolean) { m[r * MODULES + c] = v; fixed[r * MODULES + c] = true }
    // The ring, a 3x3 centre and a blank separator around each of the three corners.
    for ((r0, c0) in listOf(0 to 0, 0 to MODULES - 7, MODULES - 7 to 0)) {
        for (r in -1..7) for (c in -1..7) {
            val row = r0 + r
            val col = c0 + c
            if (row !in 0 until MODULES || col !in 0 until MODULES) continue
            set(row, col, r in 0..6 && c in 0..6 && (r == 0 || r == 6 || c == 0 || c == 6 || (r in 2..4 && c in 2..4)))
        }
    }
    for (i in 8..MODULES - 9) {
        set(6, i, i % 2 == 0)
        set(i, 6, i % 2 == 0)
    }
    for (r in -2..2) for (c in -2..2) set(MODULES - 7 + r, MODULES - 7 + c, maxOf(kotlin.math.abs(r), kotlin.math.abs(c)) == 2 || (r == 0 && c == 0))
    // The strips next to the finders hold format data in a real code.
    for (i in 0..8) for ((r, c) in listOf(8 to i, i to 8)) if (!fixed[r * MODULES + c]) set(r, c, (r * 7 + c * 3) % 2 == 0)
    for (i in MODULES - 8 until MODULES) for ((r, c) in listOf(8 to i, i to 8)) if (!fixed[r * MODULES + c]) set(r, c, (r * 5 + c) % 2 == 0)
    var seed = 20261219
    for (i in m.indices) {
        seed = seed * 1103515245 + 12345
        if (!fixed[i]) m[i] = (seed ushr 16) % 100 < 56
    }
}

/** The brand mark. Modules snap to whole pixels, so edges stay sharp at any size. */
@Composable
internal fun ModuleMatrix(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.aspectRatio(1f)) {
        val cell = size.width / MODULES
        fun edge(i: Int) = (i * cell).roundToInt().toFloat()
        for (r in 0 until MODULES) for (c in 0 until MODULES) {
            if (MATRIX[r * MODULES + c]) {
                drawRect(color, Offset(edge(c), edge(r)), Size(edge(c + 1) - edge(c), edge(r + 1) - edge(r)))
            }
        }
    }
}
