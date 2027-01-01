package com.example.ui.screens

import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.BrandingWatermark
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.ManageSearch
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContactPhone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CoPresent
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.safeCopyPlainText
import com.example.core.safeLaunchActivityResult
import com.example.core.safeSharePlainText
import com.example.data.AppSettings
import com.example.data.DocumentWithPages
import com.example.data.FolderEntity
import com.example.data.PageEntity
import com.example.data.SignatureEntity
import com.example.reminders.ReminderScheduler
import com.example.scanner.DocumentCategory
import com.example.scanner.DocumentChecklistItem
import com.example.scanner.DocumentImageProcessor
import com.example.scanner.DocumentWorkflowStatus
import com.example.scanner.OfficialStampPreset
import com.example.scanner.PdfCompressionPreset
import com.example.scanner.PdfExportOptions
import com.example.scanner.PdfPageLayoutMode
import com.example.scanner.PdfPageSize
import com.example.scanner.QualityAuditSeverity
import com.example.scanner.QuickSharePreset
import com.example.scanner.RelatedDocumentsHelper
import com.example.scanner.ScanFilter
import com.example.scanner.buildInitialPdfExportOptions
import com.example.scanner.formatPdfExportFilename
import com.example.security.VaultSecurityManager
import com.example.ui.components.CustomEnhancePreset
import com.example.ui.components.DetailBatchPageToolbar
import com.example.ui.components.DetailInspectorSidePane
import com.example.ui.components.DocumentChecklistSheet
import com.example.ui.components.DocumentDetailQuickShareStrip
import com.example.ui.components.DocumentOcrSearchPanel
import com.example.ui.components.FilterUndoSnapshot
import com.example.ui.components.FullscreenSwipeReaderDialog
import com.example.ui.components.PageTransferDocumentDialog
import com.example.ui.components.PdfExportSheet
import com.example.ui.components.QuickMetadataDialog
import com.example.ui.components.RealTimeFilterAdjustments
import com.example.ui.components.RealTimeFilterStrip
import com.example.ui.components.ReaderQuickToolbar
import com.example.ui.components.ReaderVisualComfortMode
import com.example.ui.components.SavedPageFilterState
import com.example.ui.components.SecureScreenEffect
import com.example.ui.components.SplitCompareDocumentImage
import com.example.ui.components.TagsEditorDialog
import com.example.ui.components.ViewerOcrExtractionResult
import com.example.ui.components.ViewerSelectableTextOverlay
import com.example.ui.components.ViewerTextSelectionActionBar
import com.example.ui.components.ZoomableDocumentContainer
import com.example.ui.components.buildScanFilterColorFilter
import com.example.ui.components.buildViewerSelectableLines
import com.example.ui.components.DocumentDetailFilterDigestStrip
import com.example.ui.components.DocumentHealthAndActionsBar
import com.example.ui.components.DocumentPageJumpSheet
import com.example.ui.components.computeDocumentDetailFilterDigest
import com.example.ui.components.computeDocumentReadinessDigest
import com.example.ui.components.extractViewerEntities
import com.example.ui.components.extractViewerSelectableLayerFromPath
import com.example.ui.components.filterPresetDescription
import com.example.ui.components.findCrossPageOcrHits
import com.example.ui.components.findLineIndexAtContainerPoint
import com.example.ui.components.findMatchingLineIndices
import com.example.ui.components.formatSelectedLinesForCopy
import com.example.ui.components.parseScanFilterName
import com.example.ui.components.resolveEffectivePreviewFilter
import com.example.ui.components.shouldEnableShadowCleanupForQuickFilter
import com.example.ui.components.shouldUseTwoPaneDetailLayout
import com.example.ui.components.supportsShadowStrengthTuning
import com.example.ui.components.supportsThresholdTuning
import com.example.ui.theme.FavoriteGold
import com.example.viewmodel.AiSummaryUiState
import com.example.viewmodel.QualityAuditUiState
import com.example.viewmodel.ReceiptAnalyzeUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale


