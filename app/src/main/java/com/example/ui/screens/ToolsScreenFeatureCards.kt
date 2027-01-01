package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.BrandingWatermark
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MergeType
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.ToolGridRow
import com.example.ui.components.ToolItem
import com.example.ui.components.ToolSection

@Composable
internal fun ToolsFeatureBannerCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit,
    emphasized: Boolean = false,
    contentDescription: String? = null,
    borderColor: Color = if (emphasized) accentColor.copy(alpha = 0.28f) else MaterialTheme.colorScheme.outlineVariant
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (emphasized) 14.dp else 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (emphasized) 42.dp else 40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = accentColor,
                    modifier = Modifier.size(if (emphasized) 22.dp else 20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (emphasized) FontWeight.Bold else FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

internal fun LazyListScope.toolsSecondaryBannersSection(
    onPickDoc: (String) -> Unit,
    onOpenMergeDialog: () -> Unit,
    onImportPdf: () -> Unit,
    onOpenIdCardA4: () -> Unit,
    onOpenSignatures: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenCloudArchive: () -> Unit,
    onOpenExpiryDashboard: () -> Unit
) {
    item {
        ToolsFeatureBannerCard(
            title = "Hukuki / Tıbbi Metni Sadeleştir",
            subtitle = "Ağır sözleşme, rapor ve banka evraklarını terim sözlüğüyle sade Türkçeye çevir",
            icon = Icons.AutoMirrored.Rounded.MenuBook,
            accentColor = MaterialTheme.colorScheme.secondary,
            testTag = "tool_plain_language_banner",
            emphasized = true,
            onClick = { onPickDoc("PLAIN_LANGUAGE") }
        )
    }

    item {
        ToolsFeatureBannerCard(
            title = "İki Belgeyi Karşılaştır (Fark Analizi)",
            subtitle = "Eski ve yeni sürüm arasındaki değişen, eklenen ve silinen maddeleri bul",
            icon = Icons.AutoMirrored.Rounded.CompareArrows,
            accentColor = MaterialTheme.colorScheme.primary,
            testTag = "tool_document_compare_banner",
            emphasized = true,
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
            onClick = { onPickDoc("COMPARE") }
        )
    }

    item {
        ToolsFeatureBannerCard(
            title = "Dilekçe & Resmi Yanıt Yaz",
            subtitle = "Belgeye göre itiraz dilekçesi, fesih talebi veya resmi yanıt taslağı oluştur",
            icon = Icons.Rounded.EditNote,
            accentColor = MaterialTheme.colorScheme.primary,
            testTag = "tool_reply_draft_banner",
            emphasized = true,
            onClick = { onPickDoc("REPLY_DRAFT") }
        )
    }

    item {
        ToolSection(title = "PDF ve Düzenleme") {
            ToolGridRow(
                listOf(
                    ToolItem("PDF Birleştir", Icons.AutoMirrored.Rounded.MergeType, MaterialTheme.colorScheme.error) {
                        onOpenMergeDialog()
                    },
                    ToolItem("PDF Böl / Ayır", Icons.AutoMirrored.Rounded.CallSplit, MaterialTheme.colorScheme.secondary) {
                        onPickDoc("SPLIT_PAGES")
                    },
                    ToolItem("PDF İçe Aktar", Icons.Rounded.PictureAsPdf, MaterialTheme.colorScheme.error) {
                        onImportPdf()
                    }
                )
            )
            Spacer(modifier = Modifier.height(10.dp))
            ToolGridRow(
                listOf(
                    ToolItem("Uzun Görsel", Icons.Rounded.ViewStream, MaterialTheme.colorScheme.primary) {
                        onPickDoc("LONG_IMAGE")
                    },
                    ToolItem("Kimlik A4", Icons.Rounded.Badge, MaterialTheme.colorScheme.secondary) {
                        onOpenIdCardA4()
                    },
                    ToolItem("Filigran Ekle", Icons.AutoMirrored.Rounded.BrandingWatermark, MaterialTheme.colorScheme.tertiary) {
                        onPickDoc("WATERMARK")
                    }
                )
            )
            Spacer(modifier = Modifier.height(10.dp))
            ToolGridRow(
                listOf(
                    ToolItem("İmza Stüdyosu", Icons.Rounded.Draw, MaterialTheme.colorScheme.primary) {
                        onOpenSignatures()
                    },
                    ToolItem("Gizli Kasa", Icons.Rounded.Lock, MaterialTheme.colorScheme.secondary) {
                        onOpenVault()
                    },
                    ToolItem("Drive Yedek", Icons.Rounded.CloudUpload, MaterialTheme.colorScheme.primary) {
                        onOpenBackup()
                    }
                )
            )
            Spacer(modifier = Modifier.height(10.dp))
            ToolsFeatureBannerCard(
                title = "Firestore Bulut Arşivi & Etiket Filtreleme",
                subtitle = "Senkronize edilmiş belgeleri listeleyin, etiketlerle filtreleyin veya cihaza indirin",
                icon = Icons.Rounded.CloudDone,
                accentColor = MaterialTheme.colorScheme.primary,
                testTag = "tool_cloud_archive_banner",
                contentDescription = "Bulut Arşivi",
                onClick = onOpenCloudArchive
            )
            Spacer(modifier = Modifier.height(10.dp))
            ToolGridRow(
                listOf(
                    ToolItem("Otomatik Sansür", Icons.Rounded.PrivacyTip, MaterialTheme.colorScheme.error) {
                        onPickDoc("AUTO_REDACT")
                    },
                    ToolItem("2'li / 4'lü PDF", Icons.Rounded.GridView, MaterialTheme.colorScheme.primary) {
                        onPickDoc("MULTI_UP_PDF")
                    },
                    ToolItem("Hızlı Paylaş", Icons.Rounded.Bolt, MaterialTheme.colorScheme.secondary) {
                        onPickDoc("QUICK_PDF")
                    }
                )
            )
            Spacer(modifier = Modifier.height(10.dp))
            ToolsFeatureBannerCard(
                title = "Çift Sayfa Kitap Çekimini İkiye Böl",
                subtitle = "Tek karedeki sol ve sağ sayfayı orta kıvrımdan iki ayrı sayfaya ayır",
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                accentColor = MaterialTheme.colorScheme.secondary,
                testTag = "tool_book_split_banner",
                contentDescription = "Kitap Sayfasını İkiye Böl",
                onClick = { onPickDoc("BOOK_SPLIT") }
            )
        }
    }

    item {
        ToolsFeatureBannerCard(
            title = "Aranabilir PDF Oluştur (OCR)",
            subtitle = "Metni seçilebilen, kopyalanabilen ve aranabilen PDF dosyası dışa aktar",
            icon = Icons.Rounded.Search,
            accentColor = MaterialTheme.colorScheme.primary,
            testTag = "tool_searchable_pdf_banner",
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
            onClick = { onPickDoc("SEARCHABLE_PDF") }
        )
    }

    item {
        ToolsFeatureBannerCard(
            title = "PDF Şifreleme & Şifre Kaldırma",
            subtitle = "PDF dosyalarına parola koy, izinleri yönet veya mevcut şifreyi kaldır",
            icon = Icons.Rounded.Lock,
            accentColor = MaterialTheme.colorScheme.tertiary,
            testTag = "tool_pdf_security_banner",
            borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f),
            onClick = { onPickDoc("PDF_SECURITY") }
        )
    }

    item {
        ToolsFeatureBannerCard(
            title = "El Yazısı → Dijital Metin",
            subtitle = "El yazısı defter veya tahta notlarını düzenli, kopyalanabilir metne çevir",
            icon = Icons.Rounded.Draw,
            accentColor = MaterialTheme.colorScheme.primary,
            testTag = "tool_handwriting_banner",
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
            onClick = { onPickDoc("HANDWRITING") }
        )
    }

    item {
        ToolsFeatureBannerCard(
            title = "Son Kullanma Panosu",
            subtitle = "Pasaport, sigorta, garanti ve sözleşme bitiş geri sayımlarını takip et",
            icon = Icons.Rounded.EventAvailable,
            accentColor = MaterialTheme.colorScheme.error,
            testTag = "tool_expiry_dashboard_banner",
            borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.28f),
            onClick = onOpenExpiryDashboard
        )
    }

    item {
        ToolsFeatureBannerCard(
            title = "Son Tarih Çıkar & Takvime Ekle",
            subtitle = "Belgedeki ödeme, yenileme ve bitiş tarihlerini bulup takvim etkinliği yap",
            icon = Icons.Rounded.CalendarMonth,
            accentColor = MaterialTheme.colorScheme.primary,
            testTag = "tool_deadline_calendar_banner",
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
            onClick = { onPickDoc("DEADLINE_CALENDAR") }
        )
    }

    item {
        ToolsFeatureBannerCard(
            title = "PDF'ten Görsel Çıkar",
            subtitle = "PDF içindeki gömülü görselleri veya tüm sayfaları ayrı JPG/ZIP olarak kaydet",
            icon = Icons.Rounded.Collections,
            accentColor = MaterialTheme.colorScheme.secondary,
            testTag = "tool_pdf_images_banner",
            borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f),
            onClick = { onPickDoc("PDF_IMAGES") }
        )
    }

    item {
        ToolsFeatureBannerCard(
            title = "Word (.docx) Olarak Dışa Aktar",
            subtitle = "Taranmış sayfaları ve OCR metnini düzenlenebilir Word belgesine dönüştür",
            icon = Icons.Rounded.Description,
            accentColor = MaterialTheme.colorScheme.primary,
            testTag = "tool_export_docx_banner",
            emphasized = true,
            contentDescription = "Word (.docx) Olarak Dışa Aktar",
            borderColor = MaterialTheme.colorScheme.outlineVariant,
            onClick = { onPickDoc("DOCX") }
        )
    }
}
