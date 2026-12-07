package com.example.feature.core.text

/**
 * HadeethEnc ships a `#`-framed notice that it asks apps not to remove. It is kept in full, but
 * rendered as a readable Arabic source footnote instead of raw `#-----` lines in the middle of a page.
 */
object PublisherNotice {
    private val keyed = Regex("""^#\s*([^:]+):\s*(.+)$""")

    fun format(text: String?): String? {
        if (text == null || !text.contains("#---")) return text
        val lines = text.lines()
        val start = lines.indexOfFirst { it.trimStart().startsWith("#---") }
        if (start < 0) return text
        val end = (start + 1 until lines.size).firstOrNull { lines[it].trimStart().startsWith("#---") } ?: lines.lastIndex
        val block = lines.subList(start, end + 1).map { it.trim() }.filter { it.startsWith("#") && !it.startsWith("#---") }

        val fields = block.mapNotNull { keyed.find(it)?.destructured?.let { (k, v) -> k.trim().lowercase() to v.trim() } }.toMap()
        val title = block.firstOrNull { keyed.find(it) == null && !it.contains("PLEASE", ignoreCase = true) }
            ?.removePrefix("#")?.trim()
        val footer = buildList {
            add("المصدر: موسوعة الأحاديث النبوية المترجمة" + (title?.let { " ($it)" } ?: ""))
            fields["source"]?.let { add("الرابط: $it") }
            fields["last update"]?.let { add("آخر تحديث: $it") }
            fields["check for updates"]?.let { add("التحقق من التحديثات: $it") }
            fields["language"]?.let { add("اللغة: $it") }
        }.joinToString("\n")

        val before = lines.subList(0, start).joinToString("\n").trimEnd()
        val after = lines.subList(end + 1, lines.size).joinToString("\n").trim()
        return listOf(before, footer, after).filter { it.isNotBlank() }.joinToString("\n\n")
    }
}
