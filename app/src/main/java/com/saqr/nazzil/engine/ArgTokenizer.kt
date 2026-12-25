package com.saqr.nazzil.engine

object ArgTokenizer {
    fun tokenize(input: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var started = false
        var quote: Char? = null
        var i = 0
        while (i < input.length) {
            val c = input[i]
            when {
                c == '\\' -> {
                    started = true
                    if (i + 1 < input.length) {
                        current.append(input[i + 1])
                        i++
                    } else {
                        current.append('\\')
                    }
                }
                quote != null -> {
                    if (c == quote) quote = null else current.append(c)
                }
                c == '"' || c == '\'' -> {
                    quote = c
                    started = true
                }
                c.isWhitespace() -> {
                    if (started) {
                        result += current.toString()
                        current.setLength(0)
                        started = false
                    }
                }
                else -> {
                    started = true
                    current.append(c)
                }
            }
            i++
        }
        if (started) result += current.toString()
        return result
    }
}
