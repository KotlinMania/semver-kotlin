package io.github.kotlinmania.semver

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CloneParityTest {
    @Test
    fun versionsCloneAllComponentsAndPreservePrecedence() {
        for (text in listOf("0.0.0", "1.2.3-alpha.1+build.9", "18446744073709551615.2.3-long-prerelease-name.1+long-build-metadata.0001")) {
            val original = Version.parse(text).getOrThrow()
            val clone = original.clone()
            assertEquals(original, clone)
            assertEquals(text, clone.toString())
            assertEquals(0, original.cmpPrecedence(clone))
            assertEquals(original.hashCode(), clone.hashCode())
        }
    }

    @Test
    fun comparatorCloneRetainsItsMatchContract() {
        val original = Comparator.parse(">=1.2.3-alpha.1").getOrThrow()
        val clone = original.clone()
        assertEquals(original, clone)
        for (text in listOf("1.2.3-alpha.0", "1.2.3-alpha.1", "1.2.3", "2.0.0", "2.0.0-alpha.1")) {
            val version = Version.parse(text).getOrThrow()
            assertEquals(original.matches(version), clone.matches(version), text)
        }
    }

    @Test
    fun requirementCloneOwnsItsComparatorList() {
        val backing = mutableListOf(Comparator.parse(">=1.2.3-alpha.1").getOrThrow(), Comparator.parse("<2").getOrThrow())
        val original = VersionReq(backing)
        val clone = original.clone()
        val spelling = original.toString()
        backing.clear()
        assertTrue(original.comparators.isEmpty())
        assertEquals(2, clone.comparators.size)
        assertEquals(spelling, clone.toString())
        assertTrue(clone.matches(Version.parse("1.5.0").getOrThrow()))
        assertEquals(VersionReq.STAR, VersionReq.STAR.clone())
    }

    @Test
    fun identifierClonesRetainEmptyShortAndLongValues() {
        for (text in listOf("", "alpha.1", "long-identifier-with-multiple.segments.123456789")) {
            val pre = Prerelease.new(text).getOrThrow()
            val build = BuildMetadata.new(text).getOrThrow()
            assertEquals(pre, pre.clone())
            assertEquals(text, pre.clone().asStr())
            assertEquals(build, build.clone())
            assertEquals(text, build.clone().asStr())
        }
    }
}
