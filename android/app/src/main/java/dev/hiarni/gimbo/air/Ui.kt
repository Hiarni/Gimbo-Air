package dev.hiarni.gimbo.air

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Rect
import android.media.MediaMetadataRetriever
import android.media.ThumbnailUtils
import android.os.Build
import android.util.LruCache
import android.util.Size
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.Locale

// Ruhige Flächen; der Verlauf Himmelblau -> Violett -> Minze nur fürs Markenzeichen, Bedienelemente einfarbig gedämpft in primary.

val Sky = Color(0xFF4F8CFF)
val Violet = Color(0xFF7B6CFF)
val Mint = Color(0xFF3DDCB4)
val AirGradient = Brush.linearGradient(listOf(Sky, Violet, Mint))

private val Light = lightColorScheme(
    primary = Color(0xFF4A6CC9), background = Color(0xFFF4F7FD), surface = Color.White, onPrimary = Color.White,
    onBackground = Color(0xFF0E1630), onSurface = Color(0xFF0E1630), onSurfaceVariant = Color(0xFF5B6585),
    outlineVariant = Color(0xFFE6EAF5), error = Color(0xFFD64545),
)
private val Dark = darkColorScheme(
    primary = Color(0xFF93AEEB), background = Color(0xFF0B1022), surface = Color(0xFF151B30), onPrimary = Color.White,
    onBackground = Color(0xFFEEF2FF), onSurface = Color(0xFFEEF2FF), onSurfaceVariant = Color(0xFF98A2C3),
    outlineVariant = Color(0xFF232B45), error = Color(0xFFF08A8A),
)

@Composable
fun AirTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)

fun t(de: String, en: String) = if (Locale.getDefault().language == "de") de else en

/** Größe des App-Fensters (auch bei geteiltem Bildschirm) in dp. */
@Composable
private fun windowDp(): Pair<Float, Float> {
    val px = LocalWindowInfo.current.containerSize
    val d = LocalDensity.current.density
    return px.width / d to px.height / d
}

/** Querformat oder Tablet: Seitenleiste statt unterer Leiste, Knöpfe neben dem Inhalt (wie Gimbo Kalender). */
@Composable
fun isWide(): Boolean = windowDp().let { (w, h) -> w >= 840 || w >= 480 && w > h }

/** Wenig Höhe (Handy quer): Titel und Symbole kleiner, damit der Inhalt Platz hat. */
@Composable
fun isLow(): Boolean = windowDp().second < 480

/** Schmales Handy quer: senkrechte Leisten enger, sonst passt der unterste Knopf nicht mehr hin. */
@Composable
private fun isTight(): Boolean = windowDp().second < 380

/** Wenig Platz für die Schriftgröße (kleines Handy, große Systemschrift, geteilter Bildschirm): Schmuck weglassen, Wichtiges zuerst. */
@Composable
private fun isCramped(): Boolean = windowDp().second < 600 * LocalDensity.current.fontScale

/** Breite der Knopfspalte neben dem Inhalt; auf kleinen Handys schmäler, sonst bleibt links zu wenig. */
@Composable
private fun sideWidth(): Dp = if (windowDp().first < 760) 220.dp else 300.dp

/** Schmal für die Schriftgröße: Knöpfe gehören unter den Text statt daneben, sonst bricht er mitten im Wort um. */
@Composable
private fun isNarrow(dp: Int): Boolean = windowDp().first < dp * LocalDensity.current.fontScale

/** Überschrift einer Karte: ein einzelnes langes Wort wird kleiner, statt mitten im Wort umzubrechen. */
@Composable
private fun CardTitle(text: String) = BasicText(
    text, maxLines = if (' ' in text) 2 else 1,
    style = LocalTextStyle.current.copy(color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp),
    autoSize = TextAutoSize.StepBased(minFontSize = with(LocalDensity.current) { 10.dp.toSp() }, maxFontSize = 14.sp),
)

/** Beschriftung unter einem Leisten-Symbol: bleibt immer einzeilig und ganz lesbar, auch bei größter Systemschrift. */
@Composable
private fun BarLabel(text: String, color: Color, size: Float) {
    val (min, max) = with(LocalDensity.current) { 8.dp.toSp() to minOf(size.sp.toPx(), 14.dp.toPx()).toSp() }
    BasicText(
        text, maxLines = 1, style = LocalTextStyle.current.copy(color = color, letterSpacing = 0.sp, lineHeight = TextUnit.Unspecified),
        autoSize = TextAutoSize.StepBased(minFontSize = min, maxFontSize = max),
    )
}

/** Systemleisten und Kamera-Aussparung (Notch), ohne Tastatur; im Querformat liegen sie seitlich. */
val Safe: WindowInsets @Composable get() = WindowInsets.systemBars.union(WindowInsets.displayCutout)

/** Inhalt mittig auf höchstens [max]; der Bildlauf bleibt über die volle Breite. */
fun Modifier.capped(max: Dp = 720.dp) = fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = max)

/** Seiten mit Knöpfen neben dem Inhalt (Einrichten, Verbinden, Ordnerwahl): auf dem Tablet zusammen mittig. */
val WIDE_PAGE = 1040.dp

private fun icon(path: String) = ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
    .addPath(PathParser().parsePathString(path).toNodes(), fill = androidx.compose.ui.graphics.SolidColor(Color.Black)).build()

