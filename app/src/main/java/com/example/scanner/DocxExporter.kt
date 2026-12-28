package com.example.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.core.CrashGuard
import com.example.security.VaultSecurityManager
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Generates valid OOXML Word (.docx) files containing the document title, metadata,
 * OCR extracted paragraphs, and proportionally scaled scanned page images.
 */
object DocxExporter {

    private const val MAX_WIDTH_EMU = 5_850_000L   // ~6.4 inches on A4
    private const val MAX_HEIGHT_EMU = 8_100_000L  // ~8.85 inches on A4

    private data class EmbeddedPageImage(
        val relId: String,
        val mediaEntryPath: String,
        val fileName: String,
        val jpegBytes: ByteArray,
        val widthEmu: Long,
        val heightEmu: Long,
        val pageNumber: Int
    )

    fun exportDocumentToDocx(
        context: Context,
        title: String,
        categoryLabel: String,
        tags: List<String>,
        extractedText: String,
        imagePaths: List<String>,
        includeImages: Boolean = true,
        createdAtMs: Long = System.currentTimeMillis()
    ): File {
        val exportDir = DocumentImageProcessor.getExportDir(context)
        val safeName = title.trim()
            .ifBlank { "belge" }
            .replace(Regex("[^\\p{L}\\p{N}._-]+"), "_")
            .trim('_')
            .take(48)
            .ifBlank { "belge" }
        val outFile = File(exportDir, "${safeName}_${System.currentTimeMillis()}.docx")

        val embeddedImages = if (includeImages) {
            imagePaths.mapIndexedNotNull { idx, rawPath ->
                try {
                    val resolvedPath = VaultSecurityManager.resolveReadablePath(context, rawPath)
                    encodePageImage(resolvedPath, idx + 1)
                } catch (e: Throwable) {
                    CrashGuard.recordException(context, "DOCX Görsel Kodlama", e)
                    null
                }
            }
        } else {
            emptyList()
        }

        try {
            ZipOutputStream(BufferedOutputStream(FileOutputStream(outFile))).use { zos ->
                writeZipString(zos, "[Content_Types].xml", buildContentTypesXml(hasImages = embeddedImages.isNotEmpty()))
                writeZipString(zos, "_rels/.rels", buildRootRelsXml())
                writeZipString(zos, "word/_rels/document.xml.rels", buildDocumentRelsXml(embeddedImages))
                writeZipString(zos, "word/styles.xml", buildStylesXml())
                writeZipString(
                    zos,
                    "word/document.xml",
                    buildDocumentXml(
                        title = title.ifBlank { "Taranmış Belge" },
                        categoryLabel = categoryLabel,
                        tags = tags,
                        extractedText = extractedText,
                        images = embeddedImages,
                        createdAtMs = createdAtMs
                    )
                )
                embeddedImages.forEach { img ->
                    zos.putNextEntry(ZipEntry(img.mediaEntryPath))
                    zos.write(img.jpegBytes)
                    zos.closeEntry()
                }
            }
        } catch (e: Throwable) {
            runCatching { outFile.delete() }
            CrashGuard.recordException(context, "DOCX Dışa Aktarma", e)
            throw e
        }

        return outFile
    }

