package com.example.data

/**
 * Lightweight, zero-dependency pure-Kotlin JSON parser & serializer helper so that
 * embedded JS/JSON data from PHP endpoints and local history storage can be parsed
 * reliably in both Android runtime and pure-JVM unit tests without `org.json` stubs.
 */
object SimpleJson {

    fun parseValue(raw: String): Any? {
        val parser = Parser(raw)
        parser.skipWhitespace()
        if (parser.isEnd()) return null
        return parser.readValue()
    }

    @Suppress("UNCHECKED_CAST")
    fun parseObject(raw: String): Map<String, Any?> {
        return (parseValue(raw) as? Map<String, Any?>) ?: emptyMap()
    }

    @Suppress("UNCHECKED_CAST")
    fun parseArray(raw: String): List<Any?> {
        return (parseValue(raw) as? List<Any?>) ?: emptyList()
    }

    fun Map<*, *>.str(key: String, default: String = ""): String {
        val v = this[key] ?: return default
        return when (v) {
            is String -> v
            is Number -> v.toString()
            is Boolean -> v.toString()
            else -> default
        }
    }

    fun Map<*, *>.intVal(key: String, default: Int = 0): Int {
        val v = this[key] ?: return default
        return when (v) {
            is Number -> v.toInt()
            is String -> v.trim().toDoubleOrNull()?.toInt() ?: default
            is Boolean -> if (v) 1 else 0
            else -> default
        }
    }

    fun Map<*, *>.longVal(key: String, default: Long = 0L): Long {
        val v = this[key] ?: return default
        return when (v) {
            is Number -> v.toLong()
            is String -> v.trim().toDoubleOrNull()?.toLong() ?: default
            else -> default
        }
    }

    fun Map<*, *>.doubleVal(key: String, default: Double = 0.0): Double {
        val v = this[key] ?: return default
        return when (v) {
            is Number -> v.toDouble()
            is String -> v.trim().replace(",", "").toDoubleOrNull() ?: default
            else -> default
        }
    }

    fun Map<*, *>.boolVal(key: String, default: Boolean = false): Boolean {
        val v = this[key] ?: return default
        return when (v) {
            is Boolean -> v
            is Number -> v.toInt() != 0
            is String -> {
                val low = v.trim().lowercase()
                low == "true" || low == "1" || low == "yes"
            }
            else -> default
        }
    }

    /**
     * Extracts a balanced JSON/JS value (object `{...}`, array `[...]`, or string literal `"..."`)
     * assigned to a JS `const` / `var` / `let` declaration inside inline `<script>` tags.
     */
    fun extractJsAssignment(html: String, varName: String): String? {
        val pattern = Regex("""(?:const|let|var)\s+${Regex.escape(varName)}\s*=\s*""")
        val match = pattern.find(html) ?: return null
        var idx = match.range.last + 1
        while (idx < html.length && html[idx].isWhitespace()) idx++
        if (idx >= html.length) return null

        val firstChar = html[idx]
        return when (firstChar) {
            '{', '[' -> extractBalancedBrackets(html, idx)
            '"', '\'' -> extractQuotedStringWithLiteral(html, idx)
            else -> {
                val end = html.indexOfAny(charArrayOf(';', '\n', '\r'), idx)
                    .let { if (it < 0) html.length else it }
                html.substring(idx, end).trim()
            }
        }
    }

