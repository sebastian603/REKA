package com.example.reka.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Pemilih kategori: chip untuk kategori yang sudah ada, ditambah "+ Kategori baru"
 * yang membuka kolom ketik supaya pengguna bisa membuat kategori sendiri.
 *
 * @param selected kategori yang sedang dipilih
 * @param options daftar kategori yang tersedia
 * @param onSelect dipanggil saat kategori dipilih atau dibuat
 */
@Composable
internal fun CategoryPicker(
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    var addingNew by rememberSaveable { mutableStateOf(false) }
    var newName by rememberSaveable { mutableStateOf("") }

    // Kategori yang dipilih (termasuk yang baru dibuat) ikut tampil sebagai chip.
    // Saat kolom ketik terbuka, teks yang sedang diketik tidak dijadikan chip dulu.
    val all = (if (addingNew) options else options + selected)
        .map { it.trim() }.filter { it.isNotEmpty() }.distinct()

    // Nama yang diketik langsung jadi kategori terpilih, jadi tidak perlu menekan "Pakai"
    // dulu. Kalau namanya sama dengan kategori yang ada (beda huruf besar/kecil), pakai yang ada.
    fun applyTyped(text: String) {
        val name = text.trim()
        if (name.isNotEmpty()) {
            val existing = (options + selected).firstOrNull { it.trim().equals(name, ignoreCase = true) }
            onSelect(existing?.trim() ?: name)
        }
    }

    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        all.forEach { item ->
            FilterChip(
                selected = !addingNew && selected == item,
                onClick = {
                    onSelect(item)
                    newName = ""
                    addingNew = false
                },
                label = { Text(item) }
            )
        }
        FilterChip(
            selected = addingNew,
            onClick = { addingNew = !addingNew },
            label = { Text("+ Kategori baru") }
        )
    }

    if (addingNew) {
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newName,
                onValueChange = {
                    newName = it.take(30)  // maksimal 30 huruf
                    applyTyped(newName)
                },
                label = { Text("Nama kategori baru") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done
                ),
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = {
                    applyTyped(newName)
                    newName = ""
                    addingNew = false
                },
                enabled = newName.isNotBlank()
            ) { Text("Pakai") }
        }
    }
}

/**
 * Sheet dari bawah untuk memilih / mengetik kategori.
 * Dipakai untuk "Tambah ke favorit" (favorit + kategori sekaligus) dan "Ubah kategori".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CategorySheet(
    heading: String,
    title: String,
    initialCategory: String,
    options: List<String>,
    confirmLabel: String,
    isSaving: Boolean,
    errorMessage: String?,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var category by rememberSaveable { mutableStateOf(initialCategory) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 16.dp)
        ) {
            Text(
                heading,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(16.dp))

            Text("Kategori", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            CategoryPicker(
                selected = category,
                options = options,
                onSelect = { category = it }
            )

            if (errorMessage != null) {
                Spacer(Modifier.height(8.dp))
                Text(errorMessage, color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(16.dp))

            Button(
                onClick = { onConfirm(category) },
                enabled = !isSaving && category.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text(confirmLabel)
                }
            }
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Cancel")
            }
        }
    }
}
