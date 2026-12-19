package com.emp.qscan.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.emp.qscan.CompletedTask
import com.emp.qscan.PastScan
import com.emp.qscan.R
import com.emp.qscan.TaskType
import com.emp.qscan.ui.theme.CodeStyle
import com.emp.qscan.ui.theme.QScanTheme
import java.util.Date

/** [scans] is null while loading and after an [error]. */
@Composable
fun HistoryScreen(scans: List<PastScan>?, error: String?, onBack: () -> Unit, onRetry: () -> Unit) =
    ListScreen(R.string.history, R.string.history_empty, scans, error, onBack, onRetry) { PastScanRow(it) }

@Composable
private fun PastScanRow(scan: PastScan) {
    // Merged so a screen reader reads each scan as one item.
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Text(scan.packageId, style = CodeStyle, modifier = Modifier.padding(top = 16.dp))
        Text(
            dateTime(scan.scannedAt),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp, bottom = 6.dp),
        )
        scan.completed.forEach { task ->
            Text(
                listOfNotNull(stringResource(task.type.label), task.location).joinToString(),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        if (scan.completed.isEmpty()) {
            Text(
                stringResource(R.string.history_none_completed),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HorizontalDivider(Modifier.padding(top = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Preview(showSystemUi = true)
@Composable
private fun HistoryPreview() = QScanTheme {
    Surface {
        HistoryScreen(
            listOf(
                PastScan(2, "PKG-000123", Date(), listOf(CompletedTask(TaskType.MOVE, "A-03-2"))),
                PastScan(1, "PKG-000121", Date(), emptyList()),
            ),
            null, {}, {},
        )
    }
}
