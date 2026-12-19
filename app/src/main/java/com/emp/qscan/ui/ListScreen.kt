package com.emp.qscan.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.emp.qscan.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** A list from the server under a [title]. [items] is null while loading and after an [error]. */
@Composable
internal fun <T> ListScreen(
    @StringRes title: Int,
    @StringRes empty: Int,
    items: List<T>?,
    error: String?,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    row: @Composable (T) -> Unit,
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
                    )
                }
            }
            items(items.orEmpty()) { row(it) }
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

/** Date and time in the time zone of the phone. */
internal fun dateTime(date: Date): String = SimpleDateFormat("d. M. yyyy, HH:mm", Locale.ROOT).format(date)
