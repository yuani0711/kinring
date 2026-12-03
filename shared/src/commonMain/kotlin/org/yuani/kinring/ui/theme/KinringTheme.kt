package org.yuani.kinring.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Kinring's palette: moss and brass on a cool mist.
 *
 * Brass is reserved for keys and the ring. It is a graphic colour only:
 * on white it passes the 3:1 contrast needed for shapes, not the 4.5:1
 * needed for body text, so text never uses it.
 */
object KinringColors {
    val Mist = Color(0xFFF3F5F2)
    val Paper = Color(0xFFFFFFFF)
    val Ink = Color(0xFF1E2B28)
    val InkSoft = Color(0xFF4A5A55)
    val Moss = Color(0xFF3F5E50)
    val MossPale = Color(0xFFDCE7E0)
    val MossDeep = Color(0xFF173328)
    val Brass = Color(0xFFB0832F)
    val BrassPale = Color(0xFFF1E6CF)
    val Line = Color(0xFFD5DBD5)
    val Alarm = Color(0xFFA3263A)

    /**
     * Copper sealing wax, kept for the sealed card alone. Not moss, which
     * every button uses, so the seal stands apart; not red, which here
     * means an error or a recording.
     */
    val Wax = Color(0xFFA0582F)
    val WaxPale = Color(0xFFF3DCC8)
    val WaxDeep = Color(0xFF4A220A)
}

private val colors = lightColorScheme(
    primary = KinringColors.Moss,
    onPrimary = KinringColors.Paper,
    primaryContainer = KinringColors.MossPale,
    onPrimaryContainer = KinringColors.MossDeep,
    secondary = KinringColors.Brass,
    onSecondary = KinringColors.Paper,
    secondaryContainer = KinringColors.BrassPale,
    onSecondaryContainer = KinringColors.Ink,
    background = KinringColors.Mist,
    onBackground = KinringColors.Ink,
    surface = KinringColors.Paper,
    onSurface = KinringColors.Ink,
    surfaceVariant = Color(0xFFE6EBE6),
    onSurfaceVariant = KinringColors.InkSoft,
    // Material's container tones default to a lilac grey; these keep every
    // component (switch tracks, menus, chips) inside the moss-and-mist palette.
    surfaceTint = KinringColors.Moss,
    surfaceContainerLowest = KinringColors.Paper,
    surfaceContainerLow = Color(0xFFF7F9F6),
    surfaceContainer = Color(0xFFEFF3EF),
    surfaceContainerHigh = Color(0xFFE9EEE9),
    surfaceContainerHighest = Color(0xFFE3E9E4),
    outline = KinringColors.Line,
    outlineVariant = KinringColors.Line,
    error = KinringColors.Alarm,
    onError = KinringColors.Paper,
)

/**
 * A type scale built for reading at arm's length: body text is 18sp,
 * larger than the platform default, because many people opening a kit
 * will be older.
 */
private val typography = Typography(
    headlineMedium = TextStyle(fontSize = 30.sp, lineHeight = 38.sp, fontWeight = FontWeight.SemiBold),
    headlineSmall = TextStyle(fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 18.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 18.sp, lineHeight = 28.sp),
    bodyMedium = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodySmall = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
)

/** Rounder for things you hold, tighter for things you press. */
private val shapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
)

@Composable
fun KinringTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = typography, shapes = shapes, content = content)
}
