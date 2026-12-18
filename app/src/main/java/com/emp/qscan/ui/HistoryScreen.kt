package com.emp.qscan.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** [scans] is null while loading and after an [error]. */
@Composable
fun HistoryScreen(scans: List<PastScan>?, error: String?, onBack: () -> Unit, onRetry: () -> Unit) {
    BackHandler(onBack = onBack)
    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 8.dp),
    ) {
        BackButton(onBack)
        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            item {
                Text(
                    stringResource(R.string.history),
                    style = MaterialTheme.typography.displaySmall,
                    modifier = Modifier.padding(top = 16.dp, bottom = 12.dp),
                )
                if (error == null && scans.isNullOrEmpty()) {
                    Text(
                        stringResource(if (scans == null) R.string.scan_loading else R.string.history_empty),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
            items(scans.orEmpty()) { PastScanRow(it) }
        }
        if (error != null) {
            ErrorMessage(error)
            Button(
                onClick = onRetry,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).heightIn(min = 56.dp),
            ) {
                Text(stringResource(R.string.retry_button), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun PastScanRow(scan: PastScan) {
    // Merged so a screen reader reads each scan as one item.
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Text(scan.packageId, style = CodeStyle, modifier = Modifier.padding(top = 16.dp))
        Text(
            // In the time zone of the phone.
            SimpleDateFormat("d. M. yyyy, HH:mm", Locale.ROOT).format(scan.scannedAt),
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
