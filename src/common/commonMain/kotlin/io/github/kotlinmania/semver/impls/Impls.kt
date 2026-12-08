// port-lint: source impls.rs
package io.github.kotlinmania.semver.impls

import io.github.kotlinmania.rustlang.alloc.vec.Vec
import io.github.kotlinmania.rustlang.core.char.methods.isAsciiDigit
import io.github.kotlinmania.rustlang.core.cmp.Ordering
import io.github.kotlinmania.rustlang.core.cmp.Ordering.Equal
import io.github.kotlinmania.rustlang.core.cmp.Ordering.Greater
import io.github.kotlinmania.rustlang.core.cmp.Ordering.Less
import io.github.kotlinmania.rustlang.core.cmp.cmp
import io.github.kotlinmania.rustlang.core.hash.Hasher
import io.github.kotlinmania.rustlang.core.mem.kmCompareValues
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.str.len
import io.github.kotlinmania.semver.BuildMetadata
import io.github.kotlinmania.semver.Comparator
import io.github.kotlinmania.semver.Prerelease
import io.github.kotlinmania.semver.VersionReq
import io.github.kotlinmania.semver.identifier.Identifier

public fun defaultIdentifier(): Identifier = Identifier.empty()

public fun <H : Hasher> Identifier.hash(hasher: H) {
    (this.asStr()).hashCode()
}

public fun Prerelease.deref(): String = this.identifier.asStr()

public fun BuildMetadata.deref(): String = this.identifier.asStr()

public fun Prerelease.partialCmp(rhs: Prerelease): Ordering? = this.cmp(rhs)

public fun BuildMetadata.partialCmp(rhs: BuildMetadata): Ordering? = this.cmp(rhs)

public fun Prerelease.cmp(rhs: Prerelease): Ordering {
    if (this.identifier.ptrEq(rhs.identifier)) {
        return Ordering.Equal
    }
    run {
        val matchVal = this.isEmpty()
        when {
            // A real release compares greater than prerelease.
            matchVal == true -> { return Ordering.Greater }
            // Prerelease compares less than the real release.
            matchVal == false && rhs.isEmpty() -> { return Ordering.Less }
            else -> {}
        }
    }
    val lhs = this.asStr().split('.')
    val rhs1 = rhs.asStr().split('.')
    for (lhs1 in lhs) {
        val rhs3 =
            when (val matchVal1 = rhs1.next()) {
                // Spec: "A larger set of pre-release fields has a higher
                // precedence than a smaller set, if all of the preceding
                // identifiers are equal."
                null -> { return Ordering.Greater }
                else -> {
                    val rhs2 = matchVal1
                    rhs2
                }
            }
        val stringCmp = { kmCompareValues(lhs1, rhs3).let { cmpSign -> when { cmpSign < 0 -> Ordering.Less; cmpSign > 0 -> Ordering.Greater; else -> Ordering.Equal } } }
        val isAsciiDigit = { b: UByte -> b.isAsciiDigit() }
        val ordering =
            run {
                val matchVal2 = Pair(lhs1.bytes().all(isAsciiDigit), rhs3.bytes().all(isAsciiDigit))
                when {
                    // Respect numeric ordering, for example 99 < 100. Spec says:
                    // "Identifiers consisting of only digits are compared
                    // numerically."
                    matchVal2.first == true && matchVal2.second == true -> kmCompareValues(lhs1.len(), rhs3.len()).let { cmpSign -> when { cmpSign < 0 -> Ordering.Less; cmpSign > 0 -> Ordering.Greater; else -> Ordering.Equal } }.thenWith(stringCmp)
                    // Spec: "Numeric identifiers always have lower precedence than
                    // non-numeric identifiers."
                    matchVal2.first == true && matchVal2.second == false -> { return Ordering.Less }
                    matchVal2.first == false && matchVal2.second == true -> { return Ordering.Greater }
                    // Spec: "Identifiers with letters or hyphens are compared
                    // lexically in ASCII sort order."
                    else -> stringCmp()
                }
            }
        if (ordering != Ordering.Equal) {
            return ordering
        }
    }
    return if (rhs1.next() == null) {
        Ordering.Equal
    } else {
        Ordering.Less
    }
}

public fun BuildMetadata.cmp(rhs: BuildMetadata): Ordering {
    if (this.identifier.ptrEq(rhs.identifier)) {
        return Ordering.Equal
    }
    val lhs = this.asStr().split('.')
    val rhs1 = rhs.asStr().split('.')
    for (lhs1 in lhs) {
        val rhs3 =
            when (val matchVal = rhs1.next()) {
                null -> { return Ordering.Greater }
                else -> {
                    val rhs2 = matchVal
                    rhs2
                }
            }
        val isAsciiDigit = { b: UByte -> b.isAsciiDigit() }
        val ordering =
            run {
                val matchVal1 = Pair(lhs1.bytes().all(isAsciiDigit), rhs3.bytes().all(isAsciiDigit))
                when {
                    matchVal1.first == true && matchVal1.second == true -> {
                        // 0 < 00 < 1 < 01 < 001 < 2 < 02 < 002 < 10
                        val lhval = lhs1.trimStart('0')
                        val rhval = rhs3.trimStart('0')
                        kmCompareValues(lhval.length, rhval.length).let { cmpSign -> when { cmpSign < 0 -> Ordering.Less; cmpSign > 0 -> Ordering.Greater; else -> Ordering.Equal } }.thenWith({ kmCompareValues(lhval, rhval).let { cmpSign -> when { cmpSign < 0 -> Ordering.Less; cmpSign > 0 -> Ordering.Greater; else -> Ordering.Equal } } }).thenWith({ kmCompareValues(lhs1.len(), rhs3.len()).let { cmpSign -> when { cmpSign < 0 -> Ordering.Less; cmpSign > 0 -> Ordering.Greater; else -> Ordering.Equal } } })
                    }
                    matchVal1.first == true && matchVal1.second == false -> { return Ordering.Less }
                    matchVal1.first == false && matchVal1.second == true -> { return Ordering.Greater }
                    else -> kmCompareValues(lhs1, rhs3).let { cmpSign -> when { cmpSign < 0 -> Ordering.Less; cmpSign > 0 -> Ordering.Greater; else -> Ordering.Equal } }
                }
            }
        if (ordering != Ordering.Equal) {
            return ordering
        }
    }
    return if (rhs1.next() == null) {
        Ordering.Equal
    } else {
        Ordering.Less
    }
}

public fun <I> fromIteratorFromIterVersionReq(iter: I): VersionReq where I : Iterable<Comparator> {
    val comparators = Vec.fromIter(iter)
    return VersionReq(comparators = comparators)
}
