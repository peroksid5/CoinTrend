package com.cointrend.presentation.ui.settings

import com.cointrend.presentation.theme.cardSurface
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.cointrend.presentation.theme.CoinTrendTheme

private const val MIN_PASSWORD_LENGTH = 8

/** Card with rounded corners used by the settings sections. */
@Composable
fun SettingsCard(
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .cardSurface(
                colors = CoinTrendTheme.colors,
                shape = MaterialTheme.shapes.large
            )
    ) {
        content()
    }
}

@Composable
fun SettingsSwitchItem(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontWeight = FontWeight.SemiBold,
                color = CoinTrendTheme.colors.primaryText,
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = description,
                color = CoinTrendTheme.colors.secondaryText,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(modifier = Modifier.size(8.dp))

        Switch(
            checked = checked,
            onCheckedChange = null, // The whole row handles the click
            colors = SwitchDefaults.colors(
                checkedThumbColor = CoinTrendTheme.colors.background,
                checkedTrackColor = CoinTrendTheme.colors.primaryText,
                uncheckedThumbColor = CoinTrendTheme.colors.secondaryText,
                uncheckedBorderColor = CoinTrendTheme.colors.secondaryText
            )
        )
    }
}

@Composable
fun SettingsActionItem(
    title: String,
    description: String,
    showDivider: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Text(
            text = title,
            fontWeight = FontWeight.SemiBold,
            color = CoinTrendTheme.colors.primaryText,
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = description,
            color = CoinTrendTheme.colors.secondaryText,
            style = MaterialTheme.typography.bodySmall
        )
    }

    if (showDivider) {
        HorizontalDivider(
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .alpha(.2f),
            color = CoinTrendTheme.colors.secondaryText
        )
    }
}

/**
 * Asks the backup password. For the export the password is asked twice and must be at
 * least [MIN_PASSWORD_LENGTH] characters long.
 */
@Composable
fun BackupPasswordDialog(
    isExport: Boolean,
    onConfirm: (password: CharArray) -> Unit,
    onDismiss: () -> Unit
) {
    // Not saved across configuration changes on purpose: passwords are not written to the saved state
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    // Password managers fill the password on import, and offer to generate and save it on export
    val autofillManager = LocalAutofillManager.current
    val passwordContentType = if (isExport) ContentType.NewPassword else ContentType.Password

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = CoinTrendTheme.colors.primaryText,
        focusedLabelColor = CoinTrendTheme.colors.primaryText,
        cursorColor = CoinTrendTheme.colors.primaryText
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = if (isExport) "Export backup" else "Import backup") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isExport) {
                        "Choose a password to encrypt the backup. It can't be recovered: without it the backup can't be imported."
                    } else {
                        "Your current settings and portfolio will be replaced by the content of the backup."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )

                OutlinedTextField(
                    modifier = Modifier.semantics { contentType = passwordContentType },
                    value = password,
                    onValueChange = {
                        password = it
                        error = null
                    },
                    label = { Text("Password") },
                    singleLine = true,
                    isError = error != null,
                    colors = textFieldColors,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )

                if (isExport) {
                    OutlinedTextField(
                        modifier = Modifier.semantics { contentType = ContentType.NewPassword },
                        value = confirmation,
                        onValueChange = {
                            confirmation = it
                            error = null
                        },
                        label = { Text("Repeat password") },
                        singleLine = true,
                        isError = error != null,
                        colors = textFieldColors,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )
                }

                val errorMessage = error
                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    error = when {
                        password.isEmpty() -> "Enter the password."
                        isExport && password.length < MIN_PASSWORD_LENGTH -> "Use at least $MIN_PASSWORD_LENGTH characters."
                        isExport && password != confirmation -> "The passwords don't match."
                        else -> null
                    }

                    if (error == null) {
                        // Shows the password manager "save password" prompt
                        autofillManager?.commit()
                        onConfirm(password.toCharArray())
                    }
                }
            ) {
                Text(
                    text = if (isExport) "Choose file" else "Import",
                    color = CoinTrendTheme.colors.primaryText
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    // Nothing to save when the dialog is cancelled
                    autofillManager?.cancel()
                    onDismiss()
                }
            ) {
                Text(text = "Cancel", color = CoinTrendTheme.colors.secondaryText)
            }
        }
    )
}

@Composable
fun SettingsMessageDialog(
    message: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { Text(text = message) },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "OK", color = CoinTrendTheme.colors.primaryText)
            }
        }
    )
}

@Composable
fun SettingsWorkingDialog() {
    AlertDialog(
        onDismissRequest = {},
        text = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = CoinTrendTheme.colors.primaryText
                )
                Spacer(modifier = Modifier.size(16.dp))
                Text(text = "Please wait…")
            }
        },
        confirmButton = {}
    )
}
