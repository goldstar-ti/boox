package com.tifunction.xo.muxlauncher.ui.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.tifunction.xo.muxlauncher.mux.LocalMux
import com.tifunction.xo.muxlauncher.mux.SignInResult
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.ruleBox
import com.tifunction.xo.muxlauncher.ui.widgets.cellsDp
import com.tifunction.xo.muxlauncher.ui.widgets.tap
import kotlinx.coroutines.launch

/**
 * Sign in to Mux: a user name, a password and one button. Each tap makes one attempt and
 * no more, because three wrong passwords in a row lock the account. The password lives only
 * in this panel's memory while it is open; the launcher keeps the session cookie Mux sends.
 */
@Composable
fun SignInPanel(modifier: Modifier) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val mux = LocalMux.current
    val scope = rememberCoroutineScope()
    var user by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<SignInResult?>(null) }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(cellsDp(1))) {
        LText(text.get("mux", "sign_in_title"), role = "heading")
        LText(text.get("mux", "sign_in_hint"), role = "body")
        Field(text.get("mux", "user_name"), user, { user = it }, secret = false)
        Field(text.get("mux", "password"), password, { password = it }, secret = true)
        val busy = mux.signingIn
        Box(
            Modifier
                .fillMaxWidth()
                .height(cellsDp(2))
                .background(env.colours.ink)
                .tap(
                    if (busy || user.isBlank() || password.isEmpty()) null else ({
                        scope.launch {
                            result = mux.signIn(user.trim(), password)
                            password = ""
                        }
                    }),
                ),
            contentAlignment = Alignment.Center,
        ) {
            LText(text.get("mux", if (busy) "signing_in" else "sign_in"), role = "button", color = env.colours.paper)
        }
        val why = when (result) {
            SignInResult.Refused -> "sign_in_failed"
            SignInResult.Gateway -> "sign_in_gateway"
            SignInResult.Unreachable -> "sign_in_unreachable"
            SignInResult.Done, null -> null
        }
        if (why != null) LText(text.get("mux", why), role = "body")
    }
}

// A boxed field of 2 cells with its label above it.
@Composable
private fun Field(label: String, value: String, onChange: (String) -> Unit, secret: Boolean) {
    val env = LocalLauncher.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        LText(label, role = "label")
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = env.type.style("body").copy(color = env.colours.ink),
            cursorBrush = SolidColor(env.colours.ink),
            visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(keyboardType = if (secret) KeyboardType.Password else KeyboardType.Text),
            modifier = Modifier.fillMaxWidth().height(cellsDp(2)).ruleBox(env.rules.frame, env.colours.ink).padding(horizontal = 8.dp),
            decorationBox = { field -> Box(contentAlignment = Alignment.CenterStart) { field() } },
        )
    }
}
