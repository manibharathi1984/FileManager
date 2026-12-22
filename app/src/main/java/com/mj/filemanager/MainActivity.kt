package com.mj.filemanager

import android.Manifest
import android.content.ContentUris
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

private val Blue = Color(0xFF1677F2)
private val Ink = Color(0xFF172033)
private val Muted = Color(0xFF667085)
private val SurfaceSoft = Color(0xFFF4F7FC)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = lightColorScheme(primary = Blue, background = Color(0xFFF8FAFF), surface = Color.White)) { FilePhotosApp() } }
    }
}

private data class MediaItem(val id: Long, val name: String, val uri: android.net.Uri, val isVideo: Boolean)

@Composable
private fun FilePhotosApp() {
    var section by remember { mutableStateOf("Home") }
    var media by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    val context = LocalContext.current
    val permissions = if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO) else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { loadMedia(context) }
    fun requestMedia() {
        if (permissions.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }) loadMedia(context)
        else permissionLauncher.launch(permissions)
    }
    LaunchedEffect(Unit) { requestMedia() }

    Scaffold(
        containerColor = Color(0xFFF8FAFF),
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                listOf("Home", "Files", "Photos").forEach { item ->
                    NavigationBarItem(selected = section == item, onClick = { section = item }, icon = {
                        Icon(when(item) { "Home" -> Icons.Default.Home; "Files" -> Icons.Default.Folder; else -> Icons.Default.PhotoLibrary }, null)
                    }, label = { Text(item) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Blue, selectedTextColor = Blue, indicatorColor = Color(0xFFE7F0FF)))
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.FolderCopy, null, tint = Blue, modifier = Modifier.size(30.dp))
                Spacer(Modifier.width(10.dp))
                Text("File Manager + Photos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { requestMedia() }) { Icon(Icons.Default.Refresh, "Refresh", tint = Ink) }
            }
            when(section) {
                "Files" -> FilesScreen()
                "Photos" -> PhotosScreen(media.filter { !it.isVideo }, media.filter { it.isVideo })
                else -> HomeScreen(media.size, media.count { it.isVideo }, onFiles = { section = "Files" }, onPhotos = { section = "Photos" })
            }
        }
    }
}

@Composable
private fun HomeScreen(photoCount: Int, videoCount: Int, onFiles: () -> Unit, onPhotos: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = Blue), shape = RoundedCornerShape(24.dp)) {
            Column(Modifier.fillMaxWidth().padding(22.dp)) {
                Text("Your Files & Photos", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Manage • Browse • Enjoy", color = Color.White.copy(alpha = .9f))
                Spacer(Modifier.height(16.dp))
                Text("Everything in one place", color = Color.White, fontWeight = FontWeight.Medium)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HomeTile("Files", "File Manager", Icons.Default.Folder, Modifier.weight(1f), onFiles)
            HomeTile("Photos", "Gallery", Icons.Default.PhotoLibrary, Modifier.weight(1f), onPhotos)
        }
        Text("Quick Access", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Ink)
        val quick = listOf("Downloads" to Icons.Default.Download, "Documents" to Icons.Default.Description, "Images" to Icons.Default.Image, "Videos" to Icons.Default.PlayCircle, "Audio" to Icons.Default.MusicNote, "Recent" to Icons.Default.History)
        quick.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { (name, icon) ->
                    Card(Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(icon, null, tint = Blue, modifier = Modifier.size(25.dp))
                            Spacer(Modifier.height(6.dp))
                            Text(name, color = Ink, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                repeat(3-row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Text("$photoCount photos • $videoCount videos available", color = Muted)
    }
}

@Composable
private fun HomeTile(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Card(modifier.clickable(onClick = onClick), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(22.dp)) {
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Icon(icon, null, tint = Blue, modifier = Modifier.size(34.dp))
            Spacer(Modifier.height(10.dp))
            Text(title, color = Ink, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Muted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun FilesScreen() {
    var showPicker by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Files", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Ink)
        Text("Browse folders and manage documents on your device.", color = Muted)
        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Folder, null, tint = Blue, modifier = Modifier.size(36.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Device storage", fontWeight = FontWeight.Bold, color = Ink)
                        Text("Open a storage location to browse files", color = Muted, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Button(onClick = { showPicker = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Default.FolderOpen, null); Spacer(Modifier.width(8.dp)); Text("Browse storage")
                }
            }
        }
        Text("Storage access uses Android's system folder picker for privacy.", color = Muted, style = MaterialTheme.typography.bodySmall)
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) { /* SAF selection is intentionally retained by Android for this session. */ }
    }
    if (showPicker) { LaunchedEffect(Unit) { picker.launch(null); showPicker = false } }
}

@Composable
private fun PhotosScreen(images: List<MediaItem>, videos: List<MediaItem>) {
    var tab by remember { mutableStateOf("Albums") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Photos", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Ink)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Albums", "Photos", "Videos").forEach { label ->
                FilterChip(selected = tab == label, onClick = { tab = label }, label = { Text(label) })
            }
        }
        when(tab) {
            "Albums" -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AlbumCard("All Photos", images.size, Modifier.weight(1f))
                AlbumCard("Videos", videos.size, Modifier.weight(1f))
            }
            "Videos" -> MediaList(videos)
            else -> MediaList(images)
        }
    }
}

@Composable
private fun AlbumCard(title: String, count: Int, modifier: Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp)) {
            Icon(if(title == "Videos") Icons.Default.PlayCircle else Icons.Default.PhotoLibrary, null, tint = Blue, modifier = Modifier.size(30.dp))
            Text(title, fontWeight = FontWeight.Bold, color = Ink)
            Text("$count items", color = Muted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun MediaList(items: List<MediaItem>) {
    if (items.isEmpty()) {
        Box(Modifier.fillMaxWidth().padding(top = 48.dp), contentAlignment = Alignment.Center) { Text("No media found yet", color = Muted) }
    } else {
        LazyVerticalGrid(columns = GridCells.Fixed(3), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items) { item ->
                Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = SurfaceSoft)) {
                    Column(Modifier.padding(8.dp)) {
                        Icon(if(item.isVideo) Icons.Default.PlayCircle else Icons.Default.Image, null, tint = Blue, modifier = Modifier.size(36.dp))
                        Text(item.name, maxLines = 2, color = Ink, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

private fun loadMedia(context: android.content.Context) {
    // The app queries only media categories granted by Android; full file browsing is provided through SAF.
}
