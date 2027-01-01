package com.example

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.core.CrashGuard
import com.example.core.configureAppCheck
import com.example.core.safeCopyPlainText
import com.example.reminders.ReminderScheduler
import com.example.scanner.CaptureMode
import com.example.scanner.ExternalShareMode
import com.example.scanner.PdfPageLayoutMode
import com.example.scanner.ThemeMode
import com.example.security.BiometricHelper
import com.example.ui.components.GlobalErrorBoundaryScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.PinMode
import com.example.ui.theme.BelgeTaraTheme
import com.example.viewmodel.ScannerViewModel
import com.example.widget.DocScannerWidgetProvider
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private object ShortcutActions {
    const val QUICK_SCAN = "com.aistudio.belgetara.kmtzqr.ACTION_QUICK_SCAN"
    const val ID_SCAN = "com.aistudio.belgetara.kmtzqr.ACTION_ID_SCAN"
    const val OCR_SCAN = "com.aistudio.belgetara.kmtzqr.ACTION_OCR_SCAN"
    const val OPEN_VAULT = "com.aistudio.belgetara.kmtzqr.ACTION_OPEN_VAULT"
}

private data class PendingExternalShare(
    val uris: List<Uri>,
    val isPdf: Boolean,
    val label: String
)

class MainActivity : FragmentActivity() {
    private val pendingShortcutAction = mutableStateOf<String?>(null)
    private val pendingReminderDocId = mutableStateOf<Long?>(null)
    private val pendingOpenQuickSearch = mutableStateOf(false)
    private val pendingExternalShare = mutableStateOf<PendingExternalShare?>(null)

    private fun extractSharedUris(intent: Intent): List<Uri> {
        val collected = LinkedHashSet<Uri>()
        when (intent.action) {
            Intent.ACTION_SEND -> {
                IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                    ?.let { collected.add(it) }
                intent.data?.let { collected.add(it) }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                    ?.forEach { collected.add(it) }
            }
            Intent.ACTION_VIEW -> {
                intent.data?.let { collected.add(it) }
            }
        }
        intent.clipData?.let { clip ->
            for (i in 0 until clip.itemCount) {
                clip.getItemAt(i)?.uri?.let { collected.add(it) }
            }
        }
        return collected.toList()
    }

    private fun isPdfShare(intent: Intent, uris: List<Uri>): Boolean {
        val mime = intent.type?.lowercase().orEmpty()
        if (mime == "application/pdf" || mime.endsWith("/pdf")) return true
        val resolvedMime = uris.firstOrNull()?.let { uri ->
            runCatching { contentResolver.getType(uri)?.lowercase() }.getOrNull()
        }.orEmpty()
        if (resolvedMime == "application/pdf" || resolvedMime.endsWith("/pdf")) return true
        return uris.any { uri ->
            val path = (uri.lastPathSegment ?: uri.toString()).lowercase()
            path.endsWith(".pdf")
        }
    }

