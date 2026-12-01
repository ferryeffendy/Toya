package com.example.util

import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.max
import kotlin.math.min

/**
 * Penulis workbook Microsoft Excel (.xlsx / OOXML SpreadsheetML) murni Kotlin tanpa dependensi berat.
 * Mendukung multi-sheet, warna tab, gaya sel Pure Azure & Toska, format Rupiah/Persen,
 * rumus Excel aktif (dengan nilai cache), freeze pane, AutoFilter, merge cells, dan print Fit-to-Page A4.
 */
internal object XlsxWorkbookWriter {

    // Indeks cellXfs pada xl/styles.xml (urutan HARUS cocok 100%)
    const val STYLE_DEFAULT = 0
    const val STYLE_TITLE = 1
    const val STYLE_SUBTITLE = 2
    const val STYLE_SECTION = 3
    const val STYLE_HEADER_LEFT = 4
    const val STYLE_HEADER_RIGHT = 5
    const val STYLE_HEADER_CENTER = 6
    const val STYLE_TEXT = 7
    const val STYLE_TEXT_ALT = 8
    const val STYLE_TEXT_BOLD = 9
    const val STYLE_INT = 10
    const val STYLE_INT_ALT = 11
    const val STYLE_CURRENCY = 12
    const val STYLE_CURRENCY_ALT = 13
    const val STYLE_PERCENT = 14
    const val STYLE_PERCENT_ALT = 15
    const val STYLE_DECIMAL = 16
    const val STYLE_DECIMAL_ALT = 17
    const val STYLE_TOTAL_TEXT = 18
    const val STYLE_TOTAL_INT = 19
    const val STYLE_TOTAL_CURRENCY = 20
    const val STYLE_TOTAL_PERCENT = 21
    const val STYLE_PROFIT_POS = 22
    const val STYLE_PROFIT_NEG = 23
    const val STYLE_BADGE_OK = 24
    const val STYLE_BADGE_WARN = 25
    const val STYLE_BADGE_BAD = 26
    const val STYLE_KPI_LABEL = 27
    const val STYLE_KPI_CURRENCY = 28
    const val STYLE_KPI_INT = 29
    const val STYLE_KPI_PERCENT = 30
    const val STYLE_TEXT_CENTER = 31
    const val STYLE_TEXT_CENTER_ALT = 32

    sealed class CellValue {
        data class Text(val value: String) : CellValue()
        data class Number(val value: Double) : CellValue()
        data class Formula(val expression: String, val cachedValue: Double) : CellValue()
        data object Blank : CellValue()
    }

    data class CellSpec(
        val colIndex: Int, // 0-based
        val value: CellValue,
        val styleIndex: Int = STYLE_DEFAULT
    )

    data class RowSpec(
        val rowNumber: Int, // 1-based
        val cells: List<CellSpec>,
        val heightPt: Double? = null
    )

    data class MergeRange(
        val startCol: Int,
        val startRow: Int,
        val endCol: Int,
        val endRow: Int
    ) {
        fun toRef(): String = "${colLetters(startCol)}$startRow:${colLetters(endCol)}$endRow"
    }

    data class SheetSpec(
        val name: String,
        val tabColorHex: String, // RRGGBB tanpa #
        val rows: List<RowSpec>,
        val merges: List<MergeRange> = emptyList(),
        val freezeHeaderRow: Int = 0, // jumlah baris atas yang dibekukan
        val autoFilterRef: String? = null,
        val landscape: Boolean = true,
        val minColWidths: Map<Int, Double> = emptyMap(),
        val maxColWidth: Double = 38.0
    )

    fun colLetters(zeroBasedIndex: Int): String {
        var idx = zeroBasedIndex
        val sb = StringBuilder()
        while (idx >= 0) {
            sb.append(('A'.code + (idx % 26)).toChar())
            idx = (idx / 26) - 1
        }
        return sb.reverse().toString()
    }

    fun sanitizeSheetName(raw: String, fallback: String): String {
        val cleaned = raw
            .replace(Regex("[\\\\/?*\\[\\]:]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(31)
        return cleaned.ifBlank { fallback }
    }

    fun escapeXml(raw: String): String {
        val sb = StringBuilder(raw.length + 8)
        for (ch in raw) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                else -> {
                    // Buang karakter kontrol XML 1.0 ilegal agar Excel selalu membuka tanpa peringatan
                    val code = ch.code
                    if (code == 0x09 || code == 0x0A || code == 0x0D || code >= 0x20) {
                        sb.append(ch)
                    }
                }
            }
        }
        return sb.toString()
    }

