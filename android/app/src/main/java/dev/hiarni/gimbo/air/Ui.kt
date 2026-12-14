package dev.hiarni.gimbo.air

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.ThumbnailUtils
import android.os.Build
import android.util.LruCache
import android.util.Size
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.Locale

// Eigenes Design „Air“ (nicht Gimbo-Stil): ruhige Flächen, der Verlauf Himmelblau -> Violett -> Minze ist der einzige Akzent.

val Sky = Color(0xFF4F8CFF)
val Violet = Color(0xFF7B6CFF)
val Mint = Color(0xFF3DDCB4)
val AirGradient = Brush.linearGradient(listOf(Sky, Violet, Mint))

private val Light = lightColorScheme(
    primary = Sky, background = Color(0xFFF4F7FD), surface = Color.White, onPrimary = Color.White,
    onBackground = Color(0xFF0E1630), onSurface = Color(0xFF0E1630), onSurfaceVariant = Color(0xFF5B6585),
    outlineVariant = Color(0xFFE6EAF5), error = Color(0xFFD64545),
)
private val Dark = darkColorScheme(
    primary = Color(0xFF7FB0FF), background = Color(0xFF0B1022), surface = Color(0xFF151B30), onPrimary = Color.White,
    onBackground = Color(0xFFEEF2FF), onSurface = Color(0xFFEEF2FF), onSurfaceVariant = Color(0xFF98A2C3),
    outlineVariant = Color(0xFF232B45), error = Color(0xFFF08A8A),
)

@Composable
fun AirTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)

/** Deutsch bei deutscher Systemsprache, sonst Englisch (wie am PC). */
fun t(de: String, en: String) = if (Locale.getDefault().language == "de") de else en

// ---------------------------------------------------------------- Symbole (Material-Pfade, 24 × 24)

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
    val Chevron = icon("M10,6L8.59,7.41 13.17,12l-4.58,4.59L10,18l6,-6z")
    val Check = icon("M9,16.17L4.83,12l-1.42,1.41L9,19 21,7l-1.41,-1.41z")
    val Music = icon("M12,3v10.55c-0.59,-0.34 -1.27,-0.55 -2,-0.55 -2.21,0 -4,1.79 -4,4s1.79,4 4,4 4,-1.79 4,-4V7h4V3h-6z")
    val Archive = icon("M20.54,5.23l-1.39,-1.68C18.88,3.21 18.47,3 18,3H6c-0.47,0 -0.88,0.21 -1.16,0.55L3.46,5.23C3.17,5.57 3,6.02 3,6.5V19c0,1.1 0.9,2 2,2h14c1.1,0 2,-0.9 2,-2V6.5c0,-0.48 -0.17,-0.93 -0.46,-1.27zM12,17.5L6.5,12H10v-2h4v2h3.5L12,17.5zM5.12,5l0.81,-1h12l0.94,1H5.12z")
    val Doc = icon("M14,2H6c-1.1,0 -1.99,0.9 -1.99,2L4,20c0,1.1 0.89,2 1.99,2H18c1.1,0 2,-0.9 2,-2V8l-6,-6zM16,18H8v-2h8v2zM16,14H8v-2h8v2zM13,9V3.5L18.5,9H13z")
    val Progress = icon("M13,2.05v3.03c3.39,0.49 6,3.39 6,6.92 0,0.9 -0.18,1.75 -0.48,2.54l2.6,1.53c0.56,-1.24 0.88,-2.62 0.88,-4.07 0,-5.18 -3.95,-9.45 -9,-9.95zM12,19c-3.87,0 -7,-3.13 -7,-7 0,-3.53 2.61,-6.43 6,-6.92V2.05c-5.06,0.5 -9,4.76 -9,9.95 0,5.52 4.47,10 9.99,10 3.31,0 6.24,-1.61 8.06,-4.09l-2.6,-1.53C16.17,17.98 14.21,19 12,19z")
}

val Coral = Color(0xFFF08A8A)

// ---------------------------------------------------------------- Bausteine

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
            .then(if (primary) Modifier.background(AirGradient) else Modifier)
            .clickable(onClick = onClick).padding(15.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (primary) Color.White else c.onSurfaceVariant, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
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
    Row(Modifier.fillMaxWidth().padding(24.dp, 22.dp, 18.dp, 14.dp), verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f)) {
            Text("GIMBO AIR", style = TextStyle(brush = AirGradient, fontSize = 11.sp, letterSpacing = 2.6.sp, fontWeight = FontWeight.Bold))
            Spacer(Modifier.height(2.dp))
            Text(title, fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        action?.invoke()
    }
}

