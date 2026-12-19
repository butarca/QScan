package com.emp.qscan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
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
    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        // The buttons move below the name, and then below each other, when large text leaves no room.
        FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
            Text(userName, style = MaterialTheme.typography.titleMedium)
            FlowRow {
                TextButton(onClick = onTasks, enabled = !loading, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.tasks), style = MaterialTheme.typography.titleSmall)
                }
                TextButton(onClick = onHistory, enabled = !loading, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.history), style = MaterialTheme.typography.titleSmall)
                }
                TextButton(onClick = onLogout, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.logout), style = MaterialTheme.typography.titleSmall)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.scan_title), style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.scan_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // Clipped because the frame ignores the box when large text leaves it no height.
        Box(Modifier.weight(1f).fillMaxWidth().clipToBounds(), contentAlignment = Alignment.Center) {
            ViewfinderMark(MaterialTheme.colorScheme.outlineVariant)
        }
        if (error != null) ErrorMessage(error)
        Button(
            onClick = onScan,
            enabled = !loading,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            Text(
                stringResource(
                    when {
                        loading -> R.string.scan_loading
                        error != null -> R.string.retry_button
                        else -> R.string.scan_button
                    },
                ),
                style = MaterialTheme.typography.titleMedium,
            )
        }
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
internal fun ViewfinderMark(color: Color) {
    Box(
        Modifier
            // Square that fits both ways, so it is not clipped in landscape.
            .fillMaxSize(VIEWFINDER_SHARE)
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
