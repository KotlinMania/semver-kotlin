// port-lint: source error.rs
package io.github.kotlinmania.semver.error

import io.github.kotlinmania.rustlang.core.fmt.fmt
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.semver.parse.Error

public sealed class ErrorKind {
    public data object Empty : ErrorKind()
    public data class UnexpectedEnd(public var value: Position) : ErrorKind()
    public data class UnexpectedChar(public var field0: Position, public var field1: Char) : ErrorKind()
    public data class UnexpectedCharAfter(public var field0: Position, public var field1: Char) : ErrorKind()
    public data class ExpectedCommaFound(public var field0: Position, public var field1: Char) : ErrorKind()
    public data class LeadingZero(public var value: Position) : ErrorKind()
    public data class Overflow(public var value: Position) : ErrorKind()
    public data class EmptySegment(public var value: Position) : ErrorKind()
    public data class IllegalCharacter(public var value: Position) : ErrorKind()
    public data class WildcardNotTheOnlyComparator(public var value: Char) : ErrorKind()
    public data object UnexpectedAfterWildcard : ErrorKind()
    public data object ExcessiveComparators : ErrorKind()
}

public sealed class Position {
    public data object Major : Position()
    public data object Minor : Position()
    public data object Patch : Position()
    public data object Pre : Position()
    public data object Build : Position()

    public fun rustEquals(other: Position): Boolean = this == other

    private fun kmDiscriminant(): Int =
        when (this) {
        Major -> 0
        Minor -> 1
        Patch -> 2
        Pre -> 3
        Build -> 4
        }

    public fun toByte(): Byte = kmDiscriminant().toByte()

    public fun toUByte(): UByte = kmDiscriminant().toUByte()

    public fun toShort(): Short = kmDiscriminant().toShort()

    public fun toUShort(): UShort = kmDiscriminant().toUShort()

    public fun toInt(): Int = kmDiscriminant()

    public fun toUInt(): UInt = kmDiscriminant().toUInt()

    public fun toLong(): Long = kmDiscriminant().toLong()

    public fun toULong(): ULong = kmDiscriminant().toULong()

    public open fun fmt(formatter: StringBuilder): Result<Unit, io.github.kotlinmania.rustlang.core.fmt.Error> =
        run {
formatter.append(when (this) {
            Position.Major -> "major version number"
            Position.Minor -> "minor version number"
            Position.Patch -> "patch version number"
            Position.Pre -> "pre-release identifier"
            Position.Build -> "build metadata"
        })
Result.Ok<Unit, io.github.kotlinmania.rustlang.core.fmt.Error>(Unit)
}
}

public fun Error.fmt(formatter: StringBuilder): Result<Unit, io.github.kotlinmania.rustlang.core.fmt.Error> =
    when (val matchVal = this.kind) {
        ErrorKind.Empty -> run { formatter.append("empty string, expected a semver version"); Result.Ok<Unit, io.github.kotlinmania.rustlang.core.fmt.Error>(Unit) }
        is ErrorKind.UnexpectedEnd -> {
            val (pos) = matchVal
            run { formatter.append("unexpected end of input while parsing $pos"); Result.Ok<Unit, io.github.kotlinmania.rustlang.core.fmt.Error>(Unit) }
        }
        is ErrorKind.UnexpectedChar -> {
            val (pos1, ch) = matchVal
            run { formatter.append("unexpected character ${QuotedChar(ch)} while parsing $pos1"); Result.Ok<Unit, io.github.kotlinmania.rustlang.core.fmt.Error>(Unit) }
        }
        is ErrorKind.UnexpectedCharAfter -> {
            val (pos2, ch1) = matchVal
            run { formatter.append("unexpected character ${QuotedChar(ch1)} after $pos2"); Result.Ok<Unit, io.github.kotlinmania.rustlang.core.fmt.Error>(Unit) }
        }
        is ErrorKind.ExpectedCommaFound -> {
            val (pos3, ch2) = matchVal
            run { formatter.append("expected comma after $pos3, found ${QuotedChar(ch2)}"); Result.Ok<Unit, io.github.kotlinmania.rustlang.core.fmt.Error>(Unit) }
        }
        is ErrorKind.LeadingZero -> {
            val (pos4) = matchVal
            run { formatter.append("invalid leading zero in $pos4"); Result.Ok<Unit, io.github.kotlinmania.rustlang.core.fmt.Error>(Unit) }
        }
        is ErrorKind.Overflow -> {
            val (pos5) = matchVal
            run { formatter.append("value of $pos5 exceeds u64::MAX"); Result.Ok<Unit, io.github.kotlinmania.rustlang.core.fmt.Error>(Unit) }
        }
        is ErrorKind.EmptySegment -> {
            val (pos6) = matchVal
            run { formatter.append("empty identifier segment in $pos6"); Result.Ok<Unit, io.github.kotlinmania.rustlang.core.fmt.Error>(Unit) }
        }
        is ErrorKind.IllegalCharacter -> {
            val (pos7) = matchVal
            run { formatter.append("unexpected character in $pos7"); Result.Ok<Unit, io.github.kotlinmania.rustlang.core.fmt.Error>(Unit) }
        }
        is ErrorKind.WildcardNotTheOnlyComparator -> {
            val (ch3) = matchVal
            run { formatter.append("wildcard req ($ch3) must be the only comparator in the version req"); Result.Ok<Unit, io.github.kotlinmania.rustlang.core.fmt.Error>(Unit) }
        }
        ErrorKind.UnexpectedAfterWildcard -> {
            run { formatter.append("unexpected character after wildcard in version req"); Result.Ok<Unit, io.github.kotlinmania.rustlang.core.fmt.Error>(Unit) }
        }
        ErrorKind.ExcessiveComparators -> {
            run { formatter.append("excessive number of version comparators"); Result.Ok<Unit, io.github.kotlinmania.rustlang.core.fmt.Error>(Unit) }
        }
    }

public open class QuotedChar(
    public var value: Char,
) {
    public var field0: Char
        get() = value
        set(v) {
            value = v
        }

    public open fun fmt(formatter: StringBuilder): Result<Unit, io.github.kotlinmania.rustlang.core.fmt.Error> {
        // Standard library versions prior to https://github.com/rust-lang/rust/pull/95345
        // print character 0 as '\u(0)'. We prefer '\0' to keep error messages
        // the same across all supported Rust versions.
        return if (this.value == '\u0000') {
            run { formatter.append("'\\0'"); Result.Ok<Unit, io.github.kotlinmania.rustlang.core.fmt.Error>(Unit) }
        } else {
            run { formatter.append("${this.value}"); Result.Ok<Unit, io.github.kotlinmania.rustlang.core.fmt.Error>(Unit) }
        }
    }

    public companion object
}
