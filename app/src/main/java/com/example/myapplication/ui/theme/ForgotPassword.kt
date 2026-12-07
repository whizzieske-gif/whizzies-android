package com.example.myapplication

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ForgotPasswordDialog(startEmail: String, onClose: () -> Unit) {
    var email by remember { mutableStateOf(startEmail) }
    var code by remember { mutableStateOf("") }
    var pw by remember { mutableStateOf("") }
    var step by remember { mutableStateOf(1) }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun run(work: () -> Unit, done: () -> Unit) {
        busy = true; msg = null
        scope.launch {
            try {
                withContext(Dispatchers.IO) { work() }
                done()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                msg = e.message
            } finally {
                busy = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Reset password") },
        text = {
            Column {
                if (step == 3) {
                    Text("Password changed. Close the app completely, open it again and sign in.")
                } else {
                    OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true, enabled = step == 1)
                    if (step == 2) {
                        Spacer(Modifier.height(8.dp))
                        Text("Enter the code sent to your email.")
                        OutlinedTextField(code, { code = it.trim() }, label = { Text("Code") }, singleLine = true)
                        OutlinedTextField(
                            pw, { pw = it }, label = { Text("New password (min 6)") }, singleLine = true,
                            visualTransformation = PasswordVisualTransformation()
                        )
                    }
                }
                msg?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            if (step == 1) TextButton(
                enabled = !busy && email.contains("@"),
                onClick = { run({ Backend.sendResetCode(email.trim()) }) { step = 2 } }
            ) { Text("Send code") }
            if (step == 2) TextButton(
                enabled = !busy && code.length >= 6 && pw.length >= 6,
                onClick = { run({ Backend.resetPassword(email.trim(), code, pw) }) { step = 3 } }
            ) { Text("Change password") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Close") } }
    )
}
