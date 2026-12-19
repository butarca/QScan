package com.emp.qscan.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.emp.qscan.OpenTask
import com.emp.qscan.R
import com.emp.qscan.TaskType
import com.emp.qscan.ui.theme.CodeStyle
import com.emp.qscan.ui.theme.QScanTheme
import java.util.Date

/** [tasks] is null while loading and after an [error]. */
@Composable
fun TasksScreen(tasks: List<OpenTask>?, error: String?, onBack: () -> Unit, onRetry: () -> Unit) {
    // shortcut: "late" is decided when the list arrives, not while it stays open; reopening the list updates it
    val now = remember(tasks) { Date() }
    ListScreen(R.string.tasks, R.string.tasks_empty, tasks, error, onBack, onRetry) { OpenTaskRow(it, now) }
}

@Composable
private fun OpenTaskRow(task: OpenTask, now: Date) {
    val late = task.dueAt?.before(now) == true
    // Merged so a screen reader reads each task as one item.
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Text(task.packageId, style = CodeStyle, modifier = Modifier.padding(top = 16.dp))
        Text(
            listOfNotNull(stringResource(task.type.label), task.location).joinToString(),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 2.dp, bottom = 2.dp),
        )
        Text(
            when {
                task.dueAt == null -> stringResource(R.string.tasks_no_due)
                late -> stringResource(R.string.tasks_late, dateTime(task.dueAt))
                else -> stringResource(R.string.tasks_due, dateTime(task.dueAt))
            },
            style = MaterialTheme.typography.bodyMedium,
            color = if (late) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (late) FontWeight.Bold else null,
        )
        HorizontalDivider(Modifier.padding(top = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Preview(showSystemUi = true)
@Composable
private fun TasksPreview() = QScanTheme {
    Surface {
        TasksScreen(
            listOf(
                OpenTask("PKG-000121", TaskType.INSPECT, "Prevzem B", Date(0)),
                OpenTask("PKG-000123", TaskType.MOVE, "A-03-2", Date(4_102_444_800_000)),
                OpenTask("PKG-000130", TaskType.SHIP, "Rampa 2", null),
            ),
            null, {}, {},
        )
    }
}
