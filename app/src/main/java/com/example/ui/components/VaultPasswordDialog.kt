package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.CrimsonBanned

enum class VaultDialogMode {
    SETUP,
    UNLOCK,
    CHANGE
}

/**
 * Password gate dialog for Hidden Notes & Hidden Collections.
 * Backed by salted SHA-256 verification stored locally in DataStore (never plaintext).
 */
@Composable
fun VaultPasswordDialog(
    mode: VaultDialogMode,
    title: String = when (mode) {
        VaultDialogMode.SETUP -> "Create Hidden Password"
        VaultDialogMode.UNLOCK -> "Unlock Hidden Vault"
        VaultDialogMode.CHANGE -> "Change Vault Password"
    },
    subtitle: String = when (mode) {
        VaultDialogMode.SETUP -> "Set a password (4+ characters) to open hidden notes and collections."
        VaultDialogMode.UNLOCK -> "Enter your password to view hidden notes and collections."
        VaultDialogMode.CHANGE -> "Enter your current password, then choose a new one."
    },
    errorMessage: String? = null,
    onDismiss: () -> Unit,
    onSubmitUnlock: (String) -> Unit = {},
    onSubmitSetup: (String) -> Unit = {},
    onSubmitChange: (oldPass: String, newPass: String) -> Unit = { _, _ -> },
    onRemovePassword: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    var currentPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirmPass by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val visual = if (showPass) VisualTransformation.None else PasswordVisualTransformation()
    val shownError = localError ?: errorMessage

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = title,
                            color = colors.onSurface,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = colors.onSurfaceVariant)
                    }
                }

                Text(
                    text = subtitle,
                    color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )

                if (mode == VaultDialogMode.UNLOCK || mode == VaultDialogMode.CHANGE) {
                    OutlinedTextField(
                        value = currentPass,
                        onValueChange = {
                            currentPass = it
                            localError = null
                        },
                        label = { Text(if (mode == VaultDialogMode.CHANGE) "Current Password" else "Password") },
                        singleLine = true,
                        visualTransformation = visual,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { showPass = !showPass }) {
                                Icon(
                                    imageVector = if (showPass) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showPass) "Hide password" else "Show password"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vault_current_password_input")
                    )
                }

                if (mode == VaultDialogMode.SETUP || mode == VaultDialogMode.CHANGE) {
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = {
                            newPass = it
                            localError = null
                        },
                        label = { Text(if (mode == VaultDialogMode.CHANGE) "New Password" else "Password") },
                        singleLine = true,
                        visualTransformation = visual,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { showPass = !showPass }) {
                                Icon(
                                    imageVector = if (showPass) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showPass) "Hide password" else "Show password"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vault_new_password_input")
                    )
                    OutlinedTextField(
                        value = confirmPass,
                        onValueChange = {
                            confirmPass = it
                            localError = null
                        },
                        label = { Text("Confirm Password") },
                        singleLine = true,
                        visualTransformation = visual,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vault_confirm_password_input")
                    )
                }

                if (!shownError.isNullOrBlank()) {
                    Text(
                        text = shownError,
                        color = CrimsonBanned,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            when (mode) {
                                VaultDialogMode.UNLOCK -> {
                                    if (currentPass.trim().isEmpty()) {
                                        localError = "Enter your password."
                                    } else {
                                        onSubmitUnlock(currentPass.trim())
                                    }
                                }
                                VaultDialogMode.SETUP -> {
                                    val p = newPass.trim()
                                    val c = confirmPass.trim()
                                    when {
                                        p.length < 4 -> localError = "Use at least 4 characters."
                                        p != c -> localError = "Passwords do not match."
                                        else -> onSubmitSetup(p)
                                    }
                                }
                                VaultDialogMode.CHANGE -> {
                                    val oldP = currentPass.trim()
                                    val p = newPass.trim()
                                    val c = confirmPass.trim()
                                    when {
                                        oldP.isEmpty() -> localError = "Enter your current password."
                                        p.length < 4 -> localError = "New password needs 4+ characters."
                                        p != c -> localError = "New passwords do not match."
                                        else -> onSubmitChange(oldP, p)
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("vault_password_submit")
                    ) {
                        Text(
                            when (mode) {
                                VaultDialogMode.UNLOCK -> "Unlock"
                                VaultDialogMode.SETUP -> "Save Lock"
                                VaultDialogMode.CHANGE -> "Update"
                            }
                        )
                    }
                }

                if (mode == VaultDialogMode.CHANGE && onRemovePassword != null) {
                    OutlinedButton(
                        onClick = onRemovePassword,
                        border = BorderStroke(1.dp, CrimsonBanned.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Remove Vault Password", color = CrimsonBanned)
                    }
                }
            }
        }
    }
}
