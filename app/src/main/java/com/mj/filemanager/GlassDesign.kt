package com.mj.filemanager

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** User-selected appearance; deliberately independent from the device's night-mode setting. */
enum class VisualTheme { LIGHT, DARK, AMOLED_BLACK, DYNAMIC_COLOR }

@Composable
fun fileManagerColorScheme(theme: VisualTheme) = run {
    val context = LocalContext.current
    when (theme) {
        VisualTheme.LIGHT -> lightColorScheme(
            primary = Color(0xFF1769E0), secondary = Color(0xFF6750A4),
            background = Color(0xFFF4F6FF), surface = Color(0xCCFFFFFF),
            onPrimary = Color.White, onBackground = Color(0xFF182033),
            onSurface = Color(0xFF182033), surfaceVariant = Color(0xFFE7ECF8)
        )
        VisualTheme.DARK -> darkColorScheme(
            primary = Color(0xFF9DBBFF), secondary = Color(0xFFD0BCFF),
            background = Color(0xFF111827), surface = Color(0xCC202B40),
            onPrimary = Color(0xFF10264A), onBackground = Color(0xFFF2F4FA),
            onSurface = Color(0xFFF2F4FA), surfaceVariant = Color(0xFF303B50)
        )
        VisualTheme.AMOLED_BLACK -> darkColorScheme(
            primary = Color(0xFFB7C9FF), secondary = Color(0xFFE0C7FF),
            background = Color.Black, surface = Color(0xFF080808),
            onPrimary = Color.Black, onBackground = Color.White,
            onSurface = Color(0xFFF5F5F5), surfaceVariant = Color(0xFF151515)
        )
        VisualTheme.DYNAMIC_COLOR -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Android 12+ supplies wallpaper-derived Material You palettes.
            dynamicLightColorScheme(context)
        } else {
            lightColorScheme(
                primary = Color(0xFF6750A4), secondary = Color(0xFF625B71),
                background = Color(0xFFF7F2FA), surface = Color(0xFFECE6F0)
            )
        }
    }
}

/** Full-screen atmospheric backdrop used behind the translucent file and gallery surfaces. */
@Composable
fun GlassBackdrop(
    theme: VisualTheme,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = when (theme) {
        VisualTheme.LIGHT -> listOf(Color(0xFFB7D8FF), Color(0xFFE7D9FF), Color(0xFFFFE2EA))
        VisualTheme.DARK -> listOf(Color(0xFF172B50), Color(0xFF34264F), Color(0xFF102D35))
        VisualTheme.AMOLED_BLACK -> listOf(Color.Black, Color(0xFF050505), Color(0xFF101010))
        VisualTheme.DYNAMIC_COLOR -> listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.48f),
            MaterialTheme.colorScheme.secondary.copy(alpha = 0.52f)
        )
    }
    Box(
        modifier = modifier.background(Brush.linearGradient(colors)),
        content = content
    )
}

/**
 * Frosted translucent panel. Background content remains visible through the tint.
 * blur() is applied to the panel layer; on older Android versions the translucent tint
 * and fine border remain as a graceful fallback.
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    tint: Color = MaterialTheme.colorScheme.surface.copy(alpha = 0.62f),
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .blur(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.5.dp else 0.dp)
            .background(tint, RoundedCornerShape(cornerRadius))
            .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f), RoundedCornerShape(cornerRadius)),
        content = content
    )
}
