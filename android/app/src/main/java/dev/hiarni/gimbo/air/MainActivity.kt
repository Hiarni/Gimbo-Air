package dev.hiarni.gimbo.air

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.webkit.MimeTypeMap
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.IntentCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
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

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        enableEdgeToEdge() // Hell/Dunkel gewechselt: Uhr und Symbole in der Statusleiste wieder lesbar
    }

    override fun onResume() {
        super.onResume()
        resumed.intValue++
        Air.visible = true
        Updater.resumed()
        Notify.cancel(this) // offen: die App zeigt den Fortschritt selbst
        if (Air.pc(this) != null && Air.hasStorage(this)) {
            Background.setup(this)
            AlwaysService.update(this)
            Air.kick() // wartet der Dienst gerade lange, jetzt gleich wieder verbinden
            thread { Air.sync(applicationContext) } // beim Öffnen sofort
            watchPc()
        }
    }

    /** PC-Änderungen beobachten, solange die App offen ist; sonst macht das der Dienst. */
    fun watchPc() {
        if (AlwaysService.enabled(this)) return
        watching = true
        val gen = ++watchGen // nach Pause und Rückkehr nur ein Beobachter, der alte endet mit seiner nächsten Antwort
        thread { Air.watch(applicationContext) { watching && gen == watchGen } }
    }

    override fun onPause() {
        watching = false
        Air.visible = false
        super.onPause()
    }
}

private enum class PickFor { AirFolder, Copy, Move, Import, Camera }

private data class Pick(val mode: PickFor, val dir: File)