@Composable
fun RoundAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(c.surface).border(1.dp, c.outlineVariant, CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = c.onSurface, modifier = Modifier.size(20.dp)) }
}

@Composable
fun ProgressBar(fraction: Float, track: Color = MaterialTheme.colorScheme.outlineVariant) {
    Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp)).background(track)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(4.dp).clip(RoundedCornerShape(4.dp)).background(AirGradient))
    }
}

fun fmtSize(b: Long): String = when {
    b < 1024 -> "$b B"
    b < 1024 * 1024 -> "%.0f KB".format(b / 1024.0)
    b < 1024L * 1024 * 1024 -> "%.1f MB".format(b / 1048576.0)
    else -> "%.2f GB".format(b / 1073741824.0)
}

fun fmtTime(ms: Long): String = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(ms))

// ---------------------------------------------------------------- Statuskarte

/** [modifier]: Seitenrand; im Raster des Explorers kommt der vom Raster. */
@Composable
fun StatusCard(pcName: String, s: Status, modifier: Modifier = Modifier.padding(horizontal = 16.dp)) {
    val c = MaterialTheme.colorScheme
    val (title, sub, dot) = when (s.phase) {
        Phase.Syncing -> Triple(if (s.current != null) progressTitle(s) else t("Abgleich läuft", "Syncing"), s.current?.let { "${it.name} · ${(it.done * 100 / maxOf(1, it.total))} %" } ?: pcName, Sky)
        Phase.Searching -> Triple(pcName, t("Suche im WLAN …", "Looking in Wi-Fi …"), Sky)
        Phase.Synced -> Triple(pcName, t("Verbunden · alles aktuell", "Connected · up to date"), Mint)
        Phase.Paused -> Triple(pcName, t("Am PC angehalten", "Paused on the PC"), Color(0xFFE0A030))
        Phase.Offline -> Triple(pcName, t("Nicht erreichbar", "Not reachable") + if (s.lastSync > 0) t(" · zuletzt ${fmtTime(s.lastSync)}", " · last ${fmtTime(s.lastSync)}") else "", c.onSurfaceVariant)
        else -> Triple(pcName, t("Gleicht ab, sobald beide im selben WLAN sind", "Syncs once both are in the same Wi-Fi"), c.onSurfaceVariant)
    }
    Card(modifier, tint = Brush.linearGradient(listOf(Sky.copy(alpha = 0.10f), Violet.copy(alpha = 0.06f), Mint.copy(alpha = 0.10f)))) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Orb(if (s.phase == Phase.Syncing) Ic.Swap else Ic.Desktop)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(dot))
                        Spacer(Modifier.width(6.dp))
                        Text(sub, fontSize = 12.5.sp, color = c.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            s.current?.let {
                Spacer(Modifier.height(10.dp))
                ProgressBar(it.done.toFloat() / maxOf(1, it.total))
            }
        }
    }
}

// ---------------------------------------------------------------- Explorer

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

/** Vorschaubilder nach Pfad + Änderungszeit (der Screenshot-Test füllt ihn vorab). */
internal val thumbs = LruCache<String, Bitmap>(120)

private fun loadThumb(f: File): Bitmap? = runCatching {
    val k = kind(f)
    when {
        Build.VERSION.SDK_INT >= 29 && k == Filter.Photos -> ThumbnailUtils.createImageThumbnail(f, Size(320, 320), null)
        Build.VERSION.SDK_INT >= 29 && k == Filter.Videos -> ThumbnailUtils.createVideoThumbnail(f, Size(320, 320), null)
        k == Filter.Photos -> BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = 8 })
        else -> null
    }
}.getOrNull()?.also { thumbs.put(f.path + f.lastModified(), it) }

