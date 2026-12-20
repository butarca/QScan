package com.emp.qscan.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.emp.qscan.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** A list from the server under a [title]. [items] is null while loading and after an [error]; [rows] adds the rows. */
@Composable
internal fun <T> ListScreen(
    @StringRes title: Int,
    @StringRes empty: Int,
    items: List<T>?,
    error: String?,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    rows: LazyListScope.(List<T>) -> Unit,
) {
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
                    stringResource(title),
                    style = MaterialTheme.typography.displaySmall,
                    modifier = Modifier.padding(top = 16.dp, bottom = 12.dp),
                )
                if (error == null && items.isNullOrEmpty()) {
                    Text(
                        stringResource(if (items == null) R.string.scan_loading else empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            rows(items.orEmpty())
        }
        if (error != null) {
            ErrorMessage(error)
            PrimaryButton(stringResource(R.string.retry_button), onClick = onRetry, modifier = Modifier.padding(vertical = 8.dp))
        }
    }
}

private val NODE = 12.dp
private val RAIL = 28.dp

/**
 * One row on a rail: a square joins the rows of a group, so the rail separates them, not lines or boxes.
 * The square is filled when [filled] and an outline when not; the row's text says the same.
 */
@Composable
internal fun RailRow(
    first: Boolean,
    last: Boolean,
    filled: Boolean,
    color: Color = MaterialTheme.colorScheme.primary,
    content: @Composable ColumnScope.() -> Unit,
) {
    val rail = MaterialTheme.colorScheme.outlineVariant
    // Merged so a screen reader reads each row as one item.
    Row(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .drawBehind {
                // The rail starts at the first square and ends at the last.
                val x = NODE.toPx() / 2
                val mid = NODE.toPx() / 2 + 6.dp.toPx()
                drawLine(rail, Offset(x, if (first) mid else 0f), Offset(x, if (last) mid else size.height), 2.dp.toPx())
            },
    ) {
        Box(
            Modifier
                .padding(top = 6.dp)
                .size(NODE)
                .then(if (filled) Modifier.background(color) else Modifier.background(MaterialTheme.colorScheme.background).border(2.dp, color)),
        )
        Column(Modifier.padding(start = RAIL - NODE).padding(bottom = 24.dp).fillMaxWidth(), content = content)
    }
}

/** Date and time in the time zone of the phone. The format is not kept, because it would also keep an old time zone. */
internal fun dateTime(date: Date, pattern: String = "d. M. yyyy, HH:mm"): String = SimpleDateFormat(pattern, Locale.ROOT).format(date)
