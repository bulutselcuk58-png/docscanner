package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.OnOpticalTealDark
import com.example.ui.theme.ScannerHudSurface
import com.example.ui.theme.ScannerLaserCyan
import java.io.File
import kotlin.math.roundToInt

/**
 * Reusable interactive before/after split comparison frame for captured document pages.
 * Renders the baseline page on the left and the GPU-filtered live preview on the right.
 */
@Composable
fun SplitCompareDocumentImage(
    imageFile: File,
    contentDescription: String,
    beforeColorFilter: ColorFilter?,
    afterColorFilter: ColorFilter?,
    splitRatio: Float,
    onSplitRatioChange: (Float) -> Unit,
    contentScale: ContentScale = ContentScale.FillWidth,
    modifier: Modifier = Modifier,
    beforeLabel: String = "Önce",
    afterLabel: String = "Sonra",
    testTagPrefix: String = "split_compare"
) {
    val density = LocalDensity.current
    val clampedSplit = clampSplitCompareRatio(splitRatio)

    BoxWithConstraints(
        modifier = modifier.testTag("${testTagPrefix}_container")
    ) {
        val widthPx = with(density) { maxWidth.toPx().coerceAtLeast(1f) }
        val handleTouchPx = with(density) { 48.dp.toPx() }

        // Left / Before image
        AsyncImage(
            model = imageFile,
            contentDescription = "$contentDescription ($beforeLabel)",
            contentScale = contentScale,
            colorFilter = beforeColorFilter,
            modifier = if (contentScale == ContentScale.Fit) {
                Modifier.fillMaxSize()
            } else {
                Modifier.fillMaxWidth()
            }
        )

        // Right / After image clipped at split line
        AsyncImage(
            model = imageFile,
            contentDescription = "$contentDescription ($afterLabel)",
            contentScale = contentScale,
            colorFilter = afterColorFilter,
            modifier = (if (contentScale == ContentScale.Fit) {
                Modifier.fillMaxSize()
            } else {
                Modifier.matchParentSize()
            }).drawWithContent {
                clipRect(
                    left = size.width * clampedSplit,
                    top = 0f,
                    right = size.width,
                    bottom = size.height
                ) {
                    this@drawWithContent.drawContent()
                }
            }
        )

        // Subtle corner labels
        Surface(
            color = ScannerHudSurface.copy(alpha = 0.80f),
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
        ) {
            Text(
                text = beforeLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
        Surface(
            color = ScannerHudSurface.copy(alpha = 0.84f),
            border = BorderStroke(1.dp, ScannerLaserCyan.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
        ) {
            Text(
                text = afterLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = ScannerLaserCyan,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }

        // Draggable vertical divider handle with 48.dp touch target
        Box(
            modifier = Modifier
                .matchParentSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(48.dp)
                    .offset {
                        IntOffset(
                            x = (widthPx * clampedSplit - handleTouchPx * 0.5f).roundToInt(),
                            y = 0
                        )
                    }
                    .pointerInput(widthPx) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            onSplitRatioChange(
                                clampSplitCompareRatio(clampedSplit + (dragAmount / widthPx))
                            )
                        }
                    }
                    .testTag("${testTagPrefix}_handle"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(2.dp)
                        .background(ScannerLaserCyan)
                )
                Surface(
                    shape = CircleShape,
                    color = ScannerLaserCyan,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.5.dp, OnOpticalTealDark),
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Compare,
                            contentDescription = "Önce/sonra karşılaştırma çizgisini sürükle",
                            tint = OnOpticalTealDark,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
