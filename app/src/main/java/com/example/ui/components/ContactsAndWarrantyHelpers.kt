package com.example.ui.components

import com.example.scanner.SavedContactRecord
import java.util.Locale

enum class ContactQuickFilter(val label: String) {
    ALL("Tümü"),
    WITH_PHONE("Telefonlu"),
    WITH_EMAIL("E-postalı"),
    WITH_COMPANY("Şirketli")
}

enum class ContactSortOption(val label: String) {
    NEWEST("En Yeni"),
    NAME_AZ("A-Z"),
    COMPANY("Şirket")
}

fun filterAndSortContacts(
    contacts: List<SavedContactRecord>,
    query: String,
    filter: ContactQuickFilter,
    sortOption: ContactSortOption,
    locale: Locale = Locale.forLanguageTag("tr-TR")
): List<SavedContactRecord> {
    val tokens = normalizeTurkishSearch(query).split(' ').filter { it.isNotBlank() }
    val filtered = contacts.filter { c ->
        val matchesFilter = when (filter) {
            ContactQuickFilter.ALL -> true
            ContactQuickFilter.WITH_PHONE -> c.phone.isNotBlank()
            ContactQuickFilter.WITH_EMAIL -> c.email.isNotBlank()
            ContactQuickFilter.WITH_COMPANY -> c.company.isNotBlank()
        }
        val matchesQuery = tokens.isEmpty() || run {
            val haystack = normalizeTurkishSearch(
                "${c.fullName} ${c.company} ${c.role} ${c.phone} ${c.email} ${c.address} ${c.notes}"
            )
            tokens.all { haystack.contains(it) }
        }
        matchesFilter && matchesQuery
    }
    return when (sortOption) {
        ContactSortOption.NEWEST -> filtered.sortedByDescending { it.createdAt }
        ContactSortOption.NAME_AZ -> filtered.sortedBy { it.fullName.lowercase(locale) }
        ContactSortOption.COMPANY -> filtered.sortedWith(
            compareBy<SavedContactRecord>(
                { it.company.isBlank() },
                { it.company.lowercase(locale) },
                { it.fullName.lowercase(locale) }
            )
        )
    }
}

fun formatContactsDirectorySummary(contacts: List<SavedContactRecord>): String = buildString {
    appendLine("docscanner — Kartvizit Rehberi Özeti (${contacts.size} kişi)")
    contacts.forEach { c ->
        val parts = listOfNotNull(
            c.fullName,
            c.company.takeIf { it.isNotBlank() },
            c.role.takeIf { it.isNotBlank() },
            c.phone.takeIf { it.isNotBlank() }?.let { "Tel: $it" },
            c.email.takeIf { it.isNotBlank() }?.let { "E-posta: $it" }
        )
        appendLine("• ${parts.joinToString(" | ")}")
    }
}

enum class WarrantySectionFilter(val label: String) {
    ALL("Tümü"),
    STEPS("Adımlar"),
    WARNINGS("Uyarılar")
}

data class WarrantyProgressSummary(
    val completedCount: Int,
    val totalCount: Int,
    val progressFraction: Float,
    val percentLabel: String
)

fun filterWarrantyItems(items: List<String>, query: String): List<String> {
    val tokens = normalizeTurkishSearch(query).split(' ').filter { it.isNotBlank() }
    if (tokens.isEmpty()) return items
    return items.filter { item ->
        val haystack = normalizeTurkishSearch(item)
        tokens.all { haystack.contains(it) }
    }
}

fun matchesWarrantyText(text: String, query: String): Boolean {
    val tokens = normalizeTurkishSearch(query).split(' ').filter { it.isNotBlank() }
    if (tokens.isEmpty()) return true
    val haystack = normalizeTurkishSearch(text)
    return tokens.all { haystack.contains(it) }
}

fun computeWarrantyStepProgress(
    totalSteps: Int,
    completedIndices: Set<Int>
): WarrantyProgressSummary {
    if (totalSteps <= 0) {
        return WarrantyProgressSummary(0, 0, 0f, "%0")
    }
    val validDone = completedIndices.count { it in 0 until totalSteps }
    val fraction = (validDone.toFloat() / totalSteps.toFloat()).coerceIn(0f, 1f)
    return WarrantyProgressSummary(
        completedCount = validDone,
        totalCount = totalSteps,
        progressFraction = fraction,
        percentLabel = "%${(fraction * 100).toInt()}"
    )
}
