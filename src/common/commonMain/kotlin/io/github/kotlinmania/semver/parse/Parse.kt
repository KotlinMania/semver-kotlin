// port-lint: source parse.rs
package io.github.kotlinmania.semver.parse

import io.github.kotlinmania.rustlang.alloc.alloc.Global
import io.github.kotlinmania.rustlang.alloc.io.error.new
import io.github.kotlinmania.rustlang.alloc.vec.Vec
import io.github.kotlinmania.rustlang.core.cmp.Ordering.Greater
import io.github.kotlinmania.rustlang.core.cmp.Ordering.Less
import io.github.kotlinmania.rustlang.core.mem.UnresolvedTypeLayout
import io.github.kotlinmania.rustlang.core.num.checkedAdd
import io.github.kotlinmania.rustlang.core.num.checkedMul
import io.github.kotlinmania.rustlang.core.ptr.mutptr.add
import io.github.kotlinmania.rustlang.core.ptr.mutptr.write
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.asMutPtr
import io.github.kotlinmania.rustlang.core.slice.splitAt
import io.github.kotlinmania.rustlang.core.str.rustChars
import io.github.kotlinmania.semver.BuildMetadata
import io.github.kotlinmania.semver.Comparator
import io.github.kotlinmania.semver.Op
import io.github.kotlinmania.semver.Prerelease
import io.github.kotlinmania.semver.Version
import io.github.kotlinmania.semver.VersionReq
import io.github.kotlinmania.semver.error.ErrorKind
import io.github.kotlinmania.semver.error.Position
import io.github.kotlinmania.semver.identifier.Identifier

/**
 * Error parsing a SemVer version or version requirement.
 *
 * # Example
 *
 * ```kotlin
 * import semver.Version
 *
 * fun main() {
 *     val err = Version.parse("1.q.r").unwrapErr()
 *     // "unexpected character `q` while parsing minor version number"
 *     println("$err")
 * }
 * ```
 */
public open class Error(
    public var kind: ErrorKind,
) {
    public companion object {
        public fun new(kind: ErrorKind): Error = Error(kind = kind)
    }
}

public fun fromStrVersion(text: String): Result<Version, Error> {
    if (text.isEmpty()) {
        return Result.Err<Version, Error>(Error.new(ErrorKind.Empty))
    }
    var pos = Position.Major
    val (major, text1) = when (val tryResult = numericIdentifier(text, pos)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Version, Error>(tryResult.errValue()) }
    val text2 = when (val tryResult = dot(text1, pos)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Version, Error>(tryResult.errValue()) }
    pos = Position.Minor
    val (minor, text3) = when (val tryResult = numericIdentifier(text2, pos)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Version, Error>(tryResult.errValue()) }
    val text4 = when (val tryResult = dot(text3, pos)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Version, Error>(tryResult.errValue()) }
    pos = Position.Patch
    val (patch, text5) = when (val tryResult = numericIdentifier(text4, pos)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Version, Error>(tryResult.errValue()) }
    if (text5.isEmpty()) {
        return Result.Ok<Version, Error>(Version.new(major, minor, patch))
    }
    val (pre1, text8) =
        when (val matchVal = text5.takeIf { it.startsWith('-') }?.removePrefix('-')) {
            null -> {
                Pair(Prerelease.EMPTY, text5)
            }
            else -> {
                val text6 = matchVal
                pos = Position.Pre
                val (pre, text7) = when (val tryResult = prereleaseIdentifier(text6)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Version, Error>(tryResult.errValue()) }
                if (pre.isEmpty()) {
                    return Result.Err<Version, Error>(Error.new(ErrorKind.EmptySegment(pos)))
                }
                Pair(pre, text7)
            }
        }
    val (build1, text11) =
        when (val matchVal1 = text8.takeIf { it.startsWith('+') }?.removePrefix('+')) {
            null -> {
                Pair(BuildMetadata.EMPTY, text8)
            }
            else -> {
                val text9 = matchVal1
                pos = Position.Build
                val (build, text10) = when (val tryResult = buildIdentifier(text9)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Version, Error>(tryResult.errValue()) }
                if (build.isEmpty()) {
                    return Result.Err<Version, Error>(Error.new(ErrorKind.EmptySegment(pos)))
                }
                Pair(build, text10)
            }
        }
    when (val matchVal2 = text11.rustChars().next()) {
        null -> {}
        else -> {
            val unexpected = matchVal2
            return Result.Err<Version, Error>(Error.new(ErrorKind.UnexpectedCharAfter(pos, unexpected)))
        }
    }
    return Result.Ok<Version, Error>(Version(major = major, minor = minor, patch = patch, pre = pre1, build = build1))
}

