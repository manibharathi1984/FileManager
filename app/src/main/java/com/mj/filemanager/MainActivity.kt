package com.mj.filemanager

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import kotlinx.coroutines.launch

private enum class ThemeChoice { SYSTEM, LIGHT, DARK, AMOLED_BLACK, DYNAMIC_COLOR }
private data class MediaEntry(val uri: Uri, val name: String, val video: Boolean, val date: Long, val album: String = "Other")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RootApp() }
    }
}

@Composable
private fun RootApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var choice by remember {
        mutableStateOf(runCatching {
            ThemeChoice.valueOf(context.getSharedPreferences("appearance", Context.MODE_PRIVATE).getString("theme", "SYSTEM") ?: "SYSTEM")
        }.getOrDefault(ThemeChoice.SYSTEM))
    }
    val scheme = when (choice) {
        ThemeChoice.SYSTEM, ThemeChoice.LIGHT -> lightColorScheme(
            primary = Color(0xFF1769E0), background = Color(0xFFF4F6FF),
            surface = Color(0xCCFFFFFF), onSurface = Color(0xFF172033),
            onBackground = Color(0xFF172033), secondary = Color(0xFF52627A),
            surfaceVariant = Color(0xFFE7ECF8)
        )
        ThemeChoice.DARK -> darkColorScheme(
            primary = Color(0xFF9DBBFF), background = Color(0xFF111827),
            surface = Color(0xCC202B40), onSurface = Color(0xFFF2F4FA),
            onBackground = Color(0xFFF2F4FA), secondary = Color(0xFFD0BCFF),
            surfaceVariant = Color(0xFF303B50)
        )
        ThemeChoice.AMOLED_BLACK -> darkColorScheme(
            primary = Color(0xFFB7C9FF), background = Color.Black,
            surface = Color(0xE6080808), onSurface = Color.White,
            onBackground = Color.White, secondary = Color(0xFFE0C7FF),
            surfaceVariant = Color(0xFF151515)
        )
        ThemeChoice.DYNAMIC_COLOR -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            dynamicLightColorScheme(context)
        else lightColorScheme(
            primary = Color(0xFF6750A4), secondary = Color(0xFF625B71),
            background = Color(0xFFF7F2FA), surface = Color(0xFFECE6F0)
        )
    }
    MaterialTheme(colorScheme = scheme) {
        AppShell(choice, { next ->
            choice = next
            context.getSharedPreferences("appearance", Context.MODE_PRIVATE).edit().putString("theme", next.name).apply()
        })
    }
}

@Composable
private fun AppShell(choice: ThemeChoice, setChoice: (ThemeChoice) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var page by remember { mutableStateOf("Home") }
    var media by remember { mutableStateOf(emptyList<MediaEntry>()) }
    val perms = remember {
        if (Build.VERSION.SDK_INT >= 34) arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
        else if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
        else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
    var allowed by remember { mutableStateOf(false) }
    fun load() {
        allowed = if (Build.VERSION.SDK_INT >= 34) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == PackageManager.PERMISSION_GRANTED
        } else perms.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
        if (allowed) media = readMedia(context) else media = emptyList()
    }
    val permissionRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { load() }
    LaunchedEffect(Unit) { load() }
    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f)) {
                listOf("Home", "Files", "Photos", "Settings").forEach { item ->
                    NavigationBarItem(
                        selected = page == item, onClick = { page = item },
                        icon = { Icon(when(item) {
                            "Home" -> Icons.Default.Home
                            "Files" -> Icons.Default.Folder
                            "Photos" -> Icons.Default.PhotoLibrary
                            else -> Icons.Default.Settings
                        }, contentDescription = item) },
                        label = { Text(item) }
                    )
                }
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize()
                .background(Brush.linearGradient(
                    when (choice) {
                        ThemeChoice.SYSTEM, ThemeChoice.LIGHT -> listOf(Color(0xFFB7D8FF), Color(0xFFE7D9FF), Color(0xFFFFE2EA))
                        ThemeChoice.DARK -> listOf(Color(0xFF172B50), Color(0xFF34264F), Color(0xFF102D35))
                        ThemeChoice.AMOLED_BLACK -> listOf(Color.Black, Color(0xFF050505), Color(0xFF101010))
                        ThemeChoice.DYNAMIC_COLOR -> listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.30f), MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f), MaterialTheme.colorScheme.secondary.copy(alpha = 0.30f))
                    }
                ))
                .padding(padding).padding(horizontal = 18.dp)
        ) {
            Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.FolderCopy, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(10.dp))
                Text("File Manager + Photos", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { load() }) { Icon(Icons.Default.Refresh, "Refresh") }
            }
            when(page) {
                "Files" -> FilesLanding()
                "Photos" -> PhotosPage(media, allowed, { permissionRequest.launch(perms) })
                "Settings" -> SettingsPage(choice, setChoice)
                else -> HomePage(media.count { !it.video }, media.count { it.video }, { page = "Files" }, { page = "Photos" })
            }
        }
    }
}

