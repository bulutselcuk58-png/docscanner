package com.example.scanner

import android.content.Context
import com.example.core.CrashGuard
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Pure-Kotlin OOXML Excel (.xlsx) generator using standard ZIP packaging.
 * Produces clean, editable spreadsheets compatible with Microsoft Excel, Google Sheets,
 * and LibreOffice Calc without external heavy spreadsheet library dependencies.
 */
object XlsxExporter {

    private val PURE_NUMBER_REGEX = Regex("^-?(?:0|[1-9]\\d*)(?:\\.\\d+)?$")

    fun exportTableToXlsx(
        context: Context,
        title: String,
        headers: List<String>,
        rows: List<List<String>>
    ): File {
        val exportDir = DocumentImageProcessor.getExportDir(context)
        val safeName = title.trim()
            .ifBlank { "tablo" }
            .replace(Regex("[^\\p{L}\\p{N}._-]+"), "_")
            .trim('_')
            .take(48)
            .ifBlank { "tablo" }
        val outFile = File(exportDir, "${safeName}_${System.currentTimeMillis()}.xlsx")

        val colCount = maxOf(headers.size, rows.maxOfOrNull { it.size } ?: 0).coerceAtLeast(1)
        val normalizedHeaders = List(colCount) { idx -> headers.getOrElse(idx) { "" }.trim() }
        val hasHeaders = normalizedHeaders.any { it.isNotEmpty() }
        val normalizedRows = rows.map { row ->
            List(colCount) { idx -> row.getOrElse(idx) { "" }.trim() }
        }

        val sheetName = title.trim()
            .replace(Regex("[\\\\/*?:\\[\\]]"), " ")
            .trim()
            .take(31)
            .ifBlank { "Tablo" }

        try {
            ZipOutputStream(BufferedOutputStream(FileOutputStream(outFile))).use { zos ->
                writeZipString(zos, "[Content_Types].xml", buildContentTypesXml())
                writeZipString(zos, "_rels/.rels", buildRootRelsXml())
                writeZipString(zos, "xl/_rels/workbook.xml.rels", buildWorkbookRelsXml())
                writeZipString(zos, "xl/workbook.xml", buildWorkbookXml(sheetName))
                writeZipString(zos, "xl/styles.xml", buildStylesXml())
                writeZipString(
                    zos,
                    "xl/worksheets/sheet1.xml",
                    buildWorksheetXml(
                        headers = if (hasHeaders) normalizedHeaders else emptyList(),
                        rows = normalizedRows,
                        colCount = colCount
                    )
                )
            }
        } catch (e: Throwable) {
            runCatching { outFile.delete() }
            CrashGuard.recordException(context, "XLSX Dışa Aktarma", e)
            throw e
        }

        return outFile
    }

    fun buildCsvContent(
        headers: List<String>,
        rows: List<List<String>>
    ): String {
        val colCount = maxOf(headers.size, rows.maxOfOrNull { it.size } ?: 0).coerceAtLeast(1)
        val lines = mutableListOf<String>()
        if (headers.any { it.isNotBlank() }) {
            lines.add((0 until colCount).joinToString(";") { idx -> csvEscape(headers.getOrElse(idx) { "" }) })
        }
        rows.forEach { row ->
            lines.add((0 until colCount).joinToString(";") { idx -> csvEscape(row.getOrElse(idx) { "" }) })
        }
        return lines.joinToString("\r\n")
    }

    private fun csvEscape(raw: String): String {
        val clean = raw.replace("\r\n", " ").replace("\n", " ").trim()
        return if (clean.contains(';') || clean.contains(',') || clean.contains('"')) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else {
            clean
        }
    }

