package com.saqr.nazzil

import com.saqr.nazzil.engine.ArgTokenizer
import org.junit.Assert.assertEquals
import org.junit.Test

class ArgTokenizerTest {
    @Test
    fun splitsOnWhitespace() {
        assertEquals(listOf("--newline", "foo", "bar"), ArgTokenizer.tokenize("  --newline\tfoo\nbar  "))
    }

    @Test
    fun keepsQuotedSegmentsWithSpaces() {
        assertEquals(
            listOf("--proxy", "http://a b", "two words"),
            ArgTokenizer.tokenize("--proxy \"http://a b\" 'two words'"),
        )
    }

    @Test
    fun backslashEscapesSpacesAndQuotes() {
        assertEquals(listOf("--x", "a b", "it's"), ArgTokenizer.tokenize("--x a\\ b it\\'s"))
    }

    @Test
    fun backslashEscapesInsideDoubleQuotes() {
        assertEquals(listOf("say \"hi\""), ArgTokenizer.tokenize("\"say \\\"hi\\\"\""))
    }

    @Test
    fun keepsEmptyQuotedArguments() {
        assertEquals(listOf("a", "", "b"), ArgTokenizer.tokenize("a \"\" b"))
    }

    @Test
    fun joinsQuotesInsideToken() {
        assertEquals(listOf("--foo=a b"), ArgTokenizer.tokenize("--foo=\"a b\""))
    }

    @Test
    fun unterminatedQuoteExtendsToEnd() {
        assertEquals(listOf("--title", "hello world"), ArgTokenizer.tokenize("--title \"hello world"))
    }

    @Test
    fun trailingBackslashIsLiteral() {
        assertEquals(listOf("abc\\"), ArgTokenizer.tokenize("abc\\"))
    }

    @Test
    fun blankInputYieldsNoArgs() {
        assertEquals(emptyList<String>(), ArgTokenizer.tokenize("   \t\n "))
    }

    @Test
    fun preservesArabicTextAndUnicode() {
        assertEquals(listOf("--title", "اسم المقطع"), ArgTokenizer.tokenize("--title 'اسم المقطع'"))
    }
}
