package dev.hiarni.gimbo.air

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import java.io.File
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {
    /** Wird bei jedem Zurückkommen erhöht: Zugriff und Kopplung neu prüfen. */
    private val resumed = mutableIntStateOf(0)

    @Volatile
    private var watching = false

    @Volatile
    private var watchGen = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { AirTheme { AirApp(resumed.intValue) } }
    }

    override fun onResume() {
        super.onResume()
        resumed.intValue++
        Air.visible = true
        Notify.cancel(this) // offen: die App zeigt den Fortschritt selbst
        if (Air.pc(this) != null && Air.hasStorage(this)) {
            Background.setup(this)
            watching = true
            thread { Air.sync(applicationContext) } // beim Öffnen sofort, danach PC-Änderungen beobachten
            val gen = ++watchGen // nach Pause und Rückkehr nur ein Beobachter, der alte endet mit seiner nächsten Antwort
            thread { Air.watch(applicationContext) { watching && gen == watchGen } }
        }
    }

    override fun onPause() {
        watching = false
        Air.visible = false
        super.onPause()
    }
}

@Composable
private fun AirApp(resumed: Int) {
    val ctx = LocalContext.current
    val status by Air.status.collectAsState()
    val history by Air.history.collectAsState()
    // Kopplung und Zugriff bei jedem Zurückkommen und bei jedem Statuswechsel neu lesen
    var pair by remember { mutableStateOf<PairStep>(PairStep.Start) }
    val pc = remember(resumed, status.phase, pair) { Air.pc(ctx) }
    val storage = remember(resumed) { Air.hasStorage(ctx) }
    var tab by remember { mutableStateOf(Tab.Files) }
    var root by remember(resumed) { mutableStateOf(Air.folder(ctx)) }
    var dir by remember(root) { mutableStateOf(root) }
    var filter by remember { mutableStateOf(Filter.All) }
    var picking by remember { mutableStateOf<File?>(null) }
    var pairClient by remember { mutableStateOf<AirClient?>(null) }
    var pairToken by remember { mutableStateOf("") }
    var progress by remember { mutableStateOf(Air.showProgress(ctx)) }
    var bin by remember(resumed, status.lastSync, tab) { mutableStateOf(Air.store(ctx).binStats()) }
    var askClear by remember { mutableStateOf(false) }
    val c = MaterialTheme.colorScheme

    // Benachrichtigung für den Fortschritt im Hintergrund: ab Android 13 einmal um Erlaubnis bitten
    val notifyPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(pc != null) {
        val prefs = ctx.getSharedPreferences("air", android.content.Context.MODE_PRIVATE)
        if (pc != null && progress && Build.VERSION.SDK_INT >= 33 && !prefs.getBoolean("askedNotify", false)) {
            prefs.edit().putBoolean("askedNotify", true).apply()
            notifyPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val legacyPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { (ctx as MainActivity).recreate() }
    val pickFiles = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris: List<Uri> ->
        val target = dir
        thread {
            uris.forEach { u -> runCatching { ctx.contentResolver.openInputStream(u)?.let { Air.store(ctx).import(target, displayName(ctx, u), it) } } }
            Air.sync(ctx.applicationContext)
        }
    }

    fun search() {
        pair = PairStep.Searching
        thread { pair = PairStep.Found(runCatching { discover(Air.broadcastTargets(ctx)) }.getOrDefault(emptyList())) }
    }

    fun finishPairIfReady(step: PairStep.Code) {
        if (step.userOk && step.pcAllowed == true) {
            Air.confirmPair(ctx, step.pc, pairToken)
            pairClient?.let { cl -> thread { runCatching { cl.close() } } }
            pairClient = null
            pair = PairStep.Start
            tab = Tab.Files
        }
    }

    fun choose(found: FoundPc) {
        pairToken = Air.newToken()
        thread {
            val cl = runCatching { AirClient.connect(found.host, found.port, null) }.getOrNull()
            if (cl == null || cl.fingerprint != found.fingerprint) {
                cl?.close()
                pair = PairStep.Failed(t("Der PC antwortet nicht.", "The PC doesn't answer."))
                return@thread
            }
            pairClient = cl
            pair = PairStep.Code(found, pairCode(cl.fingerprint, pairToken), null, false)
            val ok = Air.requestPair(ctx, cl, pairToken)
            val now = pair as? PairStep.Code ?: return@thread // inzwischen abgebrochen
            if (!ok) {
                pair = PairStep.Failed(t("Am PC abgelehnt oder keine Antwort.", "Declined on the PC or no answer."))
                return@thread
            }
            val allowed = now.copy(pcAllowed = true)
            pair = allowed
            finishPairIfReady(allowed) // erst setzen, dann abschließen: sonst überschreibt die Zuweisung den Abschluss
        }
    }

    fun cancelPair() {
        val cl = pairClient
        val wasAllowed = (pair as? PairStep.Code)?.pcAllowed == true
        val token = pairToken
        pairClient = null
        pair = PairStep.Start
        thread {
            if (cl != null && wasAllowed) runCatching { cl.hello(token); cl.call(org.json.JSONObject().put("op", "unpair")) } // am PC nicht stehen lassen
            runCatching { cl?.close() }
        }
    }

    BackHandler(enabled = picking != null || (tab == Tab.Files && dir != root) || tab != Tab.Files) {
        when {
            picking != null -> picking = if (picking == Environment.getExternalStorageDirectory()) null else picking!!.parentFile
            tab != Tab.Files -> tab = Tab.Files
            else -> dir = dir.parentFile ?: root
        }
    }

    // Oben unter die Statusleiste; unten reicht die Leiste der Hauptansicht bis unter die Gestenleiste (BottomBar)
    Box(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        when {
            !storage -> Box(Modifier.navigationBarsPadding()) { PermissionScreen {
                if (Build.VERSION.SDK_INT >= 30) {
                    ctx.startActivity(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + ctx.packageName)))
                } else {
                    legacyPerm.launch(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE))
                }
            } }

            picking != null -> Column(Modifier.navigationBarsPadding()) {
                Header(t("Ordner wählen", "Choose folder"))
                FolderPicker(picking!!, Environment.getExternalStorageDirectory(), onOpen = { picking = it }, onPick = {
                    Air.setFolder(ctx, it)
                    root = it
                    picking = null
                }, onCancel = { picking = null })
            }

            pc == null -> Column(Modifier.navigationBarsPadding()) {
                Header(t("Verbinden", "Connect"))
                PairScreen(
                    pair, onSearch = ::search, onChoose = ::choose,
                    onConfirm = { (pair as? PairStep.Code)?.copy(userOk = true)?.let { pair = it; finishPairIfReady(it) } },
                    onCancel = ::cancelPair,
                )
            }

            else -> Column {
                Header(
                    when (tab) {
                        Tab.Files -> t("Dateien", "Files")
                        Tab.History -> t("Verlauf", "History")
                        Tab.Settings -> t("Einstellungen", "Settings")
                    },
                ) {
                    if (tab == Tab.History) {
                        if (history.isNotEmpty()) RoundAction(Ic.Trash, t("Verlauf leeren", "Clear history")) { askClear = true }
                    } else {
                        RoundAction(Ic.Refresh, t("Jetzt abgleichen", "Sync now")) { thread { Air.sync(ctx.applicationContext) } }
                    }
                }
                Box(Modifier.weight(1f)) {
                    when (tab) {
                        Tab.Files -> {
                            Explorer(
                                root, dir, filter, refresh = status.lastSync to history.size, status = status, pcName = pc.name,
                                onFilter = { filter = it }, onOpenDir = { dir = it }, onOpenFile = { open(ctx, it) },
                                onSyncAnyway = { thread { Air.sync(ctx.applicationContext, allowMassDelete = true) } },
                            )
                            Box(
                                Modifier.align(Alignment.BottomEnd).padding(18.dp, 18.dp, 18.dp, if (progress && status.current != null) 94.dp else 18.dp)
                                    .size(58.dp).clip(RoundedCornerShape(20.dp))
                                    .background(AirGradient).clickable { pickFiles.launch("*/*") },
                                contentAlignment = Alignment.Center,
                            ) { Icon(Ic.Plus, t("Dateien hinzufügen", "Add files"), tint = Color.White, modifier = Modifier.size(28.dp)) }
                        }

                        Tab.History -> HistoryScreen(pc.name, status, history)
                        Tab.Settings -> SettingsScreen(
                            root, pc.name, onFolder = { picking = root.takeIf { it.exists() } ?: Environment.getExternalStorageDirectory() },
                            onSync = { thread { Air.sync(ctx.applicationContext) } },
                            onUnpair = { thread { Air.unpair(ctx.applicationContext) } },
                            version = BuildConfig.VERSION_NAME,
                            bin = bin, onEmptyBin = { thread { Air.store(ctx.applicationContext).emptyBin() }; bin = 0 to 0L },
                            progress = progress, onProgress = { progress = it; Air.setShowProgress(ctx, it) },
                        )
                    }
                    if (progress) ProgressCard(status, Modifier.align(Alignment.BottomCenter).padding(14.dp))
                }
                if (askClear) {
                    Confirm(
                        t("Verlauf leeren?", "Clear history?"), t("Nur die Liste wird geleert, deine Dateien bleiben unberührt.", "Only the list is cleared, your files stay untouched."),
                        t("Leeren", "Clear"), onOk = { askClear = false; thread { Air.clearHistory(ctx.applicationContext) } }, onCancel = { askClear = false },
                    )
                }
                BottomBar(tab) { tab = it }
            }
        }
    }
}

