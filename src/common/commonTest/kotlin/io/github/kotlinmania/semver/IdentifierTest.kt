// port-lint: tests tests/test_identifier.rs
package io.github.kotlinmania.semver

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class IdentifierTest {
    @Test
    fun testNew() {
        fun test(identifier: Prerelease, expected: String) {
            assertEquals(expected.isEmpty(), identifier.isEmpty())
            assertEquals(expected.length, identifier.len())
            assertEquals(expected, identifier.asStr())
            assertEquals(identifier, identifier)
            assertEquals(identifier, identifier.clone())
        }

        val builder = StringBuilder()
        val limit = 280 // Miri is slow; its source configuration uses 40.
        repeat(limit) {
            val string = builder.toString()
            test(prerelease(string), string)
            builder.append('1')
        }

        val longString = builder.toString().repeat(20000)
        test(prerelease(longString), longString)
    }

    @Test
    fun testEq() {
        assertEquals(prerelease("-"), prerelease("-"))
        assertFalse(prerelease("a") == prerelease("aa"))
        assertFalse(prerelease("aa") == prerelease("a"))
        assertFalse(prerelease("aaaaaaaaa") == prerelease("a"))
        assertFalse(prerelease("a") == prerelease("aaaaaaaaa"))
        assertFalse(prerelease("aaaaaaaaa") == prerelease("bbbbbbbbb"))
        assertFalse(buildMetadata("1") == buildMetadata("001"))
    }

    @Test
    fun testPrerelease() {
        val err = prereleaseErr("1.b\u0000")
        assertToString(err, "unexpected character in pre-release identifier")
    }

    // The source auto-trait test checks compile-time Send and Sync bounds, which Kotlin does not expose.
}
