package com.masarifi.app.ui.screens

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masarifi.app.receiver.CommitmentReminderReceiver
import com.masarifi.app.receiver.CommitmentReminderScheduler
import com.masarifi.app.ui.ExpenseRed
import com.masarifi.app.ui.formatShortDate
import com.masarifi.app.ui.tr
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar

data class NoteChecklistItem(
    val text: String,
    val checked: Boolean = false
)

data class PoundyNote(
    val id: Long = System.currentTimeMillis(),
    val title: String = "",
    val body: String = "",
    val isChecklist: Boolean = false,
    val items: List<NoteChecklistItem> = emptyList(),
    val colorIndex: Int = 0,
    val pinned: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    val label: String = "",
    val photoPath: String = "",
    val reminderAt: Long = 0L
)

private val noteLightColors = listOf(
    Color(0xFFFFFFFF),
    Color(0xFFFEF3C7), // Warm yellow
    Color(0xFFD1FAE5), // Mint
    Color(0xFFDBEAFE), // Sky
    Color(0xFFEDE9FE), // Lavender
    Color(0xFFFFE4E6)  // Soft rose
)

private val noteDarkColors = listOf(
    Color(0xFF162235),
    Color(0xFF3B3116),
    Color(0xFF133329),
    Color(0xFF162B47),
    Color(0xFF2B2145),
    Color(0xFF3F1D26)
)

fun encodeNotesJson(notes: List<PoundyNote>): String {
    val arr = JSONArray()
    notes.forEach { n ->
        val obj = JSONObject().apply {
            put("id", n.id)
            put("title", n.title)
            put("body", n.body)
            put("isChecklist", n.isChecklist)
            put("colorIndex", n.colorIndex)
            put("pinned", n.pinned)
            put("updatedAt", n.updatedAt)
            put("label", n.label)
            put("photoPath", n.photoPath)
            put("reminderAt", n.reminderAt)
            val itemsArr = JSONArray()
            n.items.forEach { it ->
                itemsArr.put(JSONObject().apply {
                    put("text", it.text)
                    put("checked", it.checked)
                })
            }
            put("items", itemsArr)
        }
        arr.put(obj)
    }
    return arr.toString()
}

fun decodeNotesJson(raw: String): List<PoundyNote> = runCatching {
    if (raw.isBlank()) return emptyList()
    val arr = JSONArray(raw)
    List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        val itemsArr = o.optJSONArray("items") ?: JSONArray()
        val parsedItems = List(itemsArr.length()) { j ->
            val it = itemsArr.getJSONObject(j)
            NoteChecklistItem(it.optString("text"), it.optBoolean("checked", false))
        }
        PoundyNote(
            id = o.optLong("id", System.currentTimeMillis() + i),
            title = o.optString("title", ""),
            body = o.optString("body", ""),
            isChecklist = o.optBoolean("isChecklist", false),
            items = parsedItems,
            colorIndex = o.optInt("colorIndex", 0).coerceIn(0, noteLightColors.lastIndex),
            pinned = o.optBoolean("pinned", false),
            updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
            label = o.optString("label", ""),
            photoPath = o.optString("photoPath", ""),
            reminderAt = o.optLong("reminderAt", 0L)
        )
    }
}.getOrDefault(emptyList())

/**
 * Google Keep / Samsung Notes style financial notes tab stored locally in DataStore.
 */
