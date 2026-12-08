package io.github.kotlinmania.semver

/**
 * SemVer comparison operator: `=`, `>`, `>=`, `<`, `<=`, `~`, `^`, `*`.
 *
 * # Op.Exact
 * - &ensp;**`= I.J.K`**&emsp;&mdash;&emsp;exactly the version I.J.K
 * - &ensp;**`= I.J`**&emsp;&mdash;&emsp;equivalent to `>= I.J.0, <I.(J + 1).0`
 * - &ensp;**`= I`**&emsp;&mdash;&emsp;equivalent to `>= I.0.0, <(I + 1).0.0`
 *
 * # Op.Greater
 * - &ensp;**`> I.J.K`**
 * - &ensp;**`> I.J`**&emsp;&mdash;&emsp;equivalent to `>= I.(J + 1).0`
 * - &ensp;**`> I`**&emsp;&mdash;&emsp;equivalent to `>= (I + 1).0.0`
 *
 * # Op.GreaterEq
 * - &ensp;**`>= I.J.K`**
 * - &ensp;**`>= I.J`**&emsp;&mdash;&emsp;equivalent to `>= I.J.0`
 * - &ensp;**`>= I`**&emsp;&mdash;&emsp;equivalent to `>= I.0.0`
 *
 * # Op.Less
 * - &ensp;**`<I.J.K`**
 * - &ensp;**`<I.J`**&emsp;&mdash;&emsp;equivalent to `<I.J.0`
 * - &ensp;**`<I`**&emsp;&mdash;&emsp;equivalent to `<I.0.0`
 *
 * # Op.LessEq
 * - &ensp;**`<= I.J.K`**
 * - &ensp;**`<= I.J`**&emsp;&mdash;&emsp;equivalent to `<I.(J + 1).0`
 * - &ensp;**`<= I`**&emsp;&mdash;&emsp;equivalent to `<(I + 1).0.0`
 *
 * # Op.Tilde&emsp;("patch" updates)
 * *Tilde requirements allow the **patch** part of the semver version (the third number) to increase.*
 * - &ensp;**`~ I.J.K`**&emsp;&mdash;&emsp;equivalent to `>= I.J.K, <I.(J + 1).0`
 * - &ensp;**`~ I.J`**&emsp;&mdash;&emsp;equivalent to `= I.J`
 * - &ensp;**`~ I`**&emsp;&mdash;&emsp;equivalent to `= I`
 *
 * # Op.Caret&emsp;("compatible" updates)
 * *Caret requirements allow parts that are **right of the first nonzero** part of the semver version to increase.*
 * - &ensp;**`^ I.J.K`**&ensp;(for I\>0)&emsp;&mdash;&emsp;equivalent to `>= I.J.K, <(I + 1).0.0`
 * - &ensp;**`^ 0.J.K`**&ensp;(for J\>0)&emsp;&mdash;&emsp;equivalent to `>= 0.J.K, <0.(J + 1).0`
 * - &ensp;**`^ 0.0.K`**&emsp;&mdash;&emsp;equivalent to `= 0.0.K`
 * - &ensp;**`^ I.J`**&ensp;(for I\>0 or J\>0)&emsp;&mdash;&emsp;equivalent to `^ I.J.0`
 * - &ensp;**`^ 0.0`**&emsp;&mdash;&emsp;equivalent to `= 0.0`
 * - &ensp;**`^ I`**&emsp;&mdash;&emsp;equivalent to `= I`
 *
 * # Op.Wildcard
 * - &ensp;**`I.J.*`**&emsp;&mdash;&emsp;equivalent to `= I.J`
 * - &ensp;**`I.*`**&ensp;or&ensp;**`I.*.*`**&emsp;&mdash;&emsp;equivalent to `= I`
 */
public sealed class Op {
    public data object Exact : Op()
    public data object Greater : Op()
    public data object GreaterEq : Op()
    public data object Less : Op()
    public data object LessEq : Op()
    public data object Tilde : Op()
    public data object Caret : Op()
    public data object Wildcard : Op()

    public fun rustEquals(other: Op): Boolean = this == other

    private fun kmDiscriminant(): Int =
        when (this) {
        Exact -> 0
        Greater -> 1
        GreaterEq -> 2
        Less -> 3
        LessEq -> 4
        Tilde -> 5
        Caret -> 6
        Wildcard -> 7
        }

    public fun toByte(): Byte = kmDiscriminant().toByte()

    public fun toUByte(): UByte = kmDiscriminant().toUByte()

    public fun toShort(): Short = kmDiscriminant().toShort()

    public fun toUShort(): UShort = kmDiscriminant().toUShort()

    public fun toInt(): Int = kmDiscriminant()

    public fun toUInt(): UInt = kmDiscriminant().toUInt()

    public fun toLong(): Long = kmDiscriminant().toLong()

    public fun toULong(): ULong = kmDiscriminant().toULong()
}