object Ic {
    val Folder = icon("M10,4H4c-1.1,0 -2,0.9 -2,2v12c0,1.1 0.9,2 2,2h16c1.1,0 2,-0.9 2,-2V8c0,-1.1 -0.9,-2 -2,-2h-8l-2,-2z")
    val File = icon("M6,2c-1.1,0 -2,0.9 -2,2v16c0,1.1 0.89,2 1.99,2H18c1.1,0 2,-0.9 2,-2V8l-6,-6H6zM13,9V3.5L18.5,9H13z")
    val Image = icon("M21,19V5c0,-1.1 -0.9,-2 -2,-2H5c-1.1,0 -2,0.9 -2,2v14c0,1.1 0.9,2 2,2h14c1.1,0 2,-0.9 2,-2zM8.5,13.5l2.5,3.01L14.5,12l4.5,6H5l3.5,-4.5z")
    val Movie = icon("M18,4l2,4h-3l-2,-4h-2l2,4h-3l-2,-4H8l2,4H7L5,4H4c-1.1,0 -2,0.9 -2,2v12c0,1.1 0.9,2 2,2h16c1.1,0 2,-0.9 2,-2V4h-4z")
    val Desktop = icon("M20,18c1.1,0 2,-0.9 2,-2V6c0,-1.1 -0.9,-2 -2,-2H4c-1.1,0 -2,0.9 -2,2v10c0,1.1 0.9,2 2,2H0v2h24v-2h-4zM4,6h16v10H4V6z")
    val Swap = icon("M6.99,11L3,15l3.99,4v-3H14v-2H6.99v-3zM21,9l-3.99,-4v3H10v2h7.01v3L21,9z")
    val Up = icon("M4,12l1.41,1.41L11,7.83V20h2V7.83l5.58,5.59L20,12l-8,-8 -8,8z")
    val Down = icon("M20,12l-1.41,-1.41L13,16.17V4h-2v12.17l-5.58,-5.59L4,12l8,8 8,-8z")
    val Trash = icon("M6,19c0,1.1 0.9,2 2,2h8c1.1,0 2,-0.9 2,-2V7H6v12zM19,4h-3.5l-1,-1h-5l-1,1H5v2h14V4z")
    val Plus = icon("M19,13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z")
    val Refresh = icon("M17.65,6.35C16.2,4.9 14.21,4 12,4c-4.42,0 -7.99,3.58 -7.99,8s3.57,8 7.99,8c3.73,0 6.84,-2.55 7.73,-6h-2.08c-0.82,2.33 -3.04,4 -5.65,4 -3.31,0 -6,-2.69 -6,-6s2.69,-6 6,-6c1.66,0 3.14,0.69 4.22,1.78L13,11h7V4l-2.35,2.35z")
    val Settings = icon("M19.14,12.94c0.04,-0.3 0.06,-0.61 0.06,-0.94c0,-0.32 -0.02,-0.64 -0.07,-0.94l2.03,-1.58c0.18,-0.14 0.23,-0.41 0.12,-0.61l-1.92,-3.32c-0.12,-0.22 -0.37,-0.29 -0.59,-0.22l-2.39,0.96c-0.5,-0.38 -1.03,-0.7 -1.62,-0.94L14.4,2.81c-0.04,-0.24 -0.24,-0.41 -0.48,-0.41h-3.84c-0.24,0 -0.43,0.17 -0.47,0.41L9.25,5.35C8.66,5.59 8.12,5.92 7.63,6.29L5.24,5.33c-0.22,-0.08 -0.47,0 -0.59,0.22L2.74,8.87C2.62,9.08 2.66,9.34 2.86,9.48l2.03,1.58C4.84,11.36 4.8,11.69 4.8,12s0.02,0.64 0.07,0.94l-2.03,1.58c-0.18,0.14 -0.23,0.41 -0.12,0.61l1.92,3.32c0.12,0.22 0.37,0.29 0.59,0.22l2.39,-0.96c0.5,0.38 1.03,0.7 1.62,0.94l0.36,2.54c0.05,0.24 0.24,0.41 0.48,0.41h3.84c0.24,0 0.44,-0.17 0.47,-0.41l0.36,-2.54c0.59,-0.24 1.13,-0.56 1.62,-0.94l2.39,0.96c0.22,0.08 0.47,0 0.59,-0.22l1.92,-3.32c0.12,-0.22 0.07,-0.47 -0.12,-0.61L19.14,12.94zM12,15.6c-1.98,0 -3.6,-1.62 -3.6,-3.6s1.62,-3.6 3.6,-3.6s3.6,1.62 3.6,3.6S13.98,15.6 12,15.6z")
    val Search = icon("M15.5,14h-0.79l-0.28,-0.27C15.41,12.59 16,11.11 16,9.5 16,5.91 13.09,3 9.5,3S3,5.91 3,9.5 5.91,16 9.5,16c1.61,0 3.09,-0.59 4.23,-1.57l0.27,0.28v0.79l5,4.99L20.49,19l-4.99,-5zM9.5,14C7.01,14 5,11.99 5,9.5S7.01,5 9.5,5 14,7.01 14,9.5 11.99,14 9.5,14z")
    val Chevron = icon("M10,6L8.59,7.41 13.17,12l-4.58,4.59L10,18l6,-6z")
    val Close = icon("M19,6.41L17.59,5 12,10.59 6.41,5 5,6.41 10.59,12 5,17.59 6.41,19 12,13.41 17.59,19 19,17.59 13.41,12z")
    val Share = icon("M18,16.08c-0.76,0 -1.44,0.3 -1.96,0.77L8.91,12.7c0.05,-0.23 0.09,-0.46 0.09,-0.7s-0.04,-0.47 -0.09,-0.7l7.05,-4.11c0.54,0.5 1.25,0.81 2.04,0.81 1.66,0 3,-1.34 3,-3s-1.34,-3 -3,-3 -3,1.34 -3,3c0,0.24 0.04,0.47 0.09,0.7L8.04,9.81C7.5,9.31 6.79,9 6,9c-1.66,0 -3,1.34 -3,3s1.34,3 3,3c0.79,0 1.5,-0.31 2.04,-0.81l7.12,4.16c-0.05,0.21 -0.08,0.43 -0.08,0.65 0,1.61 1.31,2.92 2.92,2.92 1.61,0 2.92,-1.31 2.92,-2.92s-1.31,-2.92 -2.92,-2.92z")
    val Copy = icon("M16,1H4c-1.1,0 -2,0.9 -2,2v14h2V3h12V1zM19,5H8c-1.1,0 -2,0.9 -2,2v14c0,1.1 0.9,2 2,2h11c1.1,0 2,-0.9 2,-2V7c0,-1.1 -0.9,-2 -2,-2zM19,21H8V7h11v14z")
    val Move = icon("M20,6h-8l-2,-2H4c-1.1,0 -1.99,0.9 -1.99,2L2,18c0,1.1 0.9,2 2,2h16c1.1,0 2,-0.9 2,-2V8c0,-1.1 -0.9,-2 -2,-2zM12,17v-3H8v-4h4V7l5,5 -5,5z")
    val Edit = icon("M3,17.25V21h3.75L17.81,9.94l-3.75,-3.75L3,17.25zM20.71,7.04c0.39,-0.39 0.39,-1.02 0,-1.41l-2.34,-2.34c-0.39,-0.39 -1.02,-0.39 -1.41,0l-1.83,1.83 3.75,3.75 1.83,-1.83z")
    val NewFolder = icon("M20,6h-8l-2,-2H4c-1.11,0 -1.99,0.89 -1.99,2L2,18c0,1.11 0.89,2 2,2h16c1.11,0 2,-0.89 2,-2V8c0,-1.11 -0.89,-2 -2,-2zM19,14h-3v3h-2v-3h-3v-2h3V9h2v3h3v2z")
    val Download = icon("M5,20h14v-2H5v2zM19,9h-4V3H9v6H5l7,7 7,-7z")
    val Power = icon("M13,3h-2v10h2V3zM17.83,5.17l-1.42,1.42C17.99,7.86 19,9.81 19,12c0,3.87 -3.13,7 -7,7s-7,-3.13 -7,-7c0,-2.19 1.01,-4.14 2.58,-5.42L6.17,5.17C4.23,6.82 3,9.26 3,12c0,4.97 4.03,9 9,9s9,-4.03 9,-9c0,-2.74 -1.23,-5.18 -3.17,-6.83z")
    val Battery = icon("M15.67,4H14V2h-4v2H8.33C7.6,4 7,4.6 7,5.33v15.33C7,21.4 7.6,22 8.33,22h7.33c0.74,0 1.34,-0.6 1.34,-1.33V5.33C17,4.6 16.4,4 15.67,4zM11,20v-5.5H9L13,7v5.5h2L11,20z")
    val Code = icon("M9.4,16.6L4.8,12l4.6,-4.6L8,6l-6,6 6,6 1.4,-1.4zM14.6,16.6l4.6,-4.6 -4.6,-4.6L16,6l6,6 -6,6 -1.4,-1.4z")
    val Check = icon("M9,16.17L4.83,12l-1.42,1.41L9,19 21,7l-1.41,-1.41z")
    val Music = icon("M12,3v10.55c-0.59,-0.34 -1.27,-0.55 -2,-0.55 -2.21,0 -4,1.79 -4,4s1.79,4 4,4 4,-1.79 4,-4V7h4V3h-6z")
    val Archive = icon("M20.54,5.23l-1.39,-1.68C18.88,3.21 18.47,3 18,3H6c-0.47,0 -0.88,0.21 -1.16,0.55L3.46,5.23C3.17,5.57 3,6.02 3,6.5V19c0,1.1 0.9,2 2,2h14c1.1,0 2,-0.9 2,-2V6.5c0,-0.48 -0.17,-0.93 -0.46,-1.27zM12,17.5L6.5,12H10v-2h4v2h3.5L12,17.5zM5.12,5l0.81,-1h12l0.94,1H5.12z")
    val Doc = icon("M14,2H6c-1.1,0 -1.99,0.9 -1.99,2L4,20c0,1.1 0.89,2 1.99,2H18c1.1,0 2,-0.9 2,-2V8l-6,-6zM16,18H8v-2h8v2zM16,14H8v-2h8v2zM13,9V3.5L18.5,9H13z")
    val Progress = icon("M13,2.05v3.03c3.39,0.49 6,3.39 6,6.92 0,0.9 -0.18,1.75 -0.48,2.54l2.6,1.53c0.56,-1.24 0.88,-2.62 0.88,-4.07 0,-5.18 -3.95,-9.45 -9,-9.95zM12,19c-3.87,0 -7,-3.13 -7,-7 0,-3.53 2.61,-6.43 6,-6.92V2.05c-5.06,0.5 -9,4.76 -9,9.95 0,5.52 4.47,10 9.99,10 3.31,0 6.24,-1.61 8.06,-4.09l-2.6,-1.53C16.17,17.98 14.21,19 12,19z")
}

val Coral = Color(0xFFF08A8A)
val Amber = Color(0xFFE0A030)

@Composable
fun Orb(icon: ImageVector, size: Dp = 52.dp, halo: Boolean = true) {
    Box(
        Modifier.size(size + if (halo) 16.dp else 0.dp).clip(CircleShape)
            .background(if (halo) Sky.copy(alpha = 0.12f) else Color.Transparent),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(size).clip(CircleShape).background(AirGradient), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(size * 0.46f))
        }
    }
}

@Composable
fun Card(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, tint: Brush? = null, content: @Composable () -> Unit) {
    val c = MaterialTheme.colorScheme
    Box(
        modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(c.surface)
            .then(if (tint != null) Modifier.background(tint) else Modifier)
            .border(1.dp, c.outlineVariant, RoundedCornerShape(24.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(16.dp),
    ) { content() }
}

@Composable
fun AirButton(text: String, modifier: Modifier = Modifier, primary: Boolean = true, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Box(
        modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .then(if (primary) Modifier.background(c.primary) else Modifier)
            .clickable(onClick = onClick).padding(15.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (primary) Color.White else c.onSurfaceVariant, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, textAlign = TextAlign.Center)
    }
}

@Composable
fun Pill(text: String, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Text(
        text, fontSize = 13.sp, color = c.onSurface,
        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(c.outlineVariant).clickable(onClick = onClick).padding(12.dp, 7.dp),
    )
}

/** Großer Titel mit der Wortmarke „GIMBO AIR“ im Verlauf darüber. */
@Composable
fun Header(title: String, action: (@Composable () -> Unit)? = null) {
    val low = isLow()
    Row(Modifier.fillMaxWidth().padding(24.dp, if (low) 10.dp else 22.dp, 18.dp, if (low) 8.dp else 14.dp), verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f)) {
            Text("GIMBO AIR", style = TextStyle(brush = AirGradient, fontSize = 11.sp, letterSpacing = 2.6.sp, fontWeight = FontWeight.Bold))
            Spacer(Modifier.height(2.dp))
            Text(title, fontSize = if (low) 24.sp else 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        action?.invoke()
    }
}

@Composable
fun RoundAction(icon: ImageVector, label: String, busy: Boolean = false, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val angle = if (busy) rememberInfiniteTransition(label = "dreh").animateFloat(0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "dreh").value else 0f
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(if (busy) c.primary.copy(alpha = 0.14f) else c.surface)
            .border(1.dp, if (busy) c.primary else c.outlineVariant, CircleShape).clickable(enabled = !busy, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = if (busy) c.primary else c.onSurface, modifier = Modifier.size(20.dp).rotate(angle)) }
}

@Composable
fun ProgressBar(fraction: Float, track: Color = MaterialTheme.colorScheme.outlineVariant) {
    Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp)).background(track)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(4.dp).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.primary))
    }
}

fun fmtSize(b: Long): String = when {
    b < 1024 -> "$b B"
    b < 1024 * 1024 -> "%.0f KB".format(b / 1024.0)
    b < 1024L * 1024 * 1024 -> "%.1f MB".format(b / 1048576.0)
    else -> "%.2f GB".format(b / 1073741824.0)
}

fun fmtTime(ms: Long): String = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(ms))

/** Verbindung zum PC unter dem Titel. [modifier]: Seitenrand; im Raster des Explorers kommt der vom Raster. */
@Composable
fun StatusCard(pcName: String, s: Status, modifier: Modifier = Modifier.padding(horizontal = 16.dp)) {
    val c = MaterialTheme.colorScheme
    val (title, sub, dot) = when (s.phase) {
        Phase.Syncing -> Triple(if (s.current != null) progressTitle(s) else t("Abgleich läuft", "Syncing"), s.current?.let { "${it.name} · ${(it.done * 100 / maxOf(1, it.total))} %" } ?: pcName, Sky)
        Phase.Searching -> Triple(pcName, t("Suche im WLAN …", "Looking in Wi-Fi …"), Sky)
        Phase.Synced -> if (s.noSpace > 0) Triple(pcName, t("Speicher voll · ${s.noSpace} vom PC warten", "Storage full · ${s.noSpace} from PC waiting"), Coral)
        else if (s.failed > 0) Triple(pcName, t("Verbunden · ${s.failed} nicht übertragen", "Connected · ${s.failed} not transferred"), Coral)
        else Triple(pcName, t("Verbunden · alles aktuell", "Connected · up to date"), Mint)
        Phase.Paused -> Triple(pcName, t("Am PC angehalten", "Paused on the PC"), Amber)
        Phase.NoPcFolder -> Triple(pcName, t("Air-Ordner am PC fehlt", "Air folder on the PC is missing"), Amber)
        Phase.Offline -> Triple(pcName, t("Nicht erreichbar", "Not reachable") + if (s.lastSync > 0) t(" · zuletzt ${fmtTime(s.lastSync)}", " · last ${fmtTime(s.lastSync)}") else "", c.onSurfaceVariant)
        else -> Triple(pcName, t("Gleicht ab, sobald beide im selben WLAN sind", "Syncs once both are in the same Wi-Fi"), c.onSurfaceVariant)
    }
    // Schlanke Zeile unter dem Titel: der Punkt zeigt den Zustand auf einen Blick, die Dateien bekommen den Platz
    Column(modifier.fillMaxWidth().padding(8.dp, 0.dp, 8.dp, 4.dp)) { // Text bündig mit dem Titel (24 dp), Flächen bei 16 dp
        Row {
            Box(Modifier.padding(top = with(LocalDensity.current) { 12.sp.toDp() } - 4.dp).size(8.dp).clip(CircleShape).background(dot))
            Spacer(Modifier.width(8.dp))
            // Passt der Zustand nicht neben den Namen, geht er in die nächste Zeile. Beim Suchen und Übertragen bleibt die Höhe, wie sie war: sonst spränge die Liste darunter
            val busy = s.phase == Phase.Searching || s.phase == Phase.Syncing
            var lines by remember(LocalWindowInfo.current.containerSize, LocalDensity.current) { mutableIntStateOf(0) } // 0: noch nicht gemessen
            val keep = busy && lines > 0
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = c.onSurface)) { append(title) }
                    append("  ·  " + sub.replace(" ·", "\u00A0·").replace(" …", "\u00A0…")) // Punkt und … nie allein am Zeilenanfang
                },
                fontSize = 13.sp, lineHeight = 20.sp, color = c.onSurfaceVariant, minLines = if (keep) lines else 1, maxLines = if (keep) lines else 3,
                onTextLayout = { if (!keep) lines = it.lineCount }, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(vertical = 2.dp),
            )
        }
        s.current?.let {
            Spacer(Modifier.height(6.dp))
            ProgressBar(it.done.toFloat() / maxOf(1, it.total))
        }
    }
}

