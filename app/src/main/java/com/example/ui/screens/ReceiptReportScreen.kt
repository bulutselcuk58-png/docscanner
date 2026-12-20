package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.DocumentWithPages
import com.example.scanner.DocumentCategory
import com.example.scanner.parseFlexibleAmount
import com.example.security.VaultSecurityManager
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
    onBack: () -> Unit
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

    val currencyDocs = remember(analyzedDocs, selectedCurrency) {
        analyzedDocs.filter {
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
                            text = "${receiptDocs.size} belge • ${analyzedDocs.size} analiz edildi",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { onExportCsv(receiptDocs) },
                        enabled = receiptDocs.isNotEmpty(),
                        modifier = Modifier.testTag("receipt_export_csv_icon")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = "CSV İndir / Paylaş")
                    }
                }
            )
        },
        bottomBar = {
            if (receiptDocs.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp,
                    shadowElevation = 6.dp
                ) {
                    Button(
                        onClick = { onExportCsv(receiptDocs) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .height(48.dp)
                            .testTag("receipt_export_csv_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("CSV Harcama Raporu Paylaş (${analyzedDocs.size} Analizli)")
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

                // Summary Metrics Grid
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ReportMetricCard(
                            label = "Analizli Fiş",
                            value = "${analyzedDocs.size} / ${receiptDocs.size}",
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
                    Text(
                        text = "Kayıtlı Fiş ve Faturalar",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                items(receiptDocs, key = { it.document.id }) { docWithPages ->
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
