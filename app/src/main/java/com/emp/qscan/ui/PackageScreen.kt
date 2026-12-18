package com.emp.qscan.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.emp.qscan.PackageInfo
import com.emp.qscan.R
import com.emp.qscan.Task
import com.emp.qscan.TaskType
import com.emp.qscan.ui.theme.CodeStyle
import com.emp.qscan.ui.theme.QScanTheme

@Composable
fun PackageScreen(info: PackageInfo, error: String?, saving: Boolean, onBack: () -> Unit, onDone: () -> Unit) {
    BackHandler(onBack = onBack)
    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 8.dp),
    ) {
        BackButton(onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(16.dp))
            Label(R.string.package_eyebrow)
            Text(info.id, style = CodeStyle.copy(fontSize = MaterialTheme.typography.headlineMedium.fontSize))
            Divider()
            // Read aloud when the next step replaces the completed one.
            Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                if (info.task == null) {
                    Text(stringResource(R.string.package_all_done), style = MaterialTheme.typography.headlineSmall)
                } else {
                    Label(R.string.package_step, info.task.step, info.stepCount)
                    Text(
                        stringResource(info.task.type.label),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(stringResource(info.task.type.hint), style = MaterialTheme.typography.bodyLarge)
                }
            }
            Divider()
            info.task?.location?.let { Field(R.string.package_location, it, CodeStyle) }
            info.date?.let { Field(R.string.package_date, formatDate(it)) }
            info.note?.let { Field(R.string.package_note, it) }
        }
        if (error != null) ErrorMessage(error)
        Button(
            onClick = onDone,
            enabled = !saving,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).heightIn(min = 56.dp),
        ) {
            Text(
                stringResource(
                    when {
                        saving -> R.string.package_saving
                        info.task == null -> R.string.package_next
                        info.task.step < info.stepCount -> R.string.package_done_step
                        else -> R.string.package_done
                    },
                ),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
internal fun BackButton(onBack: () -> Unit) = TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
    Text("← " + stringResource(R.string.back), style = MaterialTheme.typography.titleSmall)
}

@Composable
private fun Label(res: Int, vararg args: Any) = Text(
    stringResource(res, *args).uppercase(),
    style = MaterialTheme.typography.labelMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier.padding(bottom = 6.dp),
)

@Composable
private fun Divider() = HorizontalDivider(Modifier.padding(vertical = 24.dp), color = MaterialTheme.colorScheme.outlineVariant)

@Composable
private fun Field(label: Int, value: String, style: TextStyle = MaterialTheme.typography.titleLarge) {
    Row(Modifier.fillMaxWidth().padding(bottom = 20.dp)) {
        Column(Modifier.width(96.dp)) { Label(label) }
        Text(value, style = style, modifier = Modifier.weight(1f))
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