/** Nur zum Filtern und für das Symbol: abgeglichen wird jedes Format, „Alle“ zeigt auch Unbekanntes. */
enum class Filter(val de: String, val en: String, val ext: Set<String>) {
    All("Alle", "All", emptySet()),
    Photos("Fotos", "Photos", setOf("jpg", "jpeg", "png", "heic", "heif", "webp", "gif", "bmp", "dng", "raw", "avif", "tif", "tiff", "svg")),
    Videos("Videos", "Videos", setOf("mp4", "mov", "mkv", "avi", "webm", "m4v", "3gp", "wmv", "flv", "mpg", "mpeg", "ts", "mts")),
    Music("Musik", "Music", setOf("mp3", "m4a", "aac", "flac", "wav", "ogg", "opus", "wma", "aiff", "alac", "mid", "midi", "amr")),
    Docs("Dokumente", "Documents", setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "odt", "ods", "odp", "md", "csv", "rtf", "epub", "json", "xml", "html", "htm")),
    Archives("Archive", "Archives", setOf("zip", "rar", "7z", "tar", "gz", "tgz", "bz2", "xz", "zst", "iso", "apk", "apks", "xapk", "exe", "msi")),
}

fun kind(f: File) = Filter.entries.drop(1).firstOrNull { f.extension.lowercase() in it.ext }

/** Symbol und Farbe je Art; unbekannte Formate grau mit Datei-Symbol. */
fun Filter?.look(): Pair<ImageVector, Color> = when (this) {
    Filter.Photos -> Ic.Image to Sky
    Filter.Videos -> Ic.Movie to Violet
    Filter.Music -> Ic.Music to Violet
    Filter.Docs -> Ic.Doc to Coral
    Filter.Archives -> Ic.Archive to Sky
    else -> Ic.File to Color(0xFF8A93B0)
}

/** Höchstens drei Vorschaubilder gleichzeitig: sonst dekodiert schnelles Scrollen Dutzende auf einmal und alles ruckelt. */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
private val thumbIo = Dispatchers.IO.limitedParallelism(3)

/** Vorschaubild, geladen für eine Kachel mit [edge] Pixeln Kantenlänge (das Bild selbst kann kleiner sein). */
internal class Preview(val bmp: Bitmap, val edge: Int)

/** Vorschaubilder nach Pfad + Änderungszeit, begrenzt nach Speicher statt Anzahl (der Screenshot-Test füllt ihn vorab). */
internal val thumbs = object : LruCache<String, Preview>((Runtime.getRuntime().maxMemory() / 4).coerceAtMost(128L shl 20).toInt()) {
    override fun sizeOf(key: String, value: Preview) = value.bmp.allocationByteCount
}

/** Kachelgröße in Pixeln, aufgerundet: sonst lädt jede kleine Abweichung neu. Sehr große Kacheln sind begrenzt, das schont den Speicher. */
internal fun thumbEdge(px: Float) = (ceil(px / 64).toInt() * 64).coerceIn(64, 768)

/** Maße, mit denen das Bild ein Quadrat mit [edge] ganz ausfüllt: die kurze Seite zählt, vergrößert wird nie. */
internal fun cover(w: Int, h: Int, edge: Int): Pair<Int, Int> {
    val scale = minOf(1.0, edge.toDouble() / minOf(w, h))
    return (w * scale).roundToInt().coerceAtLeast(1) to (h * scale).roundToInt().coerceAtLeast(1)
}

/** Mittleres Quadrat, höchstens [edge] groß: mehr zeigt die Kachel nicht. */
private fun square(b: Bitmap, edge: Int): Bitmap {
    val side = minOf(edge, b.width, b.height)
    return if (b.width == side && b.height == side) b else ThumbnailUtils.extractThumbnail(b, side, side, ThumbnailUtils.OPTIONS_RECYCLE_INPUT)
}

/** Nicht ThumbnailUtils: das passt das ganze Bild in die Kachel ein (Hochformat wird winzig) und nimmt oft das kleine Bild aus den Exif-Daten. */
@RequiresApi(28)
private fun photoThumb(f: File, edge: Int): Bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(f)) { d, info, _ ->
    val (w, h) = cover(info.size.width, info.size.height, edge)
    val side = minOf(w, h)
    d.setTargetSize(w, h)
    d.crop = Rect((w - side) / 2, (h - side) / 2, (w - side) / 2 + side, (h - side) / 2 + side)
    d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
}

internal fun loadThumb(f: File, edge: Int): Preview? = runCatching {
    when (kind(f)) {
        Filter.Photos -> if (Build.VERSION.SDK_INT >= 28) {
            // Was der Decoder nicht kann (manche Rohbilder), hat vielleicht ein Bild in den Exif-Daten
            runCatching { photoThumb(f, edge) }.getOrElse { if (Build.VERSION.SDK_INT >= 29) ThumbnailUtils.createImageThumbnail(f, Size(edge, edge), null) else null }
        } else {
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.path, o)
            o.inSampleSize = (minOf(o.outWidth, o.outHeight) / edge).coerceAtLeast(1)
            o.inJustDecodeBounds = false
            BitmapFactory.decodeFile(f.path, o)
        }
        // Doppelte Kante, weil das ganze Bild hineinpassen muss: so reicht bis 2:1 auch die kurze Seite
        Filter.Videos -> if (Build.VERSION.SDK_INT >= 29) ThumbnailUtils.createVideoThumbnail(f, Size(edge * 2, edge * 2), null) else null
        else -> null
    }?.let { b -> Preview(square(b, edge).apply { setHasMipMap(true) }, edge) } // Zwischenstufen: bleibt auch verkleinert ruhig
}.getOrNull()?.also { thumbs.put(f.path + f.lastModified(), it) }

/** Videolänge nach Pfad + Änderungszeit, für das ▶-Abzeichen. */
internal val durations = LruCache<String, Long>(200)

private fun videoLength(f: File): Long? = runCatching {
    MediaMetadataRetriever().run {
        try {
            setDataSource(f.path)
            extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
        } finally {
            release()
        }
    }
}.getOrNull()?.also { durations.put(f.path + f.lastModified(), it) }

/** 75 s → „1:15“, über eine Stunde „1:02:03“. */
fun fmtLength(ms: Long): String {
    val s = ms / 1000
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
}