public fun fromStrVersionReq(text: String): Result<VersionReq, Error> {
    val text1 = text.trimStart(' ')
    when (val matchVal = wildcard(text1)) {
        null -> {}
        else -> {
            val ch = matchVal.first
            val text2 = matchVal.second
            val rest = text2.trimStart(' ')
            if (rest.isEmpty()) {
                return Result.Ok<VersionReq, Error>(VersionReq.STAR)
            } else if (rest.startsWith(',')) {
                return Result.Err<VersionReq, Error>(Error.new(ErrorKind.WildcardNotTheOnlyComparator(ch)))
            } else {
                return Result.Err<VersionReq, Error>(Error.new(ErrorKind.UnexpectedAfterWildcard))
            }
        }
    }
    val depth = 0
    val comparators = Vec.new<Comparator>()
    val len = when (val tryResult = versionReq(text1, comparators, depth)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<VersionReq, Error>(tryResult.errValue()) }
    comparators.setLen(len)
    return Result.Ok<VersionReq, Error>(VersionReq(comparators = comparators))
}

public fun fromStrComparator(text: String): Result<Comparator, Error> {
    val text1 = text.trimStart(' ')
    val (comparator, pos, rest) = when (val tryResult = comparator(text1)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Comparator, Error>(tryResult.errValue()) }
    if (!rest.isEmpty()) {
        val unexpected = rest.rustChars().next()!!
        return Result.Err<Comparator, Error>(Error.new(ErrorKind.UnexpectedCharAfter(pos, unexpected)))
    }
    return Result.Ok<Comparator, Error>(comparator)
}

public fun fromStrPrerelease(text: String): Result<Prerelease, Error> {
    val (pre, rest) = when (val tryResult = prereleaseIdentifier(text)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Prerelease, Error>(tryResult.errValue()) }
    if (!rest.isEmpty()) {
        return Result.Err<Prerelease, Error>(Error.new(ErrorKind.IllegalCharacter(Position.Pre)))
    }
    return Result.Ok<Prerelease, Error>(pre)
}

public fun fromStrBuildMetadata(text: String): Result<BuildMetadata, Error> {
    val (build, rest) = when (val tryResult = buildIdentifier(text)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<BuildMetadata, Error>(tryResult.errValue()) }
    if (!rest.isEmpty()) {
        return Result.Err<BuildMetadata, Error>(Error.new(ErrorKind.IllegalCharacter(Position.Build)))
    }
    return Result.Ok<BuildMetadata, Error>(build)
}

public val DEFAULT: Op = Op.Caret

