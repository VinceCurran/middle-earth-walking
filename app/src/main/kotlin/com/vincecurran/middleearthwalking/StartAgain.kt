package com.vincecurran.middleearthwalking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp

/** The word to type before the journey starts again, so that a stray tap can't lose it. */
internal const val START_AGAIN_WORD = "ACCEPT"

/** Whether [typed] is the word. Capitals and the space a keyboard may add don't matter. */
internal fun confirmsStartAgain(typed: String): Boolean = typed.trim().equals(START_AGAIN_WORD, ignoreCase = true)

@Composable
internal fun StartAgainDialog(onStartAgain: () -> Unit, onDismiss: () -> Unit) {
    var typed by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Start again?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Your journey goes back to the start of the road, counting from now. Save a backup first if you may want it back.")
                OutlinedTextField(
                    typed,
                    { typed = it },
                    Modifier.fillMaxWidth(),
                    label = { Text("Type $START_AGAIN_WORD to start again") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false),
                )
            }
        },
        confirmButton = { TextButton(onStartAgain, enabled = confirmsStartAgain(typed)) { Text("Start again") } },
        dismissButton = { TextButton(onDismiss) { Text("Keep walking") } },
    )
}
