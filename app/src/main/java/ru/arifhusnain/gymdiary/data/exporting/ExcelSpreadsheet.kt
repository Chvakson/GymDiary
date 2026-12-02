package ru.arifhusnain.gymdiary.data.exporting

object ExcelSpreadsheet {
    fun workbook(sheetName: String, headers: List<String>, rows: List<List<String>>): String {
        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        sb.append("<?mso-application progid=\"Excel.Sheet\"?>\n")
        sb.append("<Workbook xmlns=\"urn:schemas-microsoft-com:office:spreadsheet\" ")
        sb.append("xmlns:ss=\"urn:schemas-microsoft-com:office:spreadsheet\">\n")
        sb.append(" <Styles>\n")
        sb.append("  <Style ss:ID=\"Header\"><Font ss:Bold=\"1\"/></Style>\n")
        sb.append(" </Styles>\n")
        sb.append(" <Worksheet ss:Name=\"").append(escape(sheetName.take(31))).append("\">\n")
        sb.append("  <Table>\n")
        appendRow(sb, headers, header = true)
        rows.forEach { appendRow(sb, it, header = false) }
        sb.append("  </Table>\n")
        sb.append(" </Worksheet>\n")
        sb.append("</Workbook>\n")
        return sb.toString()
    }

    private fun appendRow(sb: StringBuilder, cells: List<String>, header: Boolean) {
        sb.append("   <Row>\n")
        cells.forEach { value ->
            sb.append("    <Cell")
            if (header) sb.append(" ss:StyleID=\"Header\"")
            sb.append("><Data ss:Type=\"String\">")
            sb.append(escape(value))
            sb.append("</Data></Cell>\n")
        }
        sb.append("   </Row>\n")
    }

    private fun escape(value: String): String =
        buildString(value.length) {
            value.forEach { ch ->
                when (ch) {
                    '&' -> append("&amp;")
                    '<' -> append("&lt;")
                    '>' -> append("&gt;")
                    '"' -> append("&quot;")
                    '\n', '\r', '\t' -> append(' ')
                    else -> if (ch.code >= 32) append(ch)
                }
            }
        }
}
