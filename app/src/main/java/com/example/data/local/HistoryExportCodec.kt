package com.example.data.local

/**
 * Zero-dependency JSON & CSV serializer/parser for offline history export/import.
 * Pure Kotlin so it runs identically on Android and plain JVM unit tests.
 */
object HistoryExportCodec {

    fun toJson(entries: List<HistoryEntry>): String {
        val sb = StringBuilder()
        sb.appendLine("[")
        entries.forEachIndexed { idx, e ->
            sb.append("  {")
            sb.append("\"expression\":\"${escapeJson(e.expression)}\",")
            sb.append("\"result\":\"${escapeJson(e.result)}\",")
            sb.append("\"mode\":\"${escapeJson(e.mode)}\",")
            sb.append("\"timestamp\":${e.timestamp},")
            sb.append("\"isPinned\":${e.isPinned},")
            sb.append("\"note\":\"${escapeJson(e.note)}\"")
            sb.append("}")
            if (idx < entries.lastIndex) sb.append(",")
            sb.appendLine()
        }
        sb.append("]")
        return sb.toString()
    }

    fun fromJson(json: String): List<HistoryEntry> {
        val result = mutableListOf<HistoryEntry>()
        val trimmed = json.trim()
        if (!trimmed.startsWith("[")) return emptyList()

        // Extract top-level {...} objects safely respecting quoted strings
        var i = 0
        while (i < trimmed.length) {
            if (trimmed[i] == '{') {
                val start = i
                var depth = 0
                var inStr = false
                var esc = false
                while (i < trimmed.length) {
                    val c = trimmed[i]
                    if (esc) {
                        esc = false
                    } else if (c == '\\' && inStr) {
                        esc = true
                    } else if (c == '"') {
                        inStr = !inStr
                    } else if (!inStr) {
                        if (c == '{') depth++
                        else if (c == '}') {
                            depth--
                            if (depth == 0) {
                                val obj = trimmed.substring(start, i + 1)
                                parseObject(obj)?.let { result.add(it) }
                                break
                            }
                        }
                    }
                    i++
                }
            }
            i++
        }
        return result
    }

    fun toCsv(entries: List<HistoryEntry>): String {
        val sb = StringBuilder()
        sb.appendLine("Timestamp,Mode,Expression,Result,Pinned,Note")
        for (e in entries) {
            sb.appendLine(
                "${e.timestamp},${escapeCsv(e.mode)},${escapeCsv(e.expression)}," +
                    "${escapeCsv(e.result)},${e.isPinned},${escapeCsv(e.note)}"
            )
        }
        return sb.toString()
    }

    private fun parseObject(obj: String): HistoryEntry? {
        val expr = extractStringField(obj, "expression") ?: return null
        val res = extractStringField(obj, "result") ?: return null
        val mode = extractStringField(obj, "mode") ?: "STANDARD"
        val note = extractStringField(obj, "note") ?: ""
        val pinned = Regex("\"isPinned\"\\s*:\\s*(true|false)").find(obj)
            ?.groupValues?.get(1)?.toBooleanStrictOrNull() ?: false
        val ts = Regex("\"timestamp\"\\s*:\\s*(\\d+)").find(obj)
            ?.groupValues?.get(1)?.toLongOrNull() ?: System.currentTimeMillis()
        return HistoryEntry(
            expression = expr,
            result = res,
            mode = mode,
            timestamp = ts,
            isPinned = pinned,
            note = note
        )
    }

    private fun extractStringField(obj: String, key: String): String? {
        val pattern = "\"$key\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"".toRegex()
        val raw = pattern.find(obj)?.groupValues?.get(1) ?: return null
        return unescapeJson(raw)
    }

    private fun escapeJson(s: String): String = buildString {
        for (c in s) {
            when (c) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(c)
            }
        }
    }

    private fun unescapeJson(s: String): String = buildString {
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '\\' && i + 1 < s.length) {
                i++
                when (s[i]) {
                    '\\' -> append('\\')
                    '"' -> append('"')
                    'n' -> append('\n')
                    'r' -> append('\r')
                    't' -> append('\t')
                    else -> append(s[i])
                }
            } else {
                append(c)
            }
            i++
        }
    }

    private fun escapeCsv(s: String): String {
        val needsQuotes = s.contains(',') || s.contains('"') || s.contains('\n')
        val escaped = s.replace("\"", "\"\"")
        return if (needsQuotes) "\"$escaped\"" else escaped
    }
}
