package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.DocumentWithPages
import com.example.scanner.AiBudgetAnalysisResult
import com.example.scanner.DocumentCategory
import com.example.scanner.ReceiptPdfCategorySlice
import com.example.scanner.ReceiptPdfMonthPoint
import com.example.scanner.ReceiptPdfReportPayload
import com.example.scanner.ReceiptPdfRow
import com.example.scanner.parseFlexibleAmount
import com.example.security.VaultSecurityManager
import com.example.viewmodel.ReceiptBudgetAiUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class ExpenseCategory(val label: String, val color: Color) {
    GROCERY("Market & Gıda", Color(0xFF0F766E)),
    TRANSPORT("Akaryakıt & Ulaşım", Color(0xFF0284C7)),
    UTILITIES("Fatura & Abonelik", Color(0xFF7C3AED)),
    DINING("Yeme & İçme", Color(0xFFD97706)),
    HEALTH("Sağlık & Eczane", Color(0xFFDC2626)),
    SHOPPING("Alışveriş & Diğer", Color(0xFF475569));

    companion object {
        fun classify(merchant: String, title: String, tags: String): ExpenseCategory {
            val haystack = "$merchant $title $tags".lowercase(Locale("tr", "TR"))
            return when {
                listOf(
                    "migros", "bim", "a101", "şok", "sok", "carrefour", "market", "gıda", "gida",
                    "manav", "kasap", "fırın", "firin", "süpermarket", "macro", "file"
                ).any { it in haystack } -> GROCERY
                listOf(
                    "opet", "shell", "petrol", "bp", "total", "aytemiz", "lukoil", "yakıt", "yakit",
                    "benzin", "motorin", "otogar", "bilet", "uçak", "ucak", "thy", "pegasus", "hgs",
                    "taksi", "martı", "marti", "otopark"
                ).any { it in haystack } -> TRANSPORT
                listOf(
                    "turkcell", "türkcell", "vodafone", "telekom", "superonline", "elektrik", "igdaş",
                    "igdas", "iski", "aski", "su", "doğalgaz", "dogalgaz", "internet", "aidat", "enerjisa"
                ).any { it in haystack } -> UTILITIES
                listOf(
                    "cafe", "kafe", "kahve", "starbucks", "restoran", "restaurant", "lokanta",
                    "kebap", "döner", "doner", "burger", "pizza", "yemek", "pastane", "bistro"
                ).any { it in haystack } -> DINING
                listOf(
                    "eczane", "hastane", "klinik", "doktor", "diş", "dis", "sağlık", "saglik",
                    "medikal", "optik", "laboratuvar"
                ).any { it in haystack } -> HEALTH
                else -> SHOPPING
            }
        }
    }
}

private data class MonthSpendPoint(
    val key: String,
    val shortLabel: String,
    val fullLabel: String,
    val totalAmount: Double,
    val vatAmount: Double,
    val count: Int
)

private data class CategorySpendSlice(
    val category: ExpenseCategory,
    val amount: Double,
    val count: Int,
    val sharePercent: Float
)