internal fun numericIdentifier(input: String, pos: Position): Result<Pair<ULong, String>, Error> {
    var len = 0
    var value = 0uL
    while (true) {
        val matchVal = (input.encodeToByteArray().map { it.toUByte() }).getOrNull(len)
        if (matchVal == null) break
        val digit = matchVal
        if (digit < 48u.toUByte() || digit > 57u.toUByte()) {
            break
        }
        if (value == 0uL && len > 0) {
            return Result.Err<Pair<ULong, String>, Error>(Error.new(ErrorKind.LeadingZero(pos)))
        }
        when (val matchVal1 = value.checkedMul(10uL)?.let({ value1 -> value1.checkedAdd(((digit - 48u.toUByte()).toUByte()).toULong()) })) {
            null -> { return Result.Err<Pair<ULong, String>, Error>(Error.new(ErrorKind.Overflow(pos))) }
            else -> {
                val sum = matchVal1
                value = sum
            }
        }
        len += 1
    }
    return if (len > 0) {
        Result.Ok<Pair<ULong, String>, Error>(Pair(value, input.substring(len)))
    } else when (val matchVal2 = input.substring(len).rustChars().next()) {
        null -> {
            Result.Err<Pair<ULong, String>, Error>(Error.new(ErrorKind.UnexpectedEnd(pos)))
        }
        else -> {
            val unexpected = matchVal2
            Result.Err<Pair<ULong, String>, Error>(Error.new(ErrorKind.UnexpectedChar(pos, unexpected)))
        }
    }
}

internal fun wildcard(input: String): Pair<Char, String>? =
    when (val matchVal2 = input.takeIf { it.startsWith('*') }?.removePrefix('*')) {
        null -> {
            when (val matchVal1 = input.takeIf { it.startsWith('x') }?.removePrefix('x')) {
                null -> {
                    when (val matchVal = input.takeIf { it.startsWith('X') }?.removePrefix('X')) {
                        null -> {
                            null
                        }
                        else -> {
                            val rest = matchVal
                            Pair('X', rest)
                        }
                    }
                }
                else -> {
                    val rest1 = matchVal1
                    Pair('x', rest1)
                }
            }
        }
        else -> {
            val rest2 = matchVal2
            Pair('*', rest2)
        }
    }

internal fun dot(input: String, pos: Position): Result<String, Error> =
    when (val matchVal1 = input.takeIf { it.startsWith('.') }?.removePrefix('.')) {
        null -> {
            when (val matchVal = input.rustChars().next()) {
                null -> {
                    Result.Err<String, Error>(Error.new(ErrorKind.UnexpectedEnd(pos)))
                }
                else -> {
                    val unexpected = matchVal
                    Result.Err<String, Error>(Error.new(ErrorKind.UnexpectedCharAfter(pos, unexpected)))
                }
            }
        }
        else -> {
            val rest = matchVal1
            Result.Ok<String, Error>(rest)
        }
    }

internal fun prereleaseIdentifier(input: String): Result<Pair<Prerelease, String>, Error> {
    val (string, rest) = when (val tryResult = identifier(input, Position.Pre)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Pair<Prerelease, String>, Error>(tryResult.errValue()) }
    val identifier = Identifier.newUnchecked(string)
    return Result.Ok<Pair<Prerelease, String>, Error>(Pair(Prerelease(identifier = identifier), rest))
}

internal fun buildIdentifier(input: String): Result<Pair<BuildMetadata, String>, Error> {
    val (string, rest) = when (val tryResult = identifier(input, Position.Build)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Pair<BuildMetadata, String>, Error>(tryResult.errValue()) }
    val identifier = Identifier.newUnchecked(string)
    return Result.Ok<Pair<BuildMetadata, String>, Error>(Pair(BuildMetadata(identifier = identifier), rest))
}

