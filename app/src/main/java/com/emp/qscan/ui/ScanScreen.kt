package com.emp.qscan.ui

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.emp.qscan.R
import com.emp.qscan.ui.theme.QScanTheme

@Composable
fun ScanScreen(
    userName: String,
    error: String?,
    loading: Boolean,
    onScan: () -> Unit,
    onTasks: () -> Unit,
    onHistory: () -> Unit,
    onLogout: () -> Unit,
) {
    Column(Modifier.fillMaxSize().belowHero()) {
        BoxWithConstraints(Modifier.weight(1f)) {
            val scroll = rememberScrollState()
            // As tall as the space above the button, so the viewfinder can fill it. Large text makes it taller, and it scrolls.
            Column(Modifier.verticalScroll(scroll).heightIn(min = maxHeight).height(IntrinsicSize.Min)) {
                HeroField(Modifier.weight(1f)) {
                    Header(userName, loading, onTasks, onHistory, onLogout)
                    // The viewfinder is the whole point of the screen, so it takes the space and the title sits by the thumb.
                    // Clipped because the frame ignores the box when large text leaves it no height.
                    Box(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                        // The inner box keeps the viewfinder from asking for height, or every screen would scroll.
                        Box(Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
                            ViewfinderMark(MaterialTheme.colorScheme.onSecondaryContainer, share = 0.7f)
                        }
                    }
                    CappedFontScale { Text(stringResource(R.string.scan_title), style = MaterialTheme.typography.displaySmall) }
                    Spacer(Modifier.height(32.dp))
                }
                Text(
                    stringResource(R.string.scan_body),
                    Modifier.gutter().padding(vertical = 16.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            StatusBarScrim(Modifier.align(Alignment.TopStart))
        }
        Column(Modifier.gutter()) {
            if (error != null) ErrorMessage(error)
            PrimaryButton(
                stringResource(
                    when {
                        loading -> R.string.scan_loading
                        error != null -> R.string.retry_button
                        else -> R.string.scan_button
                    },
                ),
                onClick = onScan,
                enabled = !loading,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
    }
}

/** The user name and the menu. The icon stays in its corner, so a second tap in the same place closes the menu. */
@Composable
private fun Header(userName: String, loading: Boolean, onTasks: () -> Unit, onHistory: () -> Unit, onLogout: () -> Unit) {
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        // The buttons stay hidden behind the menu icon until it is tapped, then grow out to the left of it.
        // They move below the name, and then below each other, when there is no room.
        FlowRow(Modifier.weight(1f), Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.padding(end = 16.dp).heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) {
                Text(userName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
            AnimatedVisibility(
                menuOpen,
                enter = expandHorizontally(tween(220, easing = Out), Alignment.End) + fadeIn(tween(220, easing = Out)),
                exit = shrinkHorizontally(tween(160, easing = Out), Alignment.End) + fadeOut(tween(160, easing = Out)),
            ) {
                // Gap so a gloved thumb aimed at Zgodovina does not hit Odjava.
                FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    MenuButton(R.string.tasks, onTasks, enabled = !loading)
                    MenuButton(R.string.history, onHistory, enabled = !loading)
                    MenuButton(R.string.logout, onLogout)
                }
            }
        }
        // The 48 dp touch target reaches past the screen margin, so the icon bars end on it; the 2 dp and the
        // padding around the bars make the gap to the last button 16 dp, like the gaps between the buttons.
        MenuToggle(
            menuOpen,
            MaterialTheme.colorScheme.onSecondaryContainer,
            Modifier.padding(start = 2.dp).width(48.dp - MenuInset).wrapContentWidth(Alignment.Start, unbounded = true),
        ) { menuOpen = !menuOpen }
    }
}

@Composable
private fun MenuButton(@StringRes label: Int, onClick: () -> Unit, enabled: Boolean = true) =
    TextButton(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSecondaryContainer),
        // No side padding, so the last label ends on the screen margin.
        contentPadding = PaddingValues(vertical = 8.dp),
        modifier = Modifier.heightIn(min = 48.dp),
    ) {
        Text(stringResource(label), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Normal)
    }

private val Out = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

private val MenuGlyph = 20.dp

private val MenuInset = (48.dp - MenuGlyph) / 2

/** Three bars; tapping them opens or closes the menu. */
@Composable
private fun MenuToggle(open: Boolean, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val label = stringResource(if (open) R.string.menu_close else R.string.menu_open)
    Canvas(
        modifier
            .size(48.dp)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label; role = Role.Button },
    ) {
        val glyph = MenuGlyph.toPx()
        val bar = 2.dp.toPx()
        val x = (size.width - glyph) / 2
        val top = (size.height - (bar * 3 + 5.dp.toPx() * 2)) / 2
        for (i in 0..2) drawRect(color, Offset(x, top + i * (bar + 5.dp.toPx())), Size(glyph, bar))
    }
}

@Composable
internal fun ErrorMessage(error: String) = Row(
    Modifier
        .padding(top = 8.dp, bottom = 16.dp)
        .height(IntrinsicSize.Min)
        .semantics { liveRegion = LiveRegionMode.Polite },
) {
    Box(Modifier.width(3.dp).fillMaxHeight().background(MaterialTheme.colorScheme.error))
    Text(
        error,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.padding(start = 12.dp),
    )
}

/** Viewfinder side as a share of the shorter side of the space it is drawn in. */
internal const val VIEWFINDER_SHARE = 0.55f

/** Four corner brackets: the shape of a QR viewfinder without a fake camera feed. */
@Composable
internal fun ViewfinderMark(color: Color, share: Float = VIEWFINDER_SHARE) {
    Box(
        Modifier
            // Square that fits both ways, so it is not clipped in landscape.
            .fillMaxSize(share)
            .wrapContentSize()
            .aspectRatio(1f)
            .drawBehind {
                val arm = size.minDimension * 0.18f
                val w = 3.dp.toPx()
                fun corner(x: Float, y: Float, dx: Float, dy: Float) {
                    drawLine(color, Offset(x, y), Offset(x + dx * arm, y), w, StrokeCap.Square)
                    drawLine(color, Offset(x, y), Offset(x, y + dy * arm), w, StrokeCap.Square)
                }
                corner(0f, 0f, 1f, 1f)
                corner(size.width, 0f, -1f, 1f)
                corner(0f, size.height, 1f, -1f)
                corner(size.width, size.height, -1f, -1f)
            },
    )
}

@Preview(showSystemUi = true)
@Composable
private fun ScanPreview() = QScanTheme { Surface { ScanScreen("Ana Kovač", stringResource(R.string.error_invalid), false, {}, {}, {}, {}) } }
