package app.novafiles.core.util

import app.novafiles.core.model.TrashEntry

/**
 * Dependency-free, JVM-testable JSON codec specifically for Recycle Bin manifests.
 * Uses strict escaping so arbitrary filenames (quotes, unicode, backslashes) round-trip safely.
 */
object SimpleJson {

    fun encodeTrashEntries(entries: List<TrashEntry>): String {
        val sb = StringBuilder()
        sb.append("[")
        entries.forEachIndexed { index, e ->
            if (index > 0) sb.append(",")
            sb.append("{")
            sb.append("\"id\":").append(quote(e.id)).append(",")
            sb.append("\"originalPath\":").append(quote(e.originalPath)).append(",")
            sb.append("\"originalName\":").append(quote(e.originalName)).append(",")
            sb.append("\"trashPath\":").append(quote(e.trashPath)).append(",")
            sb.append("\"isDirectory\":").append(e.isDirectory).append(",")
            sb.append("\"size\":").append(e.size).append(",")
            sb.append("\"deletedAtMillis\":").append(e.deletedAtMillis)
            sb.append("}")
        }
        sb.append("]")
        return sb.toString()
    }

    fun decodeTrashEntries(json: String): List<TrashEntry> {
        val trimmed = json.trim()
        if (trimmed.isEmpty() || trimmed == "[]") return emptyList()
        val parser = Parser(trimmed)
        val root = parser.parseValue()
        if (root !is List<*>) return emptyList()
        return root.mapNotNull { item ->
            @Suppress("UNCHECKED_CAST")
            val map = item as? Map<String, Any?> ?: return@mapNotNull null
            val id = map["id"] as? String ?: return@mapNotNull null
            val originalPath = map["originalPath"] as? String ?: return@mapNotNull null
            val originalName = map["originalName"] as? String ?: return@mapNotNull null
            val trashPath = map["trashPath"] as? String ?: return@mapNotNull null
            val isDirectory = map["isDirectory"] as? Boolean ?: false
            val size = (map["size"] as? Number)?.toLong() ?: 0L
            val deletedAtMillis = (map["deletedAtMillis"] as? Number)?.toLong() ?: 0L
            TrashEntry(
                id = id,
                originalPath = originalPath,
                originalName = originalName,
                trashPath = trashPath,
                isDirectory = isDirectory,
                size = size,
                deletedAtMillis = deletedAtMillis
            )
        }
    }

    internal fun quote(value: String): String = buildString(value.length + 2) {
        append('"')
        for (ch in value) {
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) {
                    append(String.format("\\u%04x", ch.code))
                } else {
                    append(ch)
                }
            }
        }
        append('"')
    }

    private class Parser(private val src: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) return null
            return when (src[pos]) {
                '[' -> parseArray()
                '{' -> parseObject()
                '"' -> parseString()
                't' -> parseLiteral("true", true)
                'f' -> parseLiteral("false", false)
                'n' -> parseLiteral("null", null)
                else -> parseNumber()
            }
        }

        private fun parseArray(): List<Any?> {
            val list = mutableListOf<Any?>()
            pos++ // '['
            skipWhitespace()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            }
            while (pos < src.length) {
                list.add(parseValue())
                skipWhitespace()
                if (pos >= src.length) break
                when (src[pos]) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        break
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at $pos")
                }
            }
            return list
        }

        private fun parseObject(): Map<String, Any?> {
            val map = mutableMapOf<String, Any?>()
            pos++ // '{'
            skipWhitespace()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            }
            while (pos < src.length) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                if (pos >= src.length || src[pos] != ':') {
                    throw IllegalArgumentException("Expected ':' at $pos")
                }
                pos++
                map[key] = parseValue()
                skipWhitespace()
                if (pos >= src.length) break
                when (src[pos]) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        break
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at $pos")
                }
            }
            return map
        }

        private fun parseString(): String {
            pos++ // '"'
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                if (ch == '"') return sb.toString()
                if (ch == '\\' && pos < src.length) {
                    when (val esc = src[pos++]) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            val hex = src.substring(pos, pos + 4)
                            sb.append(hex.toInt(16).toChar())
                            pos += 4
                        }
                        else -> sb.append(esc)
                    }
                } else {
                    sb.append(ch)
                }
            }
            throw IllegalArgumentException("Unterminated string")
        }

        private fun parseLiteral(literal: String, value: Any?): Any? {
            if (src.startsWith(literal, pos)) {
                pos += literal.length
                return value
            }
            throw IllegalArgumentException("Expected $literal at $pos")
        }

        private fun parseNumber(): Number {
            val start = pos
            while (pos < src.length && src[pos] in "-0123456789.eE+") pos++
            val token = src.substring(start, pos)
            return if ('.' in token || 'e' in token || 'E' in token) {
                token.toDouble()
            } else {
                token.toLong()
            }
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }
    }
}
