package com.emp.qscan.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emp.qscan.R
import com.emp.qscan.ui.theme.CodeStyle
import com.emp.qscan.ui.theme.QScanTheme

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LoginScreen(
    savedServer: String,
    @StringRes error: Int?,
    loggingIn: Boolean,
    onLogin: (server: String, username: String, password: String) -> Unit,
) {
    var server by rememberSaveable { mutableStateOf(savedServer) }
    var username by rememberSaveable { mutableStateOf("") }
    // Not saveable: Android may write saved state to disk.
    var password by remember { mutableStateOf("") }
    val ready = !loggingIn && server.isNotBlank() && username.isNotBlank() && password.isNotEmpty()
    val focus = LocalFocusManager.current
    // The error the page has scrolled to. Saved, so a rotation does not scroll again; a new screen (session expired) does.
    var shown by rememberSaveable { mutableStateOf<Int?>(null) }
    val bottom = remember { BringIntoViewRequester() }
    // On a short screen the error can be below the fold, for example on a new screen after the session ended.
    LaunchedEffect(error, loggingIn) { if (error != null && !loggingIn && error != shown) { withFrameNanos { }; bottom.bringIntoView(); shown = error } }
    val submit = {
        if (ready) {
            shown = null
            focus.clearFocus() // Closes the keyboard, or an error message would appear behind it.
            onLogin(server, username.trim(), password)
        }
    }

    val scroll = rememberScrollState()
    val density = LocalDensity.current
    val statusTop = WindowInsets.statusBars.getTop(density)
    // A phone in landscape: a lower field leaves room for the inputs.
    val short = with(density) { LocalWindowInfo.current.containerSize.height.toDp() } < 480.dp
    // An input asks only for its cursor to be visible. This adds its label above and its line below,
    // and stops it below the status bar, not under it.
    val inputSpec = LocalBringIntoViewSpec.current
    val pageSpec = remember(statusTop, density) {
        val above = with(density) { 28.sp.toPx() }
        val below = with(density) { 8.dp.toPx() }
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float) =
                super.calculateScrollDistance(offset - statusTop - above, above + size + below, containerSize - statusTop)
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize().belowHero()) {
        CompositionLocalProvider(LocalBringIntoViewSpec provides pageSpec) {
            // The button sits at the bottom, in reach of the thumb. It scrolls with the page,
            // because above the keyboard in landscape there is only room for one input.
            Column(Modifier.verticalScroll(scroll).heightIn(min = maxHeight), Arrangement.SpaceBetween) {
                Column {
                    Hero(short, statusTop)
                    Column(Modifier.gutter()) {
                        Spacer(Modifier.height(32.dp))
                        Text(stringResource(R.string.login_title), style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.height(24.dp))
                        // The inputs scroll sideways by the normal rule.
                        CompositionLocalProvider(LocalBringIntoViewSpec provides inputSpec) {
                            Input(R.string.login_username, username, { username = it }, KeyboardType.Ascii)
                            Input(R.string.login_password, password, { password = it }, KeyboardType.Password, PasswordVisualTransformation())
                            Input(
                                R.string.login_server, server, { server = it }, KeyboardType.Uri,
                                hint = R.string.login_server_hint, imeAction = ImeAction.Done, onDone = submit,
                            )
                        }
                    }
                }
                Column(Modifier.gutter().bringIntoViewRequester(bottom)) {
                    Spacer(Modifier.height(8.dp))
                    if (error != null) ErrorMessage(stringResource(error))
                    PrimaryButton(
                        stringResource(if (loggingIn) R.string.login_busy else R.string.login_button),
                        onClick = submit,
                        enabled = ready,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
            }
        }
        // Only once the page has scrolled: at the top the matrix runs under the status bar.
        if (scroll.canScrollBackward) StatusBarScrim(Modifier.align(Alignment.TopStart))
    }
}

/** The field with the app name; [short] leaves out the tagline. */
@Composable
private fun Hero(short: Boolean, statusTop: Int) {
    val density = LocalDensity.current
    HeroField {
        // The matrix is cut off by the right and top screen edges and the bottom of the field, like a code cut from a label;
        // the name sits under it on the left. Only the bottom is clipped here, so the matrix can run under the status bar and past the margin.
        Box(
            Modifier.fillMaxWidth().height(if (short) 96.dp else 208.dp).drawWithContent {
                clipRect(left = -4000f, top = -statusTop.toFloat(), right = size.width + 4000f, bottom = size.height) {
                    this@drawWithContent.drawContent()
                }
            },
        ) {
            ModuleMatrix(
                MaterialTheme.colorScheme.onSecondaryContainer,
                Modifier.align(Alignment.BottomStart).offset(x = 172.dp, y = (-16).dp).requiredSize(300.dp),
            )
            // The status icons are dark: the matrix only shows faintly behind them, or they cannot be read.
            Spacer(
                Modifier.align(Alignment.TopEnd)
                    .offset(x = 24.dp, y = with(density) { -statusTop.toDp() })
                    .size(88.dp, with(density) { statusTop.toDp() })
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.86f)),
            )
            if (!short) CappedFontScale {
                Text(
                    stringResource(R.string.login_tagline),
                    Modifier.padding(top = 24.dp).width(140.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            // The name is a logo: it keeps one size, or it would run into the matrix at large font scales.
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1f)) {
                Text(
                    stringResource(R.string.app_name),
                    Modifier.align(Alignment.BottomStart).padding(bottom = 28.dp),
                    style = CodeStyle.copy(fontSize = 46.sp, lineHeight = 52.sp),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun Input(
    @StringRes label: Int,
    value: String,
    onChange: (String) -> Unit,
    keyboard: KeyboardType,
    transformation: VisualTransformation = VisualTransformation.None,
    @StringRes hint: Int? = null,
    imeAction: ImeAction = ImeAction.Next,
    onDone: () -> Unit = {},
) = TextField(
    value = value,
    onValueChange = onChange,
    label = { Text(stringResource(label)) },
    supportingText = hint?.let { { Text(stringResource(it)) } },
    singleLine = true,
    visualTransformation = transformation,
    keyboardOptions = KeyboardOptions(KeyboardCapitalization.None, autoCorrectEnabled = false, keyboard, imeAction),
    keyboardActions = KeyboardActions(onDone = { onDone() }),
    shape = MaterialTheme.shapes.extraSmall,
    // A tonal block: no outline and no underline, only the focused field gets a line.
    colors = TextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        errorContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        focusedIndicatorColor = MaterialTheme.colorScheme.outline,
        unfocusedIndicatorColor = Color.Transparent,
        errorIndicatorColor = MaterialTheme.colorScheme.error,
        cursorColor = MaterialTheme.colorScheme.primary,
    ),
    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
)

@Preview(showSystemUi = true)
@Composable
private fun LoginPreview() = QScanTheme {
    Surface { LoginScreen("http://192.168.1.20:3000", R.string.error_credentials, false) { _, _, _ -> } }
}