@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun VerticalDocumentPageCard(
    page: PageEntity,
    pageNumber: Int,
    totalPages: Int,
    isFocused: Boolean,
    isBookmarked: Boolean = false,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    isTextSelectMode: Boolean = false,
    selectableLines: List<com.example.ui.components.ViewerSelectableLine> = emptyList(),
    selectedLineIndices: Set<Int> = emptySet(),
    searchMatchedLineIndices: Set<Int> = emptySet(),
    onToggleTextLine: (Int) -> Unit = {},
    onSelectTextLineRange: (Set<Int>) -> Unit = {},
    onLongPressSelectText: (Int) -> Unit = {},
    watermarkText: String,
    comfortMode: ReaderVisualComfortMode,
    previewFilter: ScanFilter? = null,
    previewAdjustments: RealTimeFilterAdjustments = RealTimeFilterAdjustments(),
    compareEnabled: Boolean = false,
    splitRatio: Float = 0.5f,
    onSplitRatioChange: (Float) -> Unit = {},
    onZoomClick: () -> Unit,
    onInlineZoomChanged: (Boolean) -> Unit = {},
    onLongClick: () -> Unit = {},
    onAnnotateClick: () -> Unit,
    onEditClick: () -> Unit,
    onToggleBookmark: () -> Unit = {}
) {
    val context = LocalContext.current
    val readablePath by produceState<String?>(initialValue = null, page.processedPath) {
        value = withContext(Dispatchers.IO) {
            VaultSecurityManager.resolveReadablePath(context, page.processedPath)
        }
    }
    var pageImageBoxSize by remember { mutableStateOf(IntSize.Zero) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 820.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(0.dp),
            color = comfortMode.pageSurfaceColor(),
            shadowElevation = 0.dp,
            border = if (isSelected) {
                BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary)
            } else {
                null
            },
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (readablePath == null && !isTextSelectMode) {
                        Modifier.combinedClickable(
                            onClick = onZoomClick,
                            onLongClick = onLongClick
                        )
                    } else {
                        Modifier
                    }
                )
                .testTag("doc_page_card_$pageNumber")
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                if (readablePath != null) {
                    ZoomableDocumentContainer(
                        resetKey = Triple(page.id, page.processedPath, page.rotationDegrees),
                        maxScale = 4.5f,
                        doubleTapScale = 2.4f,
                        enablePinch = !isSelectionMode,
                        enableDoubleTap = false,
                        enableSingleFingerPan = !isTextSelectMode,
                        fillViewport = false,
                        showZoomControlsOverlay = false,
                        showIdleFinePrintChip = false,
                        testTagPrefix = "doc_page_zoom_$pageNumber",
                        onScaleChange = { scale ->
                            onInlineZoomChanged(scale > 1.03f)
                        },
                        onSingleTap = if (!isTextSelectMode) onZoomClick else null,
                        onLongPress = if (!isTextSelectMode) {
                            { pressOffset ->
                                if (!isSelectionMode && selectableLines.isNotEmpty()) {
                                    val hitIdx = findLineIndexAtContainerPoint(
                                        lines = selectableLines,
                                        offsetX = pressOffset.x,
                                        offsetY = pressOffset.y,
                                        containerWidth = pageImageBoxSize.width.toFloat(),
                                        containerHeight = pageImageBoxSize.height.toFloat(),
                                        imageWidth = 0,
                                        imageHeight = 0,
                                        useFitBounds = false
                                    )
                                    if (hitIdx != null) {
                                        onLongPressSelectText(hitIdx)
                                    } else {
                                        onLongClick()
                                    }
                                } else {
                                    onLongClick()
                                }
                            }
                        } else {
                            null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onSizeChanged { pageImageBoxSize = it }
                        ) {
                            val savedFilter = remember(page.filterName) { parseScanFilterName(page.filterName) }
                            val effectivePreviewFilter = resolveEffectivePreviewFilter(savedFilter, previewFilter)
                            val pageHasPending = effectivePreviewFilter != null || !previewAdjustments.isDefault
                            val composedColorFilter = remember(effectivePreviewFilter, previewAdjustments, comfortMode) {
                                buildScanFilterColorFilter(
                                    filter = effectivePreviewFilter,
                                    adjustments = previewAdjustments,
                                    secondaryMatrix = comfortMode.toMatrixValues()
                                )
                            }
                            val baselineColorFilter = remember(comfortMode) {
                                comfortMode.toColorFilter()
                            }
                            if (compareEnabled && pageHasPending) {
                                SplitCompareDocumentImage(
                                    imageFile = File(readablePath!!),
                                    contentDescription = "Belge sayfası $pageNumber",
                                    beforeColorFilter = baselineColorFilter,
                                    afterColorFilter = composedColorFilter,
                                    splitRatio = splitRatio,
                                    onSplitRatioChange = onSplitRatioChange,
                                    contentScale = ContentScale.FillWidth,
                                    testTagPrefix = "doc_page_split_$pageNumber",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                AsyncImage(
                                    model = File(readablePath!!),
                                    contentDescription = "Belge sayfası $pageNumber",
                                    contentScale = ContentScale.FillWidth,
                                    colorFilter = composedColorFilter,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if ((isTextSelectMode || searchMatchedLineIndices.isNotEmpty()) && selectableLines.isNotEmpty()) {
                                ViewerSelectableTextOverlay(
                                    lines = selectableLines,
                                    selectedLineIndices = selectedLineIndices,
                                    enabled = isTextSelectMode,
                                    imageWidth = 0,
                                    imageHeight = 0,
                                    useFitBounds = false,
                                    searchMatchedLineIndices = searchMatchedLineIndices,
                                    onToggleLine = onToggleTextLine,
                                    onSelectRange = onSelectTextLineRange,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    testTagPrefix = "doc_page_selectable_text_$pageNumber",
                                    modifier = Modifier.matchParentSize()
                                )
                            }

                            if (watermarkText.isNotBlank()) {
                                Box(
                                    modifier = Modifier.matchParentSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = watermarkText.uppercase(),
                                        style = MaterialTheme.typography.displaySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f),
                                        modifier = Modifier.rotate(-28f)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                    }
                }

                if (isSelectionMode) {
                    Surface(
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("doc_page_select_badge_$pageNumber")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { onZoomClick() }
                            )
                            Text(
                                text = "S.$pageNumber",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                } else if (isBookmarked) {
                    // Show compact bookmark indicator only when this page is bookmarked
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .testTag("doc_page_bookmark_$pageNumber")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(FavoriteGold.copy(alpha = 0.92f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bookmark,
                                contentDescription = "Yer imini kaldır",
                                tint = MaterialTheme.colorScheme.onTertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DetailActionItem(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 8.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1
        )
    }
}