@Composable
private fun AirApp(resumed: Int) {
    val ctx = LocalContext.current
    val status by Air.status.collectAsState()
    val history by Air.history.collectAsState()
    // Kopplung und Zugriff bei jedem Zurückkommen und bei jedem Statuswechsel neu lesen
    var pair by remember { mutableStateOf<PairStep>(PairStep.Start) }
    val pc = remember(resumed, status.phase, pair) { Air.pc(ctx) }
    val storage = remember(resumed) { Air.hasStorage(ctx) }
    var tab by rememberSaveable { mutableStateOf(Tab.Files) } // auch, wenn Android die App bei offener Dateiauswahl beendet
    var root by remember(resumed) { mutableStateOf(Air.folder(ctx)) }
    var dir by rememberSaveable(root, stateSaver = Saver<File, String>({ it.path }, { File(it) })) { mutableStateOf(root) }
    var filter by remember { mutableStateOf(Filter.All) }
    var picking by remember { mutableStateOf<Pick?>(null) }
    var selected by remember { mutableStateOf<Set<File>>(emptySet()) }
    var edits by remember { mutableIntStateOf(0) }
    var adding by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<File?>(null) }
    var newFolderIn by remember { mutableStateOf<File?>(null) }
    var askDelete by remember { mutableStateOf(false) }
    var always by remember { mutableStateOf(AlwaysService.enabled(ctx)) }
    val batteryOk = remember(resumed) { AlwaysService.batteryOk(ctx) }
    var pairClient by remember { mutableStateOf<AirClient?>(null) }
    var pairToken by remember { mutableStateOf("") }
    var progress by remember { mutableStateOf(Air.showProgress(ctx)) }
    var columns by remember { mutableIntStateOf(Air.columns(ctx)) }
    var keepHistory by remember { mutableStateOf(Air.keepHistory(ctx)) }
    var binDays by remember { mutableIntStateOf(Air.binDays(ctx)) }
    var refreshing by remember { mutableStateOf(false) }
    // Von Hand abgleichen: Knopf dreht sich bis zum Ende, dann sagt eine Meldung, was dabei herauskam
    val refresh: () -> Unit = {
        if (!refreshing) {
            refreshing = true
            val app = ctx.applicationContext
            thread {
                while (Air.busy) Thread.sleep(150) // läuft schon einer (Beobachter), erst den abwarten: danach frisch nachsehen
                Air.sync(app)
                while (Air.busy) Thread.sleep(150)
                val s = Air.status.value
                val msg = when (s.phase) {
                    Phase.Synced -> {
                        val n = Air.lastChanges
                        when {
                            s.held > 0 -> t("${s.held} Löschungen warten auf deine Bestätigung", "${s.held} deletions wait for your OK")
                            s.noSpace > 0 -> t("${s.noSpace} Dateien warten auf Platz am Handy", "${s.noSpace} files wait for space on the phone")
                            s.failed > 0 -> t("Nicht übertragen: ${s.failedName}${if (s.failed > 1) " und ${s.failed - 1} weitere" else ""}", "Not transferred: ${s.failedName}${if (s.failed > 1) " and ${s.failed - 1} more" else ""}")
                            n > 0 -> t("$n ${if (n == 1) "Änderung" else "Änderungen"} abgeglichen", "$n ${if (n == 1) "change" else "changes"} synced")
                            else -> t("Alles aktuell", "Everything up to date")
                        }
                    }
                    Phase.Paused -> t("Am PC angehalten", "Paused on the PC")
                    Phase.NoPcFolder -> t("Air-Ordner am PC fehlt: Laufwerk anstecken", "Air folder on the PC is missing: connect the drive")
                    Phase.Unpaired -> t("Nicht mehr gekoppelt", "No longer paired")
                    Phase.NoFolder -> t("Kein Dateizugriff", "No file access")
                    else -> t("PC nicht erreichbar", "PC not reachable")
                }
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    refreshing = false
                    Toast.makeText(app, msg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    var camera by remember { mutableStateOf(Air.cameraFolder(ctx)) }
    var cameraSent by remember { mutableIntStateOf(0) }
    LaunchedEffect(camera, status.lastSync, tab) { thread { cameraSent = Air.cameraSent(ctx) } } // kamera.json kann groß sein
    var sort by remember { mutableStateOf(Air.sort(ctx)) }
    var query by remember { mutableStateOf<String?>(null) }
    var bin by remember { mutableStateOf(0 to 0L) }
    LaunchedEffect(resumed, status.lastSync, tab) { thread { bin = Air.store(ctx).binStats() } } // großer Papierkorb: nicht im Hauptthread zählen
    var askClear by remember { mutableStateOf(false) }
    val c = MaterialTheme.colorScheme
    val store = remember(root) { Air.store(ctx.applicationContext) }
    LaunchedEffect(dir, tab) { selected = emptySet() }
    LaunchedEffect(tab) { if (tab != Tab.Files) query = null }
    LaunchedEffect(resumed) { thread { Updater.checkIfDue(ctx.applicationContext) } } // auch beim Zurückkommen: die App bleibt oft tagelang im Speicher

    /** Dateiaktion im Hintergrund, danach neu anzeigen und abgleichen; Fehler als kurze Meldung. [gone] = was danach am alten Ort fehlt: am PC ist das gewollt, auch wenn es viel ist. */
    fun edit(gone: List<File> = emptyList(), block: () -> Unit) {
        val app = ctx.applicationContext
        selected = emptySet()
        thread {
            if (gone.isNotEmpty()) Air.markGone(app, gone)
            val r = runCatching(block)
            if (gone.isNotEmpty()) Air.markGone(app, gone) // ein Abgleich, der gerade lief, hat sie womöglich schon abgehakt
            (ctx as MainActivity).runOnUiThread {
                edits++
                r.exceptionOrNull()?.let { Toast.makeText(ctx, t("Ging nicht: ", "Didn't work: ") + it.message, Toast.LENGTH_LONG).show() }
            }
            Air.sync(app)
        }
    }

    val notifyPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val legacyPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { (ctx as MainActivity).recreate() }
    val prefs = remember { ctx.getSharedPreferences("air", android.content.Context.MODE_PRIVATE) }
    var setupDone by remember { mutableStateOf(prefs.getBoolean("setupDone", false)) }
    var showSetup by remember { mutableStateOf(false) }
    // Bei jedem Zurückkommen neu prüfen: die Erlaubnisse erteilt man auf Seiten des Systems
    val grants = remember(resumed) {
        listOfNotNull(
            Grant(Ic.Folder, t("Dateizugriff", "File access"), t("Für den Air-Ordner, frei wählbar", "For the Air folder, any location"), storage, needed = true) {
                if (Build.VERSION.SDK_INT >= 30) ctx.startActivity(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + ctx.packageName)))
                else legacyPerm.launch(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE))
            },
            Grant(Ic.Progress, t("Benachrichtigungen", "Notifications"), t("Fortschritt im Hintergrund und neue Versionen", "Progress in the background and new versions"),
                NotificationManagerCompat.from(ctx).areNotificationsEnabled()) {
                // Androids eigene Abfrage nur einmal; wer sie abgelehnt hat, landet direkt beim Schalter
                if (Build.VERSION.SDK_INT >= 33 && !prefs.getBoolean("askedNotify", false)) {
                    prefs.edit().putBoolean("askedNotify", true).apply()
                    notifyPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else ctx.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName))
            },
            Grant(Ic.Battery, t("Akku: keine Einschränkungen", "Battery: no restrictions"), t("Sonst beendet Android Gimbo Air im Hintergrund", "Otherwise Android stops Gimbo Air in the background"),
                batteryOk) { AlwaysService.openBattery(ctx) },
            // shortcut: Autostart lässt sich bei Xiaomi nicht abfragen, gilt nach dem ersten Öffnen als erledigt
            if (AlwaysService.xiaomi) Grant(Ic.Power, "Autostart", t("Xiaomi: nach einem Neustart von selbst starten", "Xiaomi: start by itself after a restart"),
                prefs.getBoolean("autostartOpened", false)) {
                prefs.edit().putBoolean("autostartOpened", true).apply()
                AlwaysService.openAutostart(ctx)
            } else null,
            Grant(Ic.Download, t("Updates installieren", "Install updates"), t("Neue Versionen mit einem Tipp", "New versions with one tap"),
                ctx.packageManager.canRequestPackageInstalls()) {
                ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.packageName)))
            },
        )
    }
    val pickFiles = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris: List<Uri> ->
        val target = dir
        thread {
            val failed = uris.count { u -> runCatching { Air.store(ctx).import(target, displayName(ctx, u), ctx.contentResolver.openInputStream(u)!!) }.isFailure }
            (ctx as MainActivity).runOnUiThread {
                edits++ // gleich zeigen, auch wenn der PC gerade nicht da ist
                if (failed > 0) Toast.makeText(ctx, notTaken(failed), Toast.LENGTH_LONG).show()
            }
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
            (ctx as MainActivity).runOnUiThread { ctx.watchPc() }
            pairClient?.let { cl -> thread { runCatching { cl.close() } } }
            pairClient = null
            pair = PairStep.Start
            tab = Tab.Files
        }
    }

    fun choose(found: FoundPc) {
        if (pair !is PairStep.Found) return // Doppeltipp: der erste Versuch läuft schon
        pair = PairStep.Searching
        val token = Air.newToken()
        pairToken = token
        thread {
            fun fail(text: String) { if (pairToken == token) pair = PairStep.Failed(text) } // inzwischen abgebrochen: nichts mehr anzeigen
            val cl = runCatching { AirClient.connect(found.host, found.port, null) }.getOrNull()
            if (cl == null || cl.fingerprint != found.fingerprint) {
                cl?.close()
                fail(t("Der PC antwortet nicht.", "The PC doesn't answer."))
                return@thread
            }
            val nonce = try {
                cl.pairStart(Air.deviceName(ctx), token)
            } catch (e: Exception) { // Netz weg, abgelehnt oder unlesbare Antwort
                cl.close()
                fail(when ((e as? RemoteError)?.code) {
                    "token" -> t("Bitte zuerst Gimbo Air am PC aktualisieren.", "Please update Gimbo Air on the PC first.") // vor 1.5.0
                    "busy" -> t("Am PC läuft gerade ein anderes Koppeln.", "The PC is busy pairing right now.")
                    else -> t("Der PC antwortet nicht.", "The PC doesn't answer.")
                })
                return@thread
            }
            if (pairToken != token) {
                cl.close()
                return@thread
            }
            pairClient = cl
            pair = PairStep.Code(found, pairCode(cl.fingerprint, token, nonce), null, false)
            val ok = runCatching { cl.pairFinish(token) }.isSuccess
            if (pairToken != token) return@thread
            val now = pair as? PairStep.Code ?: return@thread // inzwischen abgebrochen
            if (!ok) {
                cl.close()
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
        pairToken = "" // ein Versuch, der noch läuft, hört auf
        pairClient = null
        pair = PairStep.Start
        thread {
            if (cl != null && wasAllowed) runCatching { cl.hello(token); cl.call(org.json.JSONObject().put("op", "unpair")) } // am PC nicht stehen lassen
            runCatching { cl?.close() }
        }
    }

    BackHandler(enabled = adding || selected.isNotEmpty() || picking != null || query != null || (tab == Tab.Files && dir != root) || tab != Tab.Files) {
        val p = picking
        when {
            adding -> adding = false
            p != null -> picking = if (p.dir == pickTop(p, root)) null else p.copy(dir = p.dir.parentFile ?: p.dir)
            selected.isNotEmpty() -> selected = emptySet()
            query != null -> query = null
            tab != Tab.Files -> tab = Tab.Files
            else -> dir = dir.parentFile ?: root
        }
    }

    // Oben unter die Statusleiste; seitlich (Notch, Navigationsleiste quer) und unten weicht jede Ansicht selbst aus, damit Leisten bis zum Rand reichen
    Box(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        when {
            !storage || showSetup || (!setupDone && grants.any { !it.done }) -> Box(Modifier.windowInsetsPadding(Safe.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))) {
                SetupScreen(grants) {
                    prefs.edit().putBoolean("setupDone", true).apply()
                    setupDone = true
                    showSetup = false
                }
            }

            picking != null -> Column(Modifier.windowInsetsPadding(Safe.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)).capped(WIDE_PAGE).fillMaxHeight()) {
                val p = picking!!
                val n = selected.size
                Header(
                    when (p.mode) {
                        PickFor.AirFolder -> t("Ordner wählen", "Choose folder")
                        PickFor.Copy -> t("Kopieren nach", "Copy to")
                        PickFor.Move -> t("Verschieben nach", "Move to")
                        PickFor.Import -> t("Ordner hinzufügen", "Add folder")
                        PickFor.Camera -> t("Kamera-Ordner wählen", "Choose camera folder")
                    },
                )
                FolderPicker(
                    p.dir, pickTop(p, root), onOpen = { picking = p.copy(dir = it) },
                    pickLabel = when (p.mode) {
                        PickFor.AirFolder, PickFor.Camera -> t("Diesen Ordner nehmen", "Use this folder")
                        PickFor.Copy -> t("$n hierher kopieren", "Copy $n here")
                        PickFor.Move -> t("$n hierher verschieben", "Move $n here")
                        PickFor.Import -> t("Diesen Ordner hinzufügen", "Add this folder")
                    },
                    onNewFolder = if (p.mode == PickFor.Copy || p.mode == PickFor.Move) ({ newFolderIn = p.dir }) else null,
                    hide = if (p.mode == PickFor.Import) root else null,
                    onPick = { target ->
                        val items = selected.toList()
                        val into = dir
                        picking = null
                        when (p.mode) {
                            PickFor.AirFolder -> if (camera?.let { target.startsWith(it) || it.startsWith(target) } == true) {
                                Toast.makeText(ctx, t("Nicht der Kamera-Ordner und nichts darüber: Sonst ginge jedes Foto doppelt.", "Not the camera folder and nothing above it: every photo would go twice."), Toast.LENGTH_LONG).show()
                            } else {
                                Air.setFolder(ctx, target)
                                root = target
                            }
                            PickFor.Copy -> edit { store.copy(items, target) }
                            PickFor.Move -> edit(gone = items) { store.move(items, target) }
                            // Nicht den ganzen Speicher und nichts, worin der Air-Ordner selbst liegt
                            PickFor.Import -> if (target == p.dir && (root.startsWith(target) || target == Environment.getExternalStorageDirectory())) {
                                Toast.makeText(ctx, t("Diesen Ordner nicht: Darin liegt der Air-Ordner.", "Not this folder: the Air folder is inside it."), Toast.LENGTH_LONG).show()
                            } else edit { store.copy(listOf(target), into) }
                            // Läge er im Air-Ordner (oder umgekehrt), kämen die Fotos über den Abgleich zurück
                            PickFor.Camera -> if (target.startsWith(root) || root.startsWith(target)) {
                                Toast.makeText(ctx, t("Nicht im Air-Ordner und nicht darüber: Sonst kämen die Fotos zurück aufs Handy.", "Not inside the Air folder and not above it: photos would come back to the phone."), Toast.LENGTH_LONG).show()
                            } else {
                                Air.setCameraFolder(ctx, target)
                                camera = target
                                thread { Air.sync(ctx.applicationContext) }
                            }
                        }
                    },
                    onCancel = { picking = null },
                )
            }

            pc == null -> Column(Modifier.windowInsetsPadding(Safe.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)).capped(WIDE_PAGE).fillMaxHeight()) {
                Header(t("Verbinden", "Connect"))
                PairScreen(
                    pair, onSearch = ::search, onChoose = ::choose,
                    onConfirm = { (pair as? PairStep.Code)?.copy(userOk = true)?.let { pair = it; finishPairIfReady(it) } },
                    onCancel = ::cancelPair,
                )
            }

            else -> MainFrame(
                tab, onTab = { tab = it }, onAdd = if (tab == Tab.Files && selected.isEmpty()) ({ adding = true }) else null,
                header = {
                    if (tab == Tab.Files && selected.isNotEmpty()) SelectionHeader(selected.size, onClose = { selected = emptySet() }, onAll = {
                        val q = query?.takeIf { it.isNotBlank() }
                        if (q == null) selected = entries(dir, filter, sort).toSet()
                        else thread { selected = search(dir, q, filter, sort).toSet() } // Suche geht durch alle Unterordner
                    })
                    else Header(
                        when (tab) {
                            Tab.Files -> t("Dateien", "Files")
                            Tab.History -> t("Verlauf", "History")
                            Tab.Settings -> t("Einstellungen", "Settings")
                        },
                    ) {
                        if (tab == Tab.History) {
                            if (history.isNotEmpty()) RoundAction(Ic.Trash, t("Verlauf leeren", "Clear history")) { askClear = true }
                        } else {
                            if (tab == Tab.Files && query == null) RoundAction(Ic.Search, t("Suchen", "Search")) { query = "" }
                            RoundAction(Ic.Refresh, t("Jetzt abgleichen", "Sync now"), busy = refreshing, onClick = refresh)
                        }
                    }
                },
                selection = if (tab == Tab.Files && selected.isNotEmpty()) ({ vertical ->
                    SelectionBar(
                        selected.size,
                        onShare = { share(ctx, selected) },
                        onCopy = { picking = Pick(PickFor.Copy, dir) },
                        onMove = { picking = Pick(PickFor.Move, dir) },
                        onRename = { renaming = selected.single() },
                        onDelete = { askDelete = true },
                        vertical = vertical,
                    )
                }) else null,
            ) {
                when (tab) {
                    Tab.Files -> {
                        Explorer(
                            root, dir, filter, refresh = Triple(status.lastSync, history.size, edits), status = status, pcName = pc.name,
                            onFilter = { filter = it }, onOpenDir = { dir = it; query = null }, onOpenFile = { open(ctx, it) },
                            onSyncAnyway = { thread { Air.sync(ctx.applicationContext, allowMassDelete = true) } },
                            selected = selected, onSelect = { f -> selected = if (f in selected) selected - f else selected + f },
                            top = { UpdateCard(Updater.state) { thread { Updater.install(ctx.applicationContext) } } },
                            columns = columns, onColumns = { columns = it; Air.setColumns(ctx, it) },
                            query = query, onQuery = { query = it },
                            sort = sort, onSort = { sort = it; Air.setSort(ctx, it) },
                        )
                    }

                    Tab.History -> HistoryScreen(pc.name, status, history, keepHistory)
                    Tab.Settings -> SettingsScreen(
                        root, pc.name, onFolder = { picking = Pick(PickFor.AirFolder, root.takeIf { it.exists() } ?: Environment.getExternalStorageDirectory()) },
                        onSync = refresh, syncing = refreshing,
                        binDays = binDays, onBinDays = { d -> binDays = d; Air.setBinDays(ctx.applicationContext, d) },
                        onUnpair = {
                            val app = ctx.applicationContext
                            thread {
                                if (!Air.unpair(app)) (ctx as MainActivity).runOnUiThread {
                                    Toast.makeText(app, t("${pc.name} war nicht erreichbar: dort unter Geräte auch entkoppeln.", "${pc.name} wasn't reachable: unpair there under Devices too."), Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        version = BuildConfig.VERSION_NAME,
                        bin = bin, onEmptyBin = { thread { Air.store(ctx.applicationContext).emptyBin() }; bin = 0 to 0L },
                        progress = progress, onProgress = { progress = it; Air.setShowProgress(ctx, it) },
                        history = keepHistory, onHistory = { on -> keepHistory = on; thread { Air.setKeepHistory(ctx.applicationContext, on) } },
                        camera = camera, cameraSent = cameraSent,
                        onCamera = {
                            // Beim ersten Einschalten gleich die Kamera des Handys, später wieder der zuletzt gewählte Ordner; sonst wählen
                            val dcim = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM)
                            val cam = Air.lastCamera(ctx) ?: File(dcim, "Camera")
                            if (camera == null && cam.isDirectory && !cam.startsWith(root) && !root.startsWith(cam)) {
                                Air.setCameraFolder(ctx, cam)
                                camera = cam
                                thread { Air.sync(ctx.applicationContext) }
                            } else picking = Pick(PickFor.Camera, (camera ?: dcim).takeIf { it.isDirectory } ?: Environment.getExternalStorageDirectory())
                        },
                        onCameraOff = { Air.setCameraFolder(ctx, null); camera = null },
                        always = always, onAlways = { always = it; AlwaysService.setEnabled(ctx, it) },
                        permsMissing = grants.count { !it.done }, onPermissions = { showSetup = true },
                        update = Updater.state, changelog = remember { Changelog.load(ctx) },
                        onUpdate = { thread { if (Updater.infoOf(Updater.state) != null) Updater.install(ctx.applicationContext) else Updater.check(ctx.applicationContext) } },
                    )
                }
            }
        }
        if (askClear) {
            Confirm(
                t("Verlauf leeren?", "Clear history?"), t("Nur die Liste wird geleert, deine Dateien bleiben unberührt.", "Only the list is cleared, your files stay untouched."),
                t("Leeren", "Clear"), onOk = { askClear = false; thread { Air.clearHistory(ctx.applicationContext) } }, onCancel = { askClear = false },
            )
        }
        if (askDelete) {
            val n = selected.size
            Confirm(
                t("$n ${if (n == 1) "Element" else "Elemente"} löschen?", "Delete $n ${if (n == 1) "item" else "items"}?"),
                if (binDays == 0) t("Ist hier nach dem Abgleich endgültig weg, am PC landet es im Windows-Papierkorb.", "Is gone for good here after syncing; on the PC it goes to the Windows recycle bin.")
                else t("Landet hier ${daysText(binDays)} im Papierkorb und am PC im Windows-Papierkorb.", "Stays in the recycle bin here for ${daysText(binDays)} and goes to the Windows recycle bin on the PC."),
                t("Löschen", "Delete"), onOk = { askDelete = false; val items = selected.toList(); edit(gone = items) { store.delete(items) } },
                onCancel = { askDelete = false },
            )
        }
        if (adding) AddSheet(
            onFiles = { adding = false; pickFiles.launch("*/*") },
            onFolder = { adding = false; picking = Pick(PickFor.Import, Environment.getExternalStorageDirectory()) },
            onNewFolder = { adding = false; newFolderIn = dir },
            onDismiss = { adding = false },
        )
        renaming?.let { f ->
            NameDialog(
                t("Umbenennen", "Rename"), f.name, t("Umbenennen", "Rename"), valid = { store.validName(it) != null },
                onOk = { name -> renaming = null; edit(gone = listOf(f)) { store.rename(f, name) } }, onCancel = { renaming = null },
            )
        }
        newFolderIn?.let { d ->
            NameDialog(
                t("Neuer Ordner", "New folder"), "", t("Anlegen", "Create"), valid = { store.validName(it) != null },
                onOk = { name ->
                    newFolderIn = null
                    val made = runCatching { store.newFolder(d, name) }.getOrNull()
                    val p = picking
                    if (made != null && p != null) picking = p.copy(dir = made) else edits++ // in der Zielwahl gleich hinein
                },
                onCancel = { newFolderIn = null },
            )
        }
    }
}

/** Obergrenze der Ordnerwahl: der Air-Ordner beim Kopieren und Verschieben, sonst der ganze Speicher. */
private fun pickTop(p: Pick, root: File): File =
    if (p.mode == PickFor.Copy || p.mode == PickFor.Move) root else Environment.getExternalStorageDirectory()

/** Teilen: Ordner geben alle Dateien darin weiter. */
private fun share(ctx: android.content.Context, items: Set<File>) = thread {
    val files = outermost(items).asSequence().flatMap { f -> if (f.isDirectory) f.walkTopDown().onEnter { !it.name.startsWith(".gimbo") }.filter { it.isFile } else sequenceOf(f) }
        .take(MAX_SHARE + 1).toList()
    val main = ctx as MainActivity
    if (files.size > MAX_SHARE) main.runOnUiThread {
        Toast.makeText(ctx, t("Höchstens $MAX_SHARE Dateien auf einmal teilen", "Share at most $MAX_SHARE files at once"), Toast.LENGTH_LONG).show()
    }
    if (files.isEmpty() || files.size > MAX_SHARE) return@thread
    val uris = ArrayList(files.map { FileProvider.getUriForFile(ctx, ctx.packageName + ".files", it) })
    val send = if (uris.size == 1) Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris[0])
    else Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
    val type = files.map { MimeTypeMap.getSingleton().getMimeTypeFromExtension(it.extension.lowercase()) ?: "*/*" }.distinct().singleOrNull() ?: "*/*"
    main.runOnUiThread {
        runCatching { ctx.startActivity(Intent.createChooser(send.setType(type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), null)) }
            .onFailure { Toast.makeText(ctx, t("Teilen ging nicht", "Sharing didn't work"), Toast.LENGTH_LONG).show() }
    }
}