    private fun writeZipString(zos: ZipOutputStream, entryPath: String, content: String) {
        zos.putNextEntry(ZipEntry(entryPath))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    private fun buildContentTypesXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
          <Default Extension="rels" ContentType="application/vnd.openxmlformats-officedocument.relationships+xml"/>
          <Default Extension="xml" ContentType="application/xml"/>
          <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
          <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
          <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
        </Types>
    """.trimIndent()

    private fun buildRootRelsXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
        </Relationships>
    """.trimIndent()

    private fun buildWorkbookRelsXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
          <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
        </Relationships>
    """.trimIndent()

    private fun buildWorkbookXml(sheetName: String): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
          <sheets>
            <sheet name="${xmlEscape(sheetName)}" sheetId="1" r:id="rId1"/>
          </sheets>
        </workbook>
    """.trimIndent()

    private fun buildStylesXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
          <fonts count="2">
            <font><sz val="11"/><color rgb="FF0F172A"/><name val="Calibri"/></font>
            <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
          </fonts>
          <fills count="3">
            <fill><patternFill patternType="none"/></fill>
            <fill><patternFill patternType="gray125"/></fill>
            <fill><patternFill patternType="solid"><fgColor rgb="FF0F766E"/><bgColor indexed="64"/></patternFill></fill>
          </fills>
          <borders count="2">
            <border><left/><right/><top/><bottom/><diagonal/></border>
            <border>
              <left style="thin"><color rgb="FFCBD5E1"/></left>
              <right style="thin"><color rgb="FFCBD5E1"/></right>
              <top style="thin"><color rgb="FFCBD5E1"/></top>
              <bottom style="thin"><color rgb="FFCBD5E1"/></bottom>
              <diagonal/>
            </border>
          </borders>
          <cellStyleXfs count="1">
            <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
          </cellStyleXfs>
          <cellXfs count="3">
            <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
            <xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1">
              <alignment vertical="center" wrapText="1"/>
            </xf>
            <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1">
              <alignment vertical="center" wrapText="1"/>
            </xf>
          </cellXfs>
        </styleSheet>
    """.trimIndent()

    private fun buildWorksheetXml(
        headers: List<String>,
        rows: List<List<String>>,
        colCount: Int
    ): String = buildString {
        val maxLens = IntArray(colCount) { 12 }
        headers.forEachIndexed { idx, value ->
            if (idx < colCount) maxLens[idx] = maxOf(maxLens[idx], value.length + 4)
        }
        rows.forEach { row ->
            row.forEachIndexed { idx, value ->
                if (idx < colCount) maxLens[idx] = maxOf(maxLens[idx], value.length + 3)
            }
        }

        appendLine("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        appendLine("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        appendLine("  <cols>")
        for (c in 0 until colCount) {
            val width = maxLens[c].coerceIn(12, 42)
            appendLine("""    <col min="${c + 1}" max="${c + 1}" width="$width" customWidth="1"/>""")
        }
        appendLine("  </cols>")
        appendLine("  <sheetData>")

        var rowNum = 1
        if (headers.isNotEmpty()) {
            appendRowXml(rowNum++, headers, styleIndex = 1, allowNumeric = false)
        }
        rows.forEach { row ->
            appendRowXml(rowNum++, row, styleIndex = 2, allowNumeric = true)
        }

        appendLine("  </sheetData>")
        append("</worksheet>")
    }

    private fun StringBuilder.appendRowXml(
        rowNum: Int,
        cells: List<String>,
        styleIndex: Int,
        allowNumeric: Boolean
    ) {
        appendLine("""    <row r="$rowNum">""")
        cells.forEachIndexed { colIdx, rawVal ->
            val ref = "${columnLetter(colIdx)}$rowNum"
            val trimmed = rawVal.trim()
            val numericCandidate = if (allowNumeric) parsePureSpreadsheetNumber(trimmed) else null
            if (numericCandidate != null) {
                appendLine("""      <c r="$ref" s="$styleIndex" t="n"><v>$numericCandidate</v></c>""")
            } else {
                appendLine("""      <c r="$ref" s="$styleIndex" t="inlineStr"><is><t xml:space="preserve">${xmlEscape(trimmed)}</t></is></c>""")
            }
        }
        appendLine("    </row>")
    }

    private fun parsePureSpreadsheetNumber(raw: String): String? {
        if (raw.isEmpty() || raw.length > 15) return null
        if (raw.contains(' ') || raw.any { it.isLetter() }) return null
        // Convert Turkish decimal format (e.g. 1250,50 -> 1250.50) only when unambiguous
        val candidate = if (raw.count { it == ',' } == 1 && !raw.contains('.')) {
            raw.replace(',', '.')
        } else {
            raw
        }
        if (!PURE_NUMBER_REGEX.matches(candidate)) return null
        val parsed = candidate.toDoubleOrNull() ?: return null
        return if (parsed.isFinite()) candidate else null
    }

    private fun columnLetter(indexZeroBased: Int): String {
        var n = indexZeroBased + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.append(('A'.code + rem).toChar())
            n = (n - 1) / 26
        }
        return sb.reverse().toString()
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