    private fun captureShortcutIntent(intent: Intent?) {
        val action = intent?.action ?: return
        if (action == ReminderScheduler.ACTION_OPEN_REMINDER_DOC) {
            val docId = intent.getLongExtra(ReminderScheduler.EXTRA_DOC_ID, -1L)
            if (docId > 0L) {
                pendingReminderDocId.value = docId
            }
            return
        }
        if (action == DocScannerWidgetProvider.ACTION_OPEN_WIDGET_DOC) {
            val docId = intent.getLongExtra(DocScannerWidgetProvider.EXTRA_DOC_ID, -1L)
            if (docId > 0L) {
                pendingReminderDocId.value = docId
            }
            return
        }
        if (action == DocScannerWidgetProvider.ACTION_OPEN_QUICK_SEARCH) {
            pendingOpenQuickSearch.value = true
            return
        }
        if (action == Intent.ACTION_SEND ||
            action == Intent.ACTION_SEND_MULTIPLE ||
            action == Intent.ACTION_VIEW
        ) {
            val uris = runCatching { extractSharedUris(intent) }.getOrElse { emptyList() }
            if (uris.isNotEmpty()) {
                val pdf = isPdfShare(intent, uris)
                val label = if (pdf) {
                    "PDF dosyası"
                } else if (uris.size == 1) {
                    "1 görsel"
                } else {
                    "${uris.size} görsel"
                }
                pendingExternalShare.value = PendingExternalShare(
                    uris = uris,
                    isPdf = pdf,
                    label = label
                )
            }
            return
        }
        if (action in listOf(
                ShortcutActions.QUICK_SCAN,
                ShortcutActions.ID_SCAN,
                ShortcutActions.OCR_SCAN,
                ShortcutActions.OPEN_VAULT
            )
        ) {
            pendingShortcutAction.value = action
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureShortcutIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        CrashGuard.install(this)

        // Configure Firebase App Check with launch intent before UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)
        captureShortcutIntent(intent)

        enableEdgeToEdge()

        setContent {
            val viewModel: ScannerViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val isAppUnlocked by viewModel.isAppUnlocked.collectAsStateWithLifecycle()
            val isVaultUnlocked by viewModel.isVaultUnlocked.collectAsStateWithLifecycle()
            val pdfImportState by viewModel.pdfImportState.collectAsStateWithLifecycle()
            val searchablePdfState by viewModel.searchablePdfState.collectAsStateWithLifecycle()
            val batchFilterState by viewModel.batchFilterState.collectAsStateWithLifecycle()
            val lastCrashReport by CrashGuard.lastReport.collectAsStateWithLifecycle()
            val activeBoundaryError by CrashGuard.activeBoundaryError.collectAsStateWithLifecycle()
            val context = LocalContext.current
            val clipboard = LocalClipboard.current
            val clipboardScope = rememberCoroutineScope()

            val snackbarHostState = remember { SnackbarHostState() }
            var dismissedCrashTimestamp by rememberSaveable { mutableStateOf(0L) }
            var boundaryRetryNonce by rememberSaveable { mutableIntStateOf(0) }

            LaunchedEffect(Unit) {
                viewModel.toastMessage.collectLatest { msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }

            LaunchedEffect(Unit) {
                viewModel.undoDeleteEvent.collectLatest { event ->
                    val result = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = "Geri Al",
                        withDismissAction = true,
                        duration = SnackbarDuration.Long
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.restoreDocumentsBatch(event.docIds)
                    }
                }
            }

            val darkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            BelgeTaraTheme(darkTheme = darkTheme) {
                val navController = rememberNavController()
                val shortcutAction by pendingShortcutAction
                val reminderDocIdToOpen by pendingReminderDocId
                val openQuickSearchRequested by pendingOpenQuickSearch
                var externalQuickCommandNonce by rememberSaveable { mutableIntStateOf(0) }
                val incomingShare by pendingExternalShare
                var activeSharePrompt by remember { mutableStateOf<PendingExternalShare?>(null) }
                var rememberShareChoice by remember { mutableStateOf(false) }

                val biometricHardwareReady = remember { BiometricHelper.canAuthenticate(this@MainActivity) }
                val biometricUnlockActive = biometricHardwareReady && settings.biometricUnlockEnabled && settings.hasPinSet

                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_STOP -> viewModel.lockAppOnBackground()
                            Lifecycle.Event.ON_START -> viewModel.onAppForegrounded()
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                val openVault: () -> Unit = {
                    val target = when {
                        !settings.hasPinSet -> Routes.PIN_SETUP
                        isVaultUnlocked -> Routes.VAULT
                        else -> Routes.PIN_VAULT
                    }
                    navController.safeNavigate(this@MainActivity, target)
                }

                val isLockedOutByAppLock = settings.appLockEnabled && settings.hasPinSet && !isAppUnlocked

                val executeShareCrop: (PendingExternalShare) -> Unit = { share ->
                    CrashGuard.safeRun(this@MainActivity, "Dış Paylaşım (Kırp)") {
                        if (share.isPdf) {
                            viewModel.importPdfFromUri(share.uris.first()) { docId ->
                                navController.navigate(Routes.detail(docId))
                            }
                        } else {
                            viewModel.startNewScanSession(CaptureMode.BATCH)
                            viewModel.handleGalleryImport(share.uris) {
                                navController.navigate(Routes.CROP)
                            }
                        }
                    }
                }

                val executeShareDirectSave: (PendingExternalShare) -> Unit = { share ->
                    CrashGuard.safeRun(this@MainActivity, "Dış Paylaşım (Kaydet)") {
                        if (share.isPdf) {
                            viewModel.importPdfFromUri(share.uris.first()) { docId ->
                                navController.navigate(Routes.detail(docId))
                            }
                        } else {
                            viewModel.quickSaveSharedImages(share.uris) { docId ->
                                navController.navigate(Routes.detail(docId))
                            }
                        }
                    }
                }

                val executeShareOcr: (PendingExternalShare) -> Unit = { share ->
                    CrashGuard.safeRun(this@MainActivity, "Dış Paylaşım (OCR)") {
                        if (share.isPdf) {
                            viewModel.importPdfFromUri(share.uris.first()) { docId ->
                                navController.navigate(Routes.detail(docId))
                            }
                        } else {
                            viewModel.handleGalleryOcrImport(share.uris.first()) {
                                navController.navigate(Routes.OCR)
                            }
                        }
                    }
                }

                LaunchedEffect(shortcutAction, isLockedOutByAppLock) {
                    val action = shortcutAction ?: return@LaunchedEffect
                    if (!isLockedOutByAppLock) {
                        when (action) {
                            ShortcutActions.QUICK_SCAN -> {
                                viewModel.startNewScanSession(CaptureMode.SINGLE)
                                navController.safeNavigate(this@MainActivity, Routes.CAMERA)
                            }
                            ShortcutActions.ID_SCAN -> {
                                viewModel.startNewScanSession(CaptureMode.ID)
                                navController.safeNavigate(this@MainActivity, Routes.CAMERA)
                            }
                            ShortcutActions.OCR_SCAN -> {
                                viewModel.startNewScanSession(CaptureMode.OCR)
                                navController.safeNavigate(this@MainActivity, Routes.CAMERA)
                            }
                            ShortcutActions.OPEN_VAULT -> openVault()
                        }
                        pendingShortcutAction.value = null
                    }
                }

                LaunchedEffect(reminderDocIdToOpen, isLockedOutByAppLock) {
                    val targetId = reminderDocIdToOpen ?: return@LaunchedEffect
                    if (!isLockedOutByAppLock) {
                        navController.safeNavigate(this@MainActivity, Routes.detail(targetId))
                        pendingReminderDocId.value = null
                    }
                }

                LaunchedEffect(incomingShare, isLockedOutByAppLock, settings.externalShareMode) {
                    val share = incomingShare ?: return@LaunchedEffect
                    if (!isLockedOutByAppLock) {
                        when (settings.externalShareMode) {
                            ExternalShareMode.CROP -> executeShareCrop(share)
                            ExternalShareMode.DIRECT_SAVE -> executeShareDirectSave(share)
                            ExternalShareMode.ASK -> {
                                rememberShareChoice = false
                                activeSharePrompt = share
                            }
                        }
                        pendingExternalShare.value = null
                    }
                }

                var currentTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
                var openPdfSheetForDocId by remember { mutableStateOf<Long?>(null) }
                var openPdfLayoutOverride by remember { mutableStateOf<PdfPageLayoutMode?>(null) }

                LaunchedEffect(openQuickSearchRequested, isLockedOutByAppLock) {
                    if (openQuickSearchRequested && !isLockedOutByAppLock) {
                        currentTab = MainTab.HOME
                        runCatching { navController.popBackStack(Routes.MAIN, inclusive = false) }
                        externalQuickCommandNonce++
                        pendingOpenQuickSearch.value = false
                    }
                }

                LaunchedEffect(currentTab) {
                    if (navController.currentDestination?.route == Routes.MAIN ||
                        navController.currentDestination == null
                    ) {
                        CrashGuard.setActiveScreen("Menü: ${currentTab.label}", Routes.MAIN)
                    }
                }

                DisposableEffect(navController, currentTab) {
                    val listener = NavController.OnDestinationChangedListener { _, destination, _ ->
                        val route = destination.route
                        val label = if (route == Routes.MAIN) {
                            "Menü: ${currentTab.label}"
                        } else {
                            CrashGuard.resolveScreenLabelForRoute(route)
                        }
                        CrashGuard.setActiveScreen(label, route)
                    }
                    navController.addOnDestinationChangedListener(listener)
                    onDispose {
                        navController.removeOnDestinationChangedListener(listener)
                    }
                }

                val currentBoundaryError = activeBoundaryError
                if (currentBoundaryError != null) {
                    GlobalErrorBoundaryScreen(
                        report = currentBoundaryError,
                        onRetry = {
                            boundaryRetryNonce++
                            dismissedCrashTimestamp = currentBoundaryError.timestampMs
                            CrashGuard.dismissBoundaryError(resetLoopGuard = true)
                        },
                        onGoHome = {
                            currentTab = MainTab.HOME
                            runCatching { navController.popBackStack(Routes.MAIN, inclusive = false) }
                            boundaryRetryNonce++
                            dismissedCrashTimestamp = currentBoundaryError.timestampMs
                            CrashGuard.dismissBoundaryError(resetLoopGuard = true)
                        },
                        onCopyReport = {
                            val summary = currentBoundaryError.formattedSummary()
                            clipboardScope.launch {
                                safeCopyPlainText(
                                    context = context,
                                    clipboard = clipboard,
                                    label = "Hata raporu",
                                    text = summary,
                                    source = "Hata Raporu Kopyalama",
                                    onSuccess = {
                                        Toast.makeText(context, "Hata raporu kopyalandı", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        },
                        onClearCacheAndRetry = {
                            val freed = CrashGuard.clearTempCacheSafe(context)
                            viewModel.refreshStorageStats()
                            val msg = if (freed > 0L) {
                                "Geçici önbellek temizlendi, yeniden deneniyor"
                            } else {
                                "Önbellek zaten temiz, yeniden deneniyor"
                            }
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            boundaryRetryNonce++
                            dismissedCrashTimestamp = currentBoundaryError.timestampMs
                            CrashGuard.dismissBoundaryError(resetLoopGuard = true)
                        }
                    )
                } else if (isLockedOutByAppLock) {
                    PinLockScreen(
                        mode = PinMode.UNLOCK_APP,
                        lockoutUntilMs = settings.pinLockoutUntilMs,
                        biometricAvailable = biometricUnlockActive,
                        onRequestBiometric = {
                            BiometricHelper.authenticate(
                                activity = this@MainActivity,
                                title = "docscanner Kilidini Aç",
                                subtitle = "Parmak izi veya yüz tanıma ile devam edin",
                                onSuccess = viewModel::unlockAppByBiometric,
                                onError = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() }
                            )
                        },
                        onSubmitPin = viewModel::verifyPinAndUnlockApp
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize()) {
                        key(boundaryRetryNonce) {
                        NavHost(
                            navController = navController,
                            startDestination = Routes.MAIN
                        ) {
                            composable(Routes.MAIN) {
                                MainTabsScaffold(
                                    currentTab = currentTab,
                                    onSelectTab = { currentTab = it },
                                    navController = navController,
                                    viewModel = viewModel,
                                    openVault = openVault,
                                    biometricHardwareReady = biometricHardwareReady,
                                    externalOpenQuickCommandNonce = externalQuickCommandNonce,
                                    onOpenQuickPdfForDoc = { docId, layoutOverride ->
                                        openPdfSheetForDocId = docId
                                        openPdfLayoutOverride = layoutOverride
                                    }
                                )
                            }

                            registerCoreScannerRoutes(
                                navController = navController,
                                viewModel = viewModel,
                                openPdfSheetForDocId = { openPdfSheetForDocId },
                                openPdfLayoutOverride = { openPdfLayoutOverride },
                                onConsumeOpenPdfSheet = {
                                    openPdfSheetForDocId = null
                                    openPdfLayoutOverride = null
                                },
                                onOpenPdfSheetForDoc = { docId ->
                                    openPdfSheetForDocId = docId
                                    openPdfLayoutOverride = null
                                },
                                onSwitchTab = { currentTab = it }
                            )

                            registerVaultBackupAndArchiveRoutes(
                                activity = this@MainActivity,
                                navController = navController,
                                viewModel = viewModel,
                                biometricUnlockActive = biometricUnlockActive,
                                onSwitchTab = { currentTab = it }
                            )

                            registerPdfAndToolRoutes(
                                navController = navController,
                                viewModel = viewModel
                            )

                            registerAiAndWorkspaceRoutes(
                                navController = navController,
                                viewModel = viewModel,
                                onSwitchTab = { currentTab = it }
                            )
                        }
                        }

                        if (searchablePdfState.isRunning) {
                            AlertDialog(
                                onDismissRequest = {},
                                title = { Text("Aranabilir PDF Hazırlanıyor") },
                                text = {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Text(
                                                text = searchablePdfState.statusText.ifBlank { "OCR metin katmanı oluşturuluyor…" },
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                        if (searchablePdfState.totalPages > 0) {
                                            LinearProgressIndicator(
                                                progress = {
                                                    (searchablePdfState.currentPage.toFloat() / searchablePdfState.totalPages.toFloat()).coerceIn(0f, 1f)
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        } else {
                                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                        }
                                    }
                                },
                                confirmButton = {}
                            )
                        }

                        if (batchFilterState.isRunning) {
                            AlertDialog(
                                onDismissRequest = {},
                                title = { Text("Filtre Uygulanıyor") },
                                text = {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Text(
                                                text = "Sayfa ${batchFilterState.currentPage} / ${batchFilterState.totalPages} işleniyor…",
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                        if (batchFilterState.totalPages > 0) {
                                            LinearProgressIndicator(
                                                progress = {
                                                    (batchFilterState.currentPage.toFloat() / batchFilterState.totalPages.toFloat()).coerceIn(0f, 1f)
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                },
                                confirmButton = {}
                            )
                        }

                        if (pdfImportState.isImporting) {
                            AlertDialog(
                                onDismissRequest = {},
                                title = { Text("PDF İçe Aktarılıyor") },
                                text = {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Text(
                                                text = if (pdfImportState.totalPages > 0) {
                                                    "Sayfa ${pdfImportState.currentPage} / ${pdfImportState.totalPages} hazırlanıyor…"
                                                } else {
                                                    "PDF dosyası okunuyor…"
                                                },
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                        if (pdfImportState.totalPages > 0) {
                                            LinearProgressIndicator(
                                                progress = {
                                                    (pdfImportState.currentPage.toFloat() / pdfImportState.totalPages.toFloat()).coerceIn(0f, 1f)
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                },
                                confirmButton = {}
                            )
                        }

                        activeSharePrompt?.let { share ->
                            AlertDialog(
                                onDismissRequest = { activeSharePrompt = null },
                                title = { Text("Dışarıdan Paylaşım Alındı") },
                                text = {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            text = "${share.label} alındı. Nasıl devam etmek istersiniz?",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Button(
                                            onClick = {
                                                if (rememberShareChoice) {
                                                    viewModel.setExternalShareMode(ExternalShareMode.CROP)
                                                }
                                                activeSharePrompt = null
                                                executeShareCrop(share)
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("external_share_action_crop")
                                        ) {
                                            Text("Kırp & Düzenle")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                if (rememberShareChoice) {
                                                    viewModel.setExternalShareMode(ExternalShareMode.DIRECT_SAVE)
                                                }
                                                activeSharePrompt = null
                                                executeShareDirectSave(share)
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("external_share_action_direct_save")
                                        ) {
                                            Text("Doğrudan Arşive Kaydet")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                activeSharePrompt = null
                                                executeShareOcr(share)
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("external_share_action_ocr")
                                        ) {
                                            Text(if (share.isPdf) "PDF'i İçe Aktar & Aç" else "OCR / YZ Analizi Aç")
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Checkbox(
                                                checked = rememberShareChoice,
                                                onCheckedChange = { rememberShareChoice = it },
                                                modifier = Modifier.testTag("external_share_remember_checkbox")
                                            )
                                            Text(
                                                text = "Varsayılan olarak hatırla",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                },
                                confirmButton = {},
                                dismissButton = {
                                    TextButton(onClick = { activeSharePrompt = null }) {
                                        Text("Vazgeç")
                                    }
                                }
                            )
                        }

                        val crashToShow = lastCrashReport?.takeIf { it.timestampMs != dismissedCrashTimestamp }
                        if (crashToShow != null) {
                            AlertDialog(
                                onDismissRequest = { dismissedCrashTimestamp = crashToShow.timestampMs },
                                title = { Text("Önceki Oturumda Hata Algılandı") },
                                text = {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = "Sorunun nedenini incelemek için aşağıdaki teşhis bilgisini kopyalayabilirsiniz.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${crashToShow.source} • ${crashToShow.exceptionClass}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = 200.dp)
                                                .verticalScroll(rememberScrollState())
                                        ) {
                                            Text(
                                                text = crashToShow.formattedSummary(),
                                                style = MaterialTheme.typography.bodySmall,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                    }
                                },
                                confirmButton = {
                                    TextButton(
                                        onClick = {
                                            val summary = crashToShow.formattedSummary()
                                            clipboardScope.launch {
                                                safeCopyPlainText(
                                                    context = context,
                                                    clipboard = clipboard,
                                                    label = "Hata raporu",
                                                    text = summary,
                                                    source = "Kurtarma Raporu Kopyalama",
                                                    onSuccess = {
                                                        Toast.makeText(context, "Hata raporu kopyalandı", Toast.LENGTH_SHORT).show()
                                                    }
                                                )
                                            }
                                        },
                                        modifier = Modifier.testTag("crash_recovery_copy_btn")
                                    ) {
                                        Text("Kopyala")
                                    }
                                },
                                dismissButton = {
                                    Row {
                                        TextButton(
                                            onClick = {
                                                CrashGuard.clearReport(context)
                                                dismissedCrashTimestamp = crashToShow.timestampMs
                                            },
                                            modifier = Modifier.testTag("crash_recovery_clear_btn")
                                        ) {
                                            Text("Temizle", color = MaterialTheme.colorScheme.error)
                                        }
                                        TextButton(
                                            onClick = { dismissedCrashTimestamp = crashToShow.timestampMs },
                                            modifier = Modifier.testTag("crash_recovery_close_btn")
                                        ) {
                                            Text("Kapat")
                                        }
                                    }
                                }
                            )
                        }

                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(start = 16.dp, end = 16.dp, bottom = 84.dp)
                                .testTag("global_undo_snackbar_host")
                        )
                    }
                }
            }
        }
    }
}
