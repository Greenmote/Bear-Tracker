package com.example.data.export

import android.util.Xml
import com.example.data.local.BearEntity
import com.example.domain.BearDateFormatter
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.zip.ZipInputStream
import kotlin.math.floor
import kotlin.math.roundToInt

data class ParsedImportResult(
    val bears: List<BearEntity>,
    val skippedRows: Int
)

object BearImportService {

    /**
     * Parses either an .xlsx workbook or a .csv file into BearEntity records.
     * Auto-detects ZIP-based .xlsx via magic bytes (PK..) as a fallback if file type is unknown.
     */
    fun parseStream(inputStream: InputStream, preferExcel: Boolean?): ParsedImportResult {
        val buffered = BufferedInputStream(inputStream)
        buffered.mark(8)
        val magic = ByteArray(4)
        val read = buffered.read(magic)
        buffered.reset()

        val isZip = read >= 2 && magic[0] == 0x50.toByte() && magic[1] == 0x4B.toByte()
        val parseAsExcel = when {
            isZip -> true
            preferExcel == true -> true
            else -> false
        }

        val rows = if (parseAsExcel) {
            readXlsxRows(buffered)
        } else {
            readCsvRows(buffered)
        }
        return mapRowsToBears(rows)
    }

    private fun readCsvRows(inputStream: InputStream): List<List<String>> {
        val text = InputStreamReader(inputStream, StandardCharsets.UTF_8).use { it.readText() }
            .removePrefix("\uFEFF")

        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < text.length) {
            val c = text[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        field.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(c)
                }
            } else {
                when (c) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(field.toString())
                        field.setLength(0)
                    }
                    '\r' -> {
                        if (i + 1 < text.length && text[i + 1] == '\n') i++
                        currentRow.add(field.toString())
                        field.setLength(0)
                        if (currentRow.any { it.isNotBlank() }) {
                            rows.add(currentRow.toList())
                        }
                        currentRow.clear()
                    }
                    '\n' -> {
                        currentRow.add(field.toString())
                        field.setLength(0)
                        if (currentRow.any { it.isNotBlank() }) {
                            rows.add(currentRow.toList())
                        }
                        currentRow.clear()
                    }
                    else -> field.append(c)
                }
            }
            i++
        }

        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString())
            if (currentRow.any { it.isNotBlank() }) {
                rows.add(currentRow.toList())
            }
        }

        return rows
    }

    private fun readXlsxRows(inputStream: InputStream): List<List<String>> {
        var sharedStringsBytes: ByteArray? = null
        var sheetBytes: ByteArray? = null

        ZipInputStream(inputStream).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val name = entry.name.lowercase(Locale.US)
                when {
                    name == "xl/sharedstrings.xml" -> sharedStringsBytes = readZipEntryBytes(zip)
                    name == "xl/worksheets/sheet1.xml" -> sheetBytes = readZipEntryBytes(zip)
                    sheetBytes == null && name.startsWith("xl/worksheets/sheet") && name.endsWith(".xml") -> {
                        sheetBytes = readZipEntryBytes(zip)
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val sheetData = sheetBytes ?: return emptyList()
        val sharedStrings = sharedStringsBytes?.let { parseSharedStrings(it) } ?: emptyList()
        return parseWorksheetXml(sheetData, sharedStrings)
    }

    private fun readZipEntryBytes(zip: ZipInputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(4096)
        var len: Int
        while (zip.read(buffer).also { len = it } > 0) {
            out.write(buffer, 0, len)
        }
        return out.toByteArray()
    }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val result = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")

        var inSi = false
        var inT = false
        val current = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "si" -> {
                            inSi = true
                            current.setLength(0)
                        }
                        "t" -> if (inSi) inT = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inSi && inT) current.append(parser.text.orEmpty())
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "t" -> inT = false
                        "si" -> {
                            result.add(current.toString())
                            inSi = false
                        }
                    }
                }
            }
            event = parser.next()
        }
        return result
    }

    private fun parseWorksheetXml(
        bytes: ByteArray,
        sharedStrings: List<String>
    ): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")

        var currentRow = mutableMapOf<Int, String>()
        var inRow = false
        var inCell = false
        var cellType = ""
        var cellColIndex = 0
        var nextAutoCol = 0
        var inValue = false
        var inInlineText = false
        val textBuffer = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "row" -> {
                            inRow = true
                            currentRow = mutableMapOf()
                            nextAutoCol = 0
                        }
                        "c" -> if (inRow) {
                            inCell = true
                            cellType = parser.getAttributeValue(null, "t").orEmpty()
                            val ref = parser.getAttributeValue(null, "r")
                            cellColIndex = parseColumnIndex(ref) ?: nextAutoCol
                            nextAutoCol = cellColIndex + 1
                            textBuffer.setLength(0)
                        }
                        "v" -> if (inCell) inValue = true
                        "t" -> if (inCell) inInlineText = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inCell && (inValue || inInlineText)) {
                        textBuffer.append(parser.text.orEmpty())
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "v" -> inValue = false
                        "t" -> inInlineText = false
                        "c" -> if (inCell) {
                            val raw = textBuffer.toString()
                            val resolved = when (cellType) {
                                "s" -> raw.trim().toIntOrNull()?.let { sharedStrings.getOrNull(it) }.orEmpty()
                                else -> raw
                            }
                            currentRow[cellColIndex] = resolved
                            inCell = false
                        }
                        "row" -> if (inRow) {
                            if (currentRow.isNotEmpty()) {
                                val maxCol = currentRow.keys.maxOrNull() ?: 0
                                val dense = (0..maxCol).map { idx -> currentRow[idx].orEmpty() }
                                if (dense.any { it.isNotBlank() }) {
                                    rows.add(dense)
                                }
                            }
                            inRow = false
                        }
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun parseColumnIndex(cellRef: String?): Int? {
        if (cellRef.isNullOrBlank()) return null
        var col = 0
        var foundLetter = false
        for (ch in cellRef) {
            if (ch in 'A'..'Z') {
                col = col * 26 + (ch - 'A' + 1)
                foundLetter = true
            } else if (ch in 'a'..'z') {
                col = col * 26 + (ch - 'a' + 1)
                foundLetter = true
            } else {
                break
            }
        }
        return if (foundLetter) col - 1 else null
    }

    private fun mapRowsToBears(rows: List<List<String>>): ParsedImportResult {
        if (rows.isEmpty()) return ParsedImportResult(emptyList(), 0)

        val firstRowLower = rows.first().map { it.trim().lowercase(Locale.US) }
        val hasHeader = firstRowLower.any {
            it.contains("date") || it.contains("bristol") || it.contains("place")
        }

        val dateCol: Int
        val timeCol: Int
        val bristolCol: Int
        val placeCol: Int
        val latCol: Int
        val lonCol: Int
        val notesCol: Int
        val dataRows: List<List<String>>

        if (hasHeader) {
            dateCol = firstRowLower.indexOfFirst { it.contains("date") }.takeIf { it >= 0 } ?: 0
            timeCol = firstRowLower.indexOfFirst { it.contains("time") }.takeIf { it >= 0 } ?: 1
            bristolCol = firstRowLower.indexOfFirst {
                it.contains("bristol") && !it.contains("desc")
            }.takeIf { it >= 0 } ?: 2
            placeCol = firstRowLower.indexOfFirst { it.contains("place") || it.contains("location") }
                .takeIf { it >= 0 } ?: 4
            latCol = firstRowLower.indexOfFirst { it.contains("lat") }.takeIf { it >= 0 } ?: 5
            lonCol = firstRowLower.indexOfFirst { it.contains("lon") || it.contains("lng") }
                .takeIf { it >= 0 } ?: 6
            notesCol = firstRowLower.indexOfFirst { it.contains("note") }.takeIf { it >= 0 } ?: 7
            dataRows = rows.drop(1)
        } else {
            dateCol = 0
            timeCol = 1
            bristolCol = 2
            placeCol = 4
            latCol = 5
            lonCol = 6
            notesCol = 7
            dataRows = rows
        }

        val parsed = mutableListOf<BearEntity>()
        var skipped = 0

        for (row in dataRows) {
            val rawDate = row.getOrNull(dateCol)?.trim().orEmpty()
            val rawTime = row.getOrNull(timeCol)?.trim().orEmpty()
            val rawBristol = row.getOrNull(bristolCol)?.trim().orEmpty()

            val dateParts = parseDateParts(rawDate)
            val bristolInt = parseBristolType(rawBristol)

            if (dateParts == null || bristolInt == null) {
                skipped++
                continue
            }

            val timeParts = parseTimeParts(rawTime) ?: (12 to 0)
            val timestamp = BearDateFormatter.combineDateAndTime(
                year = dateParts.first,
                month = dateParts.second,
                dayOfMonth = dateParts.third,
                hour = timeParts.first,
                minute = timeParts.second
            )

            val place = row.getOrNull(placeCol)?.trim()?.takeIf { it.isNotEmpty() }
            val lat = row.getOrNull(latCol)?.trim()?.toDoubleOrNull()?.takeIf { it in -90.0..90.0 }
            val lon = row.getOrNull(lonCol)?.trim()?.toDoubleOrNull()?.takeIf { it in -180.0..180.0 }
            val validLat = if (lat != null && lon != null) lat else null
            val validLon = if (lat != null && lon != null) lon else null
            val notes = row.getOrNull(notesCol)?.trim()?.takeIf { it.isNotEmpty() }

            parsed.add(
                BearEntity(
                    id = 0L,
                    dateTime = timestamp,
                    bristolType = bristolInt,
                    placeName = place,
                    latitude = validLat,
                    longitude = validLon,
                    notes = notes,
                    createdAt = System.currentTimeMillis()
                )
            )
        }

        return ParsedImportResult(bears = parsed, skippedRows = skipped)
    }

    private fun parseBristolType(raw: String): Int? {
        val asNumber = raw.toDoubleOrNull()?.roundToInt()
        if (asNumber != null && asNumber in 1..7) return asNumber
        val digit = Regex("""\b([1-7])\b""").find(raw)?.groupValues?.get(1)?.toIntOrNull()
        return digit?.takeIf { it in 1..7 }
    }

    /**
     * Returns (year, 0-based month, dayOfMonth). Supports ISO strings, common date formats, and Excel serial dates.
     */
    private fun parseDateParts(raw: String): Triple<Int, Int, Int>? {
        if (raw.isBlank()) return null

        // Excel serial date (e.g. 46022 or 46022.5)
        raw.toDoubleOrNull()?.let { serial ->
            if (serial >= 20_000.0 && serial <= 80_000.0) {
                val cal = Calendar.getInstance().apply {
                    clear()
                    set(1899, Calendar.DECEMBER, 30, 0, 0, 0)
                    add(Calendar.DAY_OF_YEAR, floor(serial).toInt())
                }
                return Triple(
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)
                )
            }
        }

        val patterns = listOf(
            "yyyy-MM-dd",
            "yyyy/MM/dd",
            "dd/MM/yyyy",
            "MM/dd/yyyy",
            "dd-MM-yyyy",
            "MMM d, yyyy",
            "EEE, MMM d, yyyy"
        )
        for (pattern in patterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
                val date = sdf.parse(raw) ?: continue
                val cal = Calendar.getInstance().apply { time = date }
                return Triple(
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)
                )
            } catch (_: Exception) {
                // try next pattern
            }
        }
        return null
    }

    /**
     * Returns (hourOfDay 0..23, minute 0..59). Supports HH:mm, h:mm a, and Excel fractional day values.
     */
    private fun parseTimeParts(raw: String): Pair<Int, Int>? {
        if (raw.isBlank()) return null

        // Excel fractional time (0.0 .. < 1.0)
        raw.toDoubleOrNull()?.let { fraction ->
            if (fraction >= 0.0 && fraction < 1.0) {
                val totalMinutes = (fraction * 24.0 * 60.0).roundToInt().coerceIn(0, 1439)
                return (totalMinutes / 60) to (totalMinutes % 60)
            }
        }

        val patterns = listOf("HH:mm", "H:mm", "HH:mm:ss", "h:mm a", "h:mma")
        for (pattern in patterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
                val date = sdf.parse(raw.uppercase(Locale.US)) ?: continue
                val cal = Calendar.getInstance().apply { time = date }
                return cal.get(Calendar.HOUR_OF_DAY) to cal.get(Calendar.MINUTE)
            } catch (_: Exception) {
                // try next
            }
        }
        return null
    }
}