internal fun identifier(input: String, pos: Position): Result<Pair<String, String>, Error> {
    var accumulatedLen = 0
    var segmentLen = 0
    var segmentHasNondigit = false
    while (true) {
        when (val matchVal = (input.encodeToByteArray().map { it.toUByte() }).getOrNull(accumulatedLen + segmentLen)) {
            in 65u.toUByte()..90u.toUByte() -> {
                segmentLen += 1
                segmentHasNondigit = true
            }
            in 97u.toUByte()..122u.toUByte() -> {
                segmentLen += 1
                segmentHasNondigit = true
            }
            45u.toUByte() -> {
                segmentLen += 1
                segmentHasNondigit = true
            }
            in 48u.toUByte()..57u.toUByte() -> {
                segmentLen += 1
            }
            else -> {
                val boundary = matchVal
                if (segmentLen == 0) {
                    if (accumulatedLen == 0 && boundary != 46u.toUByte()) {
                        return Result.Ok<Pair<String, String>, Error>(Pair("", input))
                    } else {
                        return Result.Err<Pair<String, String>, Error>(Error.new(ErrorKind.EmptySegment(pos)))
                    }
                }
                if (pos == Position.Pre && segmentLen > 1 && !segmentHasNondigit && input.substring(accumulatedLen).startsWith('0')) {
                    return Result.Err<Pair<String, String>, Error>(Error.new(ErrorKind.LeadingZero(pos)))
                }
                accumulatedLen += segmentLen
                if (boundary == 46u.toUByte()) {
                    accumulatedLen += 1
                    segmentLen = 0
                    segmentHasNondigit = false
                } else {
                    return Result.Ok<Pair<String, String>, Error>(input.splitAt(accumulatedLen))
                }
            }
        }
    }
}

internal fun op(input: String): Pair<Op, String> {
    val bytes = input.encodeToByteArray().map { it.toUByte() }
    return if (bytes.first() == 61u.toUByte()) {
        Pair(Op.Exact, input.substring(1))
    } else if (bytes.first() == 62u.toUByte()) {
        if (bytes.getOrNull(1) == 61u.toUByte()) {
            Pair(Op.GreaterEq, input.substring(2))
        } else {
            Pair(Op.Greater, input.substring(1))
        }
    } else if (bytes.first() == 60u.toUByte()) {
        if (bytes.getOrNull(1) == 61u.toUByte()) {
            Pair(Op.LessEq, input.substring(2))
        } else {
            Pair(Op.Less, input.substring(1))
        }
    } else if (bytes.first() == 126u.toUByte()) {
        Pair(Op.Tilde, input.substring(1))
    } else if (bytes.first() == 94u.toUByte()) {
        Pair(Op.Caret, input.substring(1))
    } else {
        Pair(Op.DEFAULT, input)
    }
}

internal fun comparator(input: String): Result<Triple<Comparator, Position, String>, Error> {
    var (op, text) = op(input)
    val defaultOp = input.length == text.length
    val text1 = text.trimStart(' ')
    var pos = Position.Major
    val (major, text2) = when (val tryResult = numericIdentifier(text1, pos)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Triple<Comparator, Position, String>, Error>(tryResult.errValue()) }
    var hasWildcard = false
    val (minor1, text6) =
        when (val matchVal = text2.takeIf { it.startsWith('.') }?.removePrefix('.')) {
            null -> {
                Pair(null, text2)
            }
            else -> {
                val text3 = matchVal
                pos = Position.Minor
                when (val matchVal1 = wildcard(text3)) {
                    null -> {
                        val (minor, text4) = when (val tryResult = numericIdentifier(text3, pos)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Triple<Comparator, Position, String>, Error>(tryResult.errValue()) }
                        Pair(minor, text4)
                    }
                    else -> {
                        val text5 = matchVal1.second
                        hasWildcard = true
                        if (defaultOp) {
                            op = Op.Wildcard
                        }
                        Pair(null, text5)
                    }
                }
            }
        }
    val (patch1, text10) =
        when (val matchVal2 = text6.takeIf { it.startsWith('.') }?.removePrefix('.')) {
            null -> {
                Pair(null, text6)
            }
            else -> {
                val text7 = matchVal2
                pos = Position.Patch
                when (val matchVal3 = wildcard(text7)) {
                    null -> {
                        if (hasWildcard) {
                            return Result.Err<Triple<Comparator, Position, String>, Error>(Error.new(ErrorKind.UnexpectedAfterWildcard))
                        } else {
                            val (patch, text8) = when (val tryResult = numericIdentifier(text7, pos)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Triple<Comparator, Position, String>, Error>(tryResult.errValue()) }
                            Pair(patch, text8)
                        }
                    }
                    else -> {
                        val text9 = matchVal3.second
                        if (defaultOp) {
                            op = Op.Wildcard
                        }
                        Pair(null, text9)
                    }
                }
            }
        }
    val (pre1, text13) =
        if (patch1 != null && text10.startsWith('-')) {
            pos = Position.Pre
            val text11 = text10.substring(1)
            val (pre, text12) = when (val tryResult = prereleaseIdentifier(text11)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Triple<Comparator, Position, String>, Error>(tryResult.errValue()) }
            if (pre.isEmpty()) {
                return Result.Err<Triple<Comparator, Position, String>, Error>(Error.new(ErrorKind.EmptySegment(pos)))
            }
            Pair(pre, text12)
        } else {
            Pair(Prerelease.EMPTY, text10)
        }
    val text16 =
        if (patch1 != null && text13.startsWith('+')) {
            pos = Position.Build
            val text14 = text13.substring(1)
            val (build, text15) = when (val tryResult = buildIdentifier(text14)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Triple<Comparator, Position, String>, Error>(tryResult.errValue()) }
            if (build.isEmpty()) {
                return Result.Err<Triple<Comparator, Position, String>, Error>(Error.new(ErrorKind.EmptySegment(pos)))
            }
            text15
        } else {
            text13
        }
    val text17 = text16.trimStart(' ')
    val comparator = Comparator(op = op, major = major, minor = minor1, patch = patch1, pre = pre1)
    return Result.Ok<Triple<Comparator, Position, String>, Error>(Triple(comparator, pos, text17))
}