private fun displayName(ctx: android.content.Context, u: Uri): String =
    ctx.contentResolver.query(u, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cur ->
        if (cur.moveToFirst()) cur.getString(0) else null
    } ?: u.lastPathSegment?.substringAfterLast('/') ?: "Datei"

private fun open(ctx: android.content.Context, f: File) {
    val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
    val type = MimeTypeMap.getSingleton().getMimeTypeFromExtension(f.extension.lowercase()) ?: "*/*"
    runCatching {
        ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }.onFailure { Toast.makeText(ctx, t("Keine App zum Öffnen", "No app to open this"), Toast.LENGTH_SHORT).show() }
}

/** „Teilen › Gimbo Air“ aus jeder App: Dateien in den Air-Ordner legen und abgleichen. Ohne eigene Oberfläche. */
class ShareActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uris = when (intent?.action) {
            Intent.ACTION_SEND -> listOfNotNull(intent.streamUri())
            Intent.ACTION_SEND_MULTIPLE -> intent.streamUris()
            else -> emptyList()
        }
        val app = applicationContext
        if (uris.isEmpty() || !Air.hasStorage(app)) {
            Toast.makeText(app, t("Erst Gimbo Air öffnen und einrichten", "Open and set up Gimbo Air first"), Toast.LENGTH_LONG).show()
            finish()
            return
        }
        Toast.makeText(app, t("Geht an den PC …", "Sending to PC …"), Toast.LENGTH_SHORT).show()
        thread {
            val store = Air.store(app)
            uris.forEach { u -> runCatching { contentResolver.openInputStream(u)?.let { store.import(store.root, displayName(app, u), it) } } }
            Air.syncSoon(app)
        }
        finish()
    }

    @Suppress("DEPRECATION")
    private fun Intent.streamUri(): Uri? =
        if (Build.VERSION.SDK_INT >= 33) getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java) else getParcelableExtra(Intent.EXTRA_STREAM)

    @Suppress("DEPRECATION")
    private fun Intent.streamUris(): List<Uri> =
        (if (Build.VERSION.SDK_INT >= 33) getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java) else getParcelableArrayListExtra(Intent.EXTRA_STREAM)) ?: emptyList()
}