    private fun encodePageImage(path: String, pageNumber: Int): EmbeddedPageImage? {
        val file = File(path)
        if (!file.exists()) return null

        val bmp = DocumentImageProcessor.loadBitmapFromFile(path, 1600) ?: return null
        return try {
            val w = bmp.width.coerceAtLeast(1).toDouble()
            val h = bmp.height.coerceAtLeast(1).toDouble()
            val scale = minOf(MAX_WIDTH_EMU / w, MAX_HEIGHT_EMU / h)
            val widthEmu = (w * scale).toLong().coerceAtLeast(914_400L)
            val heightEmu = (h * scale).toLong().coerceAtLeast(914_400L)

            val baos = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 86, baos)
            val fileName = "page_${pageNumber}.jpg"
            EmbeddedPageImage(
                relId = "rIdImg$pageNumber",
                mediaEntryPath = "word/media/$fileName",
                fileName = fileName,
                jpegBytes = baos.toByteArray(),
                widthEmu = widthEmu,
                heightEmu = heightEmu,
                pageNumber = pageNumber
            )
        } finally {
            bmp.recycle()
        }
    }

    private fun writeZipString(zos: ZipOutputStream, entryPath: String, content: String) {
        zos.putNextEntry(ZipEntry(entryPath))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    private fun buildContentTypesXml(hasImages: Boolean): String = buildString {
        appendLine("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        appendLine("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        appendLine("""  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        appendLine("""  <Default Extension="xml" ContentType="application/xml"/>""")
        if (hasImages) {
            appendLine("""  <Default Extension="jpg" ContentType="image/jpeg"/>""")
        }
        appendLine("""  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>""")
        appendLine("""  <Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>""")
        append("""</Types>""")
    }

    private fun buildRootRelsXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
        </Relationships>
    """.trimIndent()

    private fun buildDocumentRelsXml(images: List<EmbeddedPageImage>): String = buildString {
        appendLine("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        appendLine("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        appendLine("""  <Relationship Id="rIdStyles" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        images.forEach { img ->
            appendLine(
                """  <Relationship Id="${img.relId}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/${img.fileName}"/>"""
            )
        }
        append("""</Relationships>""")
    }

    private fun buildStylesXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
          <w:docDefaults>
            <w:rPrDefault>
              <w:rPr>
                <w:rFonts w:ascii="Calibri" w:hAnsi="Calibri" w:cs="Calibri"/>
                <w:sz w:val="22"/>
                <w:szCs w:val="22"/>
                <w:color w:val="0F172A"/>
              </w:rPr>
            </w:rPrDefault>
          </w:docDefaults>
          <w:style w:type="paragraph" w:default="1" w:styleId="Normal">
            <w:name w:val="Normal"/>
            <w:pPr><w:spacing w:after="120" w:line="276" w:lineRule="auto"/></w:pPr>
          </w:style>
          <w:style w:type="paragraph" w:styleId="Title">
            <w:name w:val="Title"/>
            <w:basedOn w:val="Normal"/>
            <w:pPr><w:spacing w:before="0" w:after="80"/></w:pPr>
            <w:rPr>
              <w:b/>
              <w:color w:val="0F766E"/>
              <w:sz w:val="36"/>
              <w:szCs w:val="36"/>
            </w:rPr>
          </w:style>
          <w:style w:type="paragraph" w:styleId="Subtitle">
            <w:name w:val="Subtitle"/>
            <w:basedOn w:val="Normal"/>
            <w:pPr><w:spacing w:after="200"/></w:pPr>
            <w:rPr>
              <w:color w:val="475569"/>
              <w:sz w:val="20"/>
              <w:szCs w:val="20"/>
            </w:rPr>
          </w:style>
          <w:style w:type="paragraph" w:styleId="Heading2">
            <w:name w:val="heading 2"/>
            <w:basedOn w:val="Normal"/>
            <w:pPr><w:spacing w:before="200" w:after="100"/></w:pPr>
            <w:rPr>
              <w:b/>
              <w:color w:val="0F172A"/>
              <w:sz w:val="26"/>
              <w:szCs w:val="26"/>
            </w:rPr>
          </w:style>
        </w:styles>
    """.trimIndent()

    private fun buildDocumentXml(
        title: String,
        categoryLabel: String,
        tags: List<String>,
        extractedText: String,
        images: List<EmbeddedPageImage>,
        createdAtMs: Long
    ): String = buildString {
        val dateText = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("tr-TR")).format(Date(createdAtMs))
        val metaLine = buildString {
            append(categoryLabel)
            append(" • ")
            append(dateText)
            if (tags.isNotEmpty()) {
                append(" • Etiketler: ")
                append(tags.joinToString(", "))
            }
        }

        appendLine("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        appendLine(
            """<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main" """ +
                """xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" """ +
                """xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing" """ +
                """xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" """ +
                """xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture">"""
        )
        appendLine("  <w:body>")

        // Title & Metadata
        appendStyledParagraph("Title", title)
        appendStyledParagraph("Subtitle", metaLine)

        // OCR Extracted Text Section
        val cleanedText = extractedText.trim()
        if (cleanedText.isNotEmpty()) {
            appendStyledParagraph("Heading2", "Belge Metni")
            cleanedText.replace("\r\n", "\n").split("\n").forEach { line ->
                val trimmed = line.trim()
                if (trimmed.isEmpty()) {
                    appendLine("""    <w:p/>""")
                } else {
                    appendNormalParagraph(trimmed)
                }
            }
        }

        // Scanned Page Images
        if (images.isNotEmpty()) {
            if (cleanedText.isNotEmpty()) {
                appendLine("""    <w:p><w:r><w:br w:type="page"/></w:r></w:p>""")
                appendStyledParagraph("Heading2", "Taranmış Sayfalar")
            }
            images.forEachIndexed { idx, img ->
                if (idx > 0) {
                    appendLine("""    <w:p><w:r><w:br w:type="page"/></w:r></w:p>""")
                }
                appendNormalParagraph("Sayfa ${img.pageNumber} / ${images.size}")
                appendImageParagraph(img)
            }
        }

        appendLine("""    <w:sectPr>""")
        appendLine("""      <w:pgSz w:w="11906" w:h="16838"/>""")
        appendLine("""      <w:pgMar w:top="1134" w:right="1134" w:bottom="1134" w:left="1134" w:header="708" w:footer="708" w:gutter="0"/>""")
        appendLine("""    </w:sectPr>""")
        appendLine("  </w:body>")
        append("</w:document>")
    }

    private fun StringBuilder.appendStyledParagraph(styleId: String, text: String) {
        appendLine("    <w:p>")
        appendLine("""      <w:pPr><w:pStyle w:val="$styleId"/></w:pPr>""")
        appendLine("""      <w:r><w:t xml:space="preserve">${xmlEscape(text)}</w:t></w:r>""")
        appendLine("    </w:p>")
    }

    private fun StringBuilder.appendNormalParagraph(text: String) {
        appendLine("    <w:p>")
        appendLine("""      <w:r><w:t xml:space="preserve">${xmlEscape(text)}</w:t></w:r>""")
        appendLine("    </w:p>")
    }

    private fun StringBuilder.appendImageParagraph(img: EmbeddedPageImage) {
        appendLine("    <w:p>")
        appendLine("      <w:pPr><w:jc w:val=\"center\"/></w:pPr>")
        appendLine("      <w:r><w:drawing>")
        appendLine("""        <wp:inline distT="0" distB="0" distL="0" distR="0">""")
        appendLine("""          <wp:extent cx="${img.widthEmu}" cy="${img.heightEmu}"/>""")
        appendLine("""          <wp:effectExtent l="0" t="0" r="0" b="0"/>""")
        appendLine("""          <wp:docPr id="${img.pageNumber}" name="${img.fileName}"/>""")
        appendLine("""          <wp:cNvGraphicFramePr><a:graphicFrameLocks xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" noChangeAspect="1"/></wp:cNvGraphicFramePr>""")
        appendLine("""          <a:graphic xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main">""")
        appendLine("""            <a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture">""")
        appendLine("""              <pic:pic xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture">""")
        appendLine("""                <pic:nvPicPr>""")
        appendLine("""                  <pic:cNvPr id="${img.pageNumber}" name="${img.fileName}"/>""")
        appendLine("""                  <pic:cNvPicPr/>""")
        appendLine("""                </pic:nvPicPr>""")
        appendLine("""                <pic:blipFill>""")
        appendLine("""                  <a:blip r:embed="${img.relId}"/>""")
        appendLine("""                  <a:stretch><a:fillRect/></a:stretch>""")
        appendLine("""                </pic:blipFill>""")
        appendLine("""                <pic:spPr>""")
        appendLine("""                  <a:xfrm><a:off x="0" y="0"/><a:ext cx="${img.widthEmu}" cy="${img.heightEmu}"/></a:xfrm>""")
        appendLine("""                  <a:prstGeom prst="rect"><a:avLst/></a:prstGeom>""")
        appendLine("""                </pic:spPr>""")
        appendLine("""              </pic:pic>""")
        appendLine("""            </a:graphicData>""")
        appendLine("""          </a:graphic>""")
        appendLine("""        </wp:inline>""")
        appendLine("      </w:drawing></w:r>")
        appendLine("    </w:p>")
    }

    private fun xmlEscape(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                else -> {
                    // Strip invalid XML 1.0 control chars
                    val code = ch.code
                    if (code == 0x9 || code == 0xA || code == 0xD || code >= 0x20) {
                        sb.append(ch)
                    }
                }
            }
        }
        return sb.toString()
    }
}
