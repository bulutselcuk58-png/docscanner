package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.widget.Toast
import com.example.core.safeCopyPlainText
import com.example.core.safeSharePlainText
import com.example.data.DocumentWithPages
import com.example.data.FolderEntity
import com.example.scanner.ArchiveCategoryStat
import com.example.scanner.ArchiveMonthStat
import com.example.scanner.ArchiveStatsPdfPayload
import com.example.scanner.DocumentCategory
import com.example.scanner.parseFlexibleAmount
import com.example.ui.components.ArchiveHealthScoreCard
import com.example.ui.components.computeArchiveHealthScore
import com.example.ui.components.formatArchiveStatsShareReport
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchiveStatsScreen(
    allDocuments: List<DocumentWithPages>,
    folders: List<FolderEntity>,
    folderDocCounts: Map<Long, Int>,
    aiInsight: String,
    isGeneratingInsight: Boolean,
    onGenerateInsight: (String) -> Unit,
    onExportPdf: (ArchiveStatsPdfPayload) -> Unit,
    onDeleteEmptyFolders: () -> Unit,
    onOpenQuickCommand: () -> Unit = {},
    pendingDocsCount: Int = 0,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val trLocale = remember { Locale.forLanguageTag("tr-TR") }
    val currencyFmt = remember { NumberFormat.getCurrencyInstance(trLocale) }
    val teal = MaterialTheme.colorScheme.primary
    val indigo = MaterialTheme.colorScheme.secondary
    val amber = MaterialTheme.colorScheme.tertiary
    val sky = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
    val rose = MaterialTheme.colorScheme.error
    val slate = MaterialTheme.colorScheme.onSurfaceVariant

    val totalDocs = allDocuments.size
    val totalPages = remember(allDocuments) { allDocuments.sumOf { it.pages.size } }
    val ocrCount = remember(allDocuments) { allDocuments.count { it.document.extractedText.isNotBlank() } }
    val ocrPercent = if (totalDocs > 0) ((ocrCount * 100f) / totalDocs).toInt() else 0
    val totalSpend = remember(allDocuments) {
        allDocuments.sumOf { parseFlexibleAmount(it.document.receiptTotal) }
    }
    val totalSpendFormatted = remember(totalSpend) {
        if (totalSpend > 0.0) currencyFmt.format(totalSpend) else "0,00 ₺"
    }

    val emptyFolders = remember(folders, folderDocCounts) {
        folders.filter { (folderDocCounts[it.id] ?: 0) == 0 }
    }

    val categoryStats = remember(allDocuments) {
        val catMeta = listOf(
            Triple(DocumentCategory.INVOICE, "Fatura & Fiş", 0xFF0F766E.toInt()),
            Triple(DocumentCategory.CONTRACT, "Sözleşme", 0xFF4F46E5.toInt()),
            Triple(DocumentCategory.ID, "Kimlik", 0xFF0284C7.toInt()),
            Triple(DocumentCategory.NOTES, "Notlar", 0xFFD97706.toInt()),
            Triple(DocumentCategory.REPORT, "Rapor", 0xFFBE123C.toInt()),
            Triple(DocumentCategory.OTHER, "Diğer", 0xFF64748B.toInt())
        )
        catMeta.map { (cat, label, col) ->
            val cnt = allDocuments.count {
                it.document.categoryKey.equals(cat.name, ignoreCase = true)
            }
            ArchiveCategoryStat(label = label, count = cnt, colorHex = col)
        }
    }

    val monthlyStats = remember(allDocuments) {
        val monthFmt = SimpleDateFormat("MMM", trLocale)
        val cal = Calendar.getInstance()
        val buckets = (5 downTo 0).map { offset ->
            val c = (cal.clone() as Calendar).apply {
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, -offset)
            }
            val year = c.get(Calendar.YEAR)
            val month = c.get(Calendar.MONTH)
            val label = monthFmt.format(c.time)
            val cnt = allDocuments.count { d ->
                val dc = Calendar.getInstance().apply { timeInMillis = d.document.createdAt }
                dc.get(Calendar.YEAR) == year && dc.get(Calendar.MONTH) == month
            }
            ArchiveMonthStat(monthLabel = label, count = cnt)
        }
        buckets
    }

    val pdfPayload = remember(
        totalDocs, totalPages, ocrPercent, totalSpendFormatted,
        folders.size, emptyFolders.size, categoryStats, monthlyStats, aiInsight
    ) {
        ArchiveStatsPdfPayload(
            totalDocs = totalDocs,
            totalPages = totalPages,
            ocrCoveragePercent = ocrPercent,
            totalReceiptSpendFormatted = totalSpendFormatted,
            totalFolders = folders.size,
            emptyFoldersCount = emptyFolders.size,
            categoryStats = categoryStats,
            monthlyStats = monthlyStats,
            aiInsight = aiInsight
        )
    }

    val categorizedCount = remember(allDocuments) {
        allDocuments.count { !it.document.categoryKey.equals(DocumentCategory.OTHER.name, ignoreCase = true) }
    }
    val archiveHealth = remember(totalDocs, ocrCount, categorizedCount, pendingDocsCount) {
        computeArchiveHealthScore(
            totalDocs = totalDocs,
            ocrReadyDocs = ocrCount,
            categorizedDocs = categorizedCount,
            pendingDocs = pendingDocsCount
        )
    }
    val shareReportText = remember(
        totalDocs, totalPages, ocrCount, pendingDocsCount, totalSpendFormatted, archiveHealth, categoryStats
    ) {
        formatArchiveStatsShareReport(
            totalDocs = totalDocs,
            totalPages = totalPages,
            ocrReadyDocs = ocrCount,
            pendingDocs = pendingDocsCount,
            totalSpendFormatted = totalSpendFormatted,
            health = archiveHealth,
            categoryStats = categoryStats
        )
    }

    val statsTextSummary = remember(pdfPayload) {
        buildString {
            appendLine("Toplam Belge: $totalDocs, Toplam Sayfa: $totalPages, OCR Oranı: %$ocrPercent")
            appendLine("Toplam Fiş/Fatura Harcaması: $totalSpendFormatted")
            appendLine("Klasörler: ${folders.size} toplam, ${emptyFolders.size} boş")
            appendLine("Kategori dağılımı: " + categoryStats.joinToString(", ") { "${it.label}: ${it.count}" })
            appendLine("Son 6 ay taramalar: " + monthlyStats.joinToString(", ") { "${it.monthLabel}: ${it.count}" })
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("archive_stats_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "Arşiv İstatistik Panosu",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Kategori dağılımı, tarama eğilimi ve harcama özeti",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenQuickCommand,
                        modifier = Modifier.testTag("archive_stats_quick_command_button")
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = "Hızlı komut ve arama")
                    }
                    IconButton(
                        onClick = {
                            safeSharePlainText(
                                context = context,
                                subject = "docscanner Arşiv İstatistik Özeti",
                                text = shareReportText,
                                chooserTitle = "İstatistik Özetini Paylaş",
                                source = "Arşiv İstatistik Paylaşım"
                            )
                        },
                        modifier = Modifier.testTag("archive_stats_topbar_share_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Özeti paylaş")
                    }
                    IconButton(
                        onClick = { onExportPdf(pdfPayload) },
                        modifier = Modifier.testTag("archive_stats_export_pdf_button")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Grafikli PDF İndir", tint = teal)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // KPI Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatsKpiCard("Belge", "$totalDocs", teal, Modifier.weight(1f))
                    StatsKpiCard("Sayfa", "$totalPages", indigo, Modifier.weight(1f))
                    StatsKpiCard("OCR", "%$ocrPercent", sky, Modifier.weight(1f))
                }
            }

            item {
                ArchiveHealthScoreCard(
                    health = archiveHealth,
                    pendingDocs = pendingDocsCount,
                    onCopyReport = {
                        scope.launch {
                            safeCopyPlainText(
                                context = context,
                                clipboard = clipboard,
                                label = "Arşiv İstatistik Özeti",
                                text = shareReportText,
                                source = "Arşiv İstatistik Kopyalama",
                                onSuccess = {
                                    Toast.makeText(context, "Arşiv özeti kopyalandı", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    },
                    onShareReport = {
                        safeSharePlainText(
                            context = context,
                            subject = "docscanner Arşiv İstatistik Özeti",
                            text = shareReportText,
                            chooserTitle = "İstatistik Özetini Paylaş",
                            source = "Arşiv İstatistik Paylaşım"
                        )
                    }
                )
            }

            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Toplam Fiş / Fatura Harcaması",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = totalSpendFormatted,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = amber
                            )
                        }
                        LinearProgressIndicator(
                            progress = { ocrPercent / 100f },
                            color = teal,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                        Text(
                            text = "Metin taraması (OCR) tamamlanan: $ocrCount / $totalDocs belge",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Category Distribution Chart
            item {
                val maxCat = categoryStats.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.BarChart, contentDescription = null, tint = teal, modifier = Modifier.size(19.dp))
                            Text("Kategori Dağılımı", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        categoryStats.forEach { stat ->
                            val frac = stat.count.toFloat() / maxCat.toFloat()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stat.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.width(88.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                ) {
                                    if (stat.count > 0) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(frac.coerceIn(0.05f, 1f))
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(Color(stat.colorHex))
                                        )
                                    }
                                }
                                Text(
                                    text = "${stat.count}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.width(26.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Last 6 Months Activity Bar Chart
            item {
                val maxMonth = monthlyStats.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Son 6 Ay Tarama Aktivitesi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            monthlyStats.forEach { m ->
                                val barFrac = if (m.count > 0) (m.count.toFloat() / maxMonth.toFloat()).coerceIn(0.08f, 1f) else 0.03f
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "${m.count}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (m.count > 0) teal else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .width(24.dp)
                                            .height((88f * barFrac).dp)
                                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                            .background(if (m.count > 0) teal else MaterialTheme.colorScheme.surfaceContainerHigh)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = m.monthLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Empty Folder Cleanup Card
            if (emptyFolders.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = rose.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, rose.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.FolderOff, contentDescription = null, tint = rose)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${emptyFolders.size} boş klasör bulundu",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = rose
                                )
                                Text(
                                    text = emptyFolders.take(3).joinToString(", ") { it.name },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            FilledTonalButton(
                                onClick = onDeleteEmptyFolders,
                                modifier = Modifier.testTag("archive_stats_clean_empty_folders")
                            ) {
                                Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Temizle")
                            }
                        }
                    }
                }
            }

            // AI Monthly Commentary
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, indigo.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = indigo)
                            Text(
                                text = "Aylık Arşiv & Harcama Yorumu (YZ)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (aiInsight.isNotBlank()) {
                            Text(
                                text = aiInsight,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        } else {
                            Text(
                                text = "Tarama alışkanlıklarınızı, kategori yoğunluğunu ve harcama eğilimlerinizi özetleyen kısa bir yapay zeka değerlendirmesi oluşturun.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onGenerateInsight(statsTextSummary) },
                                enabled = !isGeneratingInsight,
                                colors = ButtonDefaults.buttonColors(containerColor = indigo),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("archive_stats_ai_insight_button")
                            ) {
                                if (isGeneratingInsight) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Analiz…")
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (aiInsight.isBlank()) "YZ Yorumu Üret" else "Yenile")
                                }
                            }
                            FilledTonalButton(
                                onClick = { onExportPdf(pdfPayload) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("archive_stats_pdf_cta")
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Grafikli PDF")
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun StatsKpiCard(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = tint.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = tint
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
