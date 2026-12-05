package com.example.reka.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * "New journal" form in a sheet that slides up from the bottom.
 * Tapping outside, swiping down, pressing Back or Cancel closes it.
 *
 * @param isSaving true while the journal is being sent
 * @param errorMessage why saving failed, or null
 * @param onDismiss closes the sheet
 * @param onSubmit receives the title, description and favorite values
 */
@OptIn(ExperimentalMaterial3Api::class)  // bottom sheet is still marked experimental
@Composable
fun AddJournalSheet(
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSubmit: (title: String, description: String, favorite: Boolean) -> Unit
) {
    // Form state, like useState for each input.
    // It starts empty every time the sheet opens.
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var favorite by remember { mutableStateOf(false) }

    // Used to focus the title field (like useRef + ref.current.focus())
    val titleFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    // The button works only with a title, and not while saving
    val canSubmit = title.isNotBlank() && !isSaving

    ModalBottomSheet(
        onDismissRequest = onDismiss,  // runs on tap outside, swipe down or Back
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),  // open fully
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        // Open the keyboard once the sheet has had a moment to appear
        LaunchedEffect(Unit) {
            delay(300)  // milliseconds
            titleFocus.requestFocus()
            keyboard?.show()
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())  // scrolls if space is tight
                .padding(start = 24.dp, end = 24.dp, bottom = 16.dp)
        ) {
            Text(
                "New journal",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(16.dp))

            // A controlled input, like <input value={title} onChange={...} />
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },  // "it" is the new text
                label = { Text("Title") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next  // keyboard button jumps to the next field
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(titleFocus)
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                minLines = 3,
                maxLines = 5,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))

            // The whole row is tappable, not only the switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = favorite,
                        onValueChange = { favorite = it },
                        role = Role.Switch
                    )
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Add to favorites", modifier = Modifier.weight(1f))
                Switch(checked = favorite, onCheckedChange = null)  // the row handles taps
            }

            if (errorMessage != null) {
                Text(errorMessage, color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(12.dp))

            Button(
                onClick = { onSubmit(title.trim(), description.trim(), favorite) },
                enabled = canSubmit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text("Add journal")
                }
            }

            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Cancel")
            }
        }
    }
}