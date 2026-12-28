package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.scanner.parseFlexibleAmount
import com.example.ui.theme.AmberHighlightLight
import com.example.ui.theme.CategoryHealthColor
import com.example.ui.theme.CategoryShoppingColor
import com.example.ui.theme.CategoryUtilitiesColor
import com.example.ui.theme.ChartBlue
import com.example.ui.theme.ChartEmerald
import com.example.ui.theme.OpticalTealLight
import com.example.ui.theme.ToolAccentSky
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

private enum class TableChartType(val label: String) {
    BAR("Sütun"),
    LINE("Çizgi"),
    DONUT("Halka")
}

private data class ChartDataPoint(
    val label: String,
    val value: Double,
    val color: Color
)

private val ChartPalette = listOf(
    OpticalTealLight,
    ToolAccentSky,
    CategoryUtilitiesColor,
    AmberHighlightLight,
    CategoryHealthColor,
    ChartBlue,
    ChartEmerald,
    CategoryShoppingColor
)

/**
 * Automatically detects numeric columns from extracted table data and renders
 * interactive native Compose Canvas charts (Bar, Line, Donut) with KPI summary pills.
 */
@Composable
fun TableChartCard(
    headers: List<String>,
    rows: List<List<String>>,
    modifier: Modifier = Modifier
) {
    val colCount = remember(headers, rows) {
        maxOf(headers.size, rows.maxOfOrNull { it.size } ?: 0)
    }

    val numericColumns = remember(colCount, rows) {
        (0 until colCount).filter { col ->
            val numericCount = rows.count { row ->
                val raw = row.getOrElse(col) { "" }.trim()
                raw.any { it.isDigit() } && parseFlexibleAmount(raw) > 0.0
            }
            numericCount >= 2 || (rows.size == 1 && numericCount == 1)
        }
    }

    if (numericColumns.isEmpty() || rows.isEmpty()) return

    val labelCandidates = remember(colCount, numericColumns) {
        val nonNum = (0 until colCount).filter { it !in numericColumns }
        if (nonNum.isNotEmpty()) nonNum else (0 until colCount).toList()
    }

    var selectedChartType by remember { mutableStateOf(TableChartType.BAR) }
    var selectedLabelCol by remember(labelCandidates) {
        mutableIntStateOf(labelCandidates.firstOrNull() ?: 0)
    }
    var selectedValueCol by remember(numericColumns) {
        mutableIntStateOf(numericColumns.first())
    }
    var selectedIndex by remember(selectedValueCol, selectedLabelCol, rows) {
        mutableStateOf<Int?>(null)
    }

    val trLocale = remember { Locale.forLanguageTag("tr-TR") }
    val numFmt = remember {
        NumberFormat.getNumberInstance(trLocale).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 2
        }
    }

    val dataPoints = remember(rows, selectedLabelCol, selectedValueCol) {
        rows.mapIndexedNotNull { idx, row ->
            val value = parseFlexibleAmount(row.getOrElse(selectedValueCol) { "" })
            if (value <= 0.0) return@mapIndexedNotNull null
            val rawLabel = row.getOrElse(selectedLabelCol) { "" }.trim()
            val label = rawLabel.ifBlank { "Satır ${idx + 1}" }
            ChartDataPoint(
                label = label,
                value = value,
                color = ChartPalette[idx % ChartPalette.size]
            )
        }.take(16)
    }

    if (dataPoints.isEmpty()) return

    val total = remember(dataPoints) { dataPoints.sumOf { it.value } }
    val avg = remember(dataPoints, total) { if (dataPoints.isNotEmpty()) total / dataPoints.size else 0.0 }
    val maxPoint = remember(dataPoints) { dataPoints.maxByOrNull { it.value } }
    val minPoint = remember(dataPoints) { dataPoints.minByOrNull { it.value } }
    val animProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow),
        label = "table_chart_anim"
    )

    val valueColName = headers.getOrElse(selectedValueCol) { "Sütun ${selectedValueCol + 1}" }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("table_chart_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Otomatik Veri Grafiği",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$valueColName • ${dataPoints.size} veri noktası",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Chart Type Selector
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(TableChartType.entries) { _, chartType ->
                    FilterChip(
                        selected = selectedChartType == chartType,
                        onClick = { selectedChartType = chartType },
                        leadingIcon = {
                            Icon(
                                imageVector = when (chartType) {
                                    TableChartType.BAR -> Icons.Rounded.BarChart
                                    TableChartType.LINE -> Icons.AutoMirrored.Rounded.ShowChart
                                    TableChartType.DONUT -> Icons.Rounded.PieChart
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(chartType.label) },
                        modifier = Modifier.testTag("table_chart_type_${chartType.name.lowercase(Locale.US)}")
                    )
                }
            }

            // Numeric Column Picker (when multiple numeric columns exist)
            if (numericColumns.size > 1) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Değer Sütunu",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemsIndexed(numericColumns) { _, colIdx ->
                            val colTitle = headers.getOrElse(colIdx) { "Sütun ${colIdx + 1}" }
                            FilterChip(
                                selected = selectedValueCol == colIdx,
                                onClick = { selectedValueCol = colIdx },
                                label = { Text(colTitle, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }

            // KPI Summary Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MiniChartKpi("Toplam", numFmt.format(total), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                MiniChartKpi("Ortalama", numFmt.format(avg), ToolAccentSky, Modifier.weight(1f))
                MiniChartKpi("En Yüksek", maxPoint?.let { numFmt.format(it.value) } ?: "—", ChartEmerald, Modifier.weight(1f))
                MiniChartKpi("En Düşük", minPoint?.let { numFmt.format(it.value) } ?: "—", AmberHighlightLight, Modifier.weight(1f))
            }

            // Interactive Tooltip for tapped item
            selectedIndex?.let { idx ->
                dataPoints.getOrNull(idx)?.let { pt ->
                    val share = if (total > 0.0) (pt.value / total * 100.0) else 0.0
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = pt.color.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, pt.color.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(pt.color)
                                )
                                Text(
                                    text = pt.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${numFmt.format(pt.value)} (%${numFmt.format(share)})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = pt.color
                            )
                        }
                    }
                }
            }

            // Chart Canvas
            val gridLineColor = MaterialTheme.colorScheme.outlineVariant
            val primaryColor = MaterialTheme.colorScheme.primary
            val surfaceBg = MaterialTheme.colorScheme.surface
            when (selectedChartType) {
                TableChartType.BAR -> {
                    val maxVal = (dataPoints.maxOfOrNull { it.value } ?: 1.0).coerceAtLeast(1.0)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                            .pointerInput(dataPoints) {
                                detectTapGestures { offset ->
                                    if (dataPoints.isNotEmpty()) {
                                        val step = size.width / dataPoints.size.toFloat()
                                        val tapped = (offset.x / step).toInt().coerceIn(0, dataPoints.lastIndex)
                                        selectedIndex = if (selectedIndex == tapped) null else tapped
                                    }
                                }
                            }
                    ) {
                        val chartBottom = size.height - 10f
                        val chartTop = 12f
                        val chartH = chartBottom - chartTop
                        val dashed = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                        listOf(0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                            val ly = chartBottom - chartH * frac
                            drawLine(
                                color = gridLineColor.copy(alpha = 0.55f),
                                start = Offset(0f, ly),
                                end = Offset(size.width, ly),
                                strokeWidth = 1f,
                                pathEffect = dashed
                            )
                        }
                        val slotW = size.width / dataPoints.size.toFloat()
                        val barW = (slotW * 0.56f).coerceIn(10f, 52f)
                        dataPoints.forEachIndexed { idx, pt ->
                            val ratio = (pt.value / maxVal).toFloat().coerceIn(0.03f, 1f) * animProgress
                            val bh = chartH * ratio
                            val left = idx * slotW + (slotW - barW) / 2f
                            val isSelected = selectedIndex == idx
                            val barColor = if (selectedIndex == null || isSelected) pt.color else pt.color.copy(alpha = 0.35f)
                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset(left, chartBottom - bh),
                                size = Size(barW, bh),
                                cornerRadius = CornerRadius(10f, 10f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        dataPoints.forEachIndexed { idx, pt ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { selectedIndex = if (selectedIndex == idx) null else idx }
                                    .padding(horizontal = 2.dp)
                            ) {
                                Text(
                                    text = pt.label.take(7),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selectedIndex == idx) pt.color else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (selectedIndex == idx) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                TableChartType.LINE -> {
                    val maxVal = (dataPoints.maxOfOrNull { it.value } ?: 1.0).coerceAtLeast(1.0)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                            .pointerInput(dataPoints) {
                                detectTapGestures { offset ->
                                    if (dataPoints.size >= 2) {
                                        val padX = 24f
                                        val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                                        val nearest = dataPoints.indices.minByOrNull { idx ->
                                            val px = padX + usableW * idx / (dataPoints.lastIndex.toFloat())
                                            abs(offset.x - px)
                                        }
                                        selectedIndex = if (selectedIndex == nearest) null else nearest
                                    } else {
                                        selectedIndex = 0
                                    }
                                }
                            }
                    ) {
                        val padX = 24f
                        val chartTop = 16f
                        val chartBottom = size.height - 14f
                        val chartH = chartBottom - chartTop
                        val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                        val dashed = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                        listOf(0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                            val ly = chartBottom - chartH * frac
                            drawLine(
                                color = gridLineColor.copy(alpha = 0.55f),
                                start = Offset(padX, ly),
                                end = Offset(size.width - padX, ly),
                                strokeWidth = 1f,
                                pathEffect = dashed
                            )
                        }
                        val pts = dataPoints.mapIndexed { idx, pt ->
                            val px = if (dataPoints.size == 1) size.width / 2f
                            else padX + usableW * idx / dataPoints.lastIndex.toFloat()
                            val py = chartBottom - (pt.value / maxVal).toFloat().coerceIn(0f, 1f) * chartH * animProgress
                            Offset(px, py)
                        }
                        if (pts.size >= 2) {
                            val linePath = Path().apply {
                                moveTo(pts.first().x, pts.first().y)
                                for (i in 1 until pts.size) {
                                    lineTo(pts[i].x, pts[i].y)
                                }
                            }
                            val fillPath = Path().apply {
                                addPath(linePath)
                                lineTo(pts.last().x, chartBottom)
                                lineTo(pts.first().x, chartBottom)
                                close()
                            }
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(primaryColor.copy(alpha = 0.25f), Color.Transparent),
                                    startY = chartTop,
                                    endY = chartBottom
                                )
                            )
                            drawPath(
                                path = linePath,
                                color = primaryColor,
                                style = Stroke(width = 5f, cap = StrokeCap.Round)
                            )
                        }
                        pts.forEachIndexed { idx, off ->
                            val isSel = selectedIndex == idx
                            drawCircle(
                                color = surfaceBg,
                                radius = if (isSel) 11f else 7f,
                                center = off
                            )
                            drawCircle(
                                color = if (isSel) dataPoints[idx].color else primaryColor,
                                radius = if (isSel) 8f else 5f,
                                center = off
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = dataPoints.first().label.take(14),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (dataPoints.size >= 3) {
                            Text(
                                text = dataPoints[dataPoints.size / 2].label.take(14),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (dataPoints.size >= 2) {
                            Text(
                                text = dataPoints.last().label.take(14),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                TableChartType.DONUT -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(136.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(136.dp)) {
                                val strokePx = 28f
                                var startAngle = -90f
                                dataPoints.forEachIndexed { idx, pt ->
                                    val sweep = if (total > 0.0) ((pt.value / total) * 360.0).toFloat() * animProgress else 0f
                                    val isSel = selectedIndex == idx
                                    drawArc(
                                        color = if (selectedIndex == null || isSel) pt.color else pt.color.copy(alpha = 0.3f),
                                        startAngle = startAngle,
                                        sweepAngle = (sweep - 1.5f).coerceAtLeast(1f),
                                        useCenter = false,
                                        style = Stroke(width = if (isSel) strokePx + 6f else strokePx, cap = StrokeCap.Butt)
                                    )
                                    startAngle += sweep
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "Toplam",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = numFmt.format(total),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            dataPoints.take(6).forEachIndexed { idx, pt ->
                                val share = if (total > 0.0) pt.value / total * 100.0 else 0.0
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { selectedIndex = if (selectedIndex == idx) null else idx }
                                        .padding(vertical = 4.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(pt.color)
                                    )
                                    Text(
                                        text = pt.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "%${numFmt.format(share)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = pt.color
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (labelCandidates.size > 1) {
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Etiket:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemsIndexed(labelCandidates) { _, colIdx ->
                            val colTitle = headers.getOrElse(colIdx) { "Sütun ${colIdx + 1}" }
                            FilterChip(
                                selected = selectedLabelCol == colIdx,
                                onClick = { selectedLabelCol = colIdx },
                                label = { Text(colTitle, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniChartKpi(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.08f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
