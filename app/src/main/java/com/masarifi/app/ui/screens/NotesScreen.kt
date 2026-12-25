package com.masarifi.app.ui.screens

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
                                    leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Label, contentDescription = null, modifier = Modifier.size(14.dp)) },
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
    // Bottom toolbar drawer: "none" | "color" | "label" | "reminder"
    var activePanel by remember { mutableStateOf("none") }
    var showDrawing by remember { mutableStateOf(false) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoPath = saveNotePhotoCopy(ctx, uri) ?: photoPath
    }
    val saveAndClose = {
        if (title.isBlank() && body.isBlank() && items.isEmpty() && photoPath.isBlank()) {
            onDismiss()
        } else {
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
        }
    }
    val bgColor = palette[colorIndex.coerceIn(0, palette.lastIndex)]
    val inkColor = MaterialTheme.colorScheme.onSurface
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant

    Dialog(
        onDismissRequest = saveAndClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = bgColor
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Minimal Google Keep-style top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = saveAndClose) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back & save")
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { pinned = !pinned }) {
                        Icon(
                            Icons.Outlined.PushPin,
                            contentDescription = "Pin",
                            tint = if (pinned) MaterialTheme.colorScheme.primary else mutedColor
                        )
                    }
                    if (!isNew) {
                        IconButton(onClick = { onDelete(initial.id) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = mutedColor)
                        }
                    }
                    IconButton(onClick = saveAndClose) {
                        Icon(Icons.Outlined.Check, contentDescription = "Save", tint = MaterialTheme.colorScheme.primary)
                    }
                }

                // Compact icon toolbar pinned right below the top bar so it is never clipped on Samsung dialogs.
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                    tonalElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { activePanel = if (activePanel == "color") "none" else "color" }) {
                            Icon(Icons.Outlined.Palette, contentDescription = "Color", tint = if (activePanel == "color") MaterialTheme.colorScheme.primary else mutedColor)
                        }
                        IconButton(onClick = { isChecklist = !isChecklist }) {
                            Icon(
                                if (isChecklist) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                                contentDescription = "Toggle checklist",
                                tint = if (isChecklist) MaterialTheme.colorScheme.primary else mutedColor
                            )
                        }
                        IconButton(onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                            Icon(Icons.Outlined.PhotoCamera, contentDescription = "Attach photo", tint = if (photoPath.isNotBlank()) MaterialTheme.colorScheme.primary else mutedColor)
                        }
                        IconButton(onClick = { showDrawing = true }) {
                            Icon(Icons.Outlined.Draw, contentDescription = "Draw", tint = mutedColor)
                        }
                        IconButton(onClick = { activePanel = if (activePanel == "label") "none" else "label" }) {
                            Icon(Icons.AutoMirrored.Outlined.Label, contentDescription = "Label", tint = if (activePanel == "label" || label.isNotBlank()) MaterialTheme.colorScheme.primary else mutedColor)
                        }
                        IconButton(onClick = { activePanel = if (activePanel == "reminder") "none" else "reminder" }) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = "Reminder", tint = if (activePanel == "reminder" || reminderAt > 0L) MaterialTheme.colorScheme.primary else mutedColor)
                        }
                    }
                }

                // Expandable micro-panel right below the icon toolbar
                if (activePanel == "color") {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(palette.indices.toList()) { idx ->
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(palette[idx])
                                    .border(
                                        width = if (colorIndex == idx) 2.5.dp else 1.dp,
                                        color = if (colorIndex == idx) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                        shape = CircleShape
                                    )
                                    .clickable { colorIndex = idx }
                            )
                        }
                    }
                } else if (activePanel == "label") {
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text(tr("Label / Folder", "تصنيف / مجلد", "Label / Ordner", "Étiquette")) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                } else if (activePanel == "reminder") {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChip(selected = reminderAt == 0L, onClick = { reminderAt = 0L; activePanel = "none" }, label = { Text(tr("None", "بدون", "Aus", "Aucun")) })
                        }
                        item {
                            FilterChip(selected = false, onClick = { reminderAt = System.currentTimeMillis() + 3_600_000L; activePanel = "none" }, label = { Text(tr("1 hour", "ساعة", "1 Std", "1 h")) })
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
                                    activePanel = "none"
                                },
                                label = { Text(tr("Tomorrow 9 AM", "غداً 9 ص", "Morgen 9 Uhr", "Demain 9 h")) }
                            )
                        }
                        item {
                            FilterChip(selected = false, onClick = { reminderAt = System.currentTimeMillis() + 3L * 86_400_000L; activePanel = "none" }, label = { Text(tr("3 days", "3 أيام", "3 Tage", "3 j")) })
                        }
                    }
                }

                // Full-screen distraction-free note canvas
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (photoPath.isNotBlank()) {
                        val bmp = remember(photoPath) {
                            runCatching { BitmapFactory.decodeFile(photoPath)?.asImageBitmap() }.getOrNull()
                        }
                        if (bmp != null) {
                            Box {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = "Note photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(210.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                                IconButton(
                                    onClick = { photoPath = "" },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.55f))
                                ) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Remove photo", tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    // Borderless Title
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (title.isEmpty()) {
                            Text(
                                tr("Title", "العنوان", "Titel", "Titre"),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = mutedColor.copy(alpha = 0.65f)
                            )
                        }
                        BasicTextField(
                            value = title,
                            onValueChange = { title = it },
                            textStyle = TextStyle(color = inkColor, fontSize = 22.sp, fontWeight = FontWeight.Bold),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Borderless Body or Checklist
                    if (!isChecklist) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(360.dp)
                        ) {
                            if (body.isEmpty()) {
                                Text(
                                    tr("Note...", "اكتب ملاحظتك...", "Notiz...", "Note..."),
                                    fontSize = 16.sp,
                                    color = mutedColor.copy(alpha = 0.6f)
                                )
                            }
                            BasicTextField(
                                value = body,
                                onValueChange = { body = it },
                                textStyle = TextStyle(color = inkColor, fontSize = 16.sp, lineHeight = 24.sp),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxSize()
                            )
                        }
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
                                    fontSize = 15.sp,
                                    textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                                    color = if (item.checked) mutedColor else inkColor,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { items = items.toMutableList().also { it.removeAt(idx) } }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp), tint = mutedColor)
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

                    // Compact chips shown only when set
                    if (label.isNotBlank() || reminderAt > 0L) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 6.dp)
                        ) {
                            if (label.isNotBlank()) {
                                FilterChip(
                                    selected = true,
                                    onClick = { activePanel = if (activePanel == "label") "none" else "label" },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Label, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                    label = { Text(label, fontSize = 11.sp) }
                                )
                            }
                            if (reminderAt > 0L) {
                                FilterChip(
                                    selected = true,
                                    onClick = { activePanel = if (activePanel == "reminder") "none" else "reminder" },
                                    leadingIcon = { Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                    label = { Text(formatShortDate(reminderAt), fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDrawing) {
        NoteDrawingDialog(
            onDismiss = { showDrawing = false },
            onSave = { path ->
                photoPath = path
                showDrawing = false
            }
        )
    }
}

private data class DrawStroke(
    val points: List<Offset>,
    val color: Color,
    val widthPx: Float
)

@Composable
private fun NoteDrawingDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val ctx = LocalContext.current
    val colors = listOf(Color(0xFF0F172A), Color(0xFF0284C7), Color(0xFFDC2626), Color(0xFF059669), Color(0xFFD97706))
    var strokes by remember { mutableStateOf<List<DrawStroke>>(emptyList()) }
    var currentPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var selectedColor by remember { mutableStateOf(colors.first()) }
    var strokeWidth by remember { mutableStateOf(8f) }
    var canvasSize by remember { mutableStateOf(IntSize(1080, 1440)) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color.White) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Cancel", tint = Color(0xFF0F172A))
                    }
                    Text(
                        tr("Drawing", "رسم", "Zeichnung", "Dessin"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color(0xFF0F172A),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        enabled = strokes.isNotEmpty(),
                        onClick = { strokes = strokes.dropLast(1) }
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = "Undo", tint = if (strokes.isNotEmpty()) Color(0xFF0F172A) else Color.LightGray)
                    }
                    TextButton(onClick = { strokes = emptyList(); currentPoints = emptyList() }) {
                        Text(tr("Clear", "مسح", "Leeren", "Effacer"), color = ExpenseRed)
                    }
                    IconButton(
                        enabled = strokes.isNotEmpty(),
                        onClick = {
                            val saved = saveDrawingToPng(ctx, strokes, canvasSize)
                            if (saved != null) onSave(saved) else onDismiss()
                        }
                    ) {
                        Icon(Icons.Outlined.Check, contentDescription = "Save drawing", tint = if (strokes.isNotEmpty()) Color(0xFF0284C7) else Color.LightGray)
                    }
                }

                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color.White)
                        .onSizeChanged { if (it.width > 0 && it.height > 0) canvasSize = it }
                        .pointerInput(selectedColor, strokeWidth) {
                            detectDragGestures(
                                onDragStart = { offset -> currentPoints = listOf(offset) },
                                onDrag = { change, _ ->
                                    change.consume()
                                    currentPoints = currentPoints + change.position
                                },
                                onDragEnd = {
                                    if (currentPoints.size > 1) {
                                        strokes = strokes + DrawStroke(currentPoints, selectedColor, strokeWidth)
                                    }
                                    currentPoints = emptyList()
                                },
                                onDragCancel = { currentPoints = emptyList() }
                            )
                        }
                ) {
                    val drawOne: (List<Offset>, Color, Float) -> Unit = { pts, col, w ->
                        if (pts.size > 1) {
                            val p = Path().apply {
                                moveTo(pts.first().x, pts.first().y)
                                for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                            }
                            drawPath(p, color = col, style = Stroke(width = w, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                    }
                    strokes.forEach { drawOne(it.points, it.color, it.widthPx) }
                    drawOne(currentPoints, selectedColor, strokeWidth)
                }

                Surface(color = Color(0xFFF1F5F9)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            colors.forEach { c ->
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .border(
                                            width = if (selectedColor == c) 3.dp else 1.dp,
                                            color = if (selectedColor == c) Color(0xFF0284C7) else Color.White,
                                            shape = CircleShape
                                        )
                                        .clickable { selectedColor = c }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(5f to "S", 10f to "M", 18f to "L").forEach { (w, lbl) ->
                                FilterChip(
                                    selected = strokeWidth == w,
                                    onClick = { strokeWidth = w },
                                    label = { Text(lbl, fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun saveDrawingToPng(context: Context, strokes: List<DrawStroke>, size: IntSize): String? = runCatching {
    val w = size.width.coerceIn(300, 1600)
    val h = size.height.coerceIn(300, 2400)
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    canvas.drawColor(android.graphics.Color.WHITE)
    val sx = w.toFloat() / size.width.coerceAtLeast(1)
    val sy = h.toFloat() / size.height.coerceAtLeast(1)
    strokes.forEach { s ->
        if (s.points.size < 2) return@forEach
        val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = s.color.toArgb()
            style = AndroidPaint.Style.STROKE
            strokeWidth = s.widthPx * ((sx + sy) / 2f)
            strokeCap = AndroidPaint.Cap.ROUND
            strokeJoin = AndroidPaint.Join.ROUND
        }
        val path = AndroidPath().apply {
            moveTo(s.points.first().x * sx, s.points.first().y * sy)
            for (i in 1 until s.points.size) lineTo(s.points[i].x * sx, s.points[i].y * sy)
        }
        canvas.drawPath(path, paint)
    }
    val dir = File(context.filesDir, "note_photos").apply { mkdirs() }
    val dest = File(dir, "draw_${System.currentTimeMillis()}.png")
    dest.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 95, it) }
    bitmap.recycle()
    dest.absolutePath
}.getOrNull()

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