    fun writeWorkbook(
        sheets: List<SheetSpec>,
        creator: String = "TOYA POS",
        title: String = "Laporan Keuangan TOYA",
        nowMillis: Long = System.currentTimeMillis()
    ): ByteArray {
        val usedNames = mutableSetOf<String>()
        val normalizedSheets = sheets.mapIndexed { idx, sheet ->
            var base = sanitizeSheetName(sheet.name, "Sheet${idx + 1}")
            var candidate = base
            var suffix = 2
            while (!usedNames.add(candidate.lowercase(Locale.ROOT))) {
                val tail = " ($suffix)"
                candidate = base.take(31 - tail.length) + tail
                suffix++
            }
            sheet.copy(name = candidate)
        }

        val baos = ByteArrayOutputStream(32 * 1024)
        ZipOutputStream(baos).use { zip ->
            putXmlEntry(zip, "[Content_Types].xml", buildContentTypesXml(normalizedSheets.size))
            putXmlEntry(zip, "_rels/.rels", buildRootRelsXml())
            putXmlEntry(zip, "docProps/core.xml", buildCorePropsXml(creator, title, nowMillis))
            putXmlEntry(zip, "docProps/app.xml", buildAppPropsXml(normalizedSheets))
            putXmlEntry(zip, "xl/workbook.xml", buildWorkbookXml(normalizedSheets))
            putXmlEntry(zip, "xl/_rels/workbook.xml.rels", buildWorkbookRelsXml(normalizedSheets.size))
            putXmlEntry(zip, "xl/styles.xml", buildStylesXml())
            normalizedSheets.forEachIndexed { idx, sheet ->
                putXmlEntry(
                    zip,
                    "xl/worksheets/sheet${idx + 1}.xml",
                    buildWorksheetXml(sheet, isSelected = idx == 0)
                )
            }
        }
        return baos.toByteArray()
    }

