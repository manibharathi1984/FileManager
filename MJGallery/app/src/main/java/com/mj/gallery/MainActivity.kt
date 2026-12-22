package com.mj.gallery

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import coil.compose.AsyncImage

data class Photo(val model: Any, val album: String, val name: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { MaterialTheme(colorScheme = darkColorScheme()) { Gallery() } }
    }
}

fun loadPhotos(c: Context): List<Photo> = runCatching {
    val uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    val cols = arrayOf("_id", "bucket_display_name", "_display_name")
    val list = mutableListOf<Photo>()
    c.contentResolver.query(uri, cols, null, null, "date_added DESC")?.use {
        while (it.moveToNext()) list += Photo(
            ContentUris.withAppendedId(uri, it.getLong(0)),
            it.getString(1) ?: "Other", it.getString(2) ?: "")
    }
    list.toList()
}.getOrDefault(emptyList())

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Gallery() {
    val c = LocalContext.current
    val prefs = remember { c.getSharedPreferences("mj", Context.MODE_PRIVATE) }
    var purple by remember { mutableStateOf(prefs.getBoolean("purple", false)) }
    var favs by remember { mutableStateOf(prefs.getStringSet("favs", emptySet())!!.toSet()) }
    var device by remember { mutableStateOf(emptyList<Photo>()) }
    var tab by remember { mutableIntStateOf(0) }   // 0 Photos, 1 Albums, 2 Favorites
    var nav by remember { mutableIntStateOf(0) }
    var album by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf<String?>(null) }
    var open by remember { mutableStateOf<Any?>(null) }
    var menu by remember { mutableStateOf(false) }

    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        device = loadPhotos(c)
    }
    LaunchedEffect(Unit) {
        ask.launch(when {
            Build.VERSION.SDK_INT >= 34 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
            Build.VERSION.SDK_INT >= 33 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
            else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        })
    }

    val all = device
    val shown = all.filter {
        (tab != 2 || it.model.toString() in favs) && (album == null || it.album == album) &&
            (query == null || it.name.contains(query!!, true) || it.album.contains(query!!, true))
    }
    val accent = if (purple) Color(0xFF8B3DF0) else Color(0xFF1652F0)
    val bg = if (purple) listOf(Color(0xFF4F64B8), Color(0xFF75428F), Color(0xFF45286B))
    else listOf(Color(0xFF1B2D4F), Color(0xFF131C33), Color(0xFF0B0F1C))
    val glass = Color.White.copy(alpha = if (purple) .16f else .08f)
    val edge = BorderStroke(1.dp, Color.White.copy(alpha = .18f))
    fun go(t: Int) { tab = t; album = null; nav = if (t == 1) 1 else 0 }

    BackHandler(open != null || album != null || query != null) {
        when { open != null -> open = null; query != null -> query = null; else -> go(1) }
    }

    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(bg)).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(end = 6.dp), horizontalArrangement = Arrangement.End) {
            IconButton({ device = loadPhotos(c) }) { Icon(Icons.Filled.Refresh, "Refresh", tint = Color.White) }
            IconButton({ query = if (query == null) "" else null }) { Icon(Icons.Filled.Search, "Search", tint = Color.White) }
            Box {
                IconButton({ menu = true }) { Icon(Icons.Filled.MoreVert, "Menu", tint = Color.White) }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem({ Text(if (purple) "Dark theme" else "Dynamic color") }, {
                        purple = !purple; menu = false
                        prefs.edit().putBoolean("purple", purple).apply()
                    })
                }
            }
        }
        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(androidx.compose.ui.res.painterResource(if (purple) R.drawable.c_logo else R.drawable.d_logo), null,
                Modifier.size(46.dp).clip(CircleShape))
            Column(Modifier.padding(start = 10.dp)) {
                Text("MJ Gallery", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text("Your memories forever", color = Color.White, fontSize = 13.sp)
            }
        }
        query?.let { q ->
            OutlinedTextField(q, { query = it }, Modifier.fillMaxWidth().padding(16.dp, 8.dp), placeholder = { Text("Search photos") }, singleLine = true)
        }
        val shape = RoundedCornerShape(18.dp)
        Box(Modifier.padding(18.dp, 18.dp, 18.dp, 0.dp).fillMaxWidth().height(159.dp).clip(shape).border(edge, shape)
            .clickable { go(0) }) {
            val hero: Any = device.firstOrNull()?.model ?: if (purple) R.drawable.c_hero else R.drawable.d_hero
            AsyncImage(hero, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(71.dp)) {
                AsyncImage(hero, null, Modifier.matchParentSize().blur(18.dp), contentScale = ContentScale.Crop, alignment = Alignment.BottomCenter)
                Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = .28f)))
                Column(Modifier.align(Alignment.CenterStart).padding(start = 16.dp)) {
                    Text("Beautiful Moments", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text(if (device.isEmpty()) "342 Photos" else "${device.size} Photos", color = Color.White, fontSize = 14.sp)
                }
                Box(Modifier.align(Alignment.CenterEnd).padding(end = 10.dp).size(38.dp).background(glass, CircleShape), Alignment.Center) {
                    Icon(Icons.Filled.ChevronRight, null, tint = Color.White)
                }
            }
        }
        Row(Modifier.padding(18.dp, 20.dp, 18.dp, 12.dp), horizontalArrangement = Arrangement.spacedBy(13.dp)) {
            listOf("Photos", "Albums", "Favorites").forEachIndexed { i, label ->
                Box(Modifier.weight(1f).height(42.dp).clip(CircleShape).background(if (tab == i) accent else glass)
                    .border(edge, CircleShape).clickable { go(i) }, Alignment.Center) {
                    Text(label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        val tile = RoundedCornerShape(10.dp)
        LazyVerticalGrid(GridCells.Fixed(3), Modifier.weight(1f).padding(horizontal = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (shown.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.PhotoLibrary, null, tint = Color.White.copy(alpha = .72f), modifier = Modifier.size(44.dp))
                        Spacer(Modifier.height(10.dp))
                        Text(if (device.isEmpty()) "No photos available" else "No matching photos", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Text("Allow photo access or refresh to load your device gallery.", color = Color.White.copy(alpha = .75f), fontSize = 12.sp)
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = {
                            ask.launch(when {
                                Build.VERSION.SDK_INT >= 34 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
                                Build.VERSION.SDK_INT >= 33 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
                                else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                            })
                        }) { Text("Allow photo access") }
                    }
                }
            }
            if (tab == 1 && album == null && all.isNotEmpty()) {
                items(all.groupBy { it.album }.toList()) { (name, photos) ->
                    Box(Modifier.aspectRatio(.96f).clip(tile).clickable { album = name }) {
                        AsyncImage(photos[0].model, name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        Text("$name (${photos.size})", Modifier.align(Alignment.BottomStart).fillMaxWidth()
                            .background(Color.Black.copy(alpha = .45f)).padding(5.dp), Color.White, 11.sp, maxLines = 1)
                    }
                }
            } else items(shown) { p ->
                val key = p.model.toString()
                Box(Modifier.aspectRatio(.96f).clip(tile).combinedClickable(
                    onClick = { open = p.model },
                    onLongClick = {
                        favs = if (key in favs) favs - key else favs + key
                        prefs.edit().putStringSet("favs", favs).apply()
                    })) {
                    AsyncImage(p.model, p.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    IconButton(onClick = {
                        favs = if (key in favs) favs - key else favs + key
                        prefs.edit().putStringSet("favs", favs).apply()
                    }, modifier = Modifier.align(Alignment.TopEnd).padding(1.dp).size(34.dp)) {
                        Icon(if (key in favs) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, "Toggle favorite",
                            tint = Color.White, modifier = Modifier.size(19.dp))
                    }
                }
            }
        }
        val navBg = if (purple) Color(0xE6C9A8F5) else Color(0xF2101626)
        val on = if (purple) Color(0xFF7B22E0) else Color(0xFF3B82F6)
        Row(Modifier.fillMaxWidth().background(navBg).navigationBarsPadding().padding(vertical = 10.dp)) {
            val items: List<Pair<String, ImageVector>> = listOf("Photos" to Icons.Filled.Image, "Albums" to Icons.Outlined.PhotoAlbum,
                "Favorites" to Icons.Filled.Favorite, "More" to Icons.Filled.MoreHoriz)
            items.forEachIndexed { i, (label, icon) ->
                val tint = if (nav == i) on else if (purple) Color(0xFF1D1233) else Color(0xFFD5D9E3)
                Column(Modifier.weight(1f).clickable {
                    when (i) { 0 -> go(0); 1 -> go(1); 2 -> { go(2); nav = 2 }; else -> menu = true }
                }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(icon, null, tint = tint)
                    Text(label, color = tint, fontSize = 12.sp)
                }
            }
        }
    }
    open?.let { selected ->
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            AsyncImage(selected, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            Row(Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    val key = selected.toString()
                    favs = if (key in favs) favs - key else favs + key
                    prefs.edit().putStringSet("favs", favs).apply()
                }) { Icon(if (selected.toString() in favs) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, "Favorite", tint = Color.White) }
                IconButton(onClick = { open = null }) { Icon(Icons.Filled.Close, "Close", tint = Color.White) }
            }
        }
    }
}