internal fun versionReq(input: String, out: Vec<Comparator, Global>, depth: Int): Result<Int, Error> {
    val MAX_COMPARATORS: Int = 32
    val (comparator, pos, text) =
        run {
            val matchVal = comparator(input)
            when (matchVal) { is Result.Ok<*, *> -> {
                val success = matchVal.okValue()
                success
            }; is Result.Err<*, *> -> {
                var error = matchVal.errValue()
                when (val matchVal1 = wildcard(input)) {
                    null -> {}
                    else -> {
                        val ch = matchVal1.first
                        var rest = matchVal1.second
                        rest = rest.trimStart(' ')
                        if (rest.isEmpty() || rest.startsWith(',')) {
                            error.kind = ErrorKind.WildcardNotTheOnlyComparator(ch)
                        }
                    }
                }
                return Result.Err<Int, Error>(error)
            } }
        }
    if (text.isEmpty()) {
        out.reserveExact(depth + 1)
        out.asMutPtr().add(depth, UnresolvedTypeLayout<Comparator>()).write(comparator, UnresolvedTypeLayout<Comparator>())
        return Result.Ok<Int, Error>(depth + 1)
    }
    val text2 =
        when (val matchVal2 = text.takeIf { it.startsWith(',') }?.removePrefix(',')) {
            null -> {
                val unexpected = text.rustChars().next()!!
                return Result.Err<Int, Error>(Error.new(ErrorKind.ExpectedCommaFound(pos, unexpected)))
            }
            else -> {
                val text1 = matchVal2
                text1.trimStart(' ')
            }
        }
    if (depth + 1 == MAX_COMPARATORS) {
        return Result.Err<Int, Error>(Error.new(ErrorKind.ExcessiveComparators))
    }
    // Recurse to collect parsed Comparator objects on the stack. We perform a
    // single allocation to allocate exactly the right sized Vec only once the
    // total number of comparators is known.
    val len = when (val tryResult = versionReq(text2, out, depth + 1)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Int, Error>(tryResult.errValue()) }
    out.asMutPtr().add(depth, UnresolvedTypeLayout<Comparator>()).write(comparator, UnresolvedTypeLayout<Comparator>())
    return Result.Ok<Int, Error>(len)
}