    fun extractBalancedBrackets(source: String, startIndex: Int): String? {
        if (startIndex < 0 || startIndex >= source.length) return null
        val open = source[startIndex]
        val close = if (open == '{') '}' else if (open == '[') ']' else return null
        var depth = 0
        var inString = false
        var stringChar = '"'
        var escaped = false

        for (i in startIndex until source.length) {
            val ch = source[i]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == stringChar) {
                    inString = false
                }
            } else {
                when (ch) {
                    '"', '\'' -> {
                        inString = true
                        stringChar = ch
                    }
                    open -> depth++
                    close -> {
                        depth--
                        if (depth == 0) {
                            return source.substring(startIndex, i + 1)
                        }
                    }
                }
            }
        }
        return null
    }

    private fun extractQuotedStringWithLiteral(source: String, startIndex: Int): String? {
        val quote = source[startIndex]
        var escaped = false
        for (i in (startIndex + 1) until source.length) {
            val ch = source[i]
            if (escaped) {
                escaped = false
            } else if (ch == '\\') {
                escaped = true
            } else if (ch == quote) {
                return source.substring(startIndex, i + 1)
            }
        }
        return null
    }

    fun decodeJsStringLiteral(literalOrRaw: String): String {
        val trimmed = literalOrRaw.trim()
        if (trimmed.length >= 2 &&
            ((trimmed.startsWith('"') && trimmed.endsWith('"')) ||
                (trimmed.startsWith('\'') && trimmed.endsWith('\'')))
        ) {
            if (trimmed.startsWith('"')) {
                val parsed = parseValue(trimmed)
                if (parsed is String) return parsed
            }
            return unescapeJsBody(trimmed.substring(1, trimmed.length - 1))
        }
        return trimmed
    }

    private fun unescapeJsBody(body: String): String {
        val sb = StringBuilder(body.length)
        var i = 0
        while (i < body.length) {
            val c = body[i]
            if (c == '\\' && i + 1 < body.length) {
                val next = body[i + 1]
                when (next) {
                    'n' -> { sb.append('\n'); i += 2 }
                    'r' -> { sb.append('\r'); i += 2 }
                    't' -> { sb.append('\t'); i += 2 }
                    '\\' -> { sb.append('\\'); i += 2 }
                    '"' -> { sb.append('"'); i += 2 }
                    '\'' -> { sb.append('\''); i += 2 }
                    '/' -> { sb.append('/'); i += 2 }
                    'u' -> {
                        if (i + 5 < body.length) {
                            val code = body.substring(i + 2, i + 6).toIntOrNull(16)
                            if (code != null) {
                                sb.append(code.toChar())
                                i += 6
                            } else {
                                sb.append(c); i++
                            }
                        } else {
                            sb.append(c); i++
                        }
                    }
                    else -> { sb.append(next); i += 2 }
                }
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString()
    }

    fun toJson(value: Any?): String {
        return when (value) {
            null -> "null"
            is Boolean -> value.toString()
            is Number -> value.toString()
            is String -> "\"${escapeJsonString(value)}\""
            is Map<*, *> -> {
                value.entries.joinToString(prefix = "{", postfix = "}", separator = ",") { (k, v) ->
                    "\"${escapeJsonString(k.toString())}\":${toJson(v)}"
                }
            }
            is Iterable<*> -> {
                value.joinToString(prefix = "[", postfix = "]", separator = ",") { toJson(it) }
            }
            else -> "\"${escapeJsonString(value.toString())}\""
        }
    }

    private fun escapeJsonString(input: String): String {
        val sb = StringBuilder(input.length + 8)
        for (ch in input) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private class Parser(private val src: String) {
        private var pos = 0

        fun isEnd(): Boolean = pos >= src.length

        fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        fun readValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) return null
            return when (src[pos]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> readString()
                't', 'f' -> readBoolean()
                'n' -> readNull()
                else -> readNumber()
            }
        }

        private fun readObject(): Map<String, Any?> {
            val map = LinkedHashMap<String, Any?>()
            pos++ // skip '{'
            skipWhitespace()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            }
            while (pos < src.length) {
                skipWhitespace()
                if (pos >= src.length) break
                val key = when (src[pos]) {
                    '"' -> readString()
                    '\'' -> readSingleQuotedString()
                    else -> readBareKey()
                }
                skipWhitespace()
                if (pos < src.length && src[pos] == ':') pos++
                val valObj = readValue()
                map[key] = valObj
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                    skipWhitespace()
                    if (pos < src.length && src[pos] == '}') {
                        pos++
                        break
                    }
                } else {
                    if (pos < src.length && src[pos] == '}') pos++
                    break
                }
            }
            return map
        }

        private fun readArray(): List<Any?> {
            val list = ArrayList<Any?>()
            pos++ // skip '['
            skipWhitespace()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            }
            while (pos < src.length) {
                skipWhitespace()
                if (pos >= src.length) break
                list.add(readValue())
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                    skipWhitespace()
                    if (pos < src.length && src[pos] == ']') {
                        pos++
                        break
                    }
                } else {
                    if (pos < src.length && src[pos] == ']') pos++
                    break
                }
            }
            return list
        }

        private fun readBareKey(): String {
            val start = pos
            while (pos < src.length && src[pos] != ':' && !src[pos].isWhitespace()) pos++
            return src.substring(start, pos)
        }

        private fun readSingleQuotedString(): String {
            pos++ // skip '\''
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                if (ch == '\'') break
                if (ch == '\\' && pos < src.length) {
                    val esc = src[pos++]
                    when (esc) {
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        else -> sb.append(esc)
                    }
                } else {
                    sb.append(ch)
                }
            }
            return sb.toString()
        }

        private fun readString(): String {
            pos++ // skip '"'
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                if (ch == '"') break
                if (ch == '\\' && pos < src.length) {
                    val esc = src[pos++]
                    when (esc) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (pos + 4 <= src.length) {
                                val hex = src.substring(pos, pos + 4).toIntOrNull(16)
                                if (hex != null) {
                                    sb.append(hex.toChar())
                                    pos += 4
                                }
                            }
                        }
                        else -> sb.append(esc)
                    }
                } else {
                    sb.append(ch)
                }
            }
            return sb.toString()
        }

        private fun readBoolean(): Boolean {
            return if (src.startsWith("true", pos)) {
                pos += 4
                true
            } else if (src.startsWith("false", pos)) {
                pos += 5
                false
            } else {
                pos++
                false
            }
        }

        private fun readNull(): Any? {
            if (src.startsWith("null", pos)) pos += 4 else pos++
            return null
        }

        private fun readNumber(): Number {
            val start = pos
            while (pos < src.length) {
                val c = src[pos]
                if (c.isDigit() || c == '-' || c == '+' || c == '.' || c == 'e' || c == 'E') {
                    pos++
                } else {
                    break
                }
            }
            val token = src.substring(start, pos)
            if (token.contains('.') || token.contains('e') || token.contains('E')) {
                return token.toDoubleOrNull() ?: 0.0
            }
            val longVal = token.toLongOrNull() ?: return 0L
            return if (longVal in Int.MIN_VALUE..Int.MAX_VALUE) longVal.toInt() else longVal
        }
    }
}