    private fun putXmlEntry(zip: ZipOutputStream, path: String, xml: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(xml.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun buildContentTypesXml(sheetCount: Int): String = buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
        append("<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">")
        append("<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>")
        append("<Default Extension=\"xml\" ContentType=\"application/xml\"/>")
        append("<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>")
        append("<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>")
        append("<Override PartName=\"/docProps/core.xml\" ContentType=\"application/vnd.openxmlformats-package.core-properties+xml\"/>")
        append("<Override PartName=\"/docProps/app.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.extended-properties+xml\"/>")
        for (i in 1..sheetCount) {
            append("<Override PartName=\"/xl/worksheets/sheet$i.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>")
        }
        append("</Types>")
    }

    private fun buildRootRelsXml(): String =
        "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
            "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
            "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>" +
            "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties\" Target=\"docProps/core.xml\"/>" +
            "<Relationship Id=\"rId3\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/extended-properties\" Target=\"docProps/app.xml\"/>" +
            "</Relationships>"

    private fun buildCorePropsXml(creator: String, title: String, nowMillis: Long): String {
        val isoFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val ts = isoFmt.format(Date(nowMillis))
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
            "<cp:coreProperties xmlns:cp=\"http://schemas.openxmlformats.org/package/2006/metadata/core-properties\" " +
            "xmlns:dc=\"http://purl.org/dc/elements/1.1/\" " +
            "xmlns:dcterms=\"http://purl.org/dc/terms/\" " +
            "xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\">" +
            "<dc:title>${escapeXml(title)}</dc:title>" +
            "<dc:creator>${escapeXml(creator)}</dc:creator>" +
            "<dcterms:created xsi:type=\"dcterms:W3CDTF\">$ts</dcterms:created>" +
            "<dcterms:modified xsi:type=\"dcterms:W3CDTF\">$ts</dcterms:modified>" +
            "</cp:coreProperties>"
    }

    private fun buildAppPropsXml(sheets: List<SheetSpec>): String = buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
        append("<Properties xmlns=\"http://schemas.openxmlformats.org/officeDocument/2006/extended-properties\" xmlns:vt=\"http://schemas.openxmlformats.org/officeDocument/2006/docPropsVTypes\">")
        append("<Application>TOYA POS</Application>")
        append("<HeadingPairs><vt:vector size=\"2\" baseType=\"variant\"><vt:variant><vt:lpstr>Worksheets</vt:lpstr></vt:variant><vt:variant><vt:i4>${sheets.size}</vt:i4></vt:variant></vt:vector></HeadingPairs>")
        append("<TitlesOfParts><vt:vector size=\"${sheets.size}\" baseType=\"lpstr\">")
        sheets.forEach { append("<vt:lpstr>${escapeXml(it.name)}</vt:lpstr>") }
        append("</vt:vector></TitlesOfParts>")
        append("</Properties>")
    }

    private fun buildWorkbookXml(sheets: List<SheetSpec>): String = buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
        append("<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">")
        append("<bookViews><workbookView xWindow=\"0\" yWindow=\"0\" windowWidth=\"22000\" windowHeight=\"14000\"/></bookViews>")
        append("<sheets>")
        sheets.forEachIndexed { idx, sheet ->
            append("<sheet name=\"${escapeXml(sheet.name)}\" sheetId=\"${idx + 1}\" r:id=\"rId${idx + 1}\"/>")
        }
        append("</sheets>")
        append("<calcPr calcId=\"191029\" fullCalcOnLoad=\"1\"/>")
        append("</workbook>")
    }

    private fun buildWorkbookRelsXml(sheetCount: Int): String = buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
        append("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">")
        for (i in 1..sheetCount) {
            append("<Relationship Id=\"rId$i\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet$i.xml\"/>")
        }
        append("<Relationship Id=\"rId${sheetCount + 1}\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>")
        append("</Relationships>")
    }

    private fun buildWorksheetXml(sheet: SheetSpec, isSelected: Boolean): String {
        val mergedColsByRow = mutableMapOf<Int, MutableSet<Int>>()
        sheet.merges.forEach { m ->
            if (m.endCol > m.startCol) {
                for (r in m.startRow..m.endRow) {
                    val set = mergedColsByRow.getOrPut(r) { mutableSetOf() }
                    for (c in m.startCol..m.endCol) set.add(c)
                }
            }
        }

        val maxColIndex = max(
            sheet.rows.flatMap { it.cells }.maxOfOrNull { it.colIndex } ?: 0,
            sheet.minColWidths.keys.maxOrNull() ?: 0
        )
        val colWidths = DoubleArray(maxColIndex + 1) { idx -> sheet.minColWidths[idx] ?: 11.0 }
        sheet.rows.forEach { row ->
            val mergedInRow = mergedColsByRow[row.rowNumber].orEmpty()
            row.cells.forEach { cell ->
                if (cell.colIndex !in mergedInRow) {
                    val estLen = when (val v = cell.value) {
                        is CellValue.Text -> v.value.length + 3.0
                        is CellValue.Number -> estimateNumericWidth(v.value, cell.styleIndex)
                        is CellValue.Formula -> estimateNumericWidth(v.cachedValue, cell.styleIndex)
                        CellValue.Blank -> 4.0
                    }
                    colWidths[cell.colIndex] = min(sheet.maxColWidth, max(colWidths[cell.colIndex], estLen))
                }
            }
        }

        return buildString(8192) {
            append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
            append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")
            append("<sheetPr><tabColor rgb=\"FF${sheet.tabColorHex}\"/><pageSetUpPr fitToPage=\"1\"/></sheetPr>")
            append("<sheetViews><sheetView")
            if (isSelected) append(" tabSelected=\"1\"")
            append(" workbookViewId=\"0\">")
            if (sheet.freezeHeaderRow > 0) {
                val topLeft = "A${sheet.freezeHeaderRow + 1}"
                append("<pane ySplit=\"${sheet.freezeHeaderRow}\" topLeftCell=\"$topLeft\" activePane=\"bottomLeft\" state=\"frozen\"/>")
            }
            append("</sheetView></sheetViews>")
            append("<sheetFormatPr defaultRowHeight=\"20\"/>")

            if (colWidths.isNotEmpty()) {
                append("<cols>")
                colWidths.forEachIndexed { idx, width ->
                    val colNum = idx + 1
                    val w = String.format(Locale.US, "%.2f", width)
                    append("<col min=\"$colNum\" max=\"$colNum\" width=\"$w\" customWidth=\"1\"/>")
                }
                append("</cols>")
            }

            append("<sheetData>")
            sheet.rows.forEach { row ->
                append("<row r=\"${row.rowNumber}\"")
                if (row.heightPt != null) {
                    append(" ht=\"${String.format(Locale.US, "%.1f", row.heightPt)}\" customHeight=\"1\"")
                }
                append(">")
                row.cells.sortedBy { it.colIndex }.forEach { cell ->
                    val ref = "${colLetters(cell.colIndex)}${row.rowNumber}"
                    when (val v = cell.value) {
                        is CellValue.Text -> {
                            append("<c r=\"$ref\" s=\"${cell.styleIndex}\" t=\"inlineStr\"><is><t xml:space=\"preserve\">${escapeXml(v.value)}</t></is></c>")
                        }
                        is CellValue.Number -> {
                            val numStr = formatExcelNumber(v.value)
                            append("<c r=\"$ref\" s=\"${cell.styleIndex}\"><v>$numStr</v></c>")
                        }
                        is CellValue.Formula -> {
                            val numStr = formatExcelNumber(v.cachedValue)
                            append("<c r=\"$ref\" s=\"${cell.styleIndex}\"><f>${escapeXml(v.expression)}</f><v>$numStr</v></c>")
                        }
                        CellValue.Blank -> {
                            append("<c r=\"$ref\" s=\"${cell.styleIndex}\"/>")
                        }
                    }
                }
                append("</row>")
            }
            append("</sheetData>")

            if (!sheet.autoFilterRef.isNullOrBlank()) {
                append("<autoFilter ref=\"${sheet.autoFilterRef}\"/>")
            }

            if (sheet.merges.isNotEmpty()) {
                append("<mergeCells count=\"${sheet.merges.size}\">")
                sheet.merges.forEach { m ->
                    append("<mergeCell ref=\"${m.toRef()}\"/>")
                }
                append("</mergeCells>")
            }

            append("<pageMargins left=\"0.4\" right=\"0.4\" top=\"0.55\" bottom=\"0.55\" header=\"0.3\" footer=\"0.3\"/>")
            val orient = if (sheet.landscape) "landscape" else "portrait"
            append("<pageSetup paperSize=\"9\" orientation=\"$orient\" fitToWidth=\"1\" fitToHeight=\"0\"/>")
            append("</worksheet>")
        }
    }

    private fun estimateNumericWidth(value: Double, styleIndex: Int): Double {
        val safe = if (value.isFinite()) value else 0.0
        val digits = kotlin.math.abs(safe).toLong().toString().length
        val commas = (digits - 1) / 3
        return when (styleIndex) {
            STYLE_CURRENCY, STYLE_CURRENCY_ALT, STYLE_TOTAL_CURRENCY,
            STYLE_PROFIT_POS, STYLE_PROFIT_NEG, STYLE_KPI_CURRENCY ->
                (digits + commas + 8).toDouble()
            STYLE_PERCENT, STYLE_PERCENT_ALT, STYLE_TOTAL_PERCENT, STYLE_KPI_PERCENT -> 10.5
            else -> (digits + commas + 4).toDouble()
        }
    }

    private fun formatExcelNumber(value: Double): String {
        val safe = if (value.isFinite()) value else 0.0
        val asLong = safe.toLong()
        return if (safe == asLong.toDouble()) asLong.toString() else String.format(Locale.US, "%.4f", safe)
    }

    private fun buildStylesXml(): String = buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
        append("<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")

        // Custom number formats
        append("<numFmts count=\"3\">")
        append("<numFmt numFmtId=\"164\" formatCode=\"&quot;Rp &quot;#,##0;-&quot;Rp &quot;#,##0;&quot;Rp &quot;0\"/>")
        append("<numFmt numFmtId=\"165\" formatCode=\"#,##0\"/>")
        append("<numFmt numFmtId=\"166\" formatCode=\"#,##0.0\"/>")
        append("</numFmts>")

        // Fonts (0..10)
        append("<fonts count=\"11\">")
        append("<font><sz val=\"10\"/><color rgb=\"FF0F1B2D\"/><name val=\"Calibri\"/></font>") // 0 default
        append("<font><b/><sz val=\"15\"/><color rgb=\"FFFFFFFF\"/><name val=\"Calibri\"/></font>") // 1 title
        append("<font><i/><sz val=\"10\"/><color rgb=\"FFE0F2FE\"/><name val=\"Calibri\"/></font>") // 2 subtitle
        append("<font><b/><sz val=\"11\"/><color rgb=\"FF0F4C8F\"/><name val=\"Calibri\"/></font>") // 3 section
        append("<font><b/><sz val=\"10\"/><color rgb=\"FFFFFFFF\"/><name val=\"Calibri\"/></font>") // 4 header
        append("<font><b/><sz val=\"10\"/><color rgb=\"FF0F1B2D\"/><name val=\"Calibri\"/></font>") // 5 bold dark
        append("<font><b/><sz val=\"10.5\"/><color rgb=\"FF15803D\"/><name val=\"Calibri\"/></font>") // 6 profit pos
        append("<font><b/><sz val=\"10.5\"/><color rgb=\"FFB91C1C\"/><name val=\"Calibri\"/></font>") // 7 profit neg
        append("<font><b/><sz val=\"9.5\"/><color rgb=\"FF166534\"/><name val=\"Calibri\"/></font>") // 8 badge ok
        append("<font><b/><sz val=\"9.5\"/><color rgb=\"FF92400E\"/><name val=\"Calibri\"/></font>") // 9 badge warn
        append("<font><b/><sz val=\"9.5\"/><color rgb=\"FF991B1B\"/><name val=\"Calibri\"/></font>") // 10 badge bad
        append("</fonts>")

        // Fills (0=none, 1=gray125 mandatory by OOXML spec, 2..10 custom)
        append("<fills count=\"11\">")
        append("<fill><patternFill patternType=\"none\"/></fill>") // 0
        append("<fill><patternFill patternType=\"gray125\"/></fill>") // 1
        append("<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FF0F4C8F\"/><bgColor indexed=\"64\"/></patternFill></fill>") // 2 Deep Ocean
        append("<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FF1D78D8\"/><bgColor indexed=\"64\"/></patternFill></fill>") // 3 Pure Azure
        append("<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFE8F3FE\"/><bgColor indexed=\"64\"/></patternFill></fill>") // 4 Soft Azure
        append("<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFF7FAFD\"/><bgColor indexed=\"64\"/></patternFill></fill>") // 5 Zebra Ice
        append("<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFDCFCE7\"/><bgColor indexed=\"64\"/></patternFill></fill>") // 6 Emerald Tint
        append("<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFFEF3C7\"/><bgColor indexed=\"64\"/></patternFill></fill>") // 7 Amber Tint
        append("<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFFEE2E2\"/><bgColor indexed=\"64\"/></patternFill></fill>") // 8 Crimson Tint
        append("<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFFFFFFF\"/><bgColor indexed=\"64\"/></patternFill></fill>") // 9 Pure White
        append("<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFF0F7FF\"/><bgColor indexed=\"64\"/></patternFill></fill>") // 10 KPI Surface
        append("</fills>")

        // Borders (0..4)
        append("<borders count=\"5\">")
        append("<border><left/><right/><top/><bottom/><diagonal/></border>") // 0 none
        append("<border><left style=\"thin\"><color rgb=\"FFDCE7F3\"/></left><right style=\"thin\"><color rgb=\"FFDCE7F3\"/></right><top style=\"thin\"><color rgb=\"FFDCE7F3\"/></top><bottom style=\"thin\"><color rgb=\"FFDCE7F3\"/></bottom><diagonal/></border>") // 1 grid
        append("<border><left/><right/><top style=\"medium\"><color rgb=\"FF1D78D8\"/></top><bottom style=\"double\"><color rgb=\"FF0F4C8F\"/></bottom><diagonal/></border>") // 2 total accounting
        append("<border><left/><right/><top/><bottom style=\"medium\"><color rgb=\"FF1D78D8\"/></bottom><diagonal/></border>") // 3 section bottom
        append("<border><left style=\"thin\"><color rgb=\"FFBFDBFE\"/></left><right style=\"thin\"><color rgb=\"FFBFDBFE\"/></right><top style=\"thin\"><color rgb=\"FFBFDBFE\"/></top><bottom style=\"thin\"><color rgb=\"FFBFDBFE\"/></bottom><diagonal/></border>") // 4 kpi border
        append("</borders>")

        append("<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>")

        // CellXfs (0..32 matching constants above)
        append("<cellXfs count=\"33\">")
        appendXf(0, 0, 0, 0, "left") // 0 DEFAULT
        appendXf(0, 1, 2, 0, "left", wrap = false) // 1 TITLE
        appendXf(0, 2, 3, 0, "left", wrap = false) // 2 SUBTITLE
        appendXf(0, 3, 4, 3, "left") // 3 SECTION
        appendXf(0, 4, 3, 1, "left", wrap = true) // 4 HEADER_LEFT
        appendXf(0, 4, 3, 1, "right", wrap = true) // 5 HEADER_RIGHT
        appendXf(0, 4, 3, 1, "center", wrap = true) // 6 HEADER_CENTER
        appendXf(0, 0, 9, 1, "left") // 7 TEXT
        appendXf(0, 0, 5, 1, "left") // 8 TEXT_ALT
        appendXf(0, 5, 9, 1, "left") // 9 TEXT_BOLD
        appendXf(165, 0, 9, 1, "right") // 10 INT
        appendXf(165, 0, 5, 1, "right") // 11 INT_ALT
        appendXf(164, 0, 9, 1, "right") // 12 CURRENCY
        appendXf(164, 0, 5, 1, "right") // 13 CURRENCY_ALT
        appendXf(10, 0, 9, 1, "right") // 14 PERCENT (built-in 0.00% -> id 10)
        appendXf(10, 0, 5, 1, "right") // 15 PERCENT_ALT
        appendXf(166, 0, 9, 1, "right") // 16 DECIMAL
        appendXf(166, 0, 5, 1, "right") // 17 DECIMAL_ALT
        appendXf(0, 5, 4, 2, "left") // 18 TOTAL_TEXT
        appendXf(165, 5, 4, 2, "right") // 19 TOTAL_INT
        appendXf(164, 5, 4, 2, "right") // 20 TOTAL_CURRENCY
        appendXf(10, 5, 4, 2, "right") // 21 TOTAL_PERCENT
        appendXf(164, 6, 6, 2, "right") // 22 PROFIT_POS
        appendXf(164, 7, 8, 2, "right") // 23 PROFIT_NEG
        appendXf(0, 8, 6, 1, "center") // 24 BADGE_OK
        appendXf(0, 9, 7, 1, "center") // 25 BADGE_WARN
        appendXf(0, 10, 8, 1, "center") // 26 BADGE_BAD
        appendXf(0, 3, 10, 4, "left") // 27 KPI_LABEL
        appendXf(164, 5, 10, 4, "right") // 28 KPI_CURRENCY
        appendXf(165, 5, 10, 4, "right") // 29 KPI_INT
        appendXf(10, 5, 10, 4, "right") // 30 KPI_PERCENT
        appendXf(0, 0, 9, 1, "center") // 31 TEXT_CENTER
        appendXf(0, 0, 5, 1, "center") // 32 TEXT_CENTER_ALT
        append("</cellXfs>")

        append("<cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles>")
        append("</styleSheet>")
    }

    private fun StringBuilder.appendXf(
        numFmtId: Int,
        fontId: Int,
        fillId: Int,
        borderId: Int,
        horizontal: String,
        wrap: Boolean = false
    ) {
        append("<xf numFmtId=\"$numFmtId\" fontId=\"$fontId\" fillId=\"$fillId\" borderId=\"$borderId\" xfId=\"0\"")
        if (numFmtId != 0) append(" applyNumberFormat=\"1\"")
        if (fontId != 0) append(" applyFont=\"1\"")
        if (fillId != 0) append(" applyFill=\"1\"")
        if (borderId != 0) append(" applyBorder=\"1\"")
        append(" applyAlignment=\"1\">")
        append("<alignment horizontal=\"$horizontal\" vertical=\"center\"")
        if (wrap) append(" wrapText=\"1\"")
        append("/></xf>")
    }
}