@Composable
fun NotesScreen(
    notesJson: String,
    onSaveNotesJson: (String) -> Unit
) {
    val ctx = LocalContext.current
    val notes = remember(notesJson) { decodeNotesJson(notesJson) }
    var search by remember { mutableStateOf("") }
    var selectedLabel by remember { mutableStateOf<String?>(null) }
    var editingNote by remember { mutableStateOf<PoundyNote?>(null) }
    var creatingNew by remember { mutableStateOf(false) }

    val allLabels = remember(notes) {
        notes.map { it.label.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
    }
    val filtered = remember(notes, search, selectedLabel) {
        val q = search.trim()
        notes.filter { n ->
            val matchesLabel = selectedLabel == null || n.label.equals(selectedLabel, ignoreCase = true)
            val matchesQuery = q.isEmpty() ||
                n.title.contains(q, ignoreCase = true) ||
                n.body.contains(q, ignoreCase = true) ||
                n.label.contains(q, ignoreCase = true) ||
                n.items.any { it.text.contains(q, ignoreCase = true) }
            matchesLabel && matchesQuery
        }.sortedWith(compareByDescending<PoundyNote> { it.pinned }.thenByDescending { it.updatedAt })
    }
    val pinned = filtered.filter { it.pinned }
    val others = filtered.filter { !it.pinned }
    val isDark = isSystemInDarkTheme()
    val palette = if (isDark) noteDarkColors else noteLightColors

    val persist: (List<PoundyNote>) -> Unit = { updated ->
        onSaveNotesJson(encodeNotesJson(updated))
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = {
                editingNote = PoundyNote(id = System.currentTimeMillis())
                creatingNew = true
            }) {
                Icon(Icons.Outlined.Add, contentDescription = "New note")
            }
        }
    ) { padding ->
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalItemSpacing = 10.dp
        ) {
            item(span = StaggeredGridItemSpan.FullLine) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        tr("Notes", "ملاحظات", "Notizen", "Notes"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = {
                            Text(tr("Search notes...", "ابحث في الملاحظات...", "Notizen durchsuchen...", "Rechercher..."))
                        },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (search.isNotEmpty()) {
                                IconButton(onClick = { search = "" }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Clear")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (allLabels.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedLabel == null,
                                    onClick = { selectedLabel = null },
                                    label = { Text(tr("All", "الكل", "Alle", "Tout")) }
                                )
                            }
                            items(allLabels) { lbl ->
                                FilterChip(
                                    selected = selectedLabel == lbl,
                                    onClick = { selectedLabel = if (selectedLabel == lbl) null else lbl },
                                    leadingIcon = { Icon(Icons.Outlined.Label, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                    label = { Text(lbl) }
                                )
                            }
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item(span = StaggeredGridItemSpan.FullLine) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (notes.isEmpty())
                                tr(
                                    "Tap + to create a note, checklist, or quick reminder.",
                                    "اضغط + لإنشاء ملاحظة أو قائمة مهام أو تذكير سريع.",
                                    "Tippe auf +, um eine Notiz oder Checkliste zu erstellen.",
                                    "Appuyez sur + pour créer une note ou une liste."
                                )
                            else tr("No matching notes.", "لا توجد ملاحظات مطابقة.", "Keine Treffer.", "Aucune note trouvée."),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                if (pinned.isNotEmpty()) {
                    item(span = StaggeredGridItemSpan.FullLine) {
                        Text(
                            tr("PINNED", "مثبتة", "ANGEPINNT", "ÉPINGLÉES"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                        )
                    }
                    items(pinned, key = { it.id }) { note ->
                        NoteGridCard(
                            note = note,
                            bg = palette[note.colorIndex.coerceIn(0, palette.lastIndex)],
                            onClick = { editingNote = note; creatingNew = false }
                        )
                    }
                    if (others.isNotEmpty()) {
                        item(span = StaggeredGridItemSpan.FullLine) {
                            Text(
                                tr("OTHERS", "أخرى", "WEITERE", "AUTRES"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 4.dp, top = 6.dp)
                            )
                        }
                    }
                }
                items(others, key = { it.id }) { note ->
                    NoteGridCard(
                        note = note,
                        bg = palette[note.colorIndex.coerceIn(0, palette.lastIndex)],
                        onClick = { editingNote = note; creatingNew = false }
                    )
                }
            }
        }
    }

    editingNote?.let { draft ->
        NoteEditorDialog(
            initial = draft,
            isNew = creatingNew,
            palette = palette,
            onDismiss = { editingNote = null },
            onSave = { saved ->
                val list = notes.filterNot { it.id == saved.id } + saved.copy(updatedAt = System.currentTimeMillis())
                persist(list)
                if (saved.reminderAt > System.currentTimeMillis()) {
                    scheduleNoteReminder(ctx, saved)
                }
                editingNote = null
            },
            onDelete = { id ->
                persist(notes.filterNot { it.id == id })
                editingNote = null
            }
        )
    }
}

@Composable
private fun NoteGridCard(
    note: PoundyNote,
    bg: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = bg,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (note.title.isNotBlank()) {
                    Text(
                        note.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (note.pinned) {
                    Icon(
                        Icons.Outlined.PushPin,
                        contentDescription = "Pinned",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            if (note.photoPath.isNotBlank()) {
                val thumb = remember(note.photoPath) {
                    runCatching { BitmapFactory.decodeFile(note.photoPath)?.asImageBitmap() }.getOrNull()
                }
                if (thumb != null) {
                    Image(
                        bitmap = thumb,
                        contentDescription = "Note photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                }
            }
            if (note.isChecklist && note.items.isNotEmpty()) {
                note.items.take(5).forEach { item ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (item.checked) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                            contentDescription = null,
                            tint = if (item.checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            item.text,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                            color = if (item.checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                if (note.items.size > 5) {
                    Text("+${note.items.size - 5} more", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else if (note.body.isNotBlank()) {
                Text(
                    note.body,
                    fontSize = 12.sp,
                    maxLines = 7,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                )
            }
            if (note.label.isNotBlank() || note.reminderAt > 0L) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (note.label.isNotBlank()) {
                        Text(
                            "#${note.label}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (note.reminderAt > 0L) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                formatShortDate(note.reminderAt),
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteEditorDialog(
    initial: PoundyNote,
    isNew: Boolean,
    palette: List<Color>,
    onDismiss: () -> Unit,
    onSave: (PoundyNote) -> Unit,
    onDelete: (Long) -> Unit
) {
    val ctx = LocalContext.current
    var title by remember { mutableStateOf(initial.title) }
    var body by remember { mutableStateOf(initial.body) }
    var isChecklist by remember { mutableStateOf(initial.isChecklist) }
    var items by remember { mutableStateOf(initial.items) }
    var newItemText by remember { mutableStateOf("") }
    var colorIndex by remember { mutableStateOf(initial.colorIndex) }
    var pinned by remember { mutableStateOf(initial.pinned) }
    var label by remember { mutableStateOf(initial.label) }
    var photoPath by remember { mutableStateOf(initial.photoPath) }
    var reminderAt by remember { mutableStateOf(initial.reminderAt) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoPath = saveNotePhotoCopy(ctx, uri) ?: photoPath
    }

    FullScreenFormDialog(
        title = if (isNew) tr("New Note", "ملاحظة جديدة", "Neue Notiz", "Nouvelle note")
        else tr("Edit Note", "تعديل الملاحظة", "Notiz bearbeiten", "Modifier la note"),
        confirmLabel = tr("Save Note", "حفظ الملاحظة", "Speichern", "Enregistrer"),
        onDismiss = onDismiss,
        onConfirm = {
            if (title.isBlank() && body.isBlank() && items.isEmpty()) {
                onDismiss(); return@FullScreenFormDialog
            }
            onSave(
                initial.copy(
                    title = title.trim(),
                    body = body,
                    isChecklist = isChecklist,
                    items = items.filter { it.text.isNotBlank() },
                    colorIndex = colorIndex,
                    pinned = pinned,
                    label = label.trim(),
                    photoPath = photoPath,
                    reminderAt = reminderAt
                )
            )
        },
        headerActions = {
            IconButton(onClick = { pinned = !pinned }) {
                Icon(
                    Icons.Outlined.PushPin,
                    contentDescription = "Pin",
                    tint = if (pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        secondaryAction = if (!isNew) {
            {
                TextButton(
                    onClick = { onDelete(initial.id) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, tint = ExpenseRed, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Delete Note", "حذف الملاحظة", "Notiz löschen", "Supprimer"), color = ExpenseRed)
                }
            }
        } else null
    ) {
        Text(tr("Color", "اللون", "Farbe", "Couleur"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(palette.indices.toList()) { idx ->
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(palette[idx])
                        .border(
                            width = if (colorIndex == idx) 2.5.dp else 1.dp,
                            color = if (colorIndex == idx) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                            shape = CircleShape
                        )
                        .clickable { colorIndex = idx }
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !isChecklist,
                onClick = { isChecklist = false },
                label = { Text(tr("Text", "نص", "Text", "Texte")) }
            )
            FilterChip(
                selected = isChecklist,
                onClick = { isChecklist = true },
                label = { Text(tr("Checklist", "قائمة مهام", "Checkliste", "Liste")) }
            )
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(tr("Title", "العنوان", "Titel", "Titre")) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (!isChecklist) {
            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = { Text(tr("Note", "الملاحظة", "Notiz", "Note")) },
                minLines = 6,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            items.forEachIndexed { idx, item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = item.checked,
                        onCheckedChange = { c ->
                            items = items.toMutableList().also { it[idx] = item.copy(checked = c) }
                        }
                    )
                    Text(
                        item.text,
                        textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { items = items.toMutableList().also { it.removeAt(idx) } }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp))
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newItemText,
                    onValueChange = { newItemText = it },
                    placeholder = { Text(tr("Add item...", "إضافة عنصر...", "Punkt hinzufügen...", "Ajouter...")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    val t = newItemText.trim()
                    if (t.isNotEmpty()) {
                        items = items + NoteChecklistItem(t)
                        newItemText = ""
                    }
                }) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add item")
                }
            }
        }

        // Label / Folder
        androidx.compose.material3.OutlinedTextField(
            value = label,
            onValueChange = { label = it },
            label = { Text(tr("Label / Folder (optional)", "تصنيف / مجلد (اختياري)", "Label / Ordner (optional)", "Étiquette / Dossier")) },
            leadingIcon = { Icon(Icons.Outlined.Label, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        // Photo attachment
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.OutlinedButton(
                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (photoPath.isBlank()) tr("Attach Photo", "إرفاق صورة", "Foto anhängen", "Joindre photo") else tr("Change Photo", "تغيير الصورة", "Foto ändern", "Changer photo"))
            }
            if (photoPath.isNotBlank()) {
                TextButton(onClick = { photoPath = "" }) { Text(tr("Remove", "حذف", "Entfernen", "Retirer"), color = ExpenseRed) }
            }
        }
        if (photoPath.isNotBlank()) {
            val bmp = remember(photoPath) {
                runCatching { BitmapFactory.decodeFile(photoPath)?.asImageBitmap() }.getOrNull()
            }
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = "Note photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }
        }

        // Reminder presets
        Text(
            tr("REMINDER", "تذكير", "ERINNERUNG", "RAPPEL"),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(selected = reminderAt == 0L, onClick = { reminderAt = 0L }, label = { Text(tr("None", "بدون", "Aus", "Aucun")) })
            }
            item {
                FilterChip(
                    selected = false,
                    onClick = { reminderAt = System.currentTimeMillis() + 3_600_000L },
                    label = { Text(tr("In 1 hour", "بعد ساعة", "In 1 Std", "Dans 1 h")) }
                )
            }
            item {
                FilterChip(
                    selected = false,
                    onClick = {
                        reminderAt = Calendar.getInstance().apply {
                            add(Calendar.DAY_OF_YEAR, 1)
                            set(Calendar.HOUR_OF_DAY, 9)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                        }.timeInMillis
                    },
                    label = { Text(tr("Tomorrow 9 AM", "غداً 9 ص", "Morgen 9 Uhr", "Demain 9 h")) }
                )
            }
            item {
                FilterChip(
                    selected = false,
                    onClick = { reminderAt = System.currentTimeMillis() + 3L * 86_400_000L },
                    label = { Text(tr("In 3 days", "بعد 3 أيام", "In 3 Tagen", "Dans 3 j")) }
                )
            }
        }
        if (reminderAt > 0L) {
            Text(
                "⏰ ${formatShortDate(reminderAt)}",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

private fun saveNotePhotoCopy(context: Context, uri: Uri): String? = runCatching {
    val dir = File(context.filesDir, "note_photos").apply { mkdirs() }
    val dest = File(dir, "note_${System.currentTimeMillis()}.jpg")
    context.contentResolver.openInputStream(uri)?.use { input ->
        dest.outputStream().use { output -> input.copyTo(output) }
    } ?: return null
    dest.absolutePath
}.getOrNull()

fun scheduleNoteReminder(context: Context, note: PoundyNote) {
    val alarm = context.getSystemService(AlarmManager::class.java) ?: return
    val intent = Intent(context, CommitmentReminderReceiver::class.java).apply {
        action = CommitmentReminderScheduler.ACTION_NOTE_REMINDER
        putExtra("note_id", note.id)
        putExtra("note_title", note.title.ifBlank { "Poundy Note" })
        putExtra("note_body", note.body.take(120).ifBlank { note.items.firstOrNull()?.text.orEmpty() })
    }
    val pending = PendingIntent.getBroadcast(
        context,
        (note.id and 0x7FFF).toInt(),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    runCatching {
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, note.reminderAt, pending)
    }
}
