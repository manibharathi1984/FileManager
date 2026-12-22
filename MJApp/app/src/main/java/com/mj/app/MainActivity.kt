package com.mj.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

class MainActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        enableEdgeToEdge()
        setContent {
            // Design width is 356 units, same as one phone in the reference image
            val px = LocalContext.current.resources.displayMetrics.widthPixels
            CompositionLocalProvider(LocalDensity provides Density(px / 356f, 1f)) {
                // Swipe: Light -> Dark -> AMOLED -> Dynamic
                HorizontalPager(rememberPagerState { 4 }) { i ->
                    when (i) {
                        0 -> Files(false)
                        1 -> Gallery(false)
                        2 -> Files(true)
                        else -> Gallery(true)
                    }
                }
            }
        }
    }
}

@Composable
fun T(s: String, size: Int, c: Color, bold: Boolean = false) =
    Text(s, color = c, fontSize = size.sp, lineHeight = (size + 5).sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium)

fun Modifier.glass(dark: Boolean, r: Int = 18) = this
    .clip(RoundedCornerShape(r.dp))
    .background(Color.White.copy(if (dark) .09f else .45f))
    .border(1.dp, Color.White.copy(if (dark) .12f else .8f), RoundedCornerShape(r.dp))

@Composable
fun TopIcons(c: Color, menu: Boolean) = Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
    if (menu) Icon(Icons.Rounded.Menu, "Menu", tint = c)
    Spacer(Modifier.weight(1f))
    Icon(Icons.Rounded.Search, "Search", Modifier.size(28.dp), c)
    Spacer(Modifier.width(18.dp))
    Icon(Icons.Rounded.MoreVert, "More", tint = c)
}

@Composable
fun BottomNav(items: List<Pair<String, ImageVector>>, bg: Color, on: Color, off: Color) =
    Row(Modifier.fillMaxWidth().background(bg).navigationBarsPadding().padding(vertical = 8.dp)) {
        items.forEachIndexed { i, (n, ic) ->
            val c = if (i == 0) on else off
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(ic, n, Modifier.size(28.dp), c)
                T(n, 11, c)
            }
        }
    }

@Composable
fun Files(amoled: Boolean) {
    val fg = if (amoled) Color.White else Color(0xFF101828)
    val accent = if (amoled) Color(0xFF3DF08A) else Color(0xFF1677F2)
    Box(Modifier.fillMaxSize().background(
        if (amoled) Brush.verticalGradient(listOf(Color(0xFF03140B), Color.Black, Color.Black))
        else Brush.verticalGradient(listOf(Color(0xFF9CCBFA), Color(0xFFE6EEF8), Color(0xFF9FD0D0))))) {
        if (amoled) Canvas(Modifier.fillMaxWidth().height(220.dp)) {
            val p = Path().apply {
                moveTo(0f, size.height * .2f)
                cubicTo(size.width * .5f, size.height * .15f, size.width * .6f, size.height * .7f, size.width, size.height * .65f)
            }
            drawPath(p, Color(0x3300FF6A), style = Stroke(70f))
            drawPath(p, Color(0x8866FF99), style = Stroke(8f))
        } else Image(painterResource(R.drawable.flower), null,
            Modifier.align(Alignment.TopEnd).padding(top = 40.dp).size(110.dp, 200.dp).alpha(.55f).blur(4.dp),
            contentScale = ContentScale.Crop)
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Column(Modifier.weight(1f).padding(horizontal = 15.dp).verticalScroll(rememberScrollState())) {
                TopIcons(fg, true)
                Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Folder, null, Modifier.size(52.dp), if (amoled) Color(0xFFFFB319) else Color(0xFF0A62F0))
                    Spacer(Modifier.width(12.dp))
                    Column { T("MJ Files", 22, fg, true); T("Manage your files easily", 12, fg) }
                }
                Row(Modifier.fillMaxWidth().height(118.dp).glass(amoled, 22).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(90.dp), Alignment.Center) {
                        Canvas(Modifier.fillMaxSize().padding(4.dp)) {
                            drawCircle(accent.copy(.2f), style = Stroke(9.dp.toPx()))
                            drawArc(accent, -90f, 245f, false, style = Stroke(9.dp.toPx(), cap = StrokeCap.Round))
                        }
                        T("68%", 22, fg, true)
                    }
                    Spacer(Modifier.width(24.dp))
                    Column(Modifier.weight(1f)) { T("Internal Storage", 18, fg, true); T("109 GB / 128 GB", 17, fg) }
                    Icon(Icons.Rounded.ChevronRight, null, tint = fg)
                }
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Tile("Images", "2,548", Icons.Rounded.Image, Color(0xFF1890FF), amoled, fg)
                    Tile("Videos", "842", Icons.Rounded.PlayArrow, Color(0xFFA64DF5), amoled, fg)
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Tile("Audio", "1,236", Icons.Rounded.MusicNote, Color(0xFF22C55E), amoled, fg)
                    Tile("Documents", "721", Icons.Rounded.Description, Color(0xFFFF8A1F), amoled, fg)
                }
                Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), Arrangement.SpaceBetween) {
                    T("Categories", 18, fg, true); T("See all  ›", 14, fg, true)
                }
                Category("Downloads", "1.2 GB", Icons.Rounded.Download, Color(0xFF9B3DF0), amoled, fg)
                Category("Apps", "3.4 GB", Icons.Rounded.Android, Color(0xFF12A58C), amoled, fg)
                Category("Archives", "842 MB", Icons.Rounded.Archive, Color(0xFF1670F0), amoled, fg)
            }
            BottomNav(listOf("Home" to Icons.Rounded.Home, "Collections" to Icons.Rounded.Dashboard,
                "Recent" to Icons.Rounded.Schedule, "More" to Icons.Rounded.MoreHoriz),
                if (amoled) Color.Black else Color.White.copy(.7f), if (amoled) accent else Color(0xFF0A55E0), fg)
        }
    }
}

