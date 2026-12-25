package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun EditProfileDialog(
    initialDisplayName: String,
    initialUsername: String,
    initialBio: String,
    initialPhone: String,
    initialBirthday: String,
    onDismiss: () -> Unit,
    onSave: (displayName: String, username: String, bio: String, phone: String, birthday: String) -> Unit,
) {
    var nameInput by remember { mutableStateOf(initialDisplayName) }
    var usernameInput by remember { mutableStateOf(initialUsername) }
    var bioInput by remember { mutableStateOf(initialBio) }
    var phoneInput by remember { mutableStateOf(initialPhone) }
    var birthdayInput by remember { mutableStateOf(initialBirthday) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Info") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 60) nameInput = it },
                    label = { Text("Display name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = usernameInput,
                    onValueChange = { if (it.length <= 32) usernameInput = it },
                    label = { Text("Username") },
                    prefix = { Text("@") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = { if (it.length <= 32) phoneInput = it },
                    label = { Text("Mobile") },
                    placeholder = { Text("+1 555 010 2030") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = birthdayInput,
                    onValueChange = { if (it.length <= 60) birthdayInput = it },
                    label = { Text("Birthday") },
                    placeholder = { Text("Dec 29, 2003") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = bioInput,
                    onValueChange = { if (it.length <= 160) bioInput = it },
                    label = { Text("Bio") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        nameInput.trim(),
                        usernameInput.trim(),
                        bioInput.trim(),
                        phoneInput.trim(),
                        birthdayInput.trim(),
                    )
                },
                enabled = nameInput.trim().isNotEmpty(),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
