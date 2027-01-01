package com.example.ui.screens

import com.example.ui.theme.CategoryDiningColor
import com.example.ui.theme.CategoryGroceryColor
import com.example.ui.theme.CategoryHealthColor
import com.example.ui.theme.CategoryShoppingColor
import com.example.ui.theme.CategoryTransportColor
import com.example.ui.theme.CategoryUtilitiesColor

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.safeCopyPlainText
import com.example.core.safeSharePlainText
import com.example.data.DocumentWithPages
import com.example.scanner.AiBudgetAnalysisResult
import com.example.scanner.DocumentCategory
import com.example.scanner.ReceiptPdfCategorySlice
import com.example.scanner.ReceiptPdfMonthPoint
import com.example.scanner.ReceiptPdfReportPayload
import com.example.scanner.ReceiptPdfRow
import com.example.scanner.parseFlexibleAmount
import com.example.security.VaultSecurityManager
import com.example.ui.components.AiBudgetVatInsightsCard
import com.example.ui.components.ReceiptBudgetAlertLevel
import com.example.ui.components.ReceiptCategoryCopyEntry
import com.example.ui.components.ReceiptCategoryKey
import com.example.ui.components.ReceiptPeriodComparisonCard
import com.example.ui.components.ReceiptTopMerchantsCard
import com.example.ui.components.ReceiptVatBreakdownSummaryCard
import com.example.ui.components.rankTopReceiptMerchants
import com.example.ui.components.classifyReceiptExpenseCategory
import com.example.ui.components.computePeriodDeltaSummary
import com.example.ui.components.computeReceiptVatBreakdown
import com.example.ui.components.evaluateReceiptBudgetAlert
import com.example.ui.components.formatReceiptCategoryTotalsForCopy
import com.example.ui.components.formatReceiptReportSummary
import com.example.ui.components.matchesMissingAmountFilter
import com.example.ui.components.matchesReceiptSearchQuery
import com.example.viewmodel.ReceiptBudgetAiUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import com.example.core.safeLaunchActivityResult
import java.util.Locale

internal enum class ExpenseCategory(val label: String, val color: Color) {
    GROCERY("Market & Gıda", CategoryGroceryColor),
    TRANSPORT("Akaryakıt & Ulaşım", CategoryTransportColor),
    UTILITIES("Fatura & Abonelik", CategoryUtilitiesColor),
    DINING("Yeme & İçme", CategoryDiningColor),
    HEALTH("Sağlık & Eczane", CategoryHealthColor),
    SHOPPING("Alışveriş & Diğer", CategoryShoppingColor);

    companion object {
        fun classify(merchant: String, title: String, tags: String): ExpenseCategory {
            return when (classifyReceiptExpenseCategory(merchant, title, tags)) {
                ReceiptCategoryKey.GROCERY -> GROCERY
                ReceiptCategoryKey.TRANSPORT -> TRANSPORT
                ReceiptCategoryKey.UTILITIES -> UTILITIES
                ReceiptCategoryKey.DINING -> DINING
                ReceiptCategoryKey.HEALTH -> HEALTH
                ReceiptCategoryKey.SHOPPING -> SHOPPING
            }
        }
    }
}

internal data class MonthSpendPoint(
    val key: String,
    val shortLabel: String,
    val fullLabel: String,
    val totalAmount: Double,
    val vatAmount: Double,
    val count: Int
)

internal data class CategorySpendSlice(
    val category: ExpenseCategory,
    val amount: Double,
    val count: Int,
    val sharePercent: Float
)