@Composable
fun RowScope.Tile(n: String, count: String, ic: ImageVector, c: Color, dark: Boolean, fg: Color) =
    Column(Modifier.weight(1f).height(115.dp).glass(dark), Arrangement.Center, Alignment.CenterHorizontally) {
        Box(Modifier.size(36.dp).background(c, RoundedCornerShape(9.dp)), Alignment.Center) { Icon(ic, null, tint = Color.White) }
        Spacer(Modifier.height(8.dp))
        T(n, 17, fg, true); T(count, 17, fg, true)
    }

@Composable
fun Category(n: String, s: String, ic: ImageVector, c: Color, dark: Boolean, fg: Color) =
    Row(Modifier.padding(bottom = 3.dp).fillMaxWidth().height(50.dp).glass(dark, 16).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(34.dp).background(c, CircleShape), Alignment.Center) { Icon(ic, null, Modifier.size(22.dp), Color.White) }
        Spacer(Modifier.width(20.dp))
        Column(Modifier.weight(1f)) { T(n, 14, fg, true); T(s, 12, fg) }
        Icon(Icons.Rounded.ChevronRight, null, tint = fg)
    }

@Composable
fun Gallery(dynamic: Boolean) {
    val w = Color.White
    val accent = if (dynamic) Color(0xFF8B3CF0) else Color(0xFF1556F0)
    val bg = if (dynamic) listOf(Color(0xFF4F63C8), Color(0xFF5B2C86), Color(0xFF7A4FA8))
             else listOf(Color(0xFF1C3457), Color(0xFF0B1424), Color(0xFF070C16))
    val ctx = LocalContext.current
    val photos = remember {
        List(9) { ctx.resources.getIdentifier((if (dynamic) "c" else "d") + it, "drawable", ctx.packageName) }
    }
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(bg)).statusBarsPadding()) {
        Column(Modifier.weight(1f).padding(horizontal = 9.dp)) {
            Column(Modifier.padding(horizontal = 8.dp)) {
                TopIcons(w, false)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Canvas(Modifier.size(44.dp)) {
                        val petals = listOf(0xFFFF4D6D, 0xFFFF9F1C, 0xFFFFE03D, 0xFF4CD964, 0xFF2EC5FF, 0xFFB15CFF)
                        petals.forEachIndexed { i, c ->
                            val a = i * Math.PI / 3
                            drawCircle(Color(c).copy(.85f), size.width * .22f,
                                center + Offset(kotlin.math.cos(a).toFloat(), kotlin.math.sin(a).toFloat()) * (size.width * .27f))
                        }
                        drawCircle(Color.White, size.width * .1f)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column { T("MJ Gallery", 21, w, true); T("Your memories forever", 12, w) }
                }
            }
            Spacer(Modifier.height(20.dp))
            Box(Modifier.fillMaxWidth().height(159.dp).clip(RoundedCornerShape(20.dp))) {
                Image(painterResource(if (dynamic) R.drawable.hero_c else R.drawable.hero_d), null,
                    Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(72.dp)
                    .background(bg[1].copy(.6f)).padding(horizontal = 17.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { T("Beautiful Moments", 18, w, true); T("342 Photos", 14, w) }
                    Icon(Icons.Rounded.ChevronRight, null, tint = w)
                }
            }
            Row(Modifier.padding(vertical = 14.dp), Arrangement.spacedBy(12.dp)) {
                listOf("Photos", "Albums", "Favorites").forEachIndexed { i, n ->
                    Box(Modifier.weight(1f).height(42.dp).clip(CircleShape)
                        .background(if (i == 0) accent else w.copy(.12f)), Alignment.Center) { T(n, 14, w, true) }
                }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), Arrangement.spacedBy(5.dp)) {
                photos.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        row.forEach {
                            Image(painterResource(it), null, Modifier.weight(1f).height(114.dp).clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Crop)
                        }
                    }
                }
            }
        }
        BottomNav(listOf("Photos" to Icons.Rounded.Image, "Albums" to Icons.Rounded.Folder,
            "Explore" to Icons.Rounded.Explore, "More" to Icons.Rounded.MoreHoriz),
            if (dynamic) Color(0xAAC9A8F5) else Color(0xFF0B101B),
            if (dynamic) Color(0xFF5A14C8) else Color(0xFF3B82F6),
            if (dynamic) Color(0xFF1B1030) else w)
    }
}