/** [edge] = Kantenlänge in Pixeln, siehe [thumbEdge]; [small] = in der Liste: ohne Abzeichen, statt Namenskarte nur das Symbol. */
@Composable
fun Thumb(f: File, modifier: Modifier, edge: Int, small: Boolean = false) {
    val key = f.path + f.lastModified()
    // Ein kleineres Bild aus dem Zwischenspeicher bleibt stehen, bis das scharfe da ist (nach dem Zoomen)
    val preview by produceState(thumbs.get(key), key, edge) {
        val have = thumbs.get(key)
        value = if (have != null && have.edge >= edge) have else withContext(thumbIo) { loadThumb(f, edge) } ?: have
    }
    val c = MaterialTheme.colorScheme
    val b = preview?.bmp
    val corner = if (small) 12.dp else 18.dp
    if (b != null) {
        Box(modifier.clip(RoundedCornerShape(corner))) {
            Image(b.asImageBitmap(), f.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            if (!small && kind(f) == Filter.Videos) {
                @android.annotation.SuppressLint("ProduceStateDoesNotAssignValue") // Lint erkennt das bedingte „value =“ nicht
                val length by produceState(durations.get(f.path + f.lastModified()), f.path, f.lastModified()) {
                    if (value == null) value = withContext(thumbIo) { videoLength(f) }
                }
                Text(
                    "▶ " + (length?.let(::fmtLength) ?: ""), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White,
                    modifier = Modifier.align(Alignment.BottomStart).padding(6.dp).clip(RoundedCornerShape(99.dp))
                        .background(Color.Black.copy(alpha = 0.55f)).padding(7.dp, 2.dp),
                )
            }
        }
        return
    }
    if (small) {
        val (ic, tint) = kind(f).look()
        Box(modifier.clip(RoundedCornerShape(corner)).background(tint.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
            Icon(ic, null, tint = tint, modifier = Modifier.size(22.dp))
        }
        return
    }
    BoxWithConstraints(modifier.clip(RoundedCornerShape(18.dp)).background(c.surface).border(1.dp, c.outlineVariant, RoundedCornerShape(18.dp))) {
    // Unter dem Symbol nur zeigen, was ganz hinpasst; wird es für den Namen knapp, erst Rand und Symbol verkleinern
    val (name, ending) = with(LocalDensity.current) { 12.sp.toDp() * (16 / 12f) to 10.5.sp.toDp() * (15 / 10.5f) }
    val tight = maxHeight - 60.dp < name && maxHeight - 44.dp >= name
    val room = maxHeight - if (tight) 44.dp else 60.dp
    Column(Modifier.padding(if (tight) 8.dp else 12.dp)) {
        val (ic, tint) = kind(f).look()
        Box(Modifier.size(if (tight) 28.dp else 36.dp).clip(CircleShape).background(tint.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
            Icon(ic, if (room < name) f.name else null, tint = tint, modifier = Modifier.size(if (tight) 16.dp else 19.dp))
        }
        Spacer(Modifier.weight(1f))
        if (room >= name) Text(f.nameWithoutExtension, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (room >= name + ending) Text(f.extension.uppercase(), fontSize = 10.5.sp, lineHeight = 15.sp, letterSpacing = 0.8.sp, color = c.onSurfaceVariant, maxLines = 1)
    }
    }
}

/** Reihenfolge im Explorer; Ordner stehen immer zuerst. Datum und Größe: Neuestes bzw. Größtes oben. */
enum class Sort(val de: String, val en: String) { Name("Name", "Name"), Date("Datum", "Date"), Size("Größe", "Size") }

/** Werte einmal lesen, dann sortieren: ändert der Abgleich eine Datei mitten im Sortieren, bliebe sonst die Reihenfolge widersprüchlich (Absturz). */
private class Key(val f: File, val dir: Boolean, val name: String, val time: Long, val size: Long)

fun sorted(files: Iterable<File>, sort: Sort): List<File> = files
    .map { Key(it, it.isDirectory, it.name.lowercase(), it.lastModified(), if (it.isDirectory) 0 else it.length()) }
    .sortedWith(
        compareBy<Key> { !it.dir }.then(
            when (sort) {
                Sort.Name -> compareBy { it.name }
                Sort.Date -> compareByDescending<Key> { it.time }.thenBy { it.name }
                Sort.Size -> compareByDescending<Key> { it.size }.thenBy { it.name }
            },
        ),
    ).map { it.f }

/** Suche im Ordner samt Unterordnern: Name enthält den Text. Höchstens 300 Treffer, damit es auch bei riesigen Ordnern schnell bleibt. */
fun search(dir: File, query: String, filter: Filter, sort: Sort = Sort.Name, check: () -> Unit = {}): List<File> = dir.walkTopDown()
    .onEnter { it == dir || !(it.name.startsWith(".gimbo") || it.isHidden) }
    .onEach { check() } // [check] bricht ab, sobald weitergetippt wurde
    .filter { it != dir && !it.name.startsWith(".gimbo") && !it.isHidden && it.name.contains(query.trim(), ignoreCase = true) }
    .filter { it.isDirectory || filter == Filter.All || kind(it) == filter }
    .take(300).let { sorted(it.asIterable(), sort) }

/** Zuletzt gezeigte Ordner: zurück in einen großen Ordner ist so sofort da. */
private val listings = LruCache<String, List<File>>(12)

fun entries(dir: File, filter: Filter, sort: Sort = Sort.Name): List<File> =
    (dir.listFiles() ?: emptyArray()).filter { !it.name.startsWith(".gimbo") && !it.isHidden }
        .filter { it.isDirectory || filter == Filter.All || kind(it) == filter }
        .let { sorted(it, sort) }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Explorer(
    root: File, dir: File, filter: Filter, refresh: Any, status: Status, pcName: String,
    onFilter: (Filter) -> Unit, onOpenDir: (File) -> Unit, onOpenFile: (File) -> Unit, onSyncAnyway: () -> Unit,
    selected: Set<File> = emptySet(), onSelect: (File) -> Unit = {}, top: @Composable () -> Unit = {},
    columns: Int = 3, onColumns: (Int) -> Unit = {}, query: String? = null, onQuery: (String?) -> Unit = {},
    sort: Sort = Sort.Name, onSort: (Sort) -> Unit = {},
) {
    val c = MaterialTheme.colorScheme
    // Kleine Ordner sofort laden (auch für den Screenshot-Test), besuchte aus dem Zwischenspeicher, große und Neuladen im Hintergrund
    val key = "${dir.path}|$filter|$sort"
    val first = remember(key) { listings.get(key) ?: if ((dir.list()?.size ?: 0) <= 400) entries(dir, filter, sort) else null } // null: lädt noch
    var level by remember(key) { mutableStateOf(first) } // je Ordner neu: sonst bliebe beim Wechsel zwischen zwei großen der alte Inhalt stehen
    LaunchedEffect(key, refresh) { level = withContext(Dispatchers.IO) { entries(dir, filter, sort).also { listings.put(key, it) } } }
    val found by produceState<List<File>?>(null, dir, filter, refresh, query, sort) {
        value = if (query.isNullOrBlank()) null else {
            delay(250) // erst suchen, wenn kurz nicht getippt wird
            withContext(Dispatchers.IO) { search(dir, query, filter, sort) { ensureActive() } }
        }
    }
    val entries = found ?: level ?: emptyList()
    val cols by rememberUpdatedState(columns)
    // Jeder Ordner beginnt oben, zurück im übergeordneten steht man wieder, wo man war
    val spots = remember { HashMap<String, LazyGridState>() }
    val grid = remember(dir.path) {
        spots.keys.removeAll { it.startsWith(dir.path + "/") }
        spots.getOrPut(dir.path) { LazyGridState() }
    }
    val fab = !isWide() // quer sitzt „+“ in der Seitenleiste
    BoxWithConstraints {
    // Breiter als ein Handy hochkant: mehr Spalten bei gleicher Kachelgröße, die Zoomstufe bleibt; die Liste wird zweispaltig
    val shown = if (columns == 1) (if (maxWidth >= 720.dp) 2 else 1) else maxOf(columns, (columns * maxWidth.value / 392f).roundToInt())
    val edge = thumbEdge(with(LocalDensity.current) { (if (columns == 1) 48.dp else maxWidth / shown).toPx() })
    LazyVerticalGrid(
        GridCells.Fixed(shown), state = grid, contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, if (fab) 96.dp else 24.dp),
        // Zwei Finger zoomen das Raster; ganze Fläche, sonst greift der Fingerzoom nur auf den Kacheln
        modifier = Modifier.fillMaxSize().pointerInput(Unit) {
            awaitEachGesture {
                var zoom = 1f
                do {
                    val e = awaitPointerEvent(PointerEventPass.Initial)
                    if (e.changes.count { it.pressed } >= 2) {
                        zoom *= e.calculateZoom()
                        e.changes.forEach { it.consume() }
                        val next = zoomColumns(cols, zoom)
                        if (next != cols) { onColumns(next); zoom = 1f }
                    }
                } while (e.changes.any { it.pressed })
            }
        },
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                top()
                StatusCard(pcName, status, Modifier)
                if (status.held > 0) {
                    Spacer(Modifier.height(8.dp))
                    Card {
                        Column {
                            Text(t("${status.held} Dateien fehlen auf einmal", "${status.held} files gone at once"), fontWeight = FontWeight.SemiBold, color = c.onSurface)
                            Text(
                                t("So viele Löschungen auf einmal wurden zurückgehalten. Ist der Ordner am PC richtig?", "That many deletions were held back. Is the folder on the PC right?"),
                                fontSize = 13.sp, color = c.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(10.dp))
                            Pill(t("Trotzdem abgleichen", "Sync anyway"), onSyncAnyway)
                        }
                    }
                }
                Row(Modifier.padding(6.dp, 14.dp, 0.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    val parts = generateSequence(dir) { if (it == root) null else it.parentFile }.toList().reversed()
                    // Langer Pfad: einzeilig und seitlich wischbar, steht am Ende, damit der aktuelle Ordner zu sehen ist
                    val path = rememberScrollState()
                    LaunchedEffect(dir, path.maxValue) { path.scrollTo(path.maxValue) }
                    Row(Modifier.weight(1f).horizontalScroll(path), verticalAlignment = Alignment.CenterVertically) {
                    parts.forEachIndexed { i, p ->
                        if (i > 0) Icon(Ic.Chevron, null, tint = c.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        Text(
                            if (p == root) "Air" else p.name, fontSize = 13.sp, maxLines = 1, softWrap = false,
                            color = if (i == parts.lastIndex) c.onSurface else c.onSurfaceVariant,
                            fontWeight = if (i == parts.lastIndex) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.clickable { onOpenDir(p) }.padding(2.dp),
                        )
                    }
                    }
                    Spacer(Modifier.width(8.dp))
                    // Tippen wechselt Name → Datum → Größe
                    Text(
                        "⇅ " + t(sort.de, sort.en), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = c.onSurface,
                        modifier = Modifier.clip(RoundedCornerShape(99.dp)).border(1.dp, c.outlineVariant, RoundedCornerShape(99.dp))
                            .clickable(onClickLabel = t("Sortierung wechseln", "Change sorting")) { onSort(Sort.entries[(sort.ordinal + 1) % Sort.entries.size]) }
                            .padding(10.dp, 6.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    // Größe: − macht die Kacheln kleiner (mehr Spalten), + größer; ganz groß ist eine Liste mit Namen
                    ZoomButton("−", t("Kleiner", "Smaller"), columns < MAX_COLUMNS) { onColumns(columns + 1) }
                    Spacer(Modifier.width(6.dp))
                    ZoomButton("+", t("Größer", "Larger"), columns > MIN_COLUMNS) { onColumns(columns - 1) }
                }
                if (query != null) {
                    val focus = remember { FocusRequester() }
                    LaunchedEffect(Unit) { focus.requestFocus() }
                    OutlinedTextField(
                        query, { onQuery(it) }, singleLine = true, shape = RoundedCornerShape(14.dp),
                        placeholder = { Text(t("In diesem Ordner suchen", "Search this folder")) },
                        leadingIcon = { Icon(Ic.Search, null, tint = c.onSurfaceVariant) },
                        trailingIcon = { IconButton({ onQuery(null) }) { Icon(Ic.Close, t("Suche schließen", "Close search"), tint = c.onSurfaceVariant) } },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary, cursorColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp).focusRequester(focus),
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                    items(Filter.entries) { f ->
                        val on = f == filter
                        val fg = if (on) c.primary else c.onSurface
                        Row(
                            Modifier.clip(RoundedCornerShape(99.dp)).background(if (on) c.primary.copy(alpha = 0.14f) else c.surface)
                                .border(1.dp, if (on) Color.Transparent else c.outlineVariant, RoundedCornerShape(99.dp))
                                .clickable { onFilter(f) }.padding(if (f == Filter.All) 12.dp else 10.dp, 7.dp, 12.dp, 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (f != Filter.All) {
                                Icon(f.look().first, null, tint = fg, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                            }
                            Text(t(f.de, f.en), fontSize = 12.5.sp, color = fg)
                        }
                    }
                }
            }
        }
        if (entries.isEmpty() && !query.isNullOrBlank()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    t("Nichts gefunden", "Nothing found"), fontSize = 14.sp, color = c.onSurfaceVariant, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(24.dp, 40.dp),
                )
            }
        } else if (entries.isEmpty() && level != null) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.fillMaxWidth().padding(24.dp, 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(t("Dein Air-Ordner", "Your Air folder"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = c.onBackground)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        t("Was du hier ablegst, landet am PC, und umgekehrt genauso.", "Files you put here show up on your PC, and the other way round."),
                        fontSize = 14.sp, color = c.onSurfaceVariant, textAlign = TextAlign.Center,
                    )
                }
            }
        }
        items(entries, key = { it.path }) { f ->
            val on = f in selected
            val click = { if (selected.isNotEmpty()) onSelect(f) else if (f.isDirectory) onOpenDir(f) else onOpenFile(f) }
            if (columns == 1) {
                ListRow(f, edge, on, selected.isNotEmpty(), click) { onSelect(f) }
                return@items
            }
            // Lang drücken wählt aus; während einer Auswahl wählt jedes Tippen dazu oder ab
            Box(
                Modifier.aspectRatio(1f).clip(RoundedCornerShape(if (columns >= 5) 12.dp else 18.dp)).combinedClickable(
                    onClick = click,
                    onLongClick = { onSelect(f) },
                ),
            ) {
                if (f.isDirectory) {
                    val small = columns >= 5
                    BoxWithConstraints(Modifier.fillMaxSize().background(Sky.copy(alpha = 0.10f))) {
                        val tiny = maxHeight < (if (small) 34.dp else 58.dp) + with(LocalDensity.current) { 15.sp.toDp() } // sonst wäre der Name unten abgeschnitten
                        Column(Modifier.fillMaxSize().padding(if (tiny) 4.dp else if (small) 7.dp else 12.dp)) {
                            Icon(Ic.Folder, null, tint = Sky, modifier = Modifier.size(if (tiny) 14.dp else if (small) 20.dp else if (columns == 2) 44.dp else 34.dp))
                            Spacer(Modifier.weight(1f))
                            Text(f.name, fontSize = if (small) 10.sp else 12.5.sp, fontWeight = FontWeight.Medium, color = c.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = if (tiny && small) 12.sp else 15.sp)
                        }
                    }
                } else {
                    Thumb(f, Modifier.fillMaxSize(), edge)
                }
                if (on) Box(Modifier.fillMaxSize().background(c.primary.copy(alpha = 0.16f)).border(3.dp, c.primary, RoundedCornerShape(if (columns >= 5) 12.dp else 18.dp)))
                if (selected.isNotEmpty()) {
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(8.dp).size(22.dp).clip(CircleShape)
                            .then(if (on) Modifier.background(c.primary) else Modifier.background(Color.Black.copy(alpha = 0.18f)).border(2.dp, Color.White, CircleShape)),
                        contentAlignment = Alignment.Center,
                    ) { if (on) Icon(Ic.Check, null, tint = Color.White, modifier = Modifier.size(14.dp)) }
                }
            }
        }
    }
    }
}

/** Zeile der Listenansicht (größte Zoomstufe): Vorschau, Name, Größe und Datum. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ListRow(f: File, edge: Int, on: Boolean, selecting: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (on) c.primary.copy(alpha = 0.12f) else c.surface)
            .border(1.dp, if (on) c.primary.copy(alpha = 0.5f) else c.outlineVariant, RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (f.isDirectory) {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(Sky.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                Icon(Ic.Folder, null, tint = Sky, modifier = Modifier.size(24.dp))
            }
        } else Thumb(f, Modifier.size(48.dp), edge, small = true)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(f.name, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val day = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(f.lastModified()))
            Text(if (f.isDirectory) day else "${fmtSize(f.length())} · $day", fontSize = 12.sp, color = c.onSurfaceVariant, maxLines = 1)
        }
        if (selecting) {
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.size(22.dp).clip(CircleShape).then(if (on) Modifier.background(c.primary) else Modifier.border(2.dp, c.outlineVariant, CircleShape)),
                contentAlignment = Alignment.Center,
            ) { if (on) Icon(Ic.Check, null, tint = Color.White, modifier = Modifier.size(14.dp)) }
        }
    }
}

@Composable
fun SelectionHeader(count: Int, onClose: () -> Unit, onAll: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val low = isLow()
    Row(Modifier.fillMaxWidth().padding(18.dp, if (low) 10.dp else 22.dp, 18.dp, if (low) 8.dp else 14.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundAction(Ic.Close, t("Auswahl beenden", "End selection"), onClick = onClose)
        Spacer(Modifier.width(14.dp))
        BasicText(
            t("$count ausgewählt", "$count selected"), Modifier.weight(1f).padding(end = 8.dp), maxLines = 1, softWrap = false,
            style = LocalTextStyle.current.copy(fontWeight = FontWeight.Bold, color = c.onBackground, lineHeight = TextUnit.Unspecified),
            autoSize = TextAutoSize.StepBased(minFontSize = with(LocalDensity.current) { 12.dp.toSp() }, maxFontSize = 24.sp),
        )
        Text(
            t("Alle", "All"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.primary,
            modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(c.primary.copy(alpha = 0.14f)).clickable(onClick = onAll).padding(16.dp, 9.dp),
        )
    }
}

/** Aktionen für die Auswahl, an Stelle der unteren Leiste. */
@Composable
fun SelectionBar(count: Int, onShare: () -> Unit, onCopy: () -> Unit, onMove: () -> Unit, onRename: () -> Unit, onDelete: () -> Unit, vertical: Boolean = false) {
    val c = MaterialTheme.colorScheme
    val tight = vertical && isTight()
    val buttons = @Composable { m: Modifier ->
        for ((ic, label, action) in listOf(
            Triple(Ic.Share, t("Teilen", "Share"), onShare),
            Triple(Ic.Copy, t("Kopieren", "Copy"), onCopy),
            Triple(Ic.Move, t("Verschieben", "Move"), onMove),
            Triple(Ic.Edit, t("Umbenennen", "Rename"), onRename),
            Triple(Ic.Trash, t("Löschen", "Delete"), onDelete),
        )) {
            val enabled = ic != Ic.Edit || count == 1
            Column(
                m.clip(RoundedCornerShape(14.dp)).clickable(enabled = enabled, onClick = action).padding(if (vertical) 8.dp else 2.dp, 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val tint = if (!enabled) c.background.copy(alpha = 0.35f) else if (ic == Ic.Trash) Coral else c.background
                Icon(ic, label, tint = tint, modifier = Modifier.size(22.dp))
                Spacer(Modifier.height(4.dp))
                BarLabel(label, if (enabled) c.background else c.background.copy(alpha = 0.35f), 10.5f)
            }
        }
    }
    if (vertical) Column(
        Modifier.fillMaxHeight().clip(RoundedCornerShape(26.dp, 0.dp, 0.dp, 26.dp)).background(c.onBackground)
            .windowInsetsPadding(Safe.only(WindowInsetsSides.End + WindowInsetsSides.Bottom)).verticalScroll(rememberScrollState()).padding(6.dp, if (tight) 6.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (tight) 2.dp else 14.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally,
    ) { buttons(Modifier) }
    else Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp, 26.dp, 0.dp, 0.dp)).background(c.onBackground)
            .navigationBarsPadding().padding(6.dp, 12.dp, 6.dp, 12.dp),
    ) { buttons(Modifier.weight(1f)) }
}

/** Name eingeben (Umbenennen, neuer Ordner); beim Umbenennen ist der Name ohne Endung vorausgewählt. */
@Composable
fun NameDialog(title: String, initial: String, ok: String, valid: (String) -> Boolean, onOk: (String) -> Unit, onCancel: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val base = if ('.' in initial.drop(1)) initial.substringBeforeLast('.').length else initial.length
    var value by remember { mutableStateOf(TextFieldValue(initial, TextRange(0, base))) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val okay = valid(value.text)
    AlertDialog(
        onDismissRequest = onCancel,
        shape = RoundedCornerShape(28.dp),
        containerColor = c.surface,
        title = { Text(title, fontWeight = FontWeight.SemiBold) },
        text = {
            Column {
                OutlinedTextField(
                    value, { value = it }, singleLine = true, shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary, cursorColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
                if (!okay && value.text.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(t("Dieser Name geht nicht (z. B. wegen \\ / : * ? \" < > |).", "This name won't work (e.g. because of \\ / : * ? \" < > |)."), fontSize = 12.sp, color = Coral)
                }
            }
        },
        confirmButton = { TextButton({ if (okay) onOk(value.text.trim()) }, enabled = okay) { Text(ok, color = if (okay) Violet else c.onSurfaceVariant, fontWeight = FontWeight.SemiBold) } },
        dismissButton = { TextButton(onCancel) { Text(t("Abbrechen", "Cancel"), color = c.onSurface) } },
    )
}

/** Unten aufgehende Auswahl hinter dem „+“: Dateien, ganzer Ordner, neuer Ordner. */
@Composable
fun AddSheet(onFiles: () -> Unit, onFolder: () -> Unit, onNewFolder: () -> Unit, onDismiss: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.38f)).clickable(onClick = onDismiss), contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier.widthIn(max = 560.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp, 28.dp, 0.dp, 0.dp)).background(c.surface)
                .clickable(enabled = false) {}.windowInsetsPadding(Safe.only(WindowInsetsSides.Bottom)).verticalScroll(rememberScrollState()).padding(18.dp, 10.dp, 18.dp, 18.dp),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(38.dp, 4.dp).clip(RoundedCornerShape(4.dp)).background(c.outlineVariant))
            Spacer(Modifier.height(12.dp))
            Text(t("Hinzufügen", "Add"), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = c.onSurface)
            Spacer(Modifier.height(6.dp))
            for ((ic, tint, title, sub, action) in listOf(
                Opt(Ic.File, Sky, t("Dateien vom Handy", "Files from the phone"), t("Eine oder mehrere, aus jeder App", "One or more, from any app"), onFiles),
                Opt(Ic.Folder, Mint, t("Ganzen Ordner vom Handy", "Whole folder from the phone"), t("Mit allen Unterordnern, z. B. ein Kamera-Album", "With all subfolders, e.g. a camera album"), onFolder),
                Opt(Ic.NewFolder, Violet, t("Neuer Ordner", "New folder"), t("Hier im Air-Ordner", "Here in the Air folder"), onNewFolder),
            )) {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = action).padding(4.dp, 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).clip(CircleShape).background(tint.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                        Icon(ic, null, tint = tint, modifier = Modifier.size(21.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.onSurface)
                        Text(sub, fontSize = 12.sp, color = c.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

private data class Opt(val ic: ImageVector, val tint: Color, val title: String, val sub: String, val action: () -> Unit)

@Composable
fun UpdateCard(state: UpdateState, onInstall: () -> Unit) {
    val info = Updater.infoOf(state) ?: return
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(22.dp)).background(c.onBackground).padding(14.dp, 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Ic.Download, null, tint = Sky, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(t("Update ${info.version} ist da", "Update ${info.version} is here"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.background)
            Text(
                when (state) {
                    is UpdateState.Downloading -> t("Lädt … ${(state.progress * 100).toInt()} %", "Downloading … ${(state.progress * 100).toInt()} %")
                    is UpdateState.Installing -> t("Wird installiert …", "Installing …")
                    is UpdateState.Failed -> state.message
                    else -> info.notes.firstOrNull() ?: ""
                },
                fontSize = 12.sp, color = c.background.copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        if (state is UpdateState.Available || state is UpdateState.Failed) {
            Spacer(Modifier.width(10.dp))
            Text(
                t("Installieren", "Install"), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White,
                modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(MaterialTheme.colorScheme.primary).clickable(onClick = onInstall).padding(14.dp, 8.dp),
            )
        }
    }
}

/** Eingebauter Changelog: alle Versionen zugeklappt, Tippen klappt auf. */
@Composable
fun ChangelogCard(entries: List<ChangelogEntry>, initiallyOpen: Set<String> = emptySet(), olderOpen: Boolean = false) {
    val c = MaterialTheme.colorScheme
    var open by remember { mutableStateOf(initiallyOpen) }
    var older by remember { mutableStateOf(olderOpen) }
    Card(Modifier.padding(horizontal = 16.dp)) {
        Column {
            Text(t("Was ist neu", "What's new"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.onSurface)
            Spacer(Modifier.height(4.dp))
            entries.take(if (older) entries.size else 1).forEachIndexed { i, e ->
                val on = e.version in open
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { open = if (on) open - e.version else open + e.version }
                        .padding(start = if (i == 0) 0.dp else 18.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Ic.Chevron, null, tint = if (on) Violet else c.onSurfaceVariant, modifier = Modifier.size(18.dp).rotate(if (on) 90f else 0f))
                    Spacer(Modifier.width(8.dp))
                    Text(e.version, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = c.onSurface)
                    if (!on) {
                        Spacer(Modifier.width(10.dp))
                        Text(e.points.firstOrNull() ?: e.fixes.firstOrNull() ?: "", fontSize = 12.sp, color = c.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (on) Column(Modifier.padding(start = if (i == 0) 26.dp else 44.dp, bottom = 8.dp)) {
                    e.points.forEach { Text("✓  $it", fontSize = 12.5.sp, color = c.onSurface, lineHeight = 17.sp, modifier = Modifier.padding(vertical = 2.dp)) }
                    if (e.fixes.isNotEmpty()) {
                        Text(
                            if (e.fixes.size == 1) t("1 Fehlerbehebung", "1 bug fix") else t("${e.fixes.size} Fehlerbehebungen", "${e.fixes.size} bug fixes"),
                            fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                        )
                        e.fixes.forEach { Text("•  $it", fontSize = 12.sp, color = c.onSurfaceVariant, lineHeight = 16.sp, modifier = Modifier.padding(vertical = 1.dp)) }
                    }
                }
                // Unter der neuesten: alle früheren Versionen hinter einer Zeile, jede für sich aufklappbar
                if (i == 0 && entries.size > 1) Row(
                    Modifier.fillMaxWidth().padding(top = 2.dp).clip(RoundedCornerShape(12.dp)).clickable { older = !older }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Ic.Chevron, null, tint = if (older) Violet else c.onSurfaceVariant, modifier = Modifier.size(18.dp).rotate(if (older) 90f else 0f))
                    Spacer(Modifier.width(8.dp))
                    Text(t("Frühere Versionen", "Earlier versions"), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = c.onSurface)
                    Spacer(Modifier.width(8.dp))
                    Text("${entries.size - 1}", fontSize = 12.sp, color = c.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun HistoryScreen(pcName: String, status: Status, items: List<HistoryItem>, keep: Boolean = true) {
    val c = MaterialTheme.colorScheme
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { StatusCard(pcName, status, Modifier.capped().padding(horizontal = 16.dp)) }
        if (items.isEmpty()) {
            item {
                Text(
                    if (keep) t("Noch nichts übertragen.", "Nothing transferred yet.")
                    else t("Verlauf ist aus. Einschalten unter Einstellungen › Verlauf führen.", "History is off. Turn it on in Settings › Keep history."),
                    color = c.onSurfaceVariant, fontSize = 14.sp,
                    modifier = Modifier.capped().padding(32.dp), textAlign = TextAlign.Center,
                )
            }
        }
        items(items) { h ->
            val (ic, tint, what) = when (h.dir) {
                Dir.Up -> Triple(Ic.Up, Violet, t("zum PC", "to PC"))
                Dir.Down -> Triple(Ic.Down, Mint, t("vom PC", "from PC"))
                Dir.DeleteHere -> Triple(Ic.Trash, Coral, t("am PC gelöscht · im Papierkorb", "deleted on PC · in recycle bin"))
                Dir.DeletePc -> Triple(Ic.Trash, Coral, t("hier gelöscht · am PC im Papierkorb", "deleted here · in PC recycle bin"))
                Dir.Conflict -> Triple(Ic.Swap, Amber, t("auf beiden Seiten geändert · beide behalten, PC-Fassung mit „(PC)“", "changed on both sides · both kept, PC version with “(PC)”"))
            }
            Card(Modifier.capped().padding(horizontal = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(tint.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                        Icon(ic, null, tint = tint, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(h.name, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("$what · ${fmtTime(h.time)}", fontSize = 11.5.sp, color = c.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    folder: File, pcName: String, onFolder: () -> Unit, onSync: () -> Unit, onUnpair: () -> Unit, version: String,
    bin: Pair<Int, Long>, onEmptyBin: () -> Unit, progress: Boolean, onProgress: (Boolean) -> Unit,
    always: Boolean = true, onAlways: (Boolean) -> Unit = {}, permsMissing: Int = 0, onPermissions: () -> Unit = {},
    update: UpdateState = UpdateState.Idle, onUpdate: () -> Unit = {},
    changelog: List<ChangelogEntry> = emptyList(), history: Boolean = true, onHistory: (Boolean) -> Unit = {},
    camera: File? = null, onCamera: () -> Unit = {}, onCameraOff: () -> Unit = {}, cameraSent: Int = 0,
    syncing: Boolean = false, binDays: Int = 30, onBinDays: (Int) -> Unit = {},
) {
    val c = MaterialTheme.colorScheme
    var askEmpty by remember { mutableStateOf(false) }
    @Composable
    fun row(icon: ImageVector, title: String, sub: String, action: String?, onClick: () -> Unit, wideEnd: Boolean = false, end: (@Composable () -> Unit)? = null) = Card(Modifier.padding(horizontal = 16.dp)) {
        val below = if (action != null && end != null) isNarrow(360) else (action != null || wideEnd) && isNarrow(250)
        val controls = @Composable {
            if (action != null) {
                Spacer(Modifier.width(8.dp))
                Pill(action, onClick)
            }
            end?.let {
                Spacer(Modifier.width(8.dp))
                it()
            }
        }
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = Sky, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.onSurface)
                    Text(sub, fontSize = 12.sp, color = c.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (!below) controls()
            }
            if (below) Row(Modifier.align(Alignment.End).padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { controls() }
        }
    }
    @Composable
    fun group(text: String) = Text(text.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, color = c.onSurfaceVariant, modifier = Modifier.padding(24.dp, 8.dp, 24.dp, 0.dp))
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
    Column(Modifier.widthIn(max = 720.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        group(t("Abgleich", "Sync"))
        row(Ic.Folder, t("Ordner", "Folder"), folder.path, t("Ändern", "Change"), onFolder)
        row(Ic.Desktop, "PC", pcName, t("Entkoppeln", "Unpair"), onUnpair)
        row(
            Ic.Image, t("Kamera-Upload", "Camera upload"),
            camera?.let { t("${it.path} · nur zum PC · $cameraSent schon dort", "${it.path} · to the PC only · $cameraSent already there") }
                ?: t("Aus · Fotos und Videos gehen nur zum PC, nichts kommt zurück", "Off · photos and videos go to the PC only, nothing comes back"),
            camera?.let { t("Ändern", "Change") }, onCamera,
        ) { AirSwitch(camera != null) { if (it) onCamera() else onCameraOff() } }
        row(Ic.Refresh, t("Abgleichen", "Sync"), t("Sofort beim WLAN, sonst etwa alle 15 Minuten", "Right away on Wi-Fi, otherwise about every 15 minutes"), if (syncing) t("Läuft …", "Running …") else t("Jetzt", "Now"), { if (!syncing) onSync() })
        row(
            Ic.Trash, t("Papierkorb", "Recycle bin"),
            if (bin.first == 0) t("Leer", "Empty")
            else t("${bin.first} ${if (bin.first == 1) "Datei" else "Dateien"} · ${fmtSize(bin.second)}", "${bin.first} ${if (bin.first == 1) "file" else "files"} · ${fmtSize(bin.second)}"),
            if (bin.first > 0) t("Leeren", "Empty") else null, { askEmpty = true },
        )
        row(
            Ic.Archive, t("Aufbewahren", "Keep"),
            if (binDays == 0) t("Gelöschtes ist nach dem Abgleich sofort endgültig weg", "Deleted files are gone for good right after syncing")
            else t("Gelöschtes bleibt ${daysText(binDays)} im Papierkorb", "Deleted files stay ${daysText(binDays)} in the recycle bin"),
            null, {}, wideEnd = true,
        ) {
            val i = BIN_DAYS.indexOfFirst { it >= binDays }.coerceAtLeast(0)
            Row(verticalAlignment = Alignment.CenterVertically) {
                ZoomButton("−", t("Kürzer", "Shorter"), i > 0) { onBinDays(BIN_DAYS[i - 1]) }
                Text(if (binDays == 0) t("Sofort", "Now") else "$binDays", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.onSurface,
                    textAlign = TextAlign.Center, maxLines = 1, softWrap = false, modifier = Modifier.widthIn(min = 48.dp))
                ZoomButton("+", t("Länger", "Longer"), i < BIN_DAYS.lastIndex) { onBinDays(BIN_DAYS[i + 1]) }
            }
        }
        row(Ic.Progress, t("Fortschritt anzeigen", "Show progress"), t("Als Benachrichtigung, solange die App im Hintergrund ist", "As a notification while the app is in the background"), null, {}) {
            AirSwitch(progress, onProgress)
        }
        row(Ic.Swap, t("Verlauf führen", "Keep history"), t("Liste der Übertragungen; aus löscht sie gleich", "List of transfers; off clears it right away"), null, {}) {
            AirSwitch(history, onHistory)
        }
        group(t("Im Hintergrund", "In the background"))
        row(Ic.Swap, t("Immer verbunden", "Always connected"), t("Änderungen gehen sofort hin und her, auch bei geschlossener App", "Changes go back and forth right away, even with the app closed"), null, {}) {
            AirSwitch(always, onAlways)
        }
        row(
            Ic.Check, t("Berechtigungen", "Permissions"),
            if (permsMissing == 0) t("Alles erlaubt · Dateien, Benachrichtigungen, Akku, Updates", "All allowed · files, notifications, battery, updates")
            else t("$permsMissing fehlen noch · sonst kann Android Gimbo Air ausbremsen", "$permsMissing still missing · otherwise Android may slow Gimbo Air down"),
            t("Öffnen", "Open"), onPermissions,
        )
        group("App")
        row(
            Ic.Download, "Gimbo Air $version",
            when (update) {
                UpdateState.Checking -> t("Sucht nach Updates …", "Checking for updates …")
                UpdateState.UpToDate -> t("Aktuell", "Up to date")
                is UpdateState.Available -> t("Version ${update.info.version} ist da", "Version ${update.info.version} is available")
                is UpdateState.Downloading -> t("Lädt … ${(update.progress * 100).toInt()} %", "Downloading … ${(update.progress * 100).toInt()} %")
                is UpdateState.Installing -> t("Wird installiert …", "Installing …")
                is UpdateState.Failed -> update.message
                UpdateState.Idle -> t("Updates kommen von GitHub", "Updates come from GitHub")
            },
            when (update) {
                is UpdateState.Available -> t("Installieren", "Install")
                is UpdateState.Failed -> if (update.info != null) t("Installieren", "Install") else t("Prüfen", "Check")
                UpdateState.Idle, UpdateState.UpToDate -> t("Prüfen", "Check")
                else -> null
            },
            onUpdate,
        )
        Updater.infoOf(update)?.notes?.takeIf { it.isNotEmpty() }?.let { notes ->
            Card(Modifier.padding(horizontal = 16.dp)) {
                Column {
                    Text(t("Neu in ${Updater.infoOf(update)!!.version}", "New in ${Updater.infoOf(update)!!.version}"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.onSurface)
                    notes.forEach { Text("• $it", fontSize = 12.5.sp, color = c.onSurfaceVariant, lineHeight = 17.sp) }
                }
            }
        }
        if (changelog.isNotEmpty()) ChangelogCard(changelog)
        val uri = LocalUriHandler.current
        Card(Modifier.padding(16.dp, 8.dp, 16.dp, 0.dp)) {
            val below = isNarrow(360)
            val github = @Composable { m: Modifier ->
                Row(
                    m.clip(RoundedCornerShape(99.dp)).border(1.dp, c.outlineVariant, RoundedCornerShape(99.dp))
                        .clickable { runCatching { uri.openUri("https://github.com/Hiarni/Gimbo-Air") } }.padding(12.dp, 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Ic.Code, null, tint = c.onSurface, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("GitHub", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = c.onSurface)
                }
            }
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Orb(Ic.Swap, 44.dp, halo = false)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Gimbo Air $version", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.onSurface)
                        Text(t("Dateien zwischen PC und Handy im eigenen WLAN", "Files between PC and phone over your own Wi-Fi"), fontSize = 12.sp, color = c.onSurfaceVariant)
                    }
                    if (!below) github(Modifier.padding(start = 10.dp))
                }
                if (below) github(Modifier.align(Alignment.End).padding(top = 8.dp))
            }
        }
    }
    }
    if (askEmpty) {
        Confirm(
            t("Papierkorb leeren?", "Empty recycle bin?"),
            t("${bin.first} ${if (bin.first == 1) "Datei wird" else "Dateien werden"} endgültig gelöscht. Das lässt sich nicht rückgängig machen.",
                "${bin.first} ${if (bin.first == 1) "file is" else "files are"} deleted for good. This can't be undone."),
            t("Leeren", "Empty"), onOk = { askEmpty = false; onEmptyBin() }, onCancel = { askEmpty = false },
        )
    }
}

@Composable
fun ZoomButton(sign: String, label: String, enabled: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val fixed = with(LocalDensity.current) { 17.dp.toSp() } // der Kreis wächst nicht mit der Systemschrift, das Zeichen auch nicht
    Box(
        Modifier.size(30.dp).clip(CircleShape).border(1.dp, c.outlineVariant, CircleShape)
            .clickable(enabled = enabled, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(sign, fontSize = fixed, lineHeight = fixed, fontWeight = FontWeight.SemiBold, color = if (enabled) c.onSurface else c.onSurfaceVariant.copy(alpha = 0.4f)) }
}

/** Wählbare Aufbewahrung im Papierkorb in Tagen (0 = sofort). */
val BIN_DAYS = listOf(0, 1, 3, 7, 14, 30, 60, 90, 180, 365)

fun daysText(d: Int) = when (d) {
    1 -> t("1 Tag", "1 day")
    365 -> t("1 Jahr", "1 year")
    else -> t("$d Tage", "$d days")
}

/** 1 = Liste mit Namen, 2–6 = Raster. */
const val MIN_COLUMNS = 1
const val MAX_COLUMNS = 6

/** Neue Spaltenzahl nach einer Zwei-Finger-Geste: ab 30 % auseinander eine Spalte weniger (größer), ab 23 % zusammen eine mehr. */
fun zoomColumns(columns: Int, zoom: Float): Int = when {
    zoom > 1.3f -> (columns - 1).coerceAtLeast(MIN_COLUMNS)
    zoom < 0.77f -> (columns + 1).coerceAtMost(MAX_COLUMNS)
    else -> columns
}

/** Schalter im Air-Verlauf (an) oder als Umriss (aus). */
@Composable
fun AirSwitch(on: Boolean, onChange: (Boolean) -> Unit) {
    val c = MaterialTheme.colorScheme
    Box(
        Modifier.size(48.dp, 28.dp).clip(RoundedCornerShape(99.dp))
            .then(if (on) Modifier.background(c.primary) else Modifier.border(1.5.dp, c.onSurfaceVariant, RoundedCornerShape(99.dp)))
            .clickable { onChange(!on) }.padding(horizontal = if (on) 4.dp else 6.dp),
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
    ) { Box(Modifier.size(if (on) 20.dp else 14.dp).clip(CircleShape).background(if (on) Color.White else c.onSurfaceVariant)) }
}

/** Rückfrage mit roter Bestätigung (Leeren, Löschen). */
@Composable
fun Confirm(title: String, text: String, ok: String, onOk: () -> Unit, onCancel: () -> Unit) {
    val c = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onCancel,
        shape = RoundedCornerShape(28.dp),
        containerColor = c.surface,
        title = { Text(title, fontWeight = FontWeight.SemiBold) },
        text = { Text(text, color = c.onSurfaceVariant) },
        confirmButton = { TextButton(onOk) { Text(ok, color = Coral, fontWeight = FontWeight.SemiBold) } },
        dismissButton = { TextButton(onCancel) { Text(t("Abbrechen", "Cancel"), color = c.onSurface) } },
    )
}

@Composable
fun FolderPicker(
    dir: File, top: File, onOpen: (File) -> Unit, onPick: (File) -> Unit, onCancel: () -> Unit,
    pickLabel: String = t("Diesen Ordner nehmen", "Use this folder"), onNewFolder: (() -> Unit)? = null, hide: File? = null,
) {
    val c = MaterialTheme.colorScheme
    val subs = remember(dir) { (dir.listFiles() ?: emptyArray()).filter { it.isDirectory && !it.name.startsWith(".") && it != hide }.sortedBy { it.name.lowercase() } }
    Column(Modifier.fillMaxSize()) {
        Text(
            dir.path.removePrefix(top.path).ifEmpty { "/" }, fontSize = 13.sp, color = c.onSurfaceVariant,
            modifier = Modifier.padding(20.dp, 4.dp), maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        val wide = isWide()
        Row(Modifier.weight(1f)) {
        LazyColumn(Modifier.weight(1f), remember(dir) { LazyListState() }, contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (dir != top) item { Card(onClick = { onOpen(dir.parentFile!!) }) { Text(".. " + t("nach oben", "up"), color = c.onSurfaceVariant) } }
            items(subs) { f ->
                Card(onClick = { onOpen(f) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Ic.Folder, null, tint = Sky, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(f.name, color = c.onSurface, fontSize = 14.sp)
                    }
                }
            }
            if (onNewFolder != null) item {
                Card(onClick = onNewFolder) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Ic.NewFolder, null, tint = Violet, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(t("Neuer Ordner …", "New folder …"), color = c.onSurface, fontSize = 14.sp)
                    }
                }
            }
        }
        if (wide) Column(Modifier.width(sideWidth()).align(Alignment.Bottom).padding(4.dp, 8.dp, 20.dp, 20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            AirButton(pickLabel) { onPick(dir) }
            AirButton(t("Abbrechen", "Cancel"), primary = false, onClick = onCancel)
        }
        }
        if (!wide) Column(Modifier.padding(20.dp, 8.dp, 20.dp, 20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            AirButton(pickLabel) { onPick(dir) }
            AirButton(t("Abbrechen", "Cancel"), primary = false, onClick = onCancel)
        }
    }
}

@Composable
fun Centered(content: @Composable () -> Unit, buttons: @Composable () -> Unit) {
    if (isWide()) Row(Modifier.fillMaxSize().padding(start = 28.dp, end = 20.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) { content() }
        Spacer(Modifier.width(28.dp))
        Column(Modifier.width(sideWidth()), verticalArrangement = Arrangement.spacedBy(4.dp)) { buttons() }
    }
    else Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
        ) { content() }
        Column(Modifier.padding(20.dp, 0.dp, 20.dp, 26.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { buttons() }
    }
}

@Composable
fun BigText(title: String, sub: String, gap: Dp = 22.dp) {
    val c = MaterialTheme.colorScheme
    Spacer(Modifier.height(gap))
    Text(title, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = c.onBackground, textAlign = TextAlign.Center)
    Spacer(Modifier.height(6.dp))
    Text(sub, fontSize = 14.sp, color = c.onSurfaceVariant, textAlign = TextAlign.Center)
}

/** Eine Erlaubnis für die Einrichtung. [needed]: ohne sie geht gar nichts (Dateizugriff). */
class Grant(val icon: ImageVector, val title: String, val sub: String, val done: Boolean, val needed: Boolean = false, val open: () -> Unit)

/** Einmalige Einrichtung: alle Erlaubnisse an einer Stelle, jede fragt Android nur dieses eine Mal. */
@Composable
fun SetupScreen(grants: List<Grant>, onDone: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val missing = grants.firstOrNull { it.needed && !it.done }
    val wide = isWide()
    val intro = @Composable { m: Modifier ->
        Text(
            t("Einmal erlauben, dann läuft Gimbo Air von selbst. Android fragt jede Erlaubnis nur dieses eine Mal, nichts verlässt dein WLAN.",
                "Allow once and Gimbo Air runs by itself. Android asks for each permission only this one time, nothing leaves your Wi-Fi."),
            fontSize = 14.sp, color = c.onSurfaceVariant, lineHeight = 19.sp, modifier = m,
        )
    }
    val button = @Composable {
        if (missing != null) AirButton(t("${missing.title} erlauben", "Allow ${missing.title.lowercase()}"), onClick = missing.open)
        else AirButton(if (grants.all { it.done }) t("Fertig", "Done") else t("Weiter", "Continue"), onClick = onDone)
    }
    Column(Modifier.capped(WIDE_PAGE).fillMaxHeight()) {
        Header(t("Einrichten", "Setup"))
        if (!wide) intro(Modifier.padding(24.dp, 0.dp, 24.dp, 14.dp))
        Row(Modifier.weight(1f)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = if (wide) 16.dp else 0.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            grants.forEach { g ->
                Card(Modifier.padding(horizontal = 16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(g.icon, null, tint = Sky, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            CardTitle(g.title)
                            Text(g.sub, fontSize = 12.sp, color = c.onSurfaceVariant, lineHeight = 16.sp)
                        }
                        Spacer(Modifier.width(8.dp))
                        if (g.done) {
                            Box(Modifier.size(30.dp).clip(CircleShape).background(Mint.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                                Icon(Ic.Check, t("Erledigt", "Done"), tint = Mint, modifier = Modifier.size(18.dp))
                            }
                        } else Pill(t("Erlauben", "Allow"), g.open)
                    }
                }
            }
        }
        if (wide) Column(Modifier.width(sideWidth()).fillMaxHeight().padding(4.dp, 0.dp, 20.dp, 20.dp)) {
            Box(Modifier.weight(1f).verticalScroll(rememberScrollState())) { intro(Modifier) }
            button()
        }
        }
        if (!wide) Column(Modifier.padding(20.dp, 12.dp, 20.dp, 26.dp)) { button() }
    }
}

sealed interface PairStep {
    data object Start : PairStep
    data object Searching : PairStep
    data class Found(val pcs: List<FoundPc>) : PairStep
    data class Code(val pc: FoundPc, val code: String, val pcAllowed: Boolean?, val userOk: Boolean) : PairStep
    data class Failed(val message: String) : PairStep
}

@Composable
fun PairScreen(step: PairStep, onSearch: () -> Unit, onChoose: (FoundPc) -> Unit, onConfirm: () -> Unit, onCancel: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val orb = if (isLow()) 60.dp else 84.dp
    when (step) {
        PairStep.Start -> Centered({
            Orb(Ic.Desktop, orb)
            BigText(t("Mit dem PC verbinden", "Connect to your PC"), t("Starte Gimbo Air am PC, im selben WLAN wie dieses Handy.", "Start Gimbo Air on your PC, in the same Wi-Fi as this phone."))
        }) { AirButton(t("PC suchen", "Find PC"), onClick = onSearch) }

        PairStep.Searching -> Centered({
            Orb(Ic.Swap, orb)
            BigText(t("Suche im WLAN …", "Looking in Wi-Fi …"), t("Einen Moment.", "One moment."))
        }) {}

        is PairStep.Found -> Centered({
            if (step.pcs.isEmpty()) {
                Orb(Ic.Desktop, orb)
                BigText(
                    t("Kein PC gefunden", "No PC found"),
                    t("Läuft Gimbo Air am PC? Sind beide im selben WLAN? Beim ersten Start fragt Windows, ob Gimbo Air ins Netzwerk darf: „Zulassen“.",
                        "Is Gimbo Air running on the PC? Are both in the same Wi-Fi? On first start Windows asks whether Gimbo Air may use the network: “Allow”."),
                )
            } else {
                Text(t("Gefunden", "Found"), fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = c.onBackground)
                Spacer(Modifier.height(14.dp))
                step.pcs.forEach { pc ->
                    Card(Modifier.padding(vertical = 4.dp), onClick = { onChoose(pc) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Orb(Ic.Desktop, 40.dp, halo = false)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(pc.name, fontWeight = FontWeight.SemiBold, color = c.onSurface)
                                Text(pc.host, fontSize = 12.sp, color = c.onSurfaceVariant)
                            }
                            Icon(Ic.Chevron, null, tint = c.onSurfaceVariant)
                        }
                    }
                }
            }
        }) { AirButton(t("Nochmal suchen", "Search again"), primary = step.pcs.isEmpty(), onClick = onSearch) }

        is PairStep.Code -> Centered({
            // Die Zahl muss man sehen, bevor man zustimmt: ist wenig Platz, steht sie ganz oben
            val first = isCramped()
            // Immer alle Ziffern in einer Zeile: passt sie nicht, wird sie kleiner statt abgeschnitten
            val number = @Composable { m: Modifier ->
                BasicText(
                    step.code, m, maxLines = 1, softWrap = false,
                    style = LocalTextStyle.current.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.15.em, color = c.onBackground, lineHeight = TextUnit.Unspecified),
                    autoSize = TextAutoSize.StepBased(minFontSize = with(LocalDensity.current) { 14.dp.toSp() }, maxFontSize = 40.sp),
                )
            }
            if (first) number(Modifier) else Orb(Ic.Desktop, orb)
            BigText(t("${step.pc.name} gefunden", "Found ${step.pc.name}"), t("Steht am PC dieselbe Zahl?", "Does the PC show the same number?"), if (first) 4.dp else 22.dp)
            if (first) Spacer(Modifier.height(6.dp)) else number(Modifier.padding(top = 18.dp, bottom = 6.dp))
            Text(
                when {
                    step.userOk && step.pcAllowed == null -> t("Bitte am PC „Zulassen“ klicken …", "Click “Allow” on the PC …")
                    step.pcAllowed == true -> t("Am PC zugelassen", "Allowed on the PC")
                    else -> t("Danach erkennen sich beide von selbst, verschlüsselt und nur in deinem WLAN.", "After that they know each other, encrypted and only in your Wi-Fi.")
                },
                fontSize = 12.5.sp, color = c.onSurfaceVariant, textAlign = TextAlign.Center,
            )
        }) {
            if (!step.userOk) AirButton(t("Stimmt, koppeln", "Matches, pair"), onClick = onConfirm)
            AirButton(t("Abbrechen", "Cancel"), primary = false, onClick = onCancel)
        }

        is PairStep.Failed -> Centered({
            Orb(Ic.Desktop, orb)
            BigText(t("Nicht gekoppelt", "Not paired"), step.message)
        }) { AirButton(t("Nochmal suchen", "Search again"), onClick = onSearch) }
    }
}

enum class Tab { Files, History, Settings }

/** Gerüst der Hauptansicht. Hochkant: Leiste unten, „+“ schwebt unten rechts, die Auswahl-Aktionen ersetzen die Leiste.
 *  Quer und Tablet: Seitenleiste links mit „+“, Auswahl-Aktionen rechts neben dem Inhalt; alles weicht Notch und Systemleisten aus.
 *  Verlauf und Einstellungen stehen in einer mittigen Spalte (720 dp), der Titel bündig darüber; Dateien nutzen die volle Breite. */
@Composable
fun MainFrame(
    tab: Tab, onTab: (Tab) -> Unit, onAdd: (() -> Unit)?, header: @Composable () -> Unit,
    selection: (@Composable (vertical: Boolean) -> Unit)?, content: @Composable () -> Unit,
) {
    val wide = isWide()
    val sides = when {
        !wide -> WindowInsetsSides.Horizontal
        selection != null -> WindowInsetsSides.Bottom
        else -> WindowInsetsSides.End + WindowInsetsSides.Bottom
    }
    Row(Modifier.fillMaxSize()) {
        if (wide) SideBar(tab, onTab, onAdd)
        Column(Modifier.weight(1f).windowInsetsPadding(Safe.only(sides))) {
            Box(Modifier.capped(if (tab == Tab.Files) Dp.Infinity else 720.dp)) { header() }
            Box(Modifier.weight(1f)) {
                content()
                if (!wide && onAdd != null) Box(Modifier.align(Alignment.BottomEnd).padding(18.dp)) { AddButton(onAdd) }
            }
            if (!wide) { if (selection != null) selection(false) else BottomBar(tab, onTab) }
        }
        if (wide) selection?.invoke(true)
    }
}

@Composable
fun AddButton(onClick: () -> Unit) = Box(
    Modifier.size(58.dp).clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.primary).clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
) { Icon(Ic.Plus, t("Hinzufügen", "Add"), tint = Color.White, modifier = Modifier.size(28.dp)) }

private val tabs: List<Triple<Tab, ImageVector, String>>
    @Composable get() = listOf(
        Triple(Tab.Files, Ic.Folder, t("Dateien", "Files")),
        Triple(Tab.History, Ic.Swap, t("Verlauf", "History")),
        Triple(Tab.Settings, Ic.Settings, t("Einstellungen", "Settings")),
    )

@Composable
private fun NavItem(on: Boolean, ic: ImageVector, label: String, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(
        Modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(8.dp, 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.clip(RoundedCornerShape(99.dp)).background(if (on) c.primary.copy(alpha = 0.14f) else Color.Transparent).padding(16.dp, 4.dp),
        ) { Icon(ic, label, tint = if (on) c.primary else c.onSurfaceVariant, modifier = Modifier.size(22.dp)) }
        BarLabel(label, if (on) c.primary else c.onSurfaceVariant, 11f)
    }
}

@Composable
fun BottomBar(tab: Tab, onTab: (Tab) -> Unit) = Column {
    val c = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth().height(1.dp).background(c.outlineVariant))
    Row(Modifier.fillMaxWidth().background(c.surface).navigationBarsPadding().padding(8.dp, 10.dp, 8.dp, 12.dp), horizontalArrangement = Arrangement.SpaceAround) {
        for ((tb, ic, label) in tabs) NavItem(tb == tab, ic, label) { onTab(tb) }
    }
}

/** Seitenleiste im Querformat: „+“ oben, die drei Bereiche mittig; der Hintergrund reicht unter die Notch. */
@Composable
fun SideBar(tab: Tab, onTab: (Tab) -> Unit, onAdd: (() -> Unit)?) = Row(Modifier.fillMaxHeight()) {
    val c = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxHeight().background(c.surface).windowInsetsPadding(Safe.only(WindowInsetsSides.Start + WindowInsetsSides.Bottom))
            .width(96.dp).padding(vertical = if (isTight()) 8.dp else 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (onAdd != null) AddButton(onAdd) else Spacer(Modifier.height(58.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(if (isTight()) 4.dp else 10.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
            for ((tb, ic, label) in tabs) NavItem(tb == tab, ic, label) { onTab(tb) }
        }
        if (!isTight()) Spacer(Modifier.height(58.dp))
    }
    Box(Modifier.fillMaxHeight().width(1.dp).background(c.outlineVariant))
}
