package com.emp.qscan.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.emp.qscan.R
import com.emp.qscan.ui.theme.QScanTheme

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
    val submit = { if (ready) onLogin(server, username.trim(), password) }

    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(40.dp))
        Text(stringResource(R.string.login_title), style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(24.dp))
        Input(R.string.login_username, username, { username = it }, KeyboardType.Ascii)
        Input(R.string.login_password, password, { password = it }, KeyboardType.Password, PasswordVisualTransformation())
        Input(
            R.string.login_server, server, { server = it }, KeyboardType.Uri,
            hint = R.string.login_server_hint, imeAction = ImeAction.Done, onDone = submit,
        )
        Spacer(Modifier.height(8.dp))
        if (error != null) ErrorMessage(stringResource(error))
        Button(
            onClick = submit,
            enabled = ready,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            Text(
                stringResource(if (loggingIn) R.string.login_busy else R.string.login_button),
                style = MaterialTheme.typography.titleMedium,
            )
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
) = OutlinedTextField(
    value = value,
    onValueChange = onChange,
    label = { Text(stringResource(label)) },
    supportingText = hint?.let { { Text(stringResource(it)) } },
    singleLine = true,
    visualTransformation = transformation,
    keyboardOptions = KeyboardOptions(KeyboardCapitalization.None, autoCorrectEnabled = false, keyboard, imeAction),
    keyboardActions = KeyboardActions(onDone = { onDone() }),
    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
)

@Preview(showSystemUi = true)
@Composable
private fun LoginPreview() = QScanTheme {
    Surface { LoginScreen("http://192.168.1.20:3000", R.string.error_credentials, false) { _, _, _ -> } }
}
