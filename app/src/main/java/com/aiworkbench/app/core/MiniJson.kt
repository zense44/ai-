package com.aiworkbench.app.core

/**
 * Tiny dependency-free JSON reader/writer (pure Kotlin, JVM-unit-test friendly).
 *
 * We deliberately avoid `org.json` in shared logic because Android's stub `org.json`
 * throws "Method ... not mocked" in local JVM unit tests. This parser produces plain
 * Kotlin values: Map<String, Any?>, List<Any?>, String, Long/Double, Boolean, null.
 */
object MiniJson {

    fun parse(text: String): Any? {
        val parser = Parser(text)
        parser.skipWhitespace()
        val value = parser.parseValue()
        parser.skipWhitespace()
        if (!parser.isAtEnd()) {
            throw IllegalArgumentException("Unexpected trailing JSON at ${parser.position()}")
        }
        return value
    }

    fun parseOrNull(text: String): Any? = runCatching { parse(text) }.getOrNull()

    fun stringify(value: Any?): String = buildString { writeValue(this, value) }

    private fun writeValue(sb: StringBuilder, value: Any?) {
        when (value) {
            null -> sb.append("null")
            is String -> writeString(sb, value)
            is Boolean -> sb.append(if (value) "true" else "false")
            is Number -> {
                val d = value.toDouble()
                if (value is Double || value is Float) {
                    if (d.isNaN() || d.isInfinite()) sb.append("null") else sb.append(d.toString())
                } else {
                    sb.append(value.toLong().toString())
                }
            }
            is Map<*, *> -> {
                sb.append('{')
                var first = true
                for ((k, v) in value) {
                    if (!first) sb.append(',')
                    first = false
                    writeString(sb, k?.toString() ?: "null")
                    sb.append(':')
                    writeValue(sb, v)
                }
                sb.append('}')
            }
            is Iterable<*> -> {
                sb.append('[')
                var first = true
                for (item in value) {
                    if (!first) sb.append(',')
                    first = false
                    writeValue(sb, item)
                }
                sb.append(']')
            }
            is Array<*> -> writeValue(sb, value.toList())
            else -> writeString(sb, value.toString())
        }
    }

    private fun writeString(sb: StringBuilder, value: String) {
        sb.append('"')
        for (ch in value) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append("\\u")
                        sb.append(ch.code.toString(16).padStart(4, '0'))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        sb.append('"')
    }

    private class Parser(private val text: String) {
        private var pos = 0
        private val len = text.length

        fun position(): Int = pos
        fun isAtEnd(): Boolean = pos >= len

        fun skipWhitespace() {
            while (pos < len) {
                val c = text[pos]
                if (c == ' ' || c == '\n' || c == '\r' || c == '\t' || c == '\uFEFF') pos++ else break
            }
        }

        fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= len) throw IllegalArgumentException("Unexpected end of JSON")
            return when (val c = text[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> { expectWord("true"); true }
                'f' -> { expectWord("false"); false }
                'n' -> { expectWord("null"); null }
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected char '$c' at $pos")
            }
        }

        private fun expectWord(word: String) {
            if (!text.startsWith(word, pos)) {
                throw IllegalArgumentException("Expected $word at $pos")
            }
            pos += word.length
        }

        private fun parseObject(): Map<String, Any?> {
            pos++ // {
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (pos < len && text[pos] == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                if (pos >= len || text[pos] != '"') {
                    throw IllegalArgumentException("Expected object key at $pos")
                }
                val key = parseString()
                skipWhitespace()
                if (pos >= len || text[pos] != ':') {
                    throw IllegalArgumentException("Expected ':' at $pos")
                }
                pos++
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                if (pos >= len) throw IllegalArgumentException("Unterminated object")
                when (text[pos]) {
                    ',' -> pos++
                    '}' -> { pos++; return map }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            pos++ // [
            val list = ArrayList<Any?>()
            skipWhitespace()
            if (pos < len && text[pos] == ']') {
                pos++
                return list
            }
            while (true) {
                list.add(parseValue())
                skipWhitespace()
                if (pos >= len) throw IllegalArgumentException("Unterminated array")
                when (text[pos]) {
                    ',' -> pos++
                    ']' -> { pos++; return list }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at $pos")
                }
            }
        }

        private fun parseString(): String {
            pos++ // opening quote
            val sb = StringBuilder()
            while (pos < len) {
                val c = text[pos++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= len) throw IllegalArgumentException("Bad escape at end")
                        when (val esc = text[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > len) throw IllegalArgumentException("Bad unicode escape")
                                val hex = text.substring(pos, pos + 4)
                                val code = hex.toIntOrNull(16)
                                    ?: throw IllegalArgumentException("Bad unicode hex $hex")
                                sb.append(code.toChar())
                                pos += 4
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(c)
                }
            }
            throw IllegalArgumentException("Unterminated string")
        }

        private fun parseNumber(): Any {
            val start = pos
            if (text[pos] == '-') pos++
            while (pos < len) {
                val c = text[pos]
                if (c.isDigit() || c == '.' || c == 'e' || c == 'E' || c == '+' || c == '-') pos++ else break
            }
            val raw = text.substring(start, pos)
            val asLong = raw.toLongOrNull()
            if (asLong != null) return asLong
            return raw.toDoubleOrNull() ?: throw IllegalArgumentException("Bad number $raw at $start")
        }
    }
}

// ---------------------------------------------------------------- typed map accessors

fun Map<*, *>.jsonString(key: String, default: String = ""): String = this[key] as? String ?: default
fun Map<*, *>.jsonInt(key: String, default: Int = 0): Int = (this[key] as? Number)?.toInt() ?: default
fun Map<*, *>.jsonLong(key: String, default: Long = 0L): Long = (this[key] as? Number)?.toLong() ?: default
fun Map<*, *>.jsonBool(key: String, default: Boolean = false): Boolean = this[key] as? Boolean ?: default
fun Map<*, *>.jsonObject(key: String): Map<*, *>? = this[key] as? Map<*, *>
fun Map<*, *>.jsonArray(key: String): List<*>? = this[key] as? List<*>
