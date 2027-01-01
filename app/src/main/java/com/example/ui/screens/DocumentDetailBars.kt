package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.scanner.DocumentChecklistItem
import com.example.scanner.DocumentWorkflowStatus

@Composable
internal fun DocumentDetailBottomBar(
    onAddPage: () -> Unit,
    onEditPage: () -> Unit,
    onShare: () -> Unit,
    onOpenOcr: () -> Unit,
    onSignPage: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        androidx.compose.foundation.layout.Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 0.75.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DetailActionItem(
                    icon = Icons.Rounded.AddAPhoto,
                    label = stringResource(R.string.detail_add_page),
                    onClick = onAddPage,
                    modifier = Modifier.testTag("detail_add_page_button")
                )
                DetailActionItem(
                    icon = Icons.Rounded.Crop,
                    label = stringResource(R.string.detail_edit),
                    onClick = onEditPage,
                    modifier = Modifier.testTag("detail_edit_button")
                )
                DetailActionItem(
                    icon = Icons.Rounded.Share,
                    label = "Paylaş",
                    onClick = onShare,
                    modifier = Modifier.testTag("detail_share_button")
                )
                DetailActionItem(
                    icon = Icons.Rounded.TextFields,
                    label = "OCR",
                    onClick = onOpenOcr,
                    modifier = Modifier.testTag("detail_ocr_button")
                )
                DetailActionItem(
                    icon = Icons.Rounded.Draw,
                    label = "İmza",
                    onClick = onSignPage,
                    modifier = Modifier.testTag("detail_sign_button")
                )
            }
        }
    }
}

@Composable
internal fun DocumentDetailStatusAndChecklistBanners(
    workflowStatus: DocumentWorkflowStatus,
    checklistItems: List<DocumentChecklistItem>,
    onOpenStatusDialog: () -> Unit,
    onOpenChecklistSheet: () -> Unit
) {
    if (workflowStatus != DocumentWorkflowStatus.NONE) {
        val statusColor = Color(workflowStatus.colorArgb)
        Surface(
            onClick = onOpenStatusDialog,
            color = statusColor.copy(alpha = 0.14f),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("detail_status_banner")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
                Text(
                    text = "Durum: ${workflowStatus.label}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = statusColor,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Değiştir",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = statusColor
                )
            }
        }
    }
    if (checklistItems.isNotEmpty()) {
        val done = checklistItems.count { it.isDone }
        Surface(
            onClick = onOpenChecklistSheet,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("detail_checklist_banner")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Checklist,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Kontrol Listesi: $done / ${checklistItems.size} tamamlandı",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Aç",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
