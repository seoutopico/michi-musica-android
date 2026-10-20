package com.ainalluna.michimusica.tags

/**
 * Lector y escritor JSON mínimos, sin dependencias de Android, para que el archivo de etiquetas,
 * las peticiones a la IA y sus respuestas puedan probarse con JUnit puro.
 * Produce `Map<String, Any?>`, `List<Any?>`, `String`, `Double`, `Boolean` o `null`.
 */
internal object MiniJson {
    fun parse(text: String): Any? {
        val parser = Parser(text)
        val value = parser.value()
        parser.skipSpaces()
        require(parser.index == text.length) { "JSON con contenido sobrante." }
        return value
    }

    fun write(value: Any?): String = StringBuilder().also { append(it, value) }.toString()

    fun quote(text: String): String {
        val out = StringBuilder("\"")
        text.forEach { c ->
            when (c) {
                '"' -> out.append("\\\"")
                '\\' -> out.append("\\\\")
                '\n' -> out.append("\\n")
                '\r' -> out.append("\\r")
                '\t' -> out.append("\\t")
                else -> if (c < ' ') out.append("\\u%04x".format(c.code)) else out.append(c)
            }
        }
        return out.append('"').toString()
    }

    private fun append(out: StringBuilder, value: Any?) {
        when (value) {
            null -> out.append("null")
            is String -> out.append(quote(value))
            is Boolean -> out.append(value)
            is Int, is Long -> out.append(value)
            is Number -> { val d = value.toDouble(); if (d == Math.floor(d) && Math.abs(d) < 1e15) out.append(d.toLong()) else out.append(d) }
            is Map<*, *> -> {
                out.append('{')
                value.entries.forEachIndexed { i, (k, v) -> if (i > 0) out.append(','); out.append(quote(k.toString())).append(':'); append(out, v) }
                out.append('}')
            }
            is Iterable<*> -> {
                out.append('[')
                value.forEachIndexed { i, v -> if (i > 0) out.append(','); append(out, v) }
                out.append(']')
            }
            else -> out.append(quote(value.toString()))
        }
    }

    private class Parser(val text: String) {
        var index = 0
        var depth = 0

        fun skipSpaces() { while (index < text.length && text[index].isWhitespace()) index++ }

        fun value(): Any? {
            skipSpaces()
            require(index < text.length) { "JSON incompleto." }
            return when (val c = text[index]) {
                '{' -> obj()
                '[' -> array()
                '"' -> string()
                't' -> literal("true", true)
                'f' -> literal("false", false)
                'n' -> literal("null", null)
                else -> if (c == '-' || c.isDigit()) number() else throw IllegalArgumentException("Carácter inesperado en JSON.")
            }
        }

        private fun literal(word: String, result: Any?): Any? {
            require(text.startsWith(word, index)) { "Literal JSON desconocido." }
            index += word.length
            return result
        }

        private fun number(): Double {
            val start = index
            if (text[index] == '-') index++
            while (index < text.length && (text[index].isDigit() || text[index] in "+-.eE")) index++
            return text.substring(start, index).toDoubleOrNull() ?: throw IllegalArgumentException("Número JSON no válido.")
        }

        private fun string(): String {
            index++ // comilla inicial
            val out = StringBuilder()
            while (true) {
                require(index < text.length) { "Cadena JSON sin cerrar." }
                when (val c = text[index++]) {
                    '"' -> return out.toString()
                    '\\' -> {
                        require(index < text.length) { "Escape JSON incompleto." }
                        when (val e = text[index++]) {
                            '"' -> out.append('"'); '\\' -> out.append('\\'); '/' -> out.append('/')
                            'b' -> out.append('\b'); 'f' -> out.append('\u000C'); 'n' -> out.append('\n')
                            'r' -> out.append('\r'); 't' -> out.append('\t')
                            'u' -> {
                                require(index + 4 <= text.length) { "Escape unicode incompleto." }
                                out.append(text.substring(index, index + 4).toInt(16).toChar()); index += 4
                            }
                            else -> throw IllegalArgumentException("Escape JSON desconocido: $e")
                        }
                    }
                    else -> out.append(c)
                }
            }
        }

        private fun obj(): Map<String, Any?> {
            enter(); index++
            val result = LinkedHashMap<String, Any?>()
            skipSpaces()
            if (peek() == '}') { index++; depth--; return result }
            while (true) {
                skipSpaces()
                require(peek() == '"') { "Se esperaba una clave JSON." }
                val key = string()
                skipSpaces()
                require(peek() == ':') { "Se esperaba ':' en JSON." }
                index++
                result[key] = value()
                skipSpaces()
                when (peek()) {
                    ',' -> index++
                    '}' -> { index++; depth--; return result }
                    else -> throw IllegalArgumentException("Se esperaba ',' o '}' en JSON.")
                }
            }
        }

        private fun array(): List<Any?> {
            enter(); index++
            val result = ArrayList<Any?>()
            skipSpaces()
            if (peek() == ']') { index++; depth--; return result }
            while (true) {
                result.add(value())
                skipSpaces()
                when (peek()) {
                    ',' -> index++
                    ']' -> { index++; depth--; return result }
                    else -> throw IllegalArgumentException("Se esperaba ',' o ']' en JSON.")
                }
            }
        }

        private fun enter() { depth++; require(depth <= 64) { "JSON demasiado anidado." } }
        private fun peek(): Char? = if (index < text.length) text[index] else null
    }
}

internal fun Any?.asJsonObject(): Map<String, Any?>? = this as? Map<String, Any?>
internal fun Any?.asJsonArray(): List<Any?>? = this as? List<Any?>
internal fun Any?.asJsonString(): String? = this as? String
internal fun Any?.asJsonLong(): Long? = (this as? Number)?.toLong()
internal fun Any?.asJsonBoolean(): Boolean? = this as? Boolean
