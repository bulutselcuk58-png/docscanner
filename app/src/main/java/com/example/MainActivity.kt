package com.example

import android.content.Intent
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.core.configureAppCheck
import com.example.reminders.ReminderScheduler
import com.example.scanner.CaptureMode
import com.example.scanner.PdfPageLayoutMode
import com.example.scanner.ThemeMode
import com.example.security.BiometricHelper
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.PinMode
import com.example.ui.theme.BelgeTaraTheme
import com.example.viewmodel.ScannerViewModel
import com.example.widget.DocScannerWidgetProvider
import kotlinx.coroutines.flow.collectLatest

private object ShortcutActions {
    const val QUICK_SCAN = "com.aistudio.belgetara.kmtzqr.ACTION_QUICK_SCAN"
    const val ID_SCAN = "com.aistudio.belgetara.kmtzqr.ACTION_ID_SCAN"
    const val OCR_SCAN = "com.aistudio.belgetara.kmtzqr.ACTION_OCR_SCAN"
    const val OPEN_VAULT = "com.aistudio.belgetara.kmtzqr.ACTION_OPEN_VAULT"
}

class MainActivity : FragmentActivity() {
    private val pendingShortcutAction = mutableStateOf<String?>(null)
    private val pendingReminderDocId = mutableStateOf<Long?>(null)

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
            val context = LocalContext.current

            val snackbarHostState = remember { SnackbarHostState() }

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
                    when {
                        !settings.hasPinSet -> navController.navigate(Routes.PIN_SETUP)
                        isVaultUnlocked -> navController.navigate(Routes.VAULT)
                        else -> navController.navigate(Routes.PIN_VAULT)
                    }
                }

                val isLockedOutByAppLock = settings.appLockEnabled && settings.hasPinSet && !isAppUnlocked

                LaunchedEffect(shortcutAction, isLockedOutByAppLock) {
                    val action = shortcutAction ?: return@LaunchedEffect
                    if (!isLockedOutByAppLock) {
                        when (action) {
                            ShortcutActions.QUICK_SCAN -> {
                                viewModel.startNewScanSession(CaptureMode.SINGLE)
                                navController.navigate(Routes.CAMERA)
                            }
                            ShortcutActions.ID_SCAN -> {
                                viewModel.startNewScanSession(CaptureMode.ID)
                                navController.navigate(Routes.CAMERA)
                            }
                            ShortcutActions.OCR_SCAN -> {
                                viewModel.startNewScanSession(CaptureMode.OCR)
                                navController.navigate(Routes.CAMERA)
                            }
                            ShortcutActions.OPEN_VAULT -> openVault()
                        }
                        pendingShortcutAction.value = null
                    }
                }

                LaunchedEffect(reminderDocIdToOpen, isLockedOutByAppLock) {
                    val targetId = reminderDocIdToOpen ?: return@LaunchedEffect
                    if (!isLockedOutByAppLock) {
                        navController.navigate(Routes.detail(targetId))
                        pendingReminderDocId.value = null
                    }
                }

                var currentTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
                var openPdfSheetForDocId by remember { mutableStateOf<Long?>(null) }
                var openPdfLayoutOverride by remember { mutableStateOf<PdfPageLayoutMode?>(null) }

                if (isLockedOutByAppLock) {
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
                                }
                            )

                            registerVaultBackupAndArchiveRoutes(
                                activity = this@MainActivity,
                                navController = navController,
                                viewModel = viewModel,
                                biometricUnlockActive = biometricUnlockActive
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
