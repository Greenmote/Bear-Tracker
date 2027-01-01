package com.example.data.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.local.BearEntity
import com.example.domain.BearDateFormatter
import com.example.domain.BristolChart
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object BearExportService {

    const val MIME_XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    const val MIME_CSV = "text/csv"

    private val headers = listOf(
        "Date",
        "Time",
        "Bristol type (1–7)",
        "Bristol description",
        "Place name",
        "Latitude",
        "Longitude",
        "Notes"
    )

    fun suggestedXlsxFileName(): String =
        "bear_tracker_${BearDateFormatter.formatFileTimestamp()}.xlsx"

    fun suggestedCsvFileName(): String =
        "bear_tracker_${BearDateFormatter.formatFileTimestamp()}.csv"

    /**
     * Writes a genuine, standards-compliant Office Open XML (.xlsx) workbook containing one row per bear.
     */
    fun writeXlsx(bears: List<BearEntity>, outputStream: OutputStream) {
        val sortedBears = bears.sortedByDescending { it.dateTime }
        ZipOutputStream(outputStream).use { zip ->
            addZipEntry(zip, "[Content_Types].xml", contentTypesXml())
            addZipEntry(zip, "_rels/.rels", rootRelsXml())
            addZipEntry(zip, "xl/workbook.xml", workbookXml())
            addZipEntry(zip, "xl/_rels/workbook.xml.rels", workbookRelsXml())
            addZipEntry(zip, "xl/styles.xml", stylesXml())
            addZipEntry(zip, "xl/worksheets/sheet1.xml", worksheetXml(sortedBears))
        }
    }

    /**
     * Writes an RFC-4180 UTF-8 CSV (with UTF-8 BOM for seamless Excel import) with one row per bear.
     */
    fun writeCsv(bears: List<BearEntity>, outputStream: OutputStream) {
        val sortedBears = bears.sortedByDescending { it.dateTime }
        OutputStreamWriter(outputStream, StandardCharsets.UTF_8).use { writer ->
            // UTF-8 BOM so desktop Excel detects Unicode symbols cleanly
            writer.write("\uFEFF")
            writer.write(headers.joinToString(",") { escapeCsv(it) })
            writer.write("\r\n")

            for (bear in sortedBears) {
                val bristol = BristolChart.infoFor(bear.bristolType)
                val row = listOf(
                    BearDateFormatter.formatDateIso(bear.dateTime),
                    BearDateFormatter.formatTime24(bear.dateTime),
                    bear.bristolType.toString(),
                    bristol.description,
                    bear.placeName.orEmpty(),
                    bear.latitude?.let { String.format(Locale.US, "%.6f", it) }.orEmpty(),
                    bear.longitude?.let { String.format(Locale.US, "%.6f", it) }.orEmpty(),
                    bear.notes.orEmpty()
                )
                writer.write(row.joinToString(",") { escapeCsv(it) })
                writer.write("\r\n")
            }
            writer.flush()
        }
    }

    fun createShareIntent(
        context: Context,
        bears: List<BearEntity>,
        isExcel: Boolean
    ): Intent {
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val fileName = if (isExcel) suggestedXlsxFileName() else suggestedCsvFileName()
        val file = File(exportsDir, fileName)
        FileOutputStream(file).use { out ->
            if (isExcel) {
                writeXlsx(bears, out)
            } else {
                writeCsv(bears, out)
            }
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val mime = if (isExcel) MIME_XLSX else MIME_CSV
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Bear Tracker Export")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, "Share Bear Tracker Export")
    }

    private fun escapeCsv(value: String): String {
        val needsQuoting = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuoting) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    private fun addZipEntry(zip: ZipOutputStream, path: String, content: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(content.toByteArray(StandardCharsets.UTF_8))
        zip.closeEntry()
    }

    private fun escapeXml(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                '\t', '\n', '\r' -> sb.append(ch)
                else -> {
                    // Strip invalid XML 1.0 control characters
                    if (ch.code >= 0x20) sb.append(ch)
                }
            }
        }
        return sb.toString()
    }

    private fun columnRef(colIndex: Int, rowIndex: Int): String {
        val letter = ('A' + colIndex)
        return "$letter$rowIndex"
    }

    private fun inlineStrCell(ref: String, value: String, styleIndex: Int? = null): String {
        val styleAttr = if (styleIndex != null) """ s="$styleIndex"""" else ""
        return """<c r="$ref"$styleAttr t="inlineStr"><is><t xml:space="preserve">${escapeXml(value)}</t></is></c>"""
    }

    private fun numberCell(ref: String, value: String): String {
        return """<c r="$ref"><v>$value</v></c>"""
    }

    private fun worksheetXml(bears: List<BearEntity>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("<cols>")
        val widths = listOf(14, 10, 18, 42, 26, 14, 14, 34)
        widths.forEachIndexed { idx, w ->
            val col = idx + 1
            sb.append("""<col min="$col" max="$col" width="$w" customWidth="1"/>""")
        }
        sb.append("</cols>")
        sb.append("<sheetData>")

        // Header row (row 1, style 1 = bold forest green header)
        sb.append("""<row r="1">""")
        headers.forEachIndexed { colIdx, title ->
            sb.append(inlineStrCell(columnRef(colIdx, 1), title, styleIndex = 1))
        }
        sb.append("</row>")

        // Bear rows
        bears.forEachIndexed { idx, bear ->
            val rowNum = idx + 2
            val bristol = BristolChart.infoFor(bear.bristolType)
            sb.append("""<row r="$rowNum">""")
            sb.append(inlineStrCell(columnRef(0, rowNum), BearDateFormatter.formatDateIso(bear.dateTime)))
            sb.append(inlineStrCell(columnRef(1, rowNum), BearDateFormatter.formatTime24(bear.dateTime)))
            sb.append(numberCell(columnRef(2, rowNum), bear.bristolType.toString()))
            sb.append(inlineStrCell(columnRef(3, rowNum), bristol.description))
            sb.append(inlineStrCell(columnRef(4, rowNum), bear.placeName.orEmpty()))
            if (bear.latitude != null) {
                sb.append(numberCell(columnRef(5, rowNum), String.format(Locale.US, "%.6f", bear.latitude)))
            } else {
                sb.append(inlineStrCell(columnRef(5, rowNum), ""))
            }
            if (bear.longitude != null) {
                sb.append(numberCell(columnRef(6, rowNum), String.format(Locale.US, "%.6f", bear.longitude)))
            } else {
                sb.append(inlineStrCell(columnRef(6, rowNum), ""))
            }
            sb.append(inlineStrCell(columnRef(7, rowNum), bear.notes.orEmpty()))
            sb.append("</row>")
        }

        sb.append("</sheetData>")
        sb.append("</worksheet>")
        return sb.toString()
    }

    private fun contentTypesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

    private fun rootRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private fun workbookXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Bear Log" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""

    private fun workbookRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private fun stylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF2D5A3D"/><bgColor indexed="64"/></patternFill></fill>
  </fills>
  <borders count="1">
    <border><left/><right/><top/><bottom/><diagonal/></border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="2">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
  </cellXfs>
</styleSheet>"""
}
