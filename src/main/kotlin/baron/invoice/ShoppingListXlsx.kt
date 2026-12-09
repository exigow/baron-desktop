package baron.invoice

import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ShoppingListXlsx {
    private const val XML = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
    private const val MAIN = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
    private const val RELS = "http://schemas.openxmlformats.org/package/2006/relationships"
    private const val DOCUMENT_RELS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
    private const val SHEET_TYPES = "application/vnd.openxmlformats-officedocument.spreadsheetml"
    private const val SHOP_COLOR = "D9EAD3"
    private const val SHOP_FILL = 2
    private const val TOP = 1
    private const val BOTTOM = 2
    private const val OUTLINES = 4
    private const val TITLE = 2 * OUTLINES
    private const val COLUMNS = "ABCD"
    private const val CHECKBOX_WIDTH = 6
    private const val CHECKBOX_INSET = 19
    private const val FIRST_SHAPE = 1025
    private const val TITLE_ROW = 1

    // important detail: twice the 15 pt a row takes by default
    private const val TITLE_HEIGHT = "30"
    private const val MAX_WIDTH = 60
    private const val MAX_SHEET_NAME = 31
    private const val CONTENT_TYPES =
        "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
            "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
            "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
            "<Override PartName=\"/xl/workbook.xml\" ContentType=\"$SHEET_TYPES.sheet.main+xml\"/>" +
            "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"$SHEET_TYPES.worksheet+xml\"/>" +
            "<Override PartName=\"/xl/styles.xml\" ContentType=\"$SHEET_TYPES.styles+xml\"/>" +
            "<Default Extension=\"vml\" ContentType=\"application/vnd.openxmlformats-officedocument.vmlDrawing\"/>" +
            "</Types>"
    private const val ROOT_RELS =
        "<Relationships xmlns=\"$RELS\">" +
            "<Relationship Id=\"rId1\" Type=\"$DOCUMENT_RELS/officeDocument\" Target=\"xl/workbook.xml\"/>" +
            "</Relationships>"
    private const val WORKBOOK_RELS =
        "<Relationships xmlns=\"$RELS\">" +
            "<Relationship Id=\"rId1\" Type=\"$DOCUMENT_RELS/worksheet\" Target=\"worksheets/sheet1.xml\"/>" +
            "<Relationship Id=\"rId2\" Type=\"$DOCUMENT_RELS/styles\" Target=\"styles.xml\"/>" +
            "</Relationships>"
    private const val SHEET_RELS =
        "<Relationships xmlns=\"$RELS\">" +
            "<Relationship Id=\"rId1\" Type=\"$DOCUMENT_RELS/vmlDrawing\" Target=\"../drawings/vmlDrawing1.vml\"/>" +
            "</Relationships>"

    // important detail: checkboxes are form controls, the only clickable kind both Excel and LibreOffice read
    private const val CHECKBOX_TYPE =
        "<o:shapelayout v:ext=\"edit\"><o:idmap v:ext=\"edit\" data=\"1\"/></o:shapelayout>" +
            "<v:shapetype id=\"_x0000_t201\" coordsize=\"21600,21600\" o:spt=\"201\"" +
            " path=\"m,l,21600r21600,l21600,xe\"><v:stroke joinstyle=\"miter\"/>" +
            "<v:path shadowok=\"f\" o:extrusionok=\"f\" strokeok=\"f\" fillok=\"f\" o:connecttype=\"rect\"/>" +
            "<o:lock v:ext=\"edit\" shapetype=\"t\"/></v:shapetype>"
    private val SIDES = listOf("top" to TOP, "bottom" to BOTTOM)
    private val FORBIDDEN = Regex("""[\\/:*?"<>|\[\]]""")
    private val UNWRITABLE = Regex("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]")

    fun bytes(title: String, groups: List<ShoppingGroup>): ByteArray {
        val parts = mapOf(
            "[Content_Types].xml" to CONTENT_TYPES,
            "_rels/.rels" to ROOT_RELS,
            "xl/workbook.xml" to workbook(title),
            "xl/_rels/workbook.xml.rels" to WORKBOOK_RELS,
            "xl/styles.xml" to styles(),
            "xl/worksheets/sheet1.xml" to sheet(title, groups),
            "xl/worksheets/_rels/sheet1.xml.rels" to SHEET_RELS,
            "xl/drawings/vmlDrawing1.vml" to checkboxes(groups)
        )
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            parts.forEach { (name, xml) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write((XML + xml).toByteArray())
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }

    fun fileName(title: String): String = title.replace(FORBIDDEN, "-") + ".xlsx"

    // important detail: a cell format is its outline edges as a bit mask, plus OUTLINES when it has the shop fill
    private fun styles(): String {
        val borders = (0 until OUTLINES).joinToString("") { edges ->
            val sides = SIDES.joinToString("") { (side, bit) ->
                if (edges and bit == 0) "<$side/>" else "<$side style=\"thin\"><color auto=\"1\"/></$side>"
            }
            "<border><left/><right/>$sides<diagonal/></border>"
        }
        val formats = (0 until TITLE).joinToString("") { format ->
            val fill = if (format < OUTLINES) 0 else SHOP_FILL
            "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"$fill\" borderId=\"${format % OUTLINES}\" xfId=\"0\"" +
                " applyFill=\"1\" applyBorder=\"1\"/>"
        }
        return "<styleSheet xmlns=\"$MAIN\">" +
            "<fonts count=\"2\">" +
            "<font><sz val=\"11\"/><name val=\"Calibri\"/><family val=\"2\"/></font>" +
            "<font><sz val=\"14\"/><name val=\"Calibri\"/><family val=\"2\"/></font>" +
            "</fonts>" +
            "<fills count=\"3\">" +
            "<fill><patternFill patternType=\"none\"/></fill><fill><patternFill patternType=\"gray125\"/></fill>" +
            "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FF$SHOP_COLOR\"/></patternFill></fill>" +
            "</fills>" +
            "<borders count=\"$OUTLINES\">$borders</borders>" +
            "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>" +
            "<cellXfs count=\"${TITLE + 1}\">$formats" +
            "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/>" +
            "</cellXfs>" +
            "<cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles>" +
            "</styleSheet>"
    }

    private fun workbook(title: String): String {
        val name = title.replace(FORBIDDEN, "-")
            .take(MAX_SHEET_NAME)
            .trim()
        return "<workbook xmlns=\"$MAIN\" xmlns:r=\"$DOCUMENT_RELS\">" +
            "<sheets><sheet name=\"${escaped(name)}\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>"
    }

    private fun sheet(title: String, groups: List<ShoppingGroup>): String {
        val items = groups.flatMap { it.items }
        val names = width(groups.map { it.shop } + items.map { it.name })
        val amounts = width(items.map { it.amount })
        val clients = width(items.map { it.client })
        val heading = text("A$TITLE_ROW", title, TITLE)
        val rows = mutableListOf("<row r=\"$TITLE_ROW\" ht=\"$TITLE_HEIGHT\" customHeight=\"1\">$heading</row>")
        var next = TITLE_ROW + 1
        for (group in groups) {
            val items = group.items.map { listOf(it.name, "", it.amount, it.client) }
            val lines = listOf(listOf(group.shop, "", "", "")) + items
            lines.forEachIndexed { index, values ->
                val edges = (if (index == 0) TOP else 0) + (if (index == lines.lastIndex) BOTTOM else 0)
                val cells = values.mapIndexed { column, value ->
                    text("${COLUMNS[column]}$next", value, (if (index == 0) OUTLINES else 0) + edges)
                }
                rows += row(next, cells.joinToString(""))
                next++
            }
        }
        return "<worksheet xmlns=\"$MAIN\" xmlns:r=\"$DOCUMENT_RELS\"><cols>" +
            "<col min=\"1\" max=\"1\" width=\"$names\" customWidth=\"1\"/>" +
            "<col min=\"2\" max=\"2\" width=\"$CHECKBOX_WIDTH\" customWidth=\"1\"/>" +
            "<col min=\"3\" max=\"3\" width=\"$amounts\" customWidth=\"1\"/>" +
            "<col min=\"4\" max=\"4\" width=\"$clients\" customWidth=\"1\"/>" +
            "</cols><sheetData>${rows.joinToString("")}</sheetData>" +
            "<mergeCells count=\"1\"><mergeCell ref=\"A1:D1\"/></mergeCells><legacyDrawing r:id=\"rId1\"/></worksheet>"
    }

    private fun checkboxes(groups: List<ShoppingGroup>): String {
        val shapes = mutableListOf<String>()
        var row = TITLE_ROW
        for (group in groups) {
            row++
            repeat(group.items.size) { shapes += checkbox(FIRST_SHAPE + shapes.size, row++) }
        }
        return "<xml xmlns:v=\"urn:schemas-microsoft-com:vml\" xmlns:o=\"urn:schemas-microsoft-com:office:office\"" +
            " xmlns:x=\"urn:schemas-microsoft-com:office:excel\">$CHECKBOX_TYPE${shapes.joinToString("")}</xml>"
    }

    private fun checkbox(id: Int, row: Int): String =
        "<v:shape id=\"_x0000_s$id\" type=\"#_x0000_t201\"" +
            " style=\"position:absolute;z-index:${id - FIRST_SHAPE + 1}\"" +
            " filled=\"f\" stroked=\"f\" o:insetmode=\"auto\">" +
            "<v:textbox style=\"mso-direction-alt:auto\" o:singleclick=\"f\"><div style=\"text-align:left\"></div>" +
            "</v:textbox><x:ClientData ObjectType=\"Checkbox\"><x:SizeWithCells/>" +
            "<x:Anchor>1, $CHECKBOX_INSET, $row, 0, 2, 0, ${row + 1}, 0</x:Anchor>" +
            "<x:AutoFill>False</x:AutoFill><x:AutoLine>False</x:AutoLine><x:TextVAlign>Center</x:TextVAlign>" +
            "<x:NoThreeD/></x:ClientData></v:shape>"

    private fun width(texts: List<String>): Int = (texts.maxOfOrNull { it.length } ?: 0).coerceAtMost(MAX_WIDTH) + 2

    private fun row(number: Int, cells: String): String = "<row r=\"$number\">$cells</row>"

    private fun text(cell: String, value: String, style: Int): String =
        if (value.isEmpty()) "<c r=\"$cell\" s=\"$style\"/>"
        else "<c r=\"$cell\" s=\"$style\" t=\"inlineStr\"><is><t xml:space=\"preserve\">${escaped(value)}</t></is></c>"

    private fun escaped(text: String): String =
        text.replace(UNWRITABLE, "")
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
}
