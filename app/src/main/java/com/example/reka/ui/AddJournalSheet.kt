package com.example.reka.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.reka.data.JournalCategories
import com.example.reka.data.TestItem
import kotlinx.coroutines.delay

/** Isi form yang dikirim ke HomeScreen saat tombol simpan ditekan */
data class JournalForm(
    val title: String,
    val description: String,
    val favorite: Boolean,
    val category: String,
    val imageUri: Uri?,        // foto baru dari galeri (null = tidak memilih foto baru)
    val removeImage: Boolean   // true = foto lama dihapus
)

/**
 * Form jurnal dalam sheet yang naik dari bawah. Dipakai untuk dua hal:
 * - menulis jurnal baru (initial = null)
 * - mengedit jurnal yang sudah ada (initial = jurnalnya)
 *
 * @param isSaving true while the journal is being sent
 * @param errorMessage why saving failed, or null
 * @param onDismiss closes the sheet
 * @param onSubmit receives the form values
 * @param categories pilihan kategori (bawaan + buatan pengguna)
 * @param initial jurnal yang diedit, atau null untuk jurnal baru
 */
@OptIn(ExperimentalMaterial3Api::class)  // bottom sheet is still marked experimental
@Composable
fun AddJournalSheet(
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSubmit: (JournalForm) -> Unit,
    categories: List<String> = JournalCategories,
    initial: TestItem? = null
) {
    val isEdit = initial != null

    // Form state, like useState for each input.
    // Saat edit, nilainya diisi dari jurnal yang dipilih.
    var title by rememberSaveable { mutableStateOf(initial?.title ?: "") }
    var description by rememberSaveable { mutableStateOf(initial?.description ?: "") }
    var favorite by rememberSaveable { mutableStateOf(initial?.favorite ?: false) }
    var category by rememberSaveable { mutableStateOf(initial?.category ?: JournalCategories[0]) }
    var pickedUri by rememberSaveable { mutableStateOf<Uri?>(null) }       // foto baru dari galeri
    var removeImage by rememberSaveable { mutableStateOf(false) }          // foto lama dihapus

    // Foto yang tampil: foto baru dari galeri, kalau tidak ada pakai foto lama (kecuali dihapus)
    val existingUrl: String? = if (removeImage) null else initial?.imageUrl?.takeIf { it.isNotBlank() }
    val previewModel: Any? = pickedUri ?: existingUrl

    // Pemilih foto bawaan Android (tidak butuh izin khusus)
    val pickLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedUri = uri
            removeImage = false
        }
    }
    val pickPhoto = {
        pickLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    // Used to focus the title field (like useRef + ref.current.focus())
    val titleFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    // Fokus otomatis cukup sekali, tidak diulang setelah layar dirotasi
    var sudahFokus by rememberSaveable { mutableStateOf(false) }

    // The button works only with a title, and not while saving
    val canSubmit = title.isNotBlank() && !isSaving

    ModalBottomSheet(
        onDismissRequest = onDismiss,  // runs on tap outside, swipe down or Back
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),  // open fully
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        // Untuk jurnal baru: buka keyboard setelah sheet muncul
        if (!isEdit && !sudahFokus) {
            LaunchedEffect(Unit) {
                delay(300)  // milliseconds
                titleFocus.requestFocus()
                keyboard?.show()
                sudahFokus = true
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())  // scrolls if space is tight
                .padding(start = 24.dp, end = 24.dp, bottom = 16.dp)
        ) {
            Text(
                if (isEdit) "Edit journal" else "New journal",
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
            Spacer(Modifier.height(12.dp))

            // Foto dari galeri
            Text("Foto (opsional)", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            if (previewModel != null) {
                AsyncImage(
                    model = previewModel,
                    contentDescription = "Foto jurnal",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { pickPhoto() }) { Text("Ganti foto") }
                    TextButton(onClick = {
                        pickedUri = null
                        removeImage = true
                    }) { Text("Hapus foto") }
                }
            } else {
                OutlinedButton(
                    onClick = { pickPhoto() },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Pilih foto dari galeri") }
            }
            Spacer(Modifier.height(12.dp))

            // Pilih kategori jurnal
            Text("Kategori", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            CategoryPicker(
                selected = category,
                options = categories,
                onSelect = { category = it }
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
            if (favorite) {
                Text(
                    "Akan masuk ke daftar Favorit di kategori $category",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (errorMessage != null) {
                Spacer(Modifier.height(8.dp))
                Text(errorMessage, color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(12.dp))

            Button(
                onClick = {
                    onSubmit(
                        JournalForm(
                            title = title.trim(),
                            description = description.trim(),
                            favorite = favorite,
                            category = category,
                            imageUri = pickedUri,
                            removeImage = removeImage
                        )
                    )
                },
                enabled = canSubmit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text(if (isEdit) "Save changes" else "Add journal")
                }
            }

            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Cancel")
            }
        }
    }
}
