package com.notesmasterpro

import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

private data class TodoItem(val text: String, val checked: Boolean = false)
private data class Note(
    val id: String,
    val title: String,
    val body: String,
    val folder: String = "Personal",
    val favorite: Boolean = false,
    val pinned: Boolean = false,
    val isTodo: Boolean = false,
    val tasks: List<TodoItem> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis()
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NotesMasterApp() }
    }
}

@Composable
private fun NotesMasterApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("notes_master", 0) }
    val notes = remember { mutableStateListOf<Note>().apply { addAll(decodeNotes(prefs.getString("notes", null))) } }
    val folders = remember { mutableStateListOf<String>().apply {
        addAll((prefs.getString("folders", "Personal,Work,Ideas") ?: "Personal,Work,Ideas").split("|").filter(String::isNotBlank))
        if (isEmpty()) add("Personal")
    } }
    var isDark by remember { mutableStateOf(prefs.getBoolean("dark", true)) }
    var isUrdu by remember { mutableStateOf(prefs.getBoolean("urdu", false)) }
    var query by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("all") }
    var selectedFolder by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<Note?>(null) }
    var showNewFolder by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var folderMenu by remember { mutableStateOf(false) }

    fun persist() {
        prefs.edit().putString("notes", encodeNotes(notes)).putString("folders", folders.joinToString("|"))
            .putBoolean("dark", isDark).putBoolean("urdu", isUrdu).apply()
    }
    fun upsert(note: Note) {
        val index = notes.indexOfFirst { it.id == note.id }
        if (index >= 0) notes[index] = note else notes.add(0, note)
        persist()
    }
    fun tr(en: String, ur: String) = if (isUrdu) ur else en

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(encodeNotes(notes)) }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            decodeNotes(json).let { imported -> notes.clear(); notes.addAll(imported); persist() }
        }
    }
    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            val draft = editing ?: Note(id = System.currentTimeMillis().toString(), title = "", body = "")
            editing = draft.copy(body = listOf(draft.body, spoken).filter(String::isNotBlank).joinToString("\n"))
        }
    }
    fun startVoice() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isUrdu) "ur-PK" else Locale.getDefault().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PROMPT, tr("Speak your note", "اپنا نوٹ بولیں"))
        }
        runCatching { voiceLauncher.launch(intent) }
    }

    val scheme = if (isDark) darkColorScheme(
        primary = Color(0xFF66A6FF), secondary = Color(0xFFB88CFF), background = Color(0xFF0B0B13),
        surface = Color(0xFF151521), surfaceVariant = Color(0xFF222232), onBackground = Color(0xFFF5F3FF),
        onSurface = Color(0xFFF5F3FF), onSurfaceVariant = Color(0xFFB9B7C9)
    ) else lightColorScheme(
        primary = Color(0xFF315DCE), secondary = Color(0xFF7547C8), background = Color(0xFFF5F5FB),
        surface = Color.White, surfaceVariant = Color(0xFFE9E9F3)
    )

    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalLayoutDirection provides if (isUrdu) LayoutDirection.Rtl else LayoutDirection.Ltr) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                    Spacer(Modifier.height(18.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(44.dp).clip(RoundedCornerShape(15.dp)).background(Color(0xFF202343)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.AutoAwesome, null, tint = Color(0xFF69A7FF))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Notes Master", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("PRO  ·  ${tr("YOUR IDEAS, IN ORDER", "آپ کے خیالات، ترتیب سے")}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { isUrdu = !isUrdu; persist() }) {
                            Text(if (isUrdu) "EN" else "اردو", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { isDark = !isDark; persist() }) {
                            Icon(if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode, tr("Switch theme", "تھیم تبدیل کریں"), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Box {
                            IconButton(onClick = { folderMenu = true }) { Icon(Icons.Default.MoreVert, tr("More options", "مزید اختیارات")) }
                            DropdownMenu(expanded = folderMenu, onDismissRequest = { folderMenu = false }) {
                                DropdownMenuItem(text = { Text(tr("Back up notes", "نوٹس کا بیک اپ")) }, leadingIcon = { Icon(Icons.Default.FileUpload, null) }, onClick = { folderMenu = false; exportLauncher.launch("notes-master-backup.json") })
                                DropdownMenuItem(text = { Text(tr("Restore backup", "بیک اپ بحال کریں")) }, leadingIcon = { Icon(Icons.Default.FileDownload, null) }, onClick = { folderMenu = false; importLauncher.launch(arrayOf("application/json", "text/*")) })
                                DropdownMenuItem(text = { Text(tr("New folder", "نیا فولڈر")) }, leadingIcon = { Icon(Icons.Default.CreateNewFolder, null) }, onClick = { folderMenu = false; showNewFolder = true })
                            }
                        }
                    }
                    Spacer(Modifier.height(22.dp))
                    Text(tr("Good ${greeting()},", "خوش آمدید،"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(tr("Make space for your next big idea.", "اپنے اگلے بڑے خیال کے لیے جگہ بنائیں۔"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(18.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatCard(tr("NOTES", "نوٹس"), notes.size.toString(), Icons.Default.Description, Modifier.weight(1f))
                        StatCard(tr("FOLDERS", "فولڈرز"), folders.size.toString(), Icons.Default.Folder, Modifier.weight(1f))
                        StatCard(tr("TASKS DONE", "مکمل کام"), notes.sumOf { n -> n.tasks.count { it.checked } }.toString(), Icons.Default.CheckCircle, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(18.dp))
                    OutlinedTextField(
                        value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(tr("Search your notes...", "اپنے نوٹس تلاش کریں...")) },
                        leadingIcon = { Icon(Icons.Default.Search, null) }, trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, tr("Clear search", "تلاش صاف کریں")) } },
                        singleLine = true, shape = RoundedCornerShape(17.dp)
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FilterChip(selected = selectedFilter == "all" && selectedFolder == null, onClick = { selectedFilter = "all"; selectedFolder = null }, label = { Text(tr("All", "سب")) })
                        FilterChip(selected = selectedFilter == "favorites", onClick = { selectedFilter = "favorites"; selectedFolder = null }, label = { Text(tr("Favorites", "پسندیدہ")) }, leadingIcon = { Icon(Icons.Default.Favorite, null, Modifier.size(16.dp)) })
                        FilterChip(selected = selectedFilter == "pinned", onClick = { selectedFilter = "pinned"; selectedFolder = null }, label = { Text(tr("Pinned", "پن کردہ")) }, leadingIcon = { Icon(Icons.Default.PushPin, null, Modifier.size(16.dp)) })
                        FilterChip(selected = selectedFilter == "todo", onClick = { selectedFilter = "todo"; selectedFolder = null }, label = { Text(tr("To-do", "کام")) })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(tr("YOUR FOLDERS", "آپ کے فولڈرز"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        TextButton(onClick = { showNewFolder = true }) { Icon(Icons.Default.Add, null, Modifier.size(17.dp)); Spacer(Modifier.width(4.dp)); Text(tr("New folder", "نیا فولڈر")) }
                    }
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { AssistChip(onClick = { selectedFolder = null; selectedFilter = "all" }, label = { Text(tr("All folders", "تمام فولڈرز")) }, leadingIcon = { Icon(Icons.Default.FolderOpen, null, Modifier.size(16.dp)) }) }
                        items(folders) { folder -> FilterChip(selected = selectedFolder == folder, onClick = { selectedFolder = folder; selectedFilter = "all" }, label = { Text(folder) }) }
                    }
                    Spacer(Modifier.height(10.dp))
                    val visible = notes.filter { note ->
                        val matchesText = query.isBlank() || note.title.contains(query, true) || note.body.contains(query, true) || note.tasks.any { it.text.contains(query, true) }
                        matchesText && when (selectedFilter) {
                            "favorites" -> note.favorite
                            "pinned" -> note.pinned
                            "todo" -> note.isTodo
                            else -> true
                        } && (selectedFolder == null || note.folder == selectedFolder)
                    }.sortedWith(compareByDescending<Note> { it.pinned }.thenByDescending { it.updatedAt })
                    if (visible.isEmpty()) {
                        Column(Modifier.fillMaxWidth().weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Icon(Icons.Default.StickyNote2, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                            Spacer(Modifier.height(10.dp)); Text(tr("Nothing here yet", "یہاں ابھی کچھ نہیں"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(tr("Create a note and keep your thoughts close.", "ایک نوٹ بنائیں اور اپنے خیالات محفوظ رکھیں۔"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(contentPadding = PaddingValues(bottom = 100.dp), verticalArrangement = Arrangement.spacedBy(11.dp), modifier = Modifier.weight(1f)) {
                            items(visible, key = { it.id }) { note ->
                                NoteCard(note, isUrdu, onOpen = { editing = note }, onFavorite = { upsert(note.copy(favorite = !note.favorite, updatedAt = System.currentTimeMillis())) }, onPin = { upsert(note.copy(pinned = !note.pinned, updatedAt = System.currentTimeMillis())) }, onDelete = { notes.removeAll { it.id == note.id }; persist() }, onTaskToggle = { index ->
                                    val changed = note.tasks.toMutableList(); if (index in changed.indices) changed[index] = changed[index].copy(checked = !changed[index].checked)
                                    upsert(note.copy(tasks = changed, updatedAt = System.currentTimeMillis()))
                                }, tr = ::tr)
                            }
                        }
                    }
                }
                FloatingActionButton(onClick = { editing = Note(id = System.currentTimeMillis().toString(), title = "", body = "", folder = selectedFolder ?: folders.firstOrNull() ?: "Personal") }, modifier = Modifier.align(Alignment.BottomEnd).padding(22.dp), containerColor = MaterialTheme.colorScheme.primary) {
                    Icon(Icons.Default.Add, tr("Create note", "نوٹ بنائیں"), tint = Color.White)
                }
            }
        }

        if (editing != null) NoteEditorDialog(note = editing!!, folders = folders, isUrdu = isUrdu, onSave = ::upsert, onDismiss = { editing = null }, onVoice = ::startVoice)
        if (showNewFolder) AlertDialog(
            onDismissRequest = { showNewFolder = false; newFolderName = "" },
            title = { Text(tr("Create a folder", "فولڈر بنائیں")) },
            text = { OutlinedTextField(value = newFolderName, onValueChange = { newFolderName = it }, label = { Text(tr("Folder name", "فولڈر کا نام")), }, singleLine = true) },
            confirmButton = { TextButton(onClick = { val name = newFolderName.trim(); if (name.isNotEmpty() && name !in folders) { folders.add(name); persist() }; showNewFolder = false; newFolderName = "" }) { Text(tr("Create", "بنائیں")) } },
            dismissButton = { TextButton(onClick = { showNewFolder = false }) { Text(tr("Cancel", "منسوخ")) } }
        )
    }
}

@Composable
private fun StatCard(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Card(modifier, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(12.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
            Spacer(Modifier.height(8.dp)); Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun NoteCard(note: Note, isUrdu: Boolean, onOpen: () -> Unit, onFavorite: () -> Unit, onPin: () -> Unit, onDelete: () -> Unit, onTaskToggle: (Int) -> Unit, tr: (String, String) -> String) {
    Card(shape = RoundedCornerShape(19.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.clickable(onClick = onOpen).padding(15.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(note.title.ifBlank { tr("Untitled note", "بلا عنوان نوٹ") }, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (note.pinned) Icon(Icons.Default.PushPin, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                IconButton(onClick = onFavorite, modifier = Modifier.size(34.dp)) { Icon(if (note.favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, tr("Favorite", "پسندیدہ"), tint = if (note.favorite) Color(0xFFFF7195) else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp)) }
                IconButton(onClick = onPin, modifier = Modifier.size(34.dp)) { Icon(Icons.Default.PushPin, tr("Pin note", "نوٹ پن کریں"), tint = if (note.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp)) }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) { Icon(Icons.Default.DeleteOutline, tr("Delete note", "نوٹ حذف کریں"), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp)) }
            }
            if (note.isTodo && note.tasks.isNotEmpty()) {
                note.tasks.take(3).forEachIndexed { index, task ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { onTaskToggle(index) }) {
                        Checkbox(checked = task.checked, onCheckedChange = { onTaskToggle(index) }, modifier = Modifier.size(30.dp))
                        Text(task.text, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (task.checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                    }
                }
                if (note.tasks.size > 3) Text("+${note.tasks.size - 3} ${tr("more tasks", "مزید کام")}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            } else if (note.body.isNotBlank()) {
                Text(note.body, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = CircleShape) { Text(note.folder, Modifier.padding(horizontal = 10.dp, vertical = 5.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary) }
                if (note.isTodo) { Spacer(Modifier.width(7.dp)); Icon(Icons.Default.Checklist, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp)) }
                Spacer(Modifier.weight(1f)); Text(tr("UPDATED", "تازہ کاری"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun NoteEditorDialog(note: Note, folders: List<String>, isUrdu: Boolean, onSave: (Note) -> Unit, onDismiss: () -> Unit, onVoice: () -> Unit) {
    var title by remember(note.id) { mutableStateOf(note.title) }
    var body by remember(note.id) { mutableStateOf(if (note.isTodo) note.tasks.joinToString("\n") { it.text } else note.body) }
    var folder by remember(note.id) { mutableStateOf(note.folder) }
    var isTodo by remember(note.id) { mutableStateOf(note.isTodo) }
    var folderExpanded by remember { mutableStateOf(false) }
    fun tr(en: String, ur: String) = if (isUrdu) ur else en
    fun makeNote(): Note {
        val tasks = if (isTodo) body.lines().map(String::trim).filter(String::isNotBlank).map { line ->
            TodoItem(line, note.tasks.firstOrNull { it.text == line }?.checked ?: false)
        } else emptyList()
        return note.copy(title = title, body = if (isTodo) "" else body, folder = folder, isTodo = isTodo, tasks = tasks, updatedAt = System.currentTimeMillis())
    }
    LaunchedEffect(title, body, folder, isTodo) {
        delay(450)
        onSave(makeNote())
    }
    AlertDialog(
        onDismissRequest = { onSave(makeNote()); onDismiss() },
        title = { Text(tr(if (note.title.isBlank()) "New note" else "Edit note", if (note.title.isBlank()) "نیا نوٹ" else "نوٹ میں ترمیم"), fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 520.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, modifier = Modifier.fillMaxWidth(), label = { Text(tr("Title", "عنوان")) }, singleLine = true, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        OutlinedButton(onClick = { folderExpanded = true }) { Icon(Icons.Default.Folder, null, Modifier.size(17.dp)); Spacer(Modifier.width(6.dp)); Text(folder); Icon(Icons.Default.ArrowDropDown, null) }
                        DropdownMenu(expanded = folderExpanded, onDismissRequest = { folderExpanded = false }) { folders.forEach { f -> DropdownMenuItem(text = { Text(f) }, onClick = { folder = f; folderExpanded = false }) } }
                    }
                    IconButton(onClick = onVoice) { Icon(Icons.Default.Mic, tr("Add voice note", "آواز سے نوٹ"), tint = MaterialTheme.colorScheme.primary) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Checklist, null, tint = MaterialTheme.colorScheme.secondary); Spacer(Modifier.width(8.dp)); Text(tr("To-do list", "کاموں کی فہرست"), modifier = Modifier.weight(1f)); Switch(checked = isTodo, onCheckedChange = { isTodo = it })
                }
                OutlinedTextField(value = body, onValueChange = { body = it }, modifier = Modifier.fillMaxWidth().weight(1f, fill = false), minLines = 5, maxLines = 10, label = { Text(if (isTodo) tr("One task per line", "ہر سطر میں ایک کام") else tr("Write your thoughts...", "اپنے خیالات لکھیں...")) }, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                Text(tr("Autosaved on this device", "اس ڈیوائس پر خودکار محفوظ"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(makeNote()); onDismiss() }) { Text(tr("Done", "مکمل")) } },
        dismissButton = { TextButton(onClick = { onSave(makeNote()); onDismiss() }) { Text(tr("Close", "بند کریں")) } }
    )
}

private fun greeting(): String = when (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) {
    in 5..11 -> "morning"
    in 12..16 -> "afternoon"
    else -> "evening"
}

private fun encodeNotes(notes: List<Note>): String = JSONArray().apply {
    notes.forEach { note -> put(JSONObject().apply {
        put("id", note.id); put("title", note.title); put("body", note.body); put("folder", note.folder)
        put("favorite", note.favorite); put("pinned", note.pinned); put("isTodo", note.isTodo); put("updatedAt", note.updatedAt)
        put("tasks", JSONArray().apply { note.tasks.forEach { task -> put(JSONObject().put("text", task.text).put("checked", task.checked)) } })
    }) }
}.toString()

private fun decodeNotes(json: String?): List<Note> = runCatching {
    if (json.isNullOrBlank()) return@runCatching emptyList()
    val array = JSONArray(json)
    (0 until array.length()).map { i ->
        val obj = array.getJSONObject(i)
        val tasksJson = obj.optJSONArray("tasks") ?: JSONArray()
        Note(
            id = obj.optString("id", System.currentTimeMillis().toString() + i), title = obj.optString("title"), body = obj.optString("body"),
            folder = obj.optString("folder", "Personal"), favorite = obj.optBoolean("favorite"), pinned = obj.optBoolean("pinned"),
            isTodo = obj.optBoolean("isTodo"), updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
            tasks = (0 until tasksJson.length()).map { j -> tasksJson.getJSONObject(j).let { TodoItem(it.optString("text"), it.optBoolean("checked")) } }
        )
    }
}.getOrDefault(emptyList())
