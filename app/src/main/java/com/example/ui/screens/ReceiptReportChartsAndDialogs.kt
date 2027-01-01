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


@Composable
internal fun produceStateCompatPreview(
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
internal fun MonthlySpendBarChartCard(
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
internal fun CategoryDonutChartCard(
    slices: List<CategorySpendSlice>,
    totalAmount: Double,
    currency: String,
    numberFmt: NumberFormat,
    onCopyCategoryTotals: () -> Unit = {}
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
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
                if (slices.isNotEmpty()) {
                    TextButton(
                        onClick = onCopyCategoryTotals,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("receipt_copy_category_totals_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Kopyala")
                    }
                }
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

internal fun buildLastSixMonthsSpend(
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

internal fun buildCategoryBreakdown(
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

internal fun parseReceiptDateMs(raw: String, fallbackMs: Long): Long {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return fallbackMs
    val trLocale = Locale.forLanguageTag("tr-TR")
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
internal fun ReportMetricCard(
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
internal fun QuickReceiptEditDialog(
    docWithPages: DocumentWithPages,
    defaultCurrency: String,
    onDismiss: () -> Unit,
    onSave: (merchant: String, dateText: String, vat: String, total: String, currency: String) -> Unit
) {
    val doc = docWithPages.document
    var merchant by remember(doc.id) { mutableStateOf(doc.receiptMerchant) }
    var total by remember(doc.id) { mutableStateOf(doc.receiptTotal) }
    var vat by remember(doc.id) { mutableStateOf(doc.receiptVat) }
    var dateText by remember(doc.id) { mutableStateOf(doc.receiptDate) }
    var currency by remember(doc.id) {
        mutableStateOf(doc.receiptCurrency.ifBlank { defaultCurrency.ifBlank { "TL" } })
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = doc.title.ifBlank { "Fiş Bilgilerini Düzenle" },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("receipt_edit_dialog")
            ) {
                OutlinedTextField(
                    value = merchant,
                    onValueChange = { merchant = it },
                    label = { Text("Satıcı / İşletme") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("receipt_edit_merchant_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = total,
                        onValueChange = { total = it },
                        label = { Text("Toplam Tutar") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("receipt_edit_total_input")
                    )
                    OutlinedTextField(
                        value = vat,
                        onValueChange = { vat = it },
                        label = { Text("KDV") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("receipt_edit_vat_input")
                    )
                }
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text("Tarih (Örn: 26.12.2026)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("receipt_edit_date_input")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("TL", "USD", "EUR", "GBP")) { code ->
                        FilterChip(
                            selected = currency.equals(code, ignoreCase = true),
                            onClick = { currency = code },
                            label = { Text(code) },
                            modifier = Modifier.testTag("receipt_edit_currency_$code")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(merchant, dateText, vat, total, currency) },
                modifier = Modifier.testTag("receipt_edit_save_button")
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}