internal data class VendorSpendSummary(
    val vendorName: String,
    val amount: Double,
    val count: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptReportScreen(
    allDocuments: List<DocumentWithPages>,
    analyzingDocumentId: Long?,
    isBatchAnalyzing: Boolean = false,
    batchProgressText: String = "",
    onAnalyzeDocument: (DocumentWithPages) -> Unit,
    onAnalyzeAllPending: (List<DocumentWithPages>) -> Unit = {},
    onExportCsv: (List<DocumentWithPages>) -> Unit,
    onOpenDocument: (Long) -> Unit,
    onBack: () -> Unit,
    budgetAiState: ReceiptBudgetAiUiState = ReceiptBudgetAiUiState(),
    onMonthlyBudgetInputChange: (String) -> Unit = {},
    onRunBudgetAiAnalysis: (List<DocumentWithPages>, String) -> Unit = { _, _ -> },
    onClearBudgetAi: () -> Unit = {},
    onSharePdfReport: (ReceiptPdfReportPayload) -> Unit = {},
    onSavePdfReportToUri: (Uri, ReceiptPdfReportPayload) -> Unit = { _, _ -> },
    onUpdateReceipt: (Long, String, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> }
) {
    BackHandler { onBack() }
    var editingReceiptDoc by remember { mutableStateOf<DocumentWithPages?>(null) }

    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val coroutineScope = rememberCoroutineScope()
    val trLocale = remember { Locale.forLanguageTag("tr-TR") }
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", trLocale) }
    val numberFmt = remember {
        NumberFormat.getNumberInstance(trLocale).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
    }
    val compactNumberFmt = remember {
        NumberFormat.getNumberInstance(trLocale).apply {
            maximumFractionDigits = 0
        }
    }

    val receiptDocs = remember(allDocuments) {
        allDocuments.filter { doc ->
            DocumentCategory.fromKey(doc.document.categoryKey) == DocumentCategory.INVOICE ||
                doc.document.receiptTotal.isNotBlank() ||
                doc.document.receiptMerchant.isNotBlank()
        }.sortedByDescending { it.document.updatedAt }
    }

    val analyzedDocs = remember(receiptDocs) {
        receiptDocs.filter { it.document.receiptTotal.isNotBlank() }
    }

    val unanalyzedDocs = remember(receiptDocs) {
        receiptDocs.filter { it.document.receiptTotal.isBlank() }
    }

    val availableCurrencies = remember(analyzedDocs) {
        val grouped = analyzedDocs.groupBy {
            it.document.receiptCurrency.ifBlank { "TL" }.uppercase(Locale.US)
        }
        grouped.entries
            .sortedByDescending { (_, list) -> list.sumOf { parseFlexibleAmount(it.document.receiptTotal) } }
            .map { it.key }
            .ifEmpty { listOf("TL") }
    }

    var selectedCurrency by remember(availableCurrencies) {
        mutableStateOf(availableCurrencies.firstOrNull() ?: "TL")
    }

    var selectedDatePreset by remember { mutableIntStateOf(0) } // 0=Tümü, 1=Bu Ay, 2=Son 30 Gün, 3=Son 3 Ay, 4=Son 6 Ay
    var selectedExpenseCategory by remember { mutableStateOf<ExpenseCategory?>(null) }
    var selectedAmountPreset by remember { mutableIntStateOf(0) } // 0=Tümü, 1=≤500, 2=500–2000, 3=2000+, 4=Özel
    var minAmountInput by remember { mutableStateOf("") }
    var maxAmountInput by remember { mutableStateOf("") }
    var showFiltersExpanded by remember { mutableStateOf(false) }
    var onlyMissingAmountFilter by remember { mutableStateOf(false) }
    var receiptSearchQuery by remember { mutableStateOf("") }

    val datePresetLabels = remember {
        listOf("Tüm Tarihler", "Bu Ay", "Son 30 Gün", "Son 3 Ay", "Son 6 Ay")
    }
    val amountPresetLabels = remember {
        listOf("Tüm Tutarlar", "≤ 500", "500–2.000", "2.000+", "Aralık")
    }

    val minDateCutoffMs = remember(selectedDatePreset) {
        if (selectedDatePreset == 0) {
            null
        } else {
            val cal = Calendar.getInstance()
            when (selectedDatePreset) {
                1 -> {
                    cal.set(Calendar.DAY_OF_MONTH, 1)
                    cal.set(Calendar.HOUR_OF_DAY, 0)
                    cal.set(Calendar.MINUTE, 0)
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    cal.timeInMillis
                }
                2 -> cal.timeInMillis - 30L * 24L * 60L * 60L * 1000L
                3 -> {
                    cal.add(Calendar.MONTH, -3)
                    cal.timeInMillis
                }
                4 -> {
                    cal.add(Calendar.MONTH, -6)
                    cal.timeInMillis
                }
                else -> null
            }
        }
    }

    val hasActiveFilters = selectedDatePreset != 0 ||
        selectedExpenseCategory != null ||
        selectedAmountPreset != 0 ||
        minAmountInput.isNotBlank() ||
        maxAmountInput.isNotBlank() ||
        onlyMissingAmountFilter ||
        receiptSearchQuery.isNotBlank()

    val filteredReceiptDocs = remember(
        receiptDocs,
        selectedDatePreset,
        minDateCutoffMs,
        selectedExpenseCategory,
        selectedAmountPreset,
        minAmountInput,
        maxAmountInput,
        onlyMissingAmountFilter,
        receiptSearchQuery
    ) {
        val customMin = parseFlexibleAmount(minAmountInput).takeIf { it > 0.0 }
        val customMax = parseFlexibleAmount(maxAmountInput).takeIf { it > 0.0 }
        receiptDocs.filter { docWithPages ->
            val doc = docWithPages.document
            val docCategory = ExpenseCategory.classify(
                merchant = doc.receiptMerchant,
                title = doc.title,
                tags = doc.tags
            )
            val missingMatches = matchesMissingAmountFilter(doc.receiptTotal, onlyMissingAmountFilter)
            val categoryMatches = selectedExpenseCategory == null || docCategory == selectedExpenseCategory
            val searchMatches = matchesReceiptSearchQuery(
                query = receiptSearchQuery,
                title = doc.title,
                merchant = doc.receiptMerchant,
                tags = doc.tags,
                categoryLabel = docCategory.label
            )

            val dateMatches = if (minDateCutoffMs == null) {
                true
            } else {
                parseReceiptDateMs(doc.receiptDate, doc.updatedAt) >= minDateCutoffMs
            }

            val amount = parseFlexibleAmount(doc.receiptTotal)
            val amountMatches = when (selectedAmountPreset) {
                0 -> true
                1 -> doc.receiptTotal.isNotBlank() && amount <= 500.0
                2 -> doc.receiptTotal.isNotBlank() && amount > 500.0 && amount <= 2000.0
                3 -> doc.receiptTotal.isNotBlank() && amount > 2000.0
                4 -> {
                    if (customMin == null && customMax == null) {
                        true
                    } else if (doc.receiptTotal.isBlank()) {
                        false
                    } else {
                        val okMin = customMin == null || amount >= customMin
                        val okMax = customMax == null || amount <= customMax
                        okMin && okMax
                    }
                }
                else -> true
            }

            missingMatches && categoryMatches && searchMatches && dateMatches && amountMatches
        }
    }

    val filteredAnalyzedDocs = remember(filteredReceiptDocs) {
        filteredReceiptDocs.filter { it.document.receiptTotal.isNotBlank() }
    }

    val currencyDocs = remember(filteredAnalyzedDocs, selectedCurrency) {
        filteredAnalyzedDocs.filter {
            it.document.receiptCurrency.ifBlank { "TL" }.uppercase(Locale.US) == selectedCurrency
        }
    }

    val totalAmount = remember(currencyDocs) {
        currencyDocs.sumOf { parseFlexibleAmount(it.document.receiptTotal) }
    }
    val totalVat = remember(currencyDocs) {
        currencyDocs.sumOf { parseFlexibleAmount(it.document.receiptVat) }
    }

    val monthlyPoints = remember(currencyDocs) {
        buildLastSixMonthsSpend(currencyDocs, trLocale)
    }

    var selectedMonthKey by remember(monthlyPoints) {
        mutableStateOf(
            monthlyPoints.lastOrNull { it.totalAmount > 0.0 }?.key
                ?: monthlyPoints.lastOrNull()?.key
        )
    }

    val categorySlices = remember(currencyDocs, totalAmount) {
        buildCategoryBreakdown(currencyDocs, totalAmount)
    }

    val topRankedMerchants = remember(currencyDocs) {
        rankTopReceiptMerchants(
            entries = currencyDocs.map { doc ->
                val vendorName = doc.document.receiptMerchant.trim()
                    .ifBlank { doc.document.title.trim() }
                    .ifBlank { "Diğer" }
                vendorName to parseFlexibleAmount(doc.document.receiptTotal)
            },
            limit = 5
        )
    }

    val filterSummary = remember(
        selectedDatePreset,
        selectedExpenseCategory,
        selectedAmountPreset,
        minAmountInput,
        maxAmountInput
    ) {
        buildList {
            if (selectedDatePreset != 0) add(datePresetLabels.getOrElse(selectedDatePreset) { "" })
            selectedExpenseCategory?.let { add(it.label) }
            when (selectedAmountPreset) {
                1 -> add("≤ 500")
                2 -> add("500–2.000")
                3 -> add("2.000+")
                4 -> {
                    val parts = buildList {
                        if (minAmountInput.isNotBlank()) add("Min: $minAmountInput")
                        if (maxAmountInput.isNotBlank()) add("Maks: $maxAmountInput")
                    }
                    if (parts.isNotEmpty()) add(parts.joinToString(" "))
                }
            }
            if (onlyMissingAmountFilter) add("Tutarı Eksik")
            if (receiptSearchQuery.isNotBlank()) add("\"${receiptSearchQuery.trim()}\"")
        }.filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "Tümü (Filtresiz)" }
    }

    val buildPdfPayload: () -> ReceiptPdfReportPayload = {
        val rowsSource = if (currencyDocs.isNotEmpty()) currencyDocs else filteredReceiptDocs
        val budgetTarget = parseFlexibleAmount(budgetAiState.monthlyBudgetInput)
        val rows = rowsSource.map { dwp ->
            val d = dwp.document
            val cat = ExpenseCategory.classify(d.receiptMerchant, d.title, d.tags)
            val dateLabel = d.receiptDate.ifBlank { dateFormatter.format(Date(d.updatedAt)) }
            ReceiptPdfRow(
                merchantOrTitle = d.receiptMerchant.ifBlank { d.title }.ifBlank { "İsimsiz Belge" },
                categoryLabel = cat.label,
                dateLabel = dateLabel,
                vatAmount = parseFlexibleAmount(d.receiptVat),
                totalAmount = parseFlexibleAmount(d.receiptTotal)
            )
        }
        ReceiptPdfReportPayload(
            currency = selectedCurrency,
            filterSummary = filterSummary,
            totalReceiptCount = rowsSource.size,
            totalSpend = totalAmount,
            totalVat = totalVat,
            monthlyBudgetTarget = budgetTarget,
            monthlyPoints = monthlyPoints.map {
                ReceiptPdfMonthPoint(
                    shortLabel = it.shortLabel,
                    totalAmount = it.totalAmount,
                    count = it.count
                )
            },
            categorySlices = categorySlices.map {
                ReceiptPdfCategorySlice(
                    label = it.category.label,
                    amount = it.amount,
                    sharePercent = it.sharePercent,
                    colorArgb = it.category.color.toArgb(),
                    count = it.count
                )
            },
            rows = rows,
            aiAnalysis = budgetAiState.result?.takeIf {
                budgetAiState.analyzedCurrency.isBlank() ||
                    budgetAiState.analyzedCurrency.equals(selectedCurrency, ignoreCase = true)
            }
        )
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            onSavePdfReportToUri(uri, buildPdfPayload())
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("receipt_report_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                title = {
                    Column {
                        Text("Harcama Panosu & Rapor", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = if (hasActiveFilters) {
                                "${filteredReceiptDocs.size}/${receiptDocs.size} belge filtrelendi"
                            } else {
                                "${receiptDocs.size} belge • ${analyzedDocs.size} analiz edildi"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (receiptDocs.isNotEmpty()) {
                        IconButton(
                            onClick = { showFiltersExpanded = !showFiltersExpanded },
                            modifier = Modifier.testTag("receipt_toggle_filters_icon")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FilterList,
                                contentDescription = "Filtreleri Göster veya Gizle",
                                tint = if (hasActiveFilters || showFiltersExpanded) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                    IconButton(
                        onClick = { onExportCsv(filteredReceiptDocs) },
                        enabled = filteredReceiptDocs.isNotEmpty(),
                        modifier = Modifier.testTag("receipt_export_csv_icon")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = "CSV İndir / Paylaş")
                    }
                }
            )
        },
        bottomBar = {
            if (filteredReceiptDocs.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp,
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { onExportCsv(filteredReceiptDocs) },
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("receipt_export_csv_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("CSV", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = {
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                safeLaunchActivityResult(
                                    context = context,
                                    launcher = savePdfLauncher,
                                    input = "Harcama_Butce_Raporu_$stamp.pdf",
                                    source = "Harcama Raporu PDF Kaydet"
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("receipt_save_pdf_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("PDF Kaydet", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = { onSharePdfReport(buildPdfPayload()) },
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("receipt_share_pdf_button")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("PDF Paylaş", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (receiptDocs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    Text(
                        text = "Henüz Fiş veya Fatura Yok",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Kategori olarak \"Fatura\" seçtiğiniz belgeler ve YZ ile analiz edilen fişler aylık grafikler ve kategori dağılımı olarak burada özetlenir.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (availableCurrencies.size > 1) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(availableCurrencies) { currency ->
                                FilterChip(
                                    selected = selectedCurrency == currency,
                                    onClick = { selectedCurrency = currency },
                                    label = { Text(currency) },
                                    modifier = Modifier.testTag("receipt_currency_${currency.lowercase()}")
                                )
                            }
                        }
                    }
                }

                item {
                    val currentPoint = monthlyPoints.lastOrNull()
                    val previousPoint = monthlyPoints.getOrNull(monthlyPoints.size - 2)
                    val deltaSummary = remember(currentPoint, previousPoint) {
                        computePeriodDeltaSummary(
                            currentTotal = currentPoint?.totalAmount ?: 0.0,
                            previousTotal = previousPoint?.totalAmount ?: 0.0
                        )
                    }
                    ReceiptPeriodComparisonCard(
                        delta = deltaSummary,
                        currentLabel = currentPoint?.shortLabel ?: "Bu ay",
                        previousLabel = previousPoint?.shortLabel ?: "Önceki ay",
                        formattedCurrent = numberFmt.format(currentPoint?.totalAmount ?: 0.0),
                        formattedPrevious = numberFmt.format(previousPoint?.totalAmount ?: 0.0),
                        currency = selectedCurrency,
                        missingCount = unanalyzedDocs.size,
                        onlyMissingFilterActive = onlyMissingAmountFilter,
                        onToggleMissingFilter = { onlyMissingAmountFilter = !onlyMissingAmountFilter }
                    )
                }

                if (currencyDocs.isNotEmpty()) {
                    item {
                        val vatBreakdown = remember(currencyDocs) {
                            computeReceiptVatBreakdown(
                                currencyDocs.map { doc ->
                                    parseFlexibleAmount(doc.document.receiptTotal) to
                                        parseFlexibleAmount(doc.document.receiptVat)
                                }
                            )
                        }
                        ReceiptVatBreakdownSummaryCard(
                            breakdown = vatBreakdown,
                            currency = selectedCurrency,
                            formatAmount = { amount -> numberFmt.format(amount) }
                        )
                    }
                }

                // One-tap summary copy & share row
                if (currencyDocs.isNotEmpty() || filteredReceiptDocs.isNotEmpty()) {
                    item {
                        val budgetTarget = parseFlexibleAmount(budgetAiState.monthlyBudgetInput)
                        val currentMonthTotal = monthlyPoints.lastOrNull()?.totalAmount ?: 0.0
                        val summaryBudgetAlert = evaluateReceiptBudgetAlert(
                            currentMonthSpend = currentMonthTotal,
                            budgetTarget = budgetTarget,
                            currency = selectedCurrency
                        )
                        val summaryText = formatReceiptReportSummary(
                            currency = selectedCurrency,
                            docCount = currencyDocs.ifEmpty { filteredReceiptDocs }.size,
                            totalAmount = totalAmount,
                            totalVat = totalVat,
                            filterSummary = filterSummary,
                            topCategoryLabel = categorySlices.maxByOrNull { it.amount }?.category?.label,
                            budgetAlert = summaryBudgetAlert
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    coroutineScope.launch {
                                        safeCopyPlainText(
                                            context = context,
                                            clipboard = clipboard,
                                            label = "Harcama Raporu Özeti",
                                            text = summaryText,
                                            source = "Harcama Raporu Özeti Kopyala",
                                            onSuccess = {
                                                Toast.makeText(context, "Rapor özeti kopyalandı.", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("receipt_copy_summary_button")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Özeti Kopyala", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = {
                                    safeSharePlainText(
                                        context = context,
                                        subject = "Harcama Raporu Özeti ($selectedCurrency)",
                                        text = summaryText,
                                        chooserTitle = "Harcama Özetini Paylaş",
                                        source = "Harcama Raporu Özeti Paylaş"
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("receipt_share_summary_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Özeti Paylaş", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                // Category, Date & Amount Filter Panel
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (hasActiveFilters) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showFiltersExpanded = !showFiltersExpanded },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FilterList,
                                        contentDescription = null,
                                        tint = if (hasActiveFilters) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Tarih, Kategori & Tutar Filtresi",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = filterSummary,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (hasActiveFilters) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (hasActiveFilters) {
                                        TextButton(
                                            onClick = {
                                                selectedDatePreset = 0
                                                selectedExpenseCategory = null
                                                selectedAmountPreset = 0
                                                minAmountInput = ""
                                                maxAmountInput = ""
                                                onlyMissingAmountFilter = false
                                                receiptSearchQuery = ""
                                            },
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("receipt_clear_filters_button")
                                        ) {
                                            Text("Temizle")
                                        }
                                    }
                                    TextButton(
                                        onClick = { showFiltersExpanded = !showFiltersExpanded },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("receipt_expand_filters_button")
                                    ) {
                                        Text(if (showFiltersExpanded) "Gizle" else "Seç")
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = receiptSearchQuery,
                                onValueChange = { receiptSearchQuery = it },
                                placeholder = { Text("Satıcı, başlık veya kategori ara…") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                trailingIcon = if (receiptSearchQuery.isNotBlank()) {
                                    {
                                        IconButton(
                                            onClick = { receiptSearchQuery = "" },
                                            modifier = Modifier.testTag("receipt_search_clear_button")
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Aramayı temizle")
                                        }
                                    }
                                } else null,
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("receipt_search_input")
                            )

                            // Quick Category Row always easy to reach
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    FilterChip(
                                        selected = selectedExpenseCategory == null,
                                        onClick = { selectedExpenseCategory = null },
                                        label = { Text("Tümü") },
                                        modifier = Modifier.testTag("receipt_filter_cat_all")
                                    )
                                }
                                items(ExpenseCategory.entries) { cat ->
                                    FilterChip(
                                        selected = selectedExpenseCategory == cat,
                                        onClick = {
                                            selectedExpenseCategory = if (selectedExpenseCategory == cat) null else cat
                                        },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(cat.color)
                                            )
                                        },
                                        label = { Text(cat.label) },
                                        modifier = Modifier.testTag("receipt_filter_cat_${cat.name.lowercase(Locale.US)}")
                                    )
                                }
                            }

                            AnimatedVisibility(visible = showFiltersExpanded) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    HorizontalDivider()
                                    Text(
                                        text = "Tarih Aralığı",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(datePresetLabels.indices.toList()) { idx ->
                                            FilterChip(
                                                selected = selectedDatePreset == idx,
                                                onClick = { selectedDatePreset = idx },
                                                label = { Text(datePresetLabels[idx]) },
                                                modifier = Modifier.testTag("receipt_filter_date_$idx")
                                            )
                                        }
                                    }

                                    Text(
                                        text = "Tutar Aralığı ($selectedCurrency)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(amountPresetLabels.indices.toList()) { idx ->
                                            FilterChip(
                                                selected = selectedAmountPreset == idx,
                                                onClick = {
                                                    selectedAmountPreset = idx
                                                    if (idx != 4) {
                                                        minAmountInput = ""
                                                        maxAmountInput = ""
                                                    }
                                                },
                                                label = { Text(amountPresetLabels[idx]) },
                                                modifier = Modifier.testTag("receipt_filter_amount_$idx")
                                            )
                                        }
                                    }

                                    if (selectedAmountPreset == 4) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = minAmountInput,
                                                onValueChange = { minAmountInput = it },
                                                label = { Text("Min ($selectedCurrency)") },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("receipt_filter_min_amount")
                                            )
                                            OutlinedTextField(
                                                value = maxAmountInput,
                                                onValueChange = { maxAmountInput = it },
                                                label = { Text("Maks ($selectedCurrency)") },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("receipt_filter_max_amount")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Summary Metrics Grid
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ReportMetricCard(
                            label = if (hasActiveFilters) "Filtreli Fiş" else "Analizli Fiş",
                            value = if (hasActiveFilters) {
                                "${filteredAnalyzedDocs.size} / ${filteredReceiptDocs.size}"
                            } else {
                                "${analyzedDocs.size} / ${receiptDocs.size}"
                            },
                            subtext = "${currencyDocs.size} $selectedCurrency",
                            modifier = Modifier.weight(1f)
                        )
                        ReportMetricCard(
                            label = "Toplam Harcama",
                            value = numberFmt.format(totalAmount),
                            subtext = selectedCurrency,
                            highlighted = true,
                            modifier = Modifier.weight(1.25f)
                        )
                        ReportMetricCard(
                            label = "Toplam KDV",
                            value = numberFmt.format(totalVat),
                            subtext = selectedCurrency,
                            modifier = Modifier.weight(1.1f)
                        )
                    }
                }

                // Batch Analyze Banner when pending invoices exist
                if (unanalyzedDocs.isNotEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isBatchAnalyzing) {
                                            batchProgressText.ifBlank { "Fişler analiz ediliyor…" }
                                        } else {
                                            "${unanalyzedDocs.size} faturada tutar henüz çıkarılmadı"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = "Grafiklerin tam görünmesi için YZ ile tek dokunuşta analiz edin",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                                if (isBatchAnalyzing) {
                                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                                } else {
                                    FilledTonalButton(
                                        onClick = { onAnalyzeAllPending(unanalyzedDocs) },
                                        enabled = analyzingDocumentId == null,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("receipt_analyze_all_button")
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Tümünü Tara")
                                    }
                                }
                            }
                        }
                    }
                }

                // AI VAT, Expense Type & Monthly Budget Analysis Card
                item {
                    val budgetTargetAmount = parseFlexibleAmount(budgetAiState.monthlyBudgetInput)
                    val currentMonthTotal = monthlyPoints.lastOrNull()?.totalAmount ?: 0.0
                    val docsForBudgetAi = if (currencyDocs.isNotEmpty()) currencyDocs else filteredReceiptDocs
                    AiBudgetVatInsightsCard(
                        budgetAiState = budgetAiState,
                        selectedCurrency = selectedCurrency,
                        currentMonthSpend = currentMonthTotal,
                        budgetTargetAmount = budgetTargetAmount,
                        docCountForAi = docsForBudgetAi.size,
                        numberFmt = numberFmt,
                        onBudgetInputChange = onMonthlyBudgetInputChange,
                        onRunAnalysis = { onRunBudgetAiAnalysis(docsForBudgetAi, selectedCurrency) },
                        onClearAnalysis = onClearBudgetAi
                    )
                }

                // Monthly Spend Bar Chart Card
                if (currencyDocs.isNotEmpty()) {
                    item {
                        MonthlySpendBarChartCard(
                            points = monthlyPoints,
                            selectedMonthKey = selectedMonthKey,
                            currency = selectedCurrency,
                            numberFmt = numberFmt,
                            compactNumberFmt = compactNumberFmt,
                            onSelectMonth = { selectedMonthKey = it }
                        )
                    }

                    // Category Donut Chart Card
                    item {
                        CategoryDonutChartCard(
                            slices = categorySlices,
                            totalAmount = totalAmount,
                            currency = selectedCurrency,
                            numberFmt = numberFmt,
                            onCopyCategoryTotals = {
                                val text = formatReceiptCategoryTotalsForCopy(
                                    currency = selectedCurrency,
                                    totalSpend = totalAmount,
                                    entries = categorySlices.map { slice ->
                                        ReceiptCategoryCopyEntry(
                                            label = slice.category.label,
                                            amount = slice.amount,
                                            count = slice.count,
                                            sharePercent = slice.sharePercent
                                        )
                                    }
                                )
                                if (text.isNotBlank()) {
                                    coroutineScope.launch {
                                        safeCopyPlainText(
                                            context = context,
                                            clipboard = clipboard,
                                            label = "Kategori Toplamları",
                                            text = text,
                                            source = "Kategori Toplam Kopyalama"
                                        )
                                    }
                                }
                            }
                        )
                    }

                    // Interactive Top Merchants Ranking Card
                    if (topRankedMerchants.isNotEmpty()) {
                        item {
                            ReceiptTopMerchantsCard(
                                merchants = topRankedMerchants,
                                totalAmount = totalAmount,
                                currency = selectedCurrency,
                                activeSearchQuery = receiptSearchQuery,
                                formatAmount = { amount -> numberFmt.format(amount) },
                                onSelectMerchant = { merchantName -> receiptSearchQuery = merchantName },
                                onClearMerchantFilter = { receiptSearchQuery = "" }
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (hasActiveFilters) {
                                "Filtrelenen Fişler (${filteredReceiptDocs.size})"
                            } else {
                                "Kayıtlı Fiş ve Faturalar"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (filteredReceiptDocs.isEmpty() && hasActiveFilters) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FilterList,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = "Seçili filtrelere uyan fiş bulunamadı",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Kategori, tarih veya tutar aralığını genişleterek tekrar deneyin.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                FilledTonalButton(
                                    onClick = {
                                        selectedDatePreset = 0
                                        selectedExpenseCategory = null
                                        selectedAmountPreset = 0
                                        minAmountInput = ""
                                        maxAmountInput = ""
                                    },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("receipt_empty_clear_filters_button")
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Filtreleri Temizle")
                                }
                            }
                        }
                    }
                }

                items(filteredReceiptDocs, key = { it.document.id }) { docWithPages ->
                    val doc = docWithPages.document
                    val isAnalyzed = doc.receiptTotal.isNotBlank() || doc.receiptMerchant.isNotBlank()
                    val isAnalyzingThis = analyzingDocumentId == doc.id

                    val previewPath by produceStateCompatPreview(docWithPages.coverPath, context)

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenDocument(doc.id) }
                            .testTag("receipt_row_${doc.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 48.dp, height = 64.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                val path = previewPath
                                if (path != null) {
                                    AsyncImage(
                                        model = File(path),
                                        contentDescription = doc.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (doc.receiptMerchant.isNotBlank()) doc.receiptMerchant else doc.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (doc.receiptMerchant.isNotBlank()) doc.title else dateFormatter.format(Date(doc.updatedAt)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                if (isAnalyzed) {
                                    val cat = ExpenseCategory.classify(doc.receiptMerchant, doc.title, doc.tags)
                                    Text(
                                        text = buildString {
                                            if (doc.receiptDate.isNotBlank()) append(doc.receiptDate)
                                            if (doc.receiptVat.isNotBlank()) {
                                                if (isNotEmpty()) append(" • ")
                                                append("KDV: ${doc.receiptVat} ${doc.receiptCurrency.ifBlank { "TL" }}")
                                            }
                                            if (isEmpty()) append(cat.label)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Text(
                                        text = "Tutar ve KDV henüz çıkarılmadı",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            if (isAnalyzingThis) {
                                Box(
                                    modifier = Modifier.size(48.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                }
                            } else if (doc.receiptTotal.isNotBlank()) {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${doc.receiptTotal} ${doc.receiptCurrency.ifBlank { "TL" }}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { editingReceiptDoc = docWithPages },
                                            enabled = !isBatchAnalyzing,
                                            modifier = Modifier.testTag("receipt_edit_${doc.id}")
                                        ) {
                                            Icon(
                                                Icons.Rounded.Edit,
                                                contentDescription = "Fiş bilgisini düzenle",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onAnalyzeDocument(docWithPages) },
                                            enabled = analyzingDocumentId == null && !isBatchAnalyzing,
                                            modifier = Modifier.testTag("receipt_reanalyze_${doc.id}")
                                        ) {
                                            Icon(
                                                Icons.Rounded.AutoAwesome,
                                                contentDescription = "Yeniden analiz et",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    IconButton(
                                        onClick = { editingReceiptDoc = docWithPages },
                                        enabled = !isBatchAnalyzing,
                                        modifier = Modifier.testTag("receipt_edit_${doc.id}")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Edit,
                                            contentDescription = "Fiş bilgisini elle düzenle",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = { onAnalyzeDocument(docWithPages) },
                                        enabled = analyzingDocumentId == null && !isBatchAnalyzing,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("receipt_analyze_${doc.id}")
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Analiz Et", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingReceiptDoc?.let { targetDocWithPages ->
        QuickReceiptEditDialog(
            docWithPages = targetDocWithPages,
            defaultCurrency = selectedCurrency,
            onDismiss = { editingReceiptDoc = null },
            onSave = { merchant, dateText, vat, total, currency ->
                onUpdateReceipt(targetDocWithPages.document.id, merchant, dateText, vat, total, currency)
                editingReceiptDoc = null
            }
        )
    }
}