@Composable
private fun HomePage(photos: Int, videos: Int, files: () -> Unit, gallery: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary), shape = RoundedCornerShape(24.dp)) {
            Column(Modifier.fillMaxWidth().padding(22.dp)) {
                Text("Your Files & Photos", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Manage • Browse • Enjoy", color = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.height(12.dp))
                Text("Everything in one place", color = MaterialTheme.colorScheme.onPrimary)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HomeTile("Files", "Browse device storage", Icons.Default.Folder, Modifier.weight(1f), files)
            HomeTile("Photos", "$photos photos • $videos videos", Icons.Default.PhotoLibrary, Modifier.weight(1f), gallery)
        }
        Text("Quick Access", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        val shortcuts = listOf("Downloads" to Icons.Default.Download, "Documents" to Icons.Default.Description, "Images" to Icons.Default.Image, "Videos" to Icons.Default.PlayCircle, "Audio" to Icons.Default.MusicNote, "Recent" to Icons.Default.History)
        shortcuts.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { (name, icon) ->
                    Card(Modifier.weight(1f), shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.fillMaxWidth().padding(vertical = 15.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(25.dp))
                            Spacer(Modifier.height(6.dp))
                            Text(name, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                repeat(3-row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun HomeTile(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, action: () -> Unit) {
    Card(modifier.clickable(onClick = action), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
            Spacer(Modifier.height(10.dp))
            Text(title, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
private fun FilesLanding() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("file_browser", Context.MODE_PRIVATE) }
    var root by remember { mutableStateOf<androidx.documentfile.provider.DocumentFile?>(null) }
    var current by remember { mutableStateOf<androidx.documentfile.provider.DocumentFile?>(null) }
    var breadcrumbs by remember { mutableStateOf(emptyList<androidx.documentfile.provider.DocumentFile>()) }
    var entries by remember { mutableStateOf(emptyList<androidx.documentfile.provider.DocumentFile>()) }
    var selected by remember { mutableStateOf<androidx.documentfile.provider.DocumentFile?>(null) }
    var selectedUris by remember { mutableStateOf<Set<String>>(emptySet()) }
    var clipboard by remember { mutableStateOf(emptyList<androidx.documentfile.provider.DocumentFile>()) }
    var clipboardCut by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf("") }
    var textValue by remember { mutableStateOf("") }
    var searchText by remember { mutableStateOf("") }
    var globalSearch by remember { mutableStateOf(false) }
    var category by remember { mutableStateOf("All") }
    var sortMode by remember { mutableStateOf(StorageRepository.Sort.NAME) }
    var sortAscending by remember { mutableStateOf(true) }
    var gridMode by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun reload() { refresh++ }
    fun navigate(folder: androidx.documentfile.provider.DocumentFile) {
        current = folder
        val oldIndex = breadcrumbs.indexOfFirst { it.uri == folder.uri }
        breadcrumbs = if (oldIndex >= 0) breadcrumbs.take(oldIndex + 1) else {
            val chain = mutableListOf<androidx.documentfile.provider.DocumentFile>()
            var cursor: androidx.documentfile.provider.DocumentFile? = folder
            while (cursor != null && cursor.uri != root?.uri && chain.size < 64) {
                chain.add(cursor)
                cursor = cursor.parentFile
            }
            if (cursor?.uri == root?.uri && root != null) listOf(root!!) + chain.asReversed()
            else breadcrumbs + folder
        }
        selectedUris = emptySet()
        searchText = ""
        globalSearch = false
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            val doc = androidx.documentfile.provider.DocumentFile.fromTreeUri(context, uri)
            root = doc
            current = doc
            breadcrumbs = listOfNotNull(doc)
            prefs.edit().putString("tree_uri", uri.toString()).apply()
            selectedUris = emptySet()
            reload()
        }.onFailure { android.widget.Toast.makeText(context, "Could not access this folder.", android.widget.Toast.LENGTH_LONG).show() }
    }
    LaunchedEffect(Unit) {
        val saved = prefs.getString("tree_uri", null)
        if (saved != null && root == null) runCatching {
            val uri = Uri.parse(saved)
            val doc = androidx.documentfile.provider.DocumentFile.fromTreeUri(context, uri)
            if (doc != null && doc.canRead()) {
                root = doc
                current = doc
                breadcrumbs = listOf(doc)
            }
        }
    }
    BackHandler(enabled = current != null && current?.uri != root?.uri) {
        if (breadcrumbs.size > 1) navigate(breadcrumbs[breadcrumbs.lastIndex - 1])
        else root?.let { navigate(it) }
    }
    LaunchedEffect(searchText, globalSearch, category) { selectedUris = emptySet() }
    LaunchedEffect(current, refresh, searchText, sortMode, globalSearch, category) {
        val folder = current
        val loaded = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            if (folder == null) emptyList() else {
                val found = if (globalSearch && searchText.isNotBlank()) StorageRepository.searchRecursively(root ?: folder, searchText)
                    else StorageRepository.children(folder, searchText, sortMode, sortAscending)
                fun matchesType(item: androidx.documentfile.provider.DocumentFile, mimePrefix: String, extensions: Set<String>): Boolean {
                    val mime = item.type.orEmpty().lowercase()
                    val ext = item.name.orEmpty().substringAfterLast('.', "").lowercase()
                    return mime.startsWith(mimePrefix) || ext in extensions
                }
                val categorized = when (category) {
                    "Folders" -> found.filter { it.isDirectory }
                    "Images" -> found.filter { !it.isDirectory && matchesType(it, "image/", setOf("jpg", "jpeg", "png", "gif", "webp", "heic", "bmp", "avif")) }
                    "Videos" -> found.filter { !it.isDirectory && matchesType(it, "video/", setOf("mp4", "mkv", "webm", "avi", "mov", "3gp", "m4v")) }
                    "Audio" -> found.filter { !it.isDirectory && matchesType(it, "audio/", setOf("mp3", "m4a", "aac", "wav", "flac", "ogg", "opus", "mid")) }
                    "Documents" -> found.filter { !it.isDirectory && (matchesType(it, "application/", setOf("pdf", "txt", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "odt", "ods", "rtf", "csv")) || it.type.orEmpty().startsWith("text/")) }
                    else -> found
                }
                StorageRepository.sortItems(categorized, sortMode, sortAscending)
            }
        }
        entries = loaded
    }
    fun pasteIntoCurrent() {
        val destination = current ?: return
        if (clipboard.isEmpty() || busy) return
        val sources = clipboard.toList()
        val cut = clipboardCut
        busy = true
        scope.launch {
            val results = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                sources.map { source ->
                    if (cut) StorageRepository.move(context, source, destination)
                    else StorageRepository.copy(context, source, destination) != null
                }
            }
            val succeeded = results.count { it }
            if (succeeded == sources.size) {
                clipboard = emptyList()
                clipboardCut = false
            } else if (cut) {
                clipboard = sources.filter { it.exists() }
            }
            busy = false
            selectedUris = emptySet()
            reload()
            android.widget.Toast.makeText(context, "$succeeded of ${sources.size} items ${if (cut) "moved" else "copied"}.", android.widget.Toast.LENGTH_LONG).show()
        }
    }
    fun setClipboard(files: List<androidx.documentfile.provider.DocumentFile>, cut: Boolean) {
        clipboard = files
        clipboardCut = cut
        selectedUris = emptySet()
        android.widget.Toast.makeText(context, "${files.size} item(s) ready to ${if (cut) "move" else "copy"}. Navigate to the destination and tap Paste.", android.widget.Toast.LENGTH_LONG).show()
    }
    fun deleteSelected() {
        val targets = entries.filter { it.uri.toString() in selectedUris }
        if (targets.isEmpty() || busy) return
        busy = true
        scope.launch {
            val deleted = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                targets.count { StorageRepository.delete(it) }
            }
            busy = false
            selectedUris = emptySet()
            reload()
            android.widget.Toast.makeText(context, "$deleted of ${targets.size} items deleted.", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    fun shareSelected() {
        val uris = entries.filter { it.uri.toString() in selectedUris && !it.isDirectory }.map { it.uri }
        if (uris.isEmpty()) {
            android.widget.Toast.makeText(context, "Select one or more files to share.", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            val intent = android.content.Intent(android.content.Intent.ACTION_SEND_MULTIPLE).apply {
                type = "*/*"
                putParcelableArrayListExtra(android.content.Intent.EXTRA_STREAM, ArrayList(uris))
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(android.content.Intent.createChooser(intent, "Share files"))
        }.onFailure {
            android.widget.Toast.makeText(context, "Could not share the selected files.", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    fun openDocument(file: androidx.documentfile.provider.DocumentFile) {
        if (file.isDirectory) navigate(file)
        else runCatching {
            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                setDataAndType(file.uri, context.contentResolver.getType(file.uri) ?: file.type ?: "*/*")
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
        }.onFailure { android.widget.Toast.makeText(context, "No app can open this file.", android.widget.Toast.LENGTH_SHORT).show() }
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Files", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            IconButton(onClick = { reload() }) { Icon(Icons.Default.Refresh, "Refresh") }
            IconButton(onClick = { picker.launch(null) }) { Icon(Icons.Default.FolderOpen, "Choose storage / SD card / USB") }
        }
        if (root == null) {
            Card(shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Default.FolderOpen, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                    Text("Choose internal storage, SD card, or a USB folder.")
                    Text("Access is limited to folders you grant through Android.", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodySmall)
                    Button(onClick = { picker.launch(null) }) { Text("Choose storage folder") }
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                breadcrumbs.forEachIndexed { index, crumb ->
                    TextButton(onClick = { navigate(crumb) }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)) {
                        Text(if (index == 0) "Storage" else crumb.name ?: "Folder", maxLines = 1)
                    }
                    if (index < breadcrumbs.lastIndex) Text("›", color = MaterialTheme.colorScheme.secondary)
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { current?.let { navigate(it) }; if (breadcrumbs.size > 1) navigate(breadcrumbs[breadcrumbs.lastIndex - 1]) }) {
                    Icon(Icons.Default.ArrowUpward, "Parent folder")
                }
                IconButton(onClick = { dialog = "create"; textValue = "" }) { Icon(Icons.Default.CreateNewFolder, "New folder") }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = searchText, onValueChange = { searchText = it }, modifier = Modifier.weight(1f), singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, null) }, placeholder = { Text(if (globalSearch) "Search all subfolders" else "Search this folder") })
                IconButton(onClick = { globalSearch = !globalSearch }) {
                    Icon(if (globalSearch) Icons.Default.AccountTree else Icons.Default.Folder, if (globalSearch) "Search all folders" else "Search current folder")
                }
                IconButton(onClick = { gridMode = !gridMode }) {
                    Icon(if (gridMode) Icons.Default.ViewList else Icons.Default.GridView, if (gridMode) "List view" else "Grid view")
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("All", "Folders", "Images", "Videos", "Audio", "Documents").forEach { value ->
                    FilterChip(selected = category == value, onClick = { category = value }, label = { Text(value) })
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(StorageRepository.Sort.NAME to "Name", StorageRepository.Sort.SIZE to "Size", StorageRepository.Sort.MODIFIED to "Date", StorageRepository.Sort.TYPE to "Type").forEach { (mode, label) ->
                    FilterChip(selected = sortMode == mode, onClick = { sortMode = mode }, label = { Text(label) })
                }
                IconButton(onClick = { sortAscending = !sortAscending }) {
                    Icon(if (sortAscending) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward, if (sortAscending) "Ascending" else "Descending")
                }
            }
            if (selectedUris.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                    Text("${selectedUris.size} selected", fontWeight = FontWeight.SemiBold)
                    TextButton(onClick = { setClipboard(entries.filter { it.uri.toString() in selectedUris }, false) }) { Text("Copy") }
                    TextButton(onClick = { setClipboard(entries.filter { it.uri.toString() in selectedUris }, true) }) { Text("Cut") }
                    TextButton(onClick = { shareSelected() }) { Text("Share") }
                    TextButton(onClick = {
                        val all = entries.map { it.uri.toString() }.toSet()
                        selectedUris = if (selectedUris.containsAll(all)) emptySet() else all
                    }) { Text(if (selectedUris.containsAll(entries.map { it.uri.toString() })) "Deselect all" else "Select all") }
                    TextButton(onClick = { deleteSelected() }, enabled = !busy) { Text("Delete") }
                    TextButton(onClick = { selectedUris = emptySet() }) { Text("Clear") }
                }
            } else {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("${entries.size} items", modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { selectedUris = entries.map { it.uri.toString() }.toSet() }) { Text("Select all") }
                    if (clipboard.isNotEmpty()) TextButton(onClick = { pasteIntoCurrent() }, enabled = !busy) {
                        Icon(Icons.Default.ContentPaste, null); Spacer(Modifier.width(4.dp)); Text("Paste (${clipboard.size})")
                    }
                }
            }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (entries.isEmpty()) Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text(if (searchText.isBlank()) "This folder is empty." else "No matching items.")
            } else if (gridMode) {
                LazyVerticalGrid(columns = GridCells.Adaptive(112.dp), modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(entries, key = { it.uri.toString() }) { file ->
                        Card(shape = RoundedCornerShape(14.dp)) {
                            Column(Modifier.fillMaxWidth().clickable { openDocument(file) }.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked = file.uri.toString() in selectedUris, onCheckedChange = { checked ->
                                        selectedUris = if (checked) selectedUris + file.uri.toString() else selectedUris - file.uri.toString()
                                    })
                                    Spacer(Modifier.weight(1f))
                                    IconButton(onClick = { selected = file; dialog = "actions" }) { Icon(Icons.Default.MoreVert, "Actions") }
                                }
                                Icon(if (file.isDirectory) Icons.Default.Folder else Icons.Default.InsertDriveFile, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(38.dp))
                                Text(file.name ?: "Unnamed", maxLines = 2, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                Text(if (file.isDirectory) "Folder" else android.text.format.Formatter.formatShortFileSize(context, file.length()), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                }
            } else {
                androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(entries, key = { it.uri.toString() }) { file ->
                        Card(shape = RoundedCornerShape(14.dp)) {
                            Row(Modifier.fillMaxWidth().clickable { openDocument(file) }.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = file.uri.toString() in selectedUris, onCheckedChange = { checked ->
                                    selectedUris = if (checked) selectedUris + file.uri.toString() else selectedUris - file.uri.toString()
                                })
                                Icon(if (file.isDirectory) Icons.Default.Folder else Icons.Default.InsertDriveFile, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(file.name ?: "Unnamed", maxLines = 1, fontWeight = FontWeight.Medium)
                                    Text((if (file.isDirectory) "Folder" else (file.type ?: "File")) + " • " + android.text.format.Formatter.formatShortFileSize(context, file.length()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                }
                                IconButton(onClick = { selected = file; dialog = "actions" }) { Icon(Icons.Default.MoreVert, "Actions") }
                            }
                        }
                    }
                }
            }
        }
    }
    if (dialog == "create" || dialog == "rename") AlertDialog(
        onDismissRequest = { dialog = "" },
        title = { Text(if (dialog == "create") "Create folder" else "Rename") },
        text = { OutlinedTextField(value = textValue, onValueChange = { textValue = it }, singleLine = true, label = { Text("Name") }) },
        confirmButton = { TextButton(onClick = {
            val name = textValue.trim()
            if (name.isNotEmpty()) {
                val success = if (dialog == "create") current?.let { StorageRepository.createFolder(it, name) != null } == true
                    else selected?.let { StorageRepository.rename(it, name) } == true
                android.widget.Toast.makeText(context, if (success) "Saved." else "Operation failed.", android.widget.Toast.LENGTH_SHORT).show()
                reload()
            }
            dialog = ""
        }) { Text("Save") } },
        dismissButton = { TextButton(onClick = { dialog = "" }) { Text("Cancel") } }
    )
    if (dialog == "actions" && selected != null) AlertDialog(
        onDismissRequest = { dialog = "" },
        title = { Text(selected?.name ?: "File actions") },
        text = { Text("Choose an action for this item.") },
        confirmButton = { Column {
            TextButton(onClick = { selected?.let { setClipboard(listOf(it), false) }; dialog = "" }) { Text("Copy") }
            TextButton(onClick = { selected?.let { setClipboard(listOf(it), true) }; dialog = "" }) { Text("Cut") }
            TextButton(onClick = { textValue = selected?.name.orEmpty(); dialog = "rename" }) { Text("Rename") }
            TextButton(onClick = { selected?.let { StorageRepository.delete(it) }; selected = null; dialog = ""; reload() }) { Text("Delete") }
            TextButton(onClick = {
                val file = selected
                if (file != null) runCatching {
                    val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = file.type ?: "*/*"
                        putExtra(android.content.Intent.EXTRA_STREAM, file.uri)
                        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(android.content.Intent.createChooser(send, "Share file"))
                }
                dialog = ""
            }) { Text("Share") }
        } },
        dismissButton = { TextButton(onClick = { dialog = "" }) { Text("Close") } }
    )
}

@Composable
private fun PhotosPage(media: List<MediaEntry>, allowed: Boolean, askPermission: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var tab by remember { mutableStateOf("Photos") }
    var opened by remember { mutableStateOf<MediaEntry?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    val favorites = remember(refresh) { media.filter { StorageRepository.isFavorite(context, it.uri) }.map { it.uri.toString() }.toSet() }
    if (opened != null) {
        val item = opened!!
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { opened = null }) { Icon(Icons.Default.ArrowBack, "Back") }
                Text(item.name, maxLines = 1, modifier = Modifier.weight(1f))
                IconButton(onClick = { StorageRepository.setFavorite(context, item.uri, item.uri.toString() !in favorites); refresh++ }) {
                    Icon(if (item.uri.toString() in favorites) Icons.Default.Favorite else Icons.Default.FavoriteBorder, "Favorite")
                }
                IconButton(onClick = {
                    runCatching {
                        val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = if (item.video) "video/*" else "image/*"
                            putExtra(android.content.Intent.EXTRA_STREAM, item.uri)
                            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(android.content.Intent.createChooser(send, "Share media"))
                    }
                }) { Icon(Icons.Default.Share, "Share") }
                IconButton(onClick = {
                    runCatching { context.contentResolver.delete(item.uri, null, null) }
                    opened = null
                }) { Icon(Icons.Default.Delete, "Delete") }
            }
            AsyncImage(model = item.uri, contentDescription = item.name, modifier = Modifier.fillMaxWidth().weight(1f))
            Text(android.text.format.DateFormat.format("dd MMM yyyy, hh:mm a", item.date * 1000).toString(),
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(10.dp),
                color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodySmall)
        }
        return
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Photos", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Photos", "Albums", "Videos", "Favorites").forEach {
                FilterChip(selected = tab == it, onClick = { tab = it }, label = { Text(it) })
            }
        }
        if (!allowed) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Allow photo and video access to view media.")
                    Button(onClick = askPermission) { Text("Grant access") }
                }
            }
        } else {
            when (tab) {
                "Albums" -> {
                    val albums = media.filter { !it.video }.groupBy { it.album.ifBlank { "Other" } }.toList().sortedBy { it.first.lowercase() }
                    if (albums.isEmpty()) Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { Text("No albums found") }
                    else LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(albums) { (name, entries) ->
                            Card(Modifier.clickable { tab = "Photos"; opened = entries.firstOrNull() }, shape = RoundedCornerShape(16.dp)) {
                                Column {
                                    AsyncImage(model = entries.first().uri, contentDescription = name, modifier = Modifier.fillMaxWidth().aspectRatio(1.25f))
                                    Column(Modifier.padding(10.dp)) {
                                        Text(name, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                        Text("${entries.size} items", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    val shown = when(tab) {
                        "Videos" -> media.filter { it.video }
                        "Favorites" -> media.filter { it.uri.toString() in favorites }
                        else -> media.filter { !it.video }
                    }
                    if (shown.isEmpty()) Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { Text(if (tab == "Favorites") "No favorites yet. Open a photo and tap the heart." else "No media found") }
                    else LazyVerticalGrid(columns = GridCells.Fixed(3), modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        items(shown, key = { it.uri.toString() }) { item ->
                            Box(Modifier.aspectRatio(1f).clickable { opened = item }) {
                                AsyncImage(model = item.uri, contentDescription = item.name, modifier = Modifier.fillMaxSize())
                                if(item.video) Icon(Icons.Default.PlayCircle, null, tint = Color.White, modifier = Modifier.align(Alignment.Center).size(30.dp))
                                if(item.uri.toString() in favorites) Icon(Icons.Default.Favorite, null, tint = Color.White, modifier = Modifier.align(Alignment.TopEnd).padding(5.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsPage(choice: ThemeChoice, setChoice: (ThemeChoice) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Appearance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Card(shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text("Theme", fontWeight = FontWeight.Bold)
                Text("Choose how the app looks.", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodySmall)
                listOf(
                    ThemeChoice.LIGHT to "Light",
                    ThemeChoice.DARK to "Dark",
                    ThemeChoice.AMOLED_BLACK to "AMOLED Black",
                    ThemeChoice.DYNAMIC_COLOR to "Dynamic Color"
                ).forEach { (value, label) ->
                    Row(Modifier.fillMaxWidth().clickable { setChoice(value) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(when(value) {
                            ThemeChoice.LIGHT -> Icons.Default.LightMode
                            ThemeChoice.DARK -> Icons.Default.DarkMode
                            ThemeChoice.AMOLED_BLACK -> Icons.Default.Contrast
                            else -> Icons.Default.Palette
                        }, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(label)
                            if (value == ThemeChoice.DYNAMIC_COLOR) Text("Uses Android wallpaper colors on Android 12+", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        }
                        RadioButton(selected = choice == value, onClick = { setChoice(value) })
                    }
                }
            }
        }
        Text("App name and logo are temporary.", color = MaterialTheme.colorScheme.secondary)
    }
}

private fun readMedia(context: Context): List<MediaEntry> {
    val resolver = context.contentResolver
    val entries = mutableListOf<MediaEntry>()
    val sources = listOf(MediaStore.Images.Media.EXTERNAL_CONTENT_URI to false, MediaStore.Video.Media.EXTERNAL_CONTENT_URI to true)
    sources.forEach { (collection, video) ->
        val columns = arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.DATE_ADDED, MediaStore.Images.ImageColumns.BUCKET_DISPLAY_NAME)
        runCatching {
            resolver.query(collection, columns, null, null, MediaStore.MediaColumns.DATE_ADDED + " DESC")?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED)
                val albumCol = cursor.getColumnIndex(MediaStore.Images.ImageColumns.BUCKET_DISPLAY_NAME)
                while(cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    entries += MediaEntry(Uri.withAppendedPath(collection, id.toString()), cursor.getString(nameCol) ?: "Media", video, cursor.getLong(dateCol), if (albumCol >= 0) cursor.getString(albumCol) ?: "Other" else "Other")
                }
            }
        }
    }
    return entries.sortedByDescending { it.date }
}
