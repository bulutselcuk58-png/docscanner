package com.example.ui.components

import com.example.scanner.MeetingActionItem
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class ReceiptBudgetAlertLevel {
    NONE,
    APPROACHING,
    EXCEEDED
}

data class ReceiptBudgetAlert(
    val level: ReceiptBudgetAlertLevel,
    val percentUsed: Int,
    val message: String
)

private fun formatTrCurrency(amount: Double, currency: String): String {
    val fmt = NumberFormat.getNumberInstance(Locale.forLanguageTag("tr-TR")).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    return "${fmt.format(amount)} ${currency.ifBlank { "TL" }}"
}

/**
 * Evaluates monthly spend against target budget and returns a concise Turkish warning alert.
 */
fun evaluateReceiptBudgetAlert(
    currentMonthSpend: Double,
    budgetTarget: Double,
    currency: String
): ReceiptBudgetAlert {
    if (budgetTarget <= 0.0) {
        return ReceiptBudgetAlert(ReceiptBudgetAlertLevel.NONE, 0, "")
    }
    val safeSpend = currentMonthSpend.coerceAtLeast(0.0)
    val ratio = safeSpend / budgetTarget
    val pct = (ratio * 100.0).roundToInt()
    val diff = budgetTarget - safeSpend
    return when {
        ratio >= 1.0 -> ReceiptBudgetAlert(
            level = ReceiptBudgetAlertLevel.EXCEEDED,
            percentUsed = pct,
            message = "Aylık bütçe aşıldı (%$pct). Limit üzeri: ${formatTrCurrency(abs(diff), currency)}."
        )
        ratio >= 0.8 -> ReceiptBudgetAlert(
            level = ReceiptBudgetAlertLevel.APPROACHING,
            percentUsed = pct,
            message = "Bütçe limitine yaklaşıldı (%$pct). Kalan: ${formatTrCurrency(diff, currency)}."
        )
        else -> ReceiptBudgetAlert(
            level = ReceiptBudgetAlertLevel.NONE,
            percentUsed = pct,
            message = "Bütçe dahilinde (%$pct). Kalan: ${formatTrCurrency(diff, currency)}."
        )
    }
}

/**
 * Turkish-aware search matching across receipt title, merchant, tags, and category label.
 */
fun matchesReceiptSearchQuery(
    query: String,
    title: String,
    merchant: String,
    tags: String,
    categoryLabel: String
): Boolean {
    val needle = normalizeTurkishSearch(query)
    if (needle.isEmpty()) return true
    val haystack = normalizeTurkishSearch("$title $merchant $tags $categoryLabel")
    return haystack.contains(needle)
}

/**
 * Formats a concise Turkish spending report summary suitable for clipboard copy or sharing.
 */
fun formatReceiptReportSummary(
    currency: String,
    docCount: Int,
    totalAmount: Double,
    totalVat: Double,
    filterSummary: String,
    topCategoryLabel: String? = null,
    budgetAlert: ReceiptBudgetAlert? = null
): String {
    val safeCurrency = currency.ifBlank { "TL" }
    return buildString {
        appendLine("Harcama Raporu Özeti ($safeCurrency)")
        appendLine("Kapsam: ${filterSummary.ifBlank { "Tümü" }}")
        appendLine("Belge sayısı: $docCount")
        appendLine("Toplam harcama: ${formatTrCurrency(totalAmount, safeCurrency)}")
        if (totalVat > 0.0) {
            appendLine("Toplam KDV: ${formatTrCurrency(totalVat, safeCurrency)}")
        }
        if (!topCategoryLabel.isNullOrBlank()) {
            appendLine("En yüksek kategori: $topCategoryLabel")
        }
        if (budgetAlert != null && budgetAlert.level != ReceiptBudgetAlertLevel.NONE) {
            appendLine("Bütçe uyarısı: ${budgetAlert.message}")
        }
    }.trim()
}

/**
 * Returns only pending (not completed) meeting action items while preserving original order.
 */
fun extractPendingMeetingActions(
    items: List<MeetingActionItem>,
    completedIndices: Set<Int>
): List<MeetingActionItem> {
    return items.filterIndexed { index, _ -> index !in completedIndices }
}

/**
 * Formats open meeting action items for one-tap clipboard copy. Returns empty when none are pending.
 */
fun formatPendingMeetingActionsForCopy(
    meetingTitle: String,
    items: List<MeetingActionItem>,
    completedIndices: Set<Int>
): String {
    val pending = extractPendingMeetingActions(items, completedIndices)
    if (pending.isEmpty()) return ""
    val headerTitle = meetingTitle.trim().ifBlank { "Toplantı" }
    return buildString {
        appendLine("Açık Görevler — $headerTitle (${pending.size})")
        pending.forEachIndexed { idx, item ->
            val taskText = item.task.trim().ifBlank { "Görev ${idx + 1}" }
            val meta = buildList {
                item.owner.trim().takeIf { it.isNotEmpty() }?.let { add("Sorumlu: $it") }
                item.dueDate.trim().takeIf { it.isNotEmpty() }?.let { add("Tarih: $it") }
            }.joinToString(" • ")
            if (meta.isNotEmpty()) {
                appendLine("${idx + 1}. $taskText ($meta)")
            } else {
                appendLine("${idx + 1}. $taskText")
            }
        }
    }.trim()
}

/**
 * Formats a concise Turkish meeting summary with open action items for quick sharing.
 */
fun formatMeetingQuickShareSummary(
    meetingTitle: String,
    summary: String,
    items: List<MeetingActionItem>,
    completedIndices: Set<Int>
): String {
    val title = meetingTitle.trim().ifBlank { "Toplantı Özeti" }
    val pendingText = formatPendingMeetingActionsForCopy(title, items, completedIndices)
    return buildString {
        appendLine(title)
        if (summary.isNotBlank()) {
            appendLine()
            appendLine(summary.trim())
        }
        if (pendingText.isNotBlank()) {
            appendLine()
            appendLine(pendingText)
        }
    }.trim()
}

data class ReceiptCategoryCopyEntry(
    val label: String,
    val amount: Double,
    val count: Int,
    val sharePercent: Float
)

/**
 * Formats spending category breakdown totals sorted by spend descending for one-tap clipboard copy.
 */
fun formatReceiptCategoryTotalsForCopy(
    currency: String,
    totalSpend: Double,
    entries: List<ReceiptCategoryCopyEntry>
): String {
    if (entries.isEmpty()) return ""
    val safeCurrency = currency.ifBlank { "TL" }
    val sorted = entries.sortedByDescending { it.amount }
    return buildString {
        appendLine("Kategoriye Göre Harcama Toplamları ($safeCurrency)")
        appendLine("Genel Toplam: ${formatTrCurrency(totalSpend, safeCurrency)}")
        sorted.forEach { entry ->
            val pct = entry.sharePercent.roundToInt().coerceIn(0, 100)
            appendLine("• ${entry.label}: ${formatTrCurrency(entry.amount, safeCurrency)} (%$pct • ${entry.count} fiş)")
        }
    }.trim()
}

