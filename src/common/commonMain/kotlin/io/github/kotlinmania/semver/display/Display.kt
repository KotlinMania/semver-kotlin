// port-lint: source display.rs
package io.github.kotlinmania.semver.display

import io.github.kotlinmania.rustlang.core.cmp.Ordering.Greater
import io.github.kotlinmania.rustlang.core.cmp.Ordering.Less
import io.github.kotlinmania.rustlang.core.fmt.Error
import io.github.kotlinmania.rustlang.core.fmt.fmt
import io.github.kotlinmania.rustlang.core.fmt.width
import io.github.kotlinmania.rustlang.core.mem.alignment.Alignment
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.semver.BuildMetadata
import io.github.kotlinmania.semver.Comparator
import io.github.kotlinmania.semver.Op
import io.github.kotlinmania.semver.Prerelease
import io.github.kotlinmania.semver.Version
import io.github.kotlinmania.semver.VersionReq

public fun Version.fmt(formatter: StringBuilder): Result<Unit, Error> {
    val doDisplay =
        closure@{ formatter1: StringBuilder ->
            formatter1.append("${this.major}.${this.minor}.${this.patch}")
            if (!this.pre.isEmpty()) {
                formatter1.append("-${this.pre}")
            }
            if (!this.build.isEmpty()) {
                formatter1.append("+${this.build}")
            }
            Result.Ok<Unit, Error>(Unit)
        }
    val doLen =
        {
            digits(this.major) + 1 + digits(this.minor) + 1 + digits(this.patch) + (if (!this.pre.isEmpty()) 1 else 0) + this.pre.deref().length + (if (!this.build.isEmpty()) 1 else 0) + this.build.deref().length
        }
    return pad(formatter, doDisplay, doLen)
}

public fun VersionReq.fmt(formatter: StringBuilder): Result<Unit, Error> {
    if (this.comparators.isEmpty()) {
        return run { formatter.append("*"); Result.Ok<Unit, Error>(Unit) }
    }
    for ((i, comparator) in this.comparators.mapIndexed { index, item -> Pair(index, item) }) {
        if (i > 0) {
            formatter.append(", ")
        }
        formatter.append("$comparator")
    }
    return Result.Ok<Unit, Error>(Unit)
}

public fun Comparator.fmt(formatter: StringBuilder): Result<Unit, Error> {
    val op =
        when (this.op) {
            Op.Exact -> "="
            Op.Greater -> ">"
            Op.GreaterEq -> ">="
            Op.Less -> "<"
            Op.LessEq -> "<="
            Op.Tilde -> "~"
            Op.Caret -> "^"
            Op.Wildcard -> ""
        }
    formatter.append(op)
    formatter.append("${this.major}")
    when (val matchVal = this.minor) {
        null -> {
            if (this.op == Op.Wildcard) {
                formatter.append(".*")
            }
        }
        else -> {
            val minor = matchVal
            formatter.append(".$minor")
            when (val matchVal1 = this.patch) {
                null -> {
                    if (this.op == Op.Wildcard) {
                        formatter.append(".*")
                    }
                }
                else -> {
                    val patch = matchVal1
                    formatter.append(".$patch")
                    if (!this.pre.isEmpty()) {
                        formatter.append("-${this.pre}")
                    }
                }
            }
        }
    }
    return Result.Ok<Unit, Error>(Unit)
}

public fun Prerelease.fmt(formatter: StringBuilder): Result<Unit, Error> = run { formatter.append(this.asStr()); Result.Ok<Unit, Error>(Unit) }

public fun BuildMetadata.fmt(formatter: StringBuilder): Result<Unit, Error> = run { formatter.append(this.asStr()); Result.Ok<Unit, Error>(Unit) }

internal fun pad(formatter: StringBuilder, doDisplay: (StringBuilder) -> Result<Unit, Error>, doLen: () -> Int): Result<Unit, Error> {
    val minWidth1 =
        when (val matchVal = formatter.width()) {
            null -> { return doDisplay(formatter) }
            else -> {
                val minWidth = matchVal
                minWidth
            }
        }
    val len = doLen()
    if (len >= minWidth1) {
        return doDisplay(formatter)
    }
    val defaultAlign = Alignment.Left
    val align = formatter.align().unwrapOr(defaultAlign)
    val padding = minWidth1 - len
    val (prePad, postPad) =
        when (align) {
            Alignment.Left -> Pair(0, padding)
            Alignment.Right -> Pair(padding, 0)
            Alignment.Center -> Pair(padding / 2, (padding + 1) / 2)
        }
    val fill = formatter.fill()
    for (unused in 0 until prePad) {
        formatter.append(fill)
    }
    when (val tryResult = doDisplay(formatter)) { is Result.Ok -> tryResult.okValue(); is Result.Err -> return Result.Err<Unit, Error>(tryResult.errValue()) }
    for (unused1 in 0 until postPad) {
        formatter.append(fill)
    }
    return Result.Ok<Unit, Error>(Unit)
}

internal fun digits(value: ULong): Int =
    if (value < 10uL) {
        1
    } else {
        1 + digits(value / 10uL)
    }