@Composable
fun Thumb(f: File, modifier: Modifier) {
    val bmp by produceState(thumbs.get(f.path + f.lastModified()), f.path, f.lastModified()) {
        if (value == null) value = withContext(Dispatchers.IO) { loadThumb(f) }
    }
    val c = MaterialTheme.colorScheme
    val b = bmp
    if (b != null) {
        Image(b.asImageBitmap(), f.name, contentScale = ContentScale.Crop, modifier = modifier.clip(RoundedCornerShape(18.dp)))
        return
    }
    Column(
        modifier.clip(RoundedCornerShape(18.dp)).background(c.surface).border(1.dp, c.outlineVariant, RoundedCornerShape(18.dp)).padding(12.dp),
    ) {
        val (ic, tint) = kind(f).look()
        Box(Modifier.size(36.dp).clip(CircleShape).background(tint.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
            Icon(ic, null, tint = tint, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.weight(1f))
        Text(f.nameWithoutExtension, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(f.extension.uppercase(), fontSize = 10.5.sp, letterSpacing = 0.8.sp, color = c.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
fun Explorer(
    root: File, dir: File, filter: Filter, refresh: Any, status: Status, pcName: String,
    onFilter: (Filter) -> Unit, onOpenDir: (File) -> Unit, onOpenFile: (File) -> Unit, onSyncAnyway: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    // Eine Ordnerebene lesen geht schnell genug für den Hauptthread (und der Screenshot-Test sieht sie so)
    val entries = remember(dir, filter, refresh) {
        (dir.listFiles() ?: emptyArray()).filter { !it.name.startsWith(".gimbo") && !it.isHidden }
            .filter { it.isDirectory || filter == Filter.All || kind(it) == filter }
            .sortedWith(compareBy<File>({ !it.isDirectory }, { it.name.lowercase() }))
    }
    LazyVerticalGrid(
        GridCells.Fixed(3), contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 96.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(span = { GridItemSpan(3) }) {
            Column {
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
                Row(Modifier.padding(4.dp, 14.dp, 0.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    val parts = generateSequence(dir) { if (it == root) null else it.parentFile }.toList().reversed()
                    parts.forEachIndexed { i, p ->
                        if (i > 0) Icon(Ic.Chevron, null, tint = c.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        Text(
                            if (p == root) "Air" else p.name, fontSize = 13.sp,
                            color = if (i == parts.lastIndex) c.onSurface else c.onSurfaceVariant,
                            fontWeight = if (i == parts.lastIndex) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.clickable { onOpenDir(p) }.padding(2.dp),
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                    items(Filter.entries) { f ->
                        val on = f == filter
                        val fg = if (on) c.background else c.onSurface
                        Row(
                            Modifier.clip(RoundedCornerShape(99.dp)).background(if (on) c.onBackground else c.surface)
                                .border(1.dp, if (on) c.onBackground else c.outlineVariant, RoundedCornerShape(99.dp))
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
        if (entries.isEmpty()) {
            item(span = { GridItemSpan(3) }) {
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
            if (f.isDirectory) {
                Column(
                    Modifier.aspectRatio(1f).clip(RoundedCornerShape(18.dp)).background(Sky.copy(alpha = 0.10f))
                        .clickable { onOpenDir(f) }.padding(12.dp),
                ) {
                    Icon(Ic.Folder, null, tint = Sky, modifier = Modifier.size(34.dp))
                    Spacer(Modifier.weight(1f))
                    Text(f.name, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = c.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 15.sp)
                }
            } else {
                Thumb(f, Modifier.aspectRatio(1f).clickable { onOpenFile(f) })
            }
        }
    }
}

// ---------------------------------------------------------------- Verlauf

@Composable
fun HistoryScreen(pcName: String, status: Status, items: List<HistoryItem>) {
    val c = MaterialTheme.colorScheme
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { StatusCard(pcName, status) }
        if (items.isEmpty()) {
            item {
                Text(
                    t("Noch nichts übertragen.", "Nothing transferred yet."), color = c.onSurfaceVariant, fontSize = 14.sp,
                    modifier = Modifier.fillMaxWidth().padding(32.dp), textAlign = TextAlign.Center,
                )
            }
        }
        items(items) { h ->
            val (ic, tint, what) = when (h.dir) {
                Dir.Up -> Triple(Ic.Up, Violet, t("zum PC", "to PC"))
                Dir.Down -> Triple(Ic.Down, Mint, t("vom PC", "from PC"))
                Dir.DeleteHere -> Triple(Ic.Trash, Coral, t("am PC gelöscht · im Papierkorb", "deleted on PC · in recycle bin"))
                Dir.DeletePc -> Triple(Ic.Trash, Coral, t("hier gelöscht · am PC im Papierkorb", "deleted here · in PC recycle bin"))
            }
            Card(Modifier.padding(horizontal = 16.dp)) {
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

// ---------------------------------------------------------------- Einstellungen

@Composable
fun SettingsScreen(
    folder: File, pcName: String, onFolder: () -> Unit, onSync: () -> Unit, onUnpair: () -> Unit, version: String,
    bin: Pair<Int, Long>, onEmptyBin: () -> Unit, progress: Boolean, onProgress: (Boolean) -> Unit,
) {
    val c = MaterialTheme.colorScheme
    var askEmpty by remember { mutableStateOf(false) }
    @Composable
    fun row(icon: ImageVector, title: String, sub: String, action: String?, onClick: () -> Unit, end: (@Composable () -> Unit)? = null) = Card(Modifier.padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Sky, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.onSurface)
                Text(sub, fontSize = 12.sp, color = c.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (action != null) {
                Spacer(Modifier.width(8.dp))
                Pill(action, onClick)
            }
            end?.let {
                Spacer(Modifier.width(8.dp))
                it()
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        row(Ic.Folder, t("Ordner", "Folder"), folder.path, t("Ändern", "Change"), onFolder)
        row(Ic.Desktop, "PC", pcName, t("Entkoppeln", "Unpair"), onUnpair)
        row(Ic.Refresh, t("Abgleichen", "Sync"), t("Sofort beim WLAN, sonst etwa alle 15 Minuten", "Right away on Wi-Fi, otherwise about every 15 minutes"), t("Jetzt", "Now"), onSync)
        row(
            Ic.Trash, t("Papierkorb", "Recycle bin"),
            if (bin.first == 0) t("Leer · Gelöschtes bleibt 30 Tage hier", "Empty · deleted files stay here 30 days")
            else t("${bin.first} ${if (bin.first == 1) "Datei" else "Dateien"} · ${fmtSize(bin.second)} · leert sich nach 30 Tagen selbst", "${bin.first} ${if (bin.first == 1) "file" else "files"} · ${fmtSize(bin.second)} · empties itself after 30 days"),
            if (bin.first > 0) t("Leeren", "Empty") else null, { askEmpty = true },
        )
        row(Ic.Progress, t("Fortschritt anzeigen", "Show progress"), t("Karte in der App, im Hintergrund als Benachrichtigung", "Card in the app, notification in the background"), null, {}) {
            AirSwitch(progress, onProgress)
        }
        Text("Gimbo Air $version", fontSize = 12.sp, color = c.onSurfaceVariant, modifier = Modifier.fillMaxWidth().padding(16.dp), textAlign = TextAlign.Center)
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

/** Schalter im Air-Verlauf (an) oder als Umriss (aus). */
@Composable
fun AirSwitch(on: Boolean, onChange: (Boolean) -> Unit) {
    val c = MaterialTheme.colorScheme
    Box(
        Modifier.size(48.dp, 28.dp).clip(RoundedCornerShape(99.dp))
            .then(if (on) Modifier.background(AirGradient) else Modifier.border(1.5.dp, c.onSurfaceVariant, RoundedCornerShape(99.dp)))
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

/** Schwebende Karte mit dem Fortschritt, solange die App offen ist und übertragen wird. */
@Composable
fun ProgressCard(s: Status, modifier: Modifier = Modifier) {
    val p = s.current ?: return
    val c = MaterialTheme.colorScheme
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.onBackground).padding(14.dp, 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(38.dp).clip(CircleShape).background(c.background.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
            Icon(if (p.dir == Dir.Up) Ic.Up else Ic.Down, null, tint = c.background, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(p.name, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = c.background, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${progressTitle(s)} · ${p.done * 100 / maxOf(1, p.total)} %", fontSize = 11.5.sp, color = c.background.copy(alpha = 0.7f))
            Spacer(Modifier.height(6.dp))
            ProgressBar(p.done.toFloat() / maxOf(1, p.total), track = c.background.copy(alpha = 0.18f))
        }
    }
}

// ---------------------------------------------------------------- Ordner wählen (eigener kleiner Browser)

@Composable
fun FolderPicker(dir: File, top: File, onOpen: (File) -> Unit, onPick: (File) -> Unit, onCancel: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val subs = remember(dir) { (dir.listFiles() ?: emptyArray()).filter { it.isDirectory && !it.name.startsWith(".") }.sortedBy { it.name.lowercase() } }
    Column(Modifier.fillMaxSize()) {
        Text(
            dir.path.removePrefix(top.path).ifEmpty { "/" }, fontSize = 13.sp, color = c.onSurfaceVariant,
            modifier = Modifier.padding(20.dp, 4.dp), maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp, 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
        }
        Column(Modifier.padding(20.dp, 8.dp, 20.dp, 20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            AirButton(t("Diesen Ordner nehmen", "Use this folder")) { onPick(dir) }
            AirButton(t("Abbrechen", "Cancel"), primary = false, onClick = onCancel)
        }
    }
}

// ---------------------------------------------------------------- Einstieg: Zugriff, PC suchen, koppeln

@Composable
fun Centered(content: @Composable () -> Unit, buttons: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 28.dp),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
        ) { content() }
        Column(Modifier.padding(20.dp, 0.dp, 20.dp, 26.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { buttons() }
    }
}

@Composable
fun BigText(title: String, sub: String) {
    val c = MaterialTheme.colorScheme
    Spacer(Modifier.height(22.dp))
    Text(title, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = c.onBackground, textAlign = TextAlign.Center)
    Spacer(Modifier.height(6.dp))
    Text(sub, fontSize = 14.sp, color = c.onSurfaceVariant, textAlign = TextAlign.Center)
}

@Composable
fun PermissionScreen(onGrant: () -> Unit) = Centered({
    Orb(Ic.Folder, 84.dp)
    BigText(
        t("Zugriff auf deine Dateien", "Access to your files"),
        t("Gimbo Air legt Dateien in deinen Air-Ordner und liest sie von dort. Dafür braucht es den Dateizugriff. Nichts verlässt dein WLAN.",
            "Gimbo Air puts files into your Air folder and reads them from there, so it needs file access. Nothing leaves your Wi-Fi."),
    )
}) { AirButton(t("Zugriff erlauben", "Allow access"), onClick = onGrant) }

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
    when (step) {
        PairStep.Start -> Centered({
            Orb(Ic.Desktop, 84.dp)
            BigText(t("Mit dem PC verbinden", "Connect to your PC"), t("Starte Gimbo Air am PC, im selben WLAN wie dieses Handy.", "Start Gimbo Air on your PC, in the same Wi-Fi as this phone."))
        }) { AirButton(t("PC suchen", "Find PC"), onClick = onSearch) }

        PairStep.Searching -> Centered({
            Orb(Ic.Swap, 84.dp)
            BigText(t("Suche im WLAN …", "Looking in Wi-Fi …"), t("Einen Moment.", "One moment."))
        }) {}

        is PairStep.Found -> Centered({
            if (step.pcs.isEmpty()) {
                Orb(Ic.Desktop, 84.dp)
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
            Orb(Ic.Desktop, 84.dp)
            BigText(t("${step.pc.name} gefunden", "Found ${step.pc.name}"), t("Steht am PC dieselbe Zahl?", "Does the PC show the same number?"))
            Text(step.code, fontSize = 40.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 6.sp, color = c.onBackground, modifier = Modifier.padding(top = 18.dp, bottom = 6.dp))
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
            Orb(Ic.Desktop, 84.dp)
            BigText(t("Nicht gekoppelt", "Not paired"), step.message)
        }) { AirButton(t("Nochmal suchen", "Search again"), onClick = onSearch) }
    }
}

// ---------------------------------------------------------------- Untere Leiste

enum class Tab { Files, History, Settings }

@Composable
fun BottomBar(tab: Tab, onTab: (Tab) -> Unit) = Column {
    val c = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth().height(1.dp).background(c.outlineVariant))
    Row(Modifier.fillMaxWidth().background(c.surface).navigationBarsPadding().padding(8.dp, 10.dp, 8.dp, 12.dp), horizontalArrangement = Arrangement.SpaceAround) {
        for ((tb, ic, label) in listOf(
            Triple(Tab.Files, Ic.Folder, t("Dateien", "Files")),
            Triple(Tab.History, Ic.Swap, t("Verlauf", "History")),
            Triple(Tab.Settings, Ic.Settings, t("Einstellungen", "Settings")),
        )) {
            val on = tb == tab
            Column(
                Modifier.clip(RoundedCornerShape(16.dp)).clickable { onTab(tb) }.padding(8.dp, 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.clip(RoundedCornerShape(99.dp)).background(if (on) Sky.copy(alpha = 0.14f) else Color.Transparent).padding(16.dp, 4.dp),
                ) { Icon(ic, label, tint = if (on) Sky else c.onSurfaceVariant, modifier = Modifier.size(22.dp)) }
                Text(label, fontSize = 11.sp, color = if (on) Sky else c.onSurfaceVariant)
            }
        }
    }
}