/** Android reicht die Adressen in höchstens 1 MB weiter (jede steht zweimal darin); mehr beendet die App. */
private const val MAX_SHARE = 500

private fun notTaken(n: Int) = t("$n konnte nicht übernommen werden", "$n could not be taken over")

/** Name einer fremden Datei; manche Apps liefern keinen oder einen ohne Endung, dann hilft der Dateityp. */
private fun displayName(ctx: android.content.Context, u: Uri): String {
    val name = runCatching {
        ctx.contentResolver.query(u, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cur ->
            if (cur.moveToFirst()) cur.getString(0) else null
        }
    }.getOrNull() ?: u.lastPathSegment?.substringAfterLast('/')
    return withExtension(name, runCatching { MimeTypeMap.getSingleton().getExtensionFromMimeType(ctx.contentResolver.getType(u)) }.getOrNull())
}

private fun open(ctx: android.content.Context, f: File) {
    val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
    val type = MimeTypeMap.getSingleton().getMimeTypeFromExtension(f.extension.lowercase()) ?: "*/*"
    runCatching {
        ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }.onFailure { Toast.makeText(ctx, t("Keine App zum Öffnen", "No app to open this"), Toast.LENGTH_SHORT).show() }
}

/** „Teilen › Gimbo Air“ aus jeder App: Dateien (oder geteilten Text) in den Air-Ordner legen und abgleichen. Ohne eigene Oberfläche. */
class ShareActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = applicationContext
        val i = intent ?: Intent()
        val (uris, foreign) = sharedUris(i).partition { shareable(it.scheme, it.authority, packageName) }
        val text = i.getStringExtra(Intent.EXTRA_TEXT)?.takeIf { uris.isEmpty() && it.isNotBlank() }
        if (!Air.hasStorage(app) || (uris.isEmpty() && text == null)) {
            val msg = if (!Air.hasStorage(app)) t("Erst Gimbo Air öffnen und einrichten", "Open and set up Gimbo Air first") else t("Nichts zum Übernehmen dabei", "Nothing to take over")
            Toast.makeText(app, msg, Toast.LENGTH_LONG).show()
            finish()
            return
        }
        Toast.makeText(app, t("Geht an den PC …", "Sending to PC …"), Toast.LENGTH_SHORT).show()
        // Große Videos brauchen ein paar Sekunden: so lange unsichtbar und für Finger durchlässig, damit die andere App bedienbar bleibt
        window.addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        window.attributes = window.attributes.apply { alpha = 0f }
        // Erst nach dem Kopieren schließen: das Leserecht für fremde content://-Adressen endet mit finish()
        thread {
            val store = Air.store(app)
            var failed = foreign.size + uris.count { u -> runCatching { store.import(store.root, displayName(app, u), contentResolver.openInputStream(u)!!) }.isFailure }
            if (text != null && runCatching { store.import(store.root, textFileName(i.getStringExtra(Intent.EXTRA_SUBJECT), text, System.currentTimeMillis()), text.byteInputStream()) }.isFailure) failed++
            Air.syncSoon(app)
            runOnUiThread {
                if (failed > 0) Toast.makeText(app, notTaken(failed), Toast.LENGTH_LONG).show()
                finish()
            }
        }
    }

    /** Geteilte Adressen: EXTRA_STREAM (einzeln oder Liste) und ClipData, das manche Apps nur befüllen. */
    private fun sharedUris(i: Intent): List<Uri> {
        val extra = when (i.action) {
            Intent.ACTION_SEND -> listOfNotNull(IntentCompat.getParcelableExtra(i, Intent.EXTRA_STREAM, Uri::class.java))
            Intent.ACTION_SEND_MULTIPLE -> IntentCompat.getParcelableArrayListExtra(i, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
            else -> emptyList()
        }
        // Geteilter Link mit Vorschaubild: das Bild gehört nur zur Anzeige, gemeint ist der Text
        if (extra.isEmpty() && i.type?.startsWith("text/") == true && !i.getStringExtra(Intent.EXTRA_TEXT).isNullOrBlank()) return emptyList()
        val clip = i.clipData?.let { c -> (0 until c.itemCount).mapNotNull { c.getItemAt(it).uri } }.orEmpty()
        return (extra + clip).distinct()
    }
}
