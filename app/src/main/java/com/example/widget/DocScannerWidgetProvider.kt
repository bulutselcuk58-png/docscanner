package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.AppDatabase
import com.example.scanner.DocumentCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class DocScannerWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val recentDocs = AppDatabase.getInstance(context)
                    .scanDao()
                    .getAllActiveDocumentsOnce()
                    .filterNot { it.document.isLocked }
                    .take(3)

                appWidgetIds.forEach { widgetId ->
                    val views = buildRemoteViews(context, recentDocs)
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun buildRemoteViews(
        context: Context,
        recentDocs: List<com.example.data.DocumentWithPages>
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_docscanner)

        val homeIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        views.setOnClickPendingIntent(
            R.id.widget_brand_title,
            PendingIntent.getActivity(
                context,
                100,
                homeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )

        val scanIntent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_QUICK_SCAN
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        views.setOnClickPendingIntent(
            R.id.widget_btn_scan,
            PendingIntent.getActivity(
                context,
                101,
                scanIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )

        val ocrIntent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_OCR_SCAN
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        views.setOnClickPendingIntent(
            R.id.widget_btn_ocr,
            PendingIntent.getActivity(
                context,
                102,
                ocrIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )

        val searchIntent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_OPEN_QUICK_SEARCH
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        views.setOnClickPendingIntent(
            R.id.widget_btn_search,
            PendingIntent.getActivity(
                context,
                103,
                searchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )

        val rowIds = listOf(
            Triple(R.id.widget_doc_row_1, R.id.widget_doc_title_1, R.id.widget_doc_meta_1),
            Triple(R.id.widget_doc_row_2, R.id.widget_doc_title_2, R.id.widget_doc_meta_2),
            Triple(R.id.widget_doc_row_3, R.id.widget_doc_title_3, R.id.widget_doc_meta_3)
        )

        if (recentDocs.isEmpty()) {
            views.setViewVisibility(R.id.widget_empty_text, View.VISIBLE)
            rowIds.forEach { (rowId, _, _) -> views.setViewVisibility(rowId, View.GONE) }
        } else {
            views.setViewVisibility(R.id.widget_empty_text, View.GONE)
            rowIds.forEachIndexed { index, (rowId, titleId, metaId) ->
                val doc = recentDocs.getOrNull(index)
                if (doc == null) {
                    views.setViewVisibility(rowId, View.GONE)
                } else {
                    val catLabel = DocumentCategory.fromKey(doc.document.categoryKey).label
                    val pageCount = doc.pages.size.coerceAtLeast(1)
                    views.setViewVisibility(rowId, View.VISIBLE)
                    views.setTextViewText(titleId, doc.document.title)
                    views.setTextViewText(metaId, "$catLabel • $pageCount syf")

                    val docIntent = Intent(context, MainActivity::class.java).apply {
                        action = ACTION_OPEN_WIDGET_DOC
                        putExtra(EXTRA_DOC_ID, doc.document.id)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                    views.setOnClickPendingIntent(
                        rowId,
                        PendingIntent.getActivity(
                            context,
                            200 + index,
                            docIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                    )
                }
            }
        }

        return views
    }

    companion object {
        const val ACTION_QUICK_SCAN = "com.aistudio.belgetara.kmtzqr.ACTION_QUICK_SCAN"
        const val ACTION_OCR_SCAN = "com.aistudio.belgetara.kmtzqr.ACTION_OCR_SCAN"
        const val ACTION_OPEN_QUICK_SEARCH = "com.aistudio.belgetara.kmtzqr.ACTION_OPEN_QUICK_SEARCH"
        const val ACTION_OPEN_WIDGET_DOC = "com.aistudio.belgetara.kmtzqr.ACTION_OPEN_WIDGET_DOC"
        const val EXTRA_DOC_ID = "extra_widget_doc_id"

        fun requestRefresh(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext) ?: return
            val component = ComponentName(appContext, DocScannerWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            val intent = Intent(appContext, DocScannerWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            appContext.sendBroadcast(intent)
        }
    }
}
