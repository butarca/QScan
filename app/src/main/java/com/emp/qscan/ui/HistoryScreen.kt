package com.emp.qscan.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.emp.qscan.CompletedTask
import com.emp.qscan.PastScan
import com.emp.qscan.R
import com.emp.qscan.TaskType
import com.emp.qscan.ui.theme.QScanTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** [scans] is null while loading and after an [error]. */
@Composable
fun HistoryScreen(scans: List<PastScan>?, error: String?, onBack: () -> Unit, onRetry: () -> Unit) =
    ListScreen(R.string.history, R.string.history_empty, scans, error, onBack, onRetry) { all ->
        // In the time zone of the phone, one rail for each day.
        all.groupBy { DAY.format(it.scannedAt) }.forEach { (day, onDay) ->
            item(key = day) {
                Text(
                    day,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 24.dp, bottom = 12.dp),
                )
            }
            itemsIndexed(onDay, key = { _, scan -> scan.id }) { i, scan ->
                PastScanRow(scan, first = i == 0, last = i == onDay.lastIndex)
            }
        }
    }

private val DAY = SimpleDateFormat("d. M. yyyy", Locale.ROOT)
private val TIME = SimpleDateFormat("HH:mm", Locale.ROOT)

@Composable
private fun PastScanRow(scan: PastScan, first: Boolean, last: Boolean) {
    val done = scan.completed.isNotEmpty()
    RailRow(first, last, filled = done) {
        // The time goes under the code when large text leaves no room beside it.
        FlowRow(Modifier.fillMaxWidth().padding(bottom = 4.dp), Arrangement.SpaceBetween, Arrangement.spacedBy(2.dp)) {
            Text(scan.packageId, style = MaterialTheme.typography.titleMedium)
            Text(TIME.format(scan.scannedAt), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        scan.completed.forEach { task ->
            Text(
                listOfNotNull(stringResource(task.type.label), task.location).joinToString(),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        if (!done) {
            Text(
                stringResource(R.string.history_none_completed),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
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
