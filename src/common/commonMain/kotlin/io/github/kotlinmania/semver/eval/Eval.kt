// port-lint: source eval.rs
package io.github.kotlinmania.semver.eval

import io.github.kotlinmania.rustlang.core.cmp.Ordering.Greater
import io.github.kotlinmania.rustlang.core.cmp.Ordering.Less
import io.github.kotlinmania.semver.Comparator
import io.github.kotlinmania.semver.Op
import io.github.kotlinmania.semver.Version
import io.github.kotlinmania.semver.VersionReq

public fun matchesReq(req: VersionReq, ver: Version): Boolean {
    for (cmp in req.comparators) {
        if (!matchesImpl(cmp, ver)) {
            return false
        }
    }
    if (ver.pre.isEmpty()) {
        return true
    }
    // If a version has a prerelease tag (for example, 1.2.3-alpha.3) then it
    // will only be allowed to satisfy req if at least one comparator with the
    // same major.minor.patch also has a prerelease tag.
    for (cmp1 in req.comparators) {
        if (preIsCompatible(cmp1, ver)) {
            return true
        }
    }
    return false
}

public fun matchesComparator(cmp: Comparator, ver: Version): Boolean = matchesImpl(cmp, ver) && (ver.pre.isEmpty() || preIsCompatible(cmp, ver))

internal fun matchesImpl(cmp: Comparator, ver: Version): Boolean =
    when (cmp.op) {
        Op.Exact, Op.Wildcard -> matchesExact(cmp, ver)
        Op.Greater -> matchesGreater(cmp, ver)
        Op.GreaterEq -> matchesExact(cmp, ver) || matchesGreater(cmp, ver)
        Op.Less -> matchesLess(cmp, ver)
        Op.LessEq -> matchesExact(cmp, ver) || matchesLess(cmp, ver)
        Op.Tilde -> matchesTilde(cmp, ver)
        Op.Caret -> matchesCaret(cmp, ver)
    }

internal fun matchesExact(cmp: Comparator, ver: Version): Boolean {
    if (ver.major != cmp.major) {
        return false
    }
    when (val matchVal = cmp.minor) {
        null -> {}
        else -> {
            val minor = matchVal
            if (ver.minor != minor) {
                return false
            }
        }
    }
    when (val matchVal1 = cmp.patch) {
        null -> {}
        else -> {
            val patch = matchVal1
            if (ver.patch != patch) {
                return false
            }
        }
    }
    return ver.pre == cmp.pre
}

internal fun matchesGreater(cmp: Comparator, ver: Version): Boolean {
    if (ver.major != cmp.major) {
        return ver.major > cmp.major
    }
    when (val matchVal = cmp.minor) {
        null -> { return false }
        else -> {
            val minor = matchVal
            if (ver.minor != minor) {
                return ver.minor > minor
            }
        }
    }
    when (val matchVal1 = cmp.patch) {
        null -> { return false }
        else -> {
            val patch = matchVal1
            if (ver.patch != patch) {
                return ver.patch > patch
            }
        }
    }
    return ver.pre > cmp.pre
}

internal fun matchesLess(cmp: Comparator, ver: Version): Boolean {
    if (ver.major != cmp.major) {
        return ver.major < cmp.major
    }
    when (val matchVal = cmp.minor) {
        null -> { return false }
        else -> {
            val minor = matchVal
            if (ver.minor != minor) {
                return ver.minor < minor
            }
        }
    }
    when (val matchVal1 = cmp.patch) {
        null -> { return false }
        else -> {
            val patch = matchVal1
            if (ver.patch != patch) {
                return ver.patch < patch
            }
        }
    }
    return ver.pre < cmp.pre
}

internal fun matchesTilde(cmp: Comparator, ver: Version): Boolean {
    if (ver.major != cmp.major) {
        return false
    }
    when (val matchVal = cmp.minor) {
        null -> {}
        else -> {
            val minor = matchVal
            if (ver.minor != minor) {
                return false
            }
        }
    }
    when (val matchVal1 = cmp.patch) {
        null -> {}
        else -> {
            val patch = matchVal1
            if (ver.patch != patch) {
                return ver.patch > patch
            }
        }
    }
    return ver.pre >= cmp.pre
}

internal fun matchesCaret(cmp: Comparator, ver: Version): Boolean {
    if (ver.major != cmp.major) {
        return false
    }
    val minor1 =
        when (val matchVal = cmp.minor) {
            null -> { return true }
            else -> {
                val minor = matchVal
                minor
            }
        }
    val patch1 =
        when (val matchVal1 = cmp.patch) {
            null -> {
                if (cmp.major > 0uL) {
                    return ver.minor >= minor1
                } else {
                    return ver.minor == minor1
                }
            }
            else -> {
                val patch = matchVal1
                patch
            }
        }
    if (cmp.major > 0uL) {
        if (ver.minor != minor1) {
            return ver.minor > minor1
        } else if (ver.patch != patch1) {
            return ver.patch > patch1
        }
    } else if (minor1 > 0uL) {
        if (ver.minor != minor1) {
            return false
        } else if (ver.patch != patch1) {
            return ver.patch > patch1
        }
    } else if (ver.minor != minor1 || ver.patch != patch1) {
        return false
    }
    return ver.pre >= cmp.pre
}

internal fun preIsCompatible(cmp: Comparator, ver: Version): Boolean = cmp.major == ver.major && cmp.minor == ver.minor && cmp.patch == ver.patch && !cmp.pre.isEmpty()
