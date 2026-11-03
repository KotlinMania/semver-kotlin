package io.github.kotlinmania.semver

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ErrorQuoteParityTest {
    @Test
    fun asciiDiagnosticQuoteContract() {
        val fixtures =
            listOf(
                '\u0000' to "'\\0'",
                '\t' to "'\\t'",
                '\n' to "'\\n'",
                '\r' to "'\\r'",
                '\\' to "'\\\\'",
                '\'' to "'\\''",
                '"' to "'\"'",
                '\u0007' to "'\\u{7}'",
                '\u007f' to "'\\u{7f}'",
            )
        for ((char, quoted) in fixtures) {
            val expected = "unexpected character $quoted while parsing major version number"
            assertEquals(expected, assertIs<Error>(Version.parse(char.toString()).exceptionOrNull()).message)
            assertEquals(expected, assertIs<Error>(Comparator.parse(char.toString()).exceptionOrNull()).message)
        }
    }

    @Test
    fun doubleQuoteInEachDiagnosticPosition() {
        val fixtures =
            listOf(
                "\"" to """unexpected character '"' while parsing major version number""",
                "1\"" to """unexpected character '"' after major version number""",
                "1.\"" to """unexpected character '"' while parsing minor version number""",
                "1.2.\"" to """unexpected character '"' while parsing patch version number""",
                "1.2.3\"" to """unexpected character '"' after patch version number""",
            )
        for ((text, expected) in fixtures) {
            assertEquals(expected, assertIs<Error>(Version.parse(text).exceptionOrNull()).message)
        }
        assertEquals(
            """expected comma after patch version number, found '"'""",
            assertIs<Error>(VersionReq.parse("1.2.3\"").exceptionOrNull()).message,
        )
    }
}
