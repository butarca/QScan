package com.emp.qscan.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emp.qscan.PackageInfo
import com.emp.qscan.R
import com.emp.qscan.Task
import com.emp.qscan.TaskType
import com.emp.qscan.ui.theme.CodeStyle
import com.emp.qscan.ui.theme.QScanTheme

@Composable
fun PackageScreen(info: PackageInfo, error: String?, saving: Boolean, onBack: () -> Unit, onDone: () -> Unit) {
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().belowHero()) {
        Box(Modifier.weight(1f)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            // What to do and where: the whole top of the screen, in text for a glance from arm's length.
            HeroField {
                BackButton(onBack, MaterialTheme.colorScheme.onSecondaryContainer)
                Text(info.id, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(32.dp))
                // Read aloud when the next step replaces the completed one.
                Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                    if (info.task == null) {
                        Text(stringResource(R.string.package_all_done), style = MaterialTheme.typography.headlineMedium)
                    } else {
                        Steps(info.task.step, info.stepCount)
                        CappedFontScale { Text(stringResource(info.task.type.label), style = MaterialTheme.typography.displayLarge) }
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(info.task.type.hint), style = MaterialTheme.typography.bodyLarge)
                        info.task.location?.let { ShelfTag(it) }
                    }
                }
                Spacer(Modifier.height(40.dp))
            }
            Column(Modifier.gutter().padding(top = 32.dp)) {
                info.date?.let { Field(R.string.package_date, formatDate(it)) }
                info.note?.let { Field(R.string.package_note, it) }
            }
        }
        StatusBarScrim(Modifier.align(Alignment.TopStart))
        }
        if (error != null) Box(Modifier.gutter()) { ErrorMessage(error) }
        PrimaryButton(
            stringResource(
                when {
                    saving -> R.string.package_saving
                    info.task == null -> R.string.package_next
                    info.task.step < info.stepCount -> R.string.package_done_step
                    else -> R.string.package_done
                },
            ),
            onClick = onDone,
            enabled = !saving,
            modifier = Modifier.gutter().padding(vertical = 8.dp),
        )
    }
}

@Composable
internal fun BackButton(onBack: () -> Unit, color: Color = MaterialTheme.colorScheme.primary, modifier: Modifier = Modifier) = TextButton(
    onClick = onBack,
    colors = ButtonDefaults.textButtonColors(contentColor = color),
    // No side padding, so the label starts on the screen margin like the text below it.
    contentPadding = PaddingValues(vertical = 8.dp),
    modifier = modifier.heightIn(min = 48.dp),
) {
    BackLabel()
}

/** The arrow is drawn to the size and weight of the text, because the font's own arrow is small and sits low. */
@Composable
internal fun BackLabel() = Row(verticalAlignment = Alignment.CenterVertically) {
    val style = MaterialTheme.typography.titleSmall
    val color = LocalContentColor.current
    val em = with(LocalDensity.current) { style.fontSize.toDp() }
    Canvas(Modifier.size(em * 1.1f, em * 0.8f)) {
        val stroke = Stroke((em * 0.12f).toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val inset = stroke.width / 2
        val mid = size.height / 2
        val path = Path().apply {
            moveTo(mid + inset, inset)
            lineTo(inset, mid)
            lineTo(mid + inset, size.height - inset)
            moveTo(inset, mid)
            lineTo(size.width - inset, mid)
        }
        drawPath(path, color, style = stroke)
    }
    Spacer(Modifier.width(em * 0.5f))
    Text(stringResource(R.string.back), style = style)
}

/** One square per step, filled up to the current one. The text beside it says the same, so the squares are not read aloud. */
@Composable
private fun Steps(step: Int, count: Int) = Row(
    Modifier.padding(bottom = 12.dp),
    Arrangement.spacedBy(12.dp),
    Alignment.CenterVertically,
) {
    val ink = MaterialTheme.colorScheme.onSecondaryContainer
    if (count <= 8) {
        Row(Modifier.clearAndSetSemantics {}, Arrangement.spacedBy(4.dp)) {
            repeat(count) { i ->
                Box(Modifier.size(12.dp).then(if (i < step) Modifier.background(ink) else Modifier.border(2.dp, ink)))
            }
        }
    }
    Text(stringResource(R.string.package_step, step, count), style = MaterialTheme.typography.labelMedium)
}

/** The shelf is what the worker walks to on a move: a brown label stuck on the field, set larger than anything but the step. */
@Composable
private fun ShelfTag(location: String) = Column(Modifier.padding(top = 32.dp)) {
    Text(stringResource(R.string.package_location), style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(bottom = 8.dp))
    CappedFontScale {
        Text(
            location,
            style = CodeStyle.copy(fontSize = 48.sp, lineHeight = 56.sp),
            color = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.extraSmall)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun Field(label: Int, value: String, style: TextStyle = MaterialTheme.typography.titleLarge) {
    // The value drops below its label when large text or a long note leaves no room beside it.
    FlowRow(Modifier.fillMaxWidth().padding(bottom = 24.dp), Arrangement.spacedBy(16.dp)) {
        Text(
            stringResource(label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.widthIn(min = 80.dp).padding(top = 4.dp),
        )
        Text(value, style = style)
    }
}

/** 2026-11-26 → 26. 11. 2026 (Slovenian convention). Input is already ISO-validated by readPackage. */
private fun formatDate(iso: String): String = iso.split("-").let { (y, m, d) -> "${d.toInt()}. ${m.toInt()}. $y" }

@Preview(showSystemUi = true)
@Composable
private fun PackagePreview() = QScanTheme {
    Surface {
        PackageScreen(
            PackageInfo("PKG-000123", "2026-11-26", "Krhko, ne zlagaj.", 3, Task(4, 2, TaskType.MOVE, "A-03-2")),
            null, false, {}, {},
        )
    }
}