private data class VendorSpendSummary(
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
    onSavePdfReportToUri: (Uri, ReceiptPdfReportPayload) -> Unit = { _, _ -> }
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val trLocale = remember { Locale("tr", "TR") }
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
        maxAmountInput.isNotBlank()

    val filteredReceiptDocs = remember(
        receiptDocs,
        selectedDatePreset,
        minDateCutoffMs,
        selectedExpenseCategory,
        selectedAmountPreset,
        minAmountInput,
        maxAmountInput
    ) {
        val customMin = parseFlexibleAmount(minAmountInput).takeIf { it > 0.0 }
        val customMax = parseFlexibleAmount(maxAmountInput).takeIf { it > 0.0 }
        receiptDocs.filter { docWithPages ->
            val doc = docWithPages.document
            val categoryMatches = selectedExpenseCategory == null ||
                ExpenseCategory.classify(
                    merchant = doc.receiptMerchant,
                    title = doc.title,
                    tags = doc.tags
                ) == selectedExpenseCategory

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

            categoryMatches && dateMatches && amountMatches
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

    val topVendors = remember(currencyDocs) {
        currencyDocs
            .groupBy {
                it.document.receiptMerchant.trim().ifBlank { it.document.title.trim() }.ifBlank { "Diğer" }
            }
            .map { (name, items) ->
                VendorSpendSummary(
                    vendorName = name,
                    amount = items.sumOf { parseFlexibleAmount(it.document.receiptTotal) },
                    count = items.size
                )
            }
            .sortedByDescending { it.amount }
            .take(3)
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
                                savePdfLauncher.launch("Harcama_Butce_Raporu_$stamp.pdf")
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
                                imageVector = Icons.Rounded.ReceiptLong,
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
                            numberFmt = numberFmt
                        )
                    }

                    // Top Vendors Card
                    if (topVendors.isNotEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.Storefront,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "En Çok Harcama Yapılan Satıcılar",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    topVendors.forEach { vendor ->
                                        val ratio = if (totalAmount > 0.0) {
                                            (vendor.amount / totalAmount).toFloat().coerceIn(0f, 1f)
                                        } else 0f
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "${vendor.vendorName} (${vendor.count})",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = "${numberFmt.format(vendor.amount)} $selectedCurrency",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            LinearProgressIndicator(
                                                progress = { ratio },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                            )
                                        }
                                    }
                                }
                            }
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
                            } else {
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

@Composable
private fun produceStateCompatPreview(
    rawPath: String?,
    context: android.content.Context
) = androidx.compose.runtime.produceState<String?>(initialValue = null, rawPath) {
    value = if (rawPath != null) {
        withContext(Dispatchers.IO) {
            VaultSecurityManager.resolveReadablePath(context, rawPath)
        }
    } else null
}

@Composable
private fun MonthlySpendBarChartCard(
    points: List<MonthSpendPoint>,
    selectedMonthKey: String?,
    currency: String,
    numberFmt: NumberFormat,
    compactNumberFmt: NumberFormat,
    onSelectMonth: (String) -> Unit
) {
    val maxVal = remember(points) { (points.maxOfOrNull { it.totalAmount } ?: 0.0).coerceAtLeast(1.0) }
    val selectedPoint = points.firstOrNull { it.key == selectedMonthKey } ?: points.lastOrNull()
    val primaryColor = MaterialTheme.colorScheme.primary
    val mutedColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
    val guideColor = MaterialTheme.colorScheme.outlineVariant

    var chartVisible by remember { mutableStateOf(false) }
    LaunchedEffect(points) { chartVisible = true }
    val animProgress by animateFloatAsState(
        targetValue = if (chartVisible) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "monthly_bar_anim"
    )

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("monthly_spend_chart_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Son 6 Ay Harcama Trendi",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "Maks: ${compactNumberFmt.format(maxVal)} $currency",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (selectedPoint != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = selectedPoint.fullLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${selectedPoint.count} fiş • KDV ${numberFmt.format(selectedPoint.vatAmount)} $currency",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${numberFmt.format(selectedPoint.totalAmount)} $currency",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Bar Chart Canvas + Tap Columns
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 26.dp, top = 6.dp)
                ) {
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    for (step in listOf(0.25f, 0.5f, 0.75f, 1f)) {
                        val y = size.height * (1f - step)
                        drawLine(
                            color = guideColor.copy(alpha = 0.65f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = dashEffect
                        )
                    }

                    if (points.isNotEmpty()) {
                        val slotW = size.width / points.size.toFloat()
                        val barW = (slotW * 0.46f).coerceIn(14.dp.toPx(), 34.dp.toPx())
                        points.forEachIndexed { idx, pt ->
                            val ratio = (pt.totalAmount / maxVal).toFloat().coerceIn(0f, 1f)
                            val barH = if (pt.totalAmount > 0.0) {
                                (size.height * ratio * animProgress).coerceAtLeast(8.dp.toPx())
                            } else {
                                4.dp.toPx()
                            }
                            val x = idx * slotW + (slotW - barW) / 2f
                            val y = size.height - barH
                            val isSelected = pt.key == selectedPoint?.key
                            drawRoundRect(
                                color = if (isSelected) primaryColor else mutedColor,
                                topLeft = Offset(x, y),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    points.forEach { pt ->
                        val isSelected = pt.key == selectedPoint?.key
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelectMonth(pt.key) }
                                .testTag("chart_month_${pt.key}"),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Text(
                                text = pt.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 4.dp),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryDonutChartCard(
    slices: List<CategorySpendSlice>,
    totalAmount: Double,
    currency: String,
    numberFmt: NumberFormat
) {
    var ringVisible by remember { mutableStateOf(false) }
    LaunchedEffect(slices) { ringVisible = true }
    val sweepAnim by animateFloatAsState(
        targetValue = if (ringVisible) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "donut_sweep"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("category_donut_chart_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.PieChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Kategoriye Göre Harcama Dağılımı",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(126.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 20.dp.toPx()
                        val pad = strokeWidth / 2f
                        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = strokeWidth)
                        )
                        var startAngle = -90f
                        val gap = if (slices.size > 1) 3f else 0f
                        slices.forEach { slice ->
                            val rawSweep = (slice.sharePercent / 100f) * 360f * sweepAnim
                            val drawSweep = (rawSweep - gap).coerceAtLeast(1.5f)
                            drawArc(
                                color = slice.category.color,
                                startAngle = startAngle,
                                sweepAngle = drawSweep,
                                useCenter = false,
                                topLeft = Offset(pad, pad),
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                            )
                            startAngle += rawSweep
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${slices.size} grup",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = numberFmt.format(totalAmount),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = currency,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    slices.forEach { slice ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(slice.category.color)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = slice.category.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${numberFmt.format(slice.amount)} $currency",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "%${slice.sharePercent.toInt()}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = slice.category.color
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildLastSixMonthsSpend(
    docs: List<DocumentWithPages>,
    locale: Locale
): List<MonthSpendPoint> {
    val shortFmt = SimpleDateFormat("MMM", locale)
    val fullFmt = SimpleDateFormat("MMMM yyyy", locale)
    val keyFmt = SimpleDateFormat("yyyy-MM", Locale.US)

    val cal = Calendar.getInstance()
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)

    val months = (5 downTo 0).map { back ->
        val c = (cal.clone() as Calendar).apply { add(Calendar.MONTH, -back) }
        val d = c.time
        Triple(keyFmt.format(d), shortFmt.format(d), fullFmt.format(d))
    }

    val totals = mutableMapOf<String, Double>()
    val vats = mutableMapOf<String, Double>()
    val counts = mutableMapOf<String, Int>()

    docs.forEach { dwp ->
        val ts = parseReceiptDateMs(dwp.document.receiptDate, dwp.document.updatedAt)
        val bucketKey = keyFmt.format(Date(ts))
        totals[bucketKey] = (totals[bucketKey] ?: 0.0) + parseFlexibleAmount(dwp.document.receiptTotal)
        vats[bucketKey] = (vats[bucketKey] ?: 0.0) + parseFlexibleAmount(dwp.document.receiptVat)
        counts[bucketKey] = (counts[bucketKey] ?: 0) + 1
    }

    return months.map { (key, shortLabel, fullLabel) ->
        MonthSpendPoint(
            key = key,
            shortLabel = shortLabel.replaceFirstChar { it.uppercaseChar() },
            fullLabel = fullLabel.replaceFirstChar { it.uppercaseChar() },
            totalAmount = totals[key] ?: 0.0,
            vatAmount = vats[key] ?: 0.0,
            count = counts[key] ?: 0
        )
    }
}

private fun buildCategoryBreakdown(
    docs: List<DocumentWithPages>,
    grandTotal: Double
): List<CategorySpendSlice> {
    if (docs.isEmpty()) return emptyList()
    val byCat = docs.groupBy {
        ExpenseCategory.classify(it.document.receiptMerchant, it.document.title, it.document.tags)
    }
    return byCat.entries
        .map { (cat, list) ->
            val sum = list.sumOf { parseFlexibleAmount(it.document.receiptTotal) }
            val pct = if (grandTotal > 0.0) ((sum / grandTotal) * 100.0).toFloat().coerceIn(0f, 100f) else 0f
            CategorySpendSlice(
                category = cat,
                amount = sum,
                count = list.size,
                sharePercent = pct
            )
        }
        .filter { it.amount > 0.0 || it.count > 0 }
        .sortedByDescending { it.amount }
}

private fun parseReceiptDateMs(raw: String, fallbackMs: Long): Long {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return fallbackMs
    val trLocale = Locale("tr", "TR")
    val patterns = listOf(
        "dd.MM.yyyy" to Locale.US,
        "dd/MM/yyyy" to Locale.US,
        "dd-MM-yyyy" to Locale.US,
        "yyyy-MM-dd" to Locale.US,
        "d.M.yyyy" to Locale.US,
        "dd MMM yyyy" to trLocale,
        "d MMM yyyy" to trLocale
    )
    for ((pattern, loc) in patterns) {
        val parsed = runCatching {
            SimpleDateFormat(pattern, loc).apply { isLenient = false }.parse(trimmed)
        }.getOrNull()
        if (parsed != null) return parsed.time
    }
    return fallbackMs
}

@Composable
private fun ReportMetricCard(
    label: String,
    value: String,
    subtext: String,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            1.dp,
            if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlighted) {
                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (highlighted) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtext,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlighted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AiBudgetVatInsightsCard(
    budgetAiState: ReceiptBudgetAiUiState,
    selectedCurrency: String,
    currentMonthSpend: Double,
    budgetTargetAmount: Double,
    docCountForAi: Int,
    numberFmt: NumberFormat,
    onBudgetInputChange: (String) -> Unit,
    onRunAnalysis: () -> Unit,
    onClearAnalysis: () -> Unit
) {
    val accent = Color(0xFF0F766E)
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("receipt_ai_budget_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accent.copy(alpha = 0.14f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "YZ KDV, Gider Türü & Bütçe Analizi",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Vergi oranları, gider dağılımı ve ay sonu bütçe tahmini",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (budgetAiState.result != null) {
                    TextButton(
                        onClick = onClearAnalysis,
                        modifier = Modifier.testTag("receipt_ai_budget_clear")
                    ) {
                        Text("Temizle")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = budgetAiState.monthlyBudgetInput,
                    onValueChange = onBudgetInputChange,
                    label = { Text("Aylık Bütçe Limiti ($selectedCurrency)") },
                    placeholder = { Text("Örn: 15000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("receipt_monthly_budget_input")
                )
                Button(
                    onClick = onRunAnalysis,
                    enabled = !budgetAiState.isLoading && docCountForAi > 0,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("receipt_ai_budget_run_button")
                ) {
                    if (budgetAiState.isLoading) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("YZ Analiz")
                    }
                }
            }
            Text(
                text = "Bütçe limiti otomatik kaydedilir; %80 ve %100 aşımında ana ekranda uyarı gösterilir.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (budgetTargetAmount > 0.0) {
                val ratio = (currentMonthSpend / budgetTargetAmount).toFloat().coerceIn(0f, 1.5f)
                val progress = ratio.coerceIn(0f, 1f)
                val pctInt = (ratio * 100f).toInt()
                val barColor = when {
                    ratio >= 1f -> MaterialTheme.colorScheme.error
                    ratio >= 0.8f -> Color(0xFFD97706)
                    else -> accent
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = barColor.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, barColor.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Bu Ay: ${numberFmt.format(currentMonthSpend)} / ${numberFmt.format(budgetTargetAmount)} $selectedCurrency",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "%$pctInt",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = barColor
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            color = barColor,
                            trackColor = barColor.copy(alpha = 0.18f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }

            budgetAiState.errorMessage?.let { err ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            budgetAiState.result?.let { res ->
                AiBudgetResultContent(result = res, accent = accent)
            }
        }
    }
}

@Composable
private fun AiBudgetResultContent(
    result: AiBudgetAnalysisResult,
    accent: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HorizontalDivider()

        if (result.summary.isNotBlank()) {
            Text(
                text = result.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (result.effectiveVatRateText.isNotBlank() || result.totalVatText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = 0.09f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(9.dp)) {
                        Text("Etkin KDV Yükü", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = result.effectiveVatRateText.ifBlank { result.totalVatText },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                        if (result.totalVatText.isNotBlank() && result.effectiveVatRateText.isNotBlank()) {
                            Text(
                                text = result.totalVatText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            if (result.projectedMonthSpendText.isNotBlank() || result.budgetStatusLabel.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(9.dp)) {
                        Text("Ay Sonu Tahmini", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = result.projectedMonthSpendText.ifBlank { result.monthlyAverageText },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        if (result.budgetStatusLabel.isNotBlank()) {
                            Text(
                                text = result.budgetStatusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        if (result.taxDeductionSummary.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                    Text(
                        text = result.taxDeductionSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (result.categoryBreakdown.isNotEmpty()) {
            Text(
                text = "YZ Gider Türü & KDV Dağılımı",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                result.categoryBreakdown.forEach { cat ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = cat.categoryName,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${cat.totalAmountText} (%${cat.sharePercent})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                            }
                            if (cat.vatRateHint.isNotBlank() || cat.note.isNotBlank()) {
                                Text(
                                    text = listOf(cat.vatRateHint, cat.note).filter { it.isNotBlank() }.joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        if (result.potentialSavingsText.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("receipt_ai_potential_savings_card")
            ) {
                Row(
                    modifier = Modifier.padding(11.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TrendingDown,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tahmini Aylık Tasarruf Potansiyeli",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = result.potentialSavingsText,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }
                }
            }
        }

        if (result.anomalies.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.32f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("receipt_ai_anomalies_card")
            ) {
                Column(
                    modifier = Modifier.padding(11.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Anormal Harcama & Sapma Tespiti (${result.anomalies.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    result.anomalies.forEach { anomaly ->
                        val sevNorm = anomaly.severity.trim().uppercase(Locale.US)
                        val (sevLabel, sevBg, sevFg) = when {
                            "YUK" in sevNorm || "HIGH" in sevNorm -> Triple(
                                "Yüksek",
                                MaterialTheme.colorScheme.errorContainer,
                                MaterialTheme.colorScheme.onErrorContainer
                            )
                            "BIL" in sevNorm || "INFO" in sevNorm || "DUS" in sevNorm -> Triple(
                                "Bilgi",
                                MaterialTheme.colorScheme.secondaryContainer,
                                MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            else -> Triple(
                                "Orta",
                                Color(0xFFFEF3C7),
                                Color(0xFF92400E)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(9.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = anomaly.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = sevBg
                                    ) {
                                        Text(
                                            text = sevLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = sevFg,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                if (anomaly.amountText.isNotBlank()) {
                                    Text(
                                        text = anomaly.amountText,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                if (anomaly.reason.isNotBlank()) {
                                    Text(
                                        text = anomaly.reason,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (result.alerts.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                        Text("Bütçe & KDV Uyarıları", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                    }
                    result.alerts.forEach { alert ->
                        Text("• $alert", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        if (result.savingsTips.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Savings, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                        Text("Tasarruf & Vergi Önerileri", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = accent)
                    }
                    result.savingsTips.forEach { tip ->
                        Text("• $tip", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}

