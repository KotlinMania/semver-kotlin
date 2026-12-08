// port-lint: source identifier.rs
@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.semver.identifier

import io.github.kotlinmania.rustlang.alloc.alloc.alloc
import io.github.kotlinmania.rustlang.alloc.alloc.dealloc
import io.github.kotlinmania.rustlang.alloc.alloc.handleAllocError
import io.github.kotlinmania.rustlang.core.alloc.layout.Layout
import io.github.kotlinmania.rustlang.core.mem.AddressableArrayLocal
import io.github.kotlinmania.rustlang.core.mem.PrimitiveArrayLayouts
import io.github.kotlinmania.rustlang.core.mem.PrimitiveLayouts
import io.github.kotlinmania.rustlang.core.mem.UnresolvedTypeLayout
import io.github.kotlinmania.rustlang.core.mem.asPtr
import io.github.kotlinmania.rustlang.core.mem.constPtrFromRustCast
import io.github.kotlinmania.rustlang.core.mem.forget
import io.github.kotlinmania.rustlang.core.mem.sizeOf
import io.github.kotlinmania.rustlang.core.mem.transmuteWithLayouts
import io.github.kotlinmania.rustlang.core.num.nonzero.NonZeroU64
import io.github.kotlinmania.rustlang.core.num.nonzero.NonZeroUsize
import io.github.kotlinmania.rustlang.core.num.rotateRight
import io.github.kotlinmania.rustlang.core.num.wrappingAdd
import io.github.kotlinmania.rustlang.core.num.wrappingSub
import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr
import io.github.kotlinmania.rustlang.core.ptr.constptr.add
import io.github.kotlinmania.rustlang.core.ptr.constptr.isNull
import io.github.kotlinmania.rustlang.core.ptr.constptr.wrappingAdd
import io.github.kotlinmania.rustlang.core.ptr.constptr.wrappingSub
import io.github.kotlinmania.rustlang.core.ptr.copyNonoverlapping
import io.github.kotlinmania.rustlang.core.ptr.mutptr.add
import io.github.kotlinmania.rustlang.core.ptr.mutptr.isNull
import io.github.kotlinmania.rustlang.core.ptr.mutptr.wrappingAdd
import io.github.kotlinmania.rustlang.core.ptr.mutptr.wrappingSub
import io.github.kotlinmania.rustlang.core.ptr.nonnull.NonNull
import io.github.kotlinmania.rustlang.core.ptr.read
import io.github.kotlinmania.rustlang.core.ptr.write
import io.github.kotlinmania.rustlang.core.slice.asPtr
import io.github.kotlinmania.rustlang.core.str.fromUtf8Unchecked

public val PTR_BYTES: Int = sizeOf<NonNull>(typeLayoutT = UnresolvedTypeLayout<NonNull>())

// If pointers are already 8 bytes or bigger, then 0. If pointers are smaller
// than 8 bytes, then Identifier will contain a byte array to raise its size up
// to 8 bytes total.
public val TAIL_BYTES: Int = 8 * (if (PTR_BYTES < 8) 1 else 0) - PTR_BYTES * (if (PTR_BYTES < 8) 1 else 0)

public open class Identifier internal constructor(
    headCtorArg: NonNull,
    public var tail: UByteArray,
) : AutoCloseable {
    public var head: NonNull = headCtorArg
        internal set

    override fun close() {
        this.drop()
    }

    public open fun isEmpty(): Boolean {
        // `cmp rdi, - 1` -- basically: `repr as Long == - 1`
        val empty = Identifier.empty()
        val isEmpty = this.head == empty.head && this.tail.contentEquals(empty.tail)
        // The empty representation does nothing on Drop. We can't let this one
        // drop normally because `implementation Drop for Identifier` calls isEmpty; that
        // would be an infinite recursion.
        forget(empty)
        return isEmpty
    }

    public open fun isInline(): Boolean {
        // `test rdi, rdi` -- basically: `repr as Long >= 0`
        return this.head.asPtr().toInt() shr (PTR_BYTES * 8 - 1) == 0
    }

    public open fun isEmptyOrInline(): Boolean {
        // `cmp rdi, - 2` -- basically: `repr as Long> - 2`
        return this.isEmpty() || this.isInline()
    }

    public open fun asStr(): String =
        if (this.isEmpty()) {
            ""
        } else if (this.isInline()) {
            // SAFETY: repr is in the inline representation.
            inlineAsStr(this)
        } else {
            // SAFETY: repr is in the heap allocated representation.
            ptrAsStr(this.head)
        }

    public open fun ptrEq(rhs: Identifier): Boolean = this.head == rhs.head && this.tail.contentEquals(rhs.tail)

    public open fun clone(): Identifier =
        if (this.isEmptyOrInline()) {
            Identifier(head = this.head, tail = this.tail)
        } else {
            val ptr = reprToPtr(this.head)
            // SAFETY: ptr is one of our own heap allocations.
            val len = decodeLen(ptr)
            val size = bytesForVarint(len) + len.get()
            val align = 2
            // SAFETY: align is not zero, align is a power of two, and rounding
            // size up to align does not overflow isize.Max. This is just
            // duplicating a previous allocation where all of these guarantees
            // were already made.
            val layout = Layout.fromSizeAlignUnchecked(size, align)
            // SAFETY: layout's size is nonzero.
            val clone = alloc(layout)
            if (clone.isNull()) {
                handleAllocError(layout)
            }
            // SAFETY: new allocation cannot overlap the previous one (this was
            // not a realloc). The argument ptrs are readable/writeable
            // respectively for size bytes.
            copyNonoverlapping<UByte>(ptr, clone, size)
            Identifier(head = ptrToRepr(clone), tail = UByteArray(TAIL_BYTES) { 0u.toUByte() })
        }

    public open fun drop() {
        if (this.isEmptyOrInline()) {
            return
        }
        val ptr = reprToPtrMut(this.head)
        // SAFETY: ptr is one of our own heap allocations.
        val len = decodeLen((ptr).asConstPtr())
        val size = bytesForVarint(len) + len.get()
        val align = 2
        // SAFETY: align is not zero, align is a power of two, and rounding
        // size up to align does not overflow isize.Max. These guarantees were
        // made when originally allocating this memory.
        val layout = Layout.fromSizeAlignUnchecked(size, align)
        // SAFETY: ptr was previously allocated by the same allocator with the
        // same layout.
        dealloc(ptr, layout)
    }

    public open fun eq(rhs: Identifier): Boolean =
        if (this.ptrEq(rhs)) {
            // Fast path (most common)
            true
        } else if (this.isEmptyOrInline() || rhs.isEmptyOrInline()) {
            false
        } else {
            // SAFETY: both reprs are in the heap allocated representation.
            ptrAsStr(this.head) == ptrAsStr(rhs.head)
        }

    public companion object {
        public operator fun invoke(
            head: NonNull,
            tail: UByteArray,
        ): Identifier = Identifier(
            headCtorArg = head,
            tail = tail,
        )

        public fun empty(): Identifier {
            // This is a separate constant because unchecked function calls are not
            // allowed in a const fn body, only in a const, until later rustc than
            // what we support.
            val HEAD: NonNull = NonNull.newUnchecked(MutPtr((0.inv()).toLong()))
            // `mov rax, - 1`
            return Identifier(head = HEAD, tail = UByteArray(TAIL_BYTES) { (0u.toUByte()).inv() })
        }

        // SAFETY: string must be ASCII and not contain \0 bytes.
        public fun newUnchecked(string: String): Identifier {
            val len = string.length
            check(len <= Int.MAX_VALUE)
            return when (len.toULong()) {
                0uL -> { Identifier.empty() }
                in 1uL..8uL -> {
                    val localStorageL110C16 = AddressableArrayLocal.fromUByteArray(UByteArray(sizeOf<Identifier>(typeLayoutT = UnresolvedTypeLayout<Identifier>())) { 0u.toUByte() })
                    val bytes by localStorageL110C16
                    // SAFETY: string is big enough to read len bytes, bytes is big
                    // enough to write len bytes, and they do not overlap.
                    copyNonoverlapping<UByte>(string.encodeToByteArray().asPtr(), localStorageL110C16.elementMutPtr(0), len, typeLayoutT = PrimitiveLayouts.U8)
                    // SAFETY: the head field is nonzero because the input string
                    // was at least 1 byte of ASCII and did not contain \0.
                    transmuteWithLayouts<UByteArray, Identifier>(bytes, PrimitiveArrayLayouts.uByteArray((sizeOf<Identifier>(typeLayoutT = UnresolvedTypeLayout<Identifier>())).toInt()), UnresolvedTypeLayout<Identifier>())
                }
                in 9uL..0xffffffffffffffuL -> {
                    // SAFETY: len is in a range that does not contain 0.
                    val size = bytesForVarint(NonZeroUsize.newUnchecked(len)) + len
                    val align = 2
                    // On 32-bit and 16-bit architecture, check for size overflowing
                    // isize.Max. Making an allocation request bigger than this to
                    // the allocator is considered UB. All allocations (including
                    // static ones) are limited to isize.Max so we're guaranteed
                    // len <= isize.Max, and we know bytesForVarint(len) <= 5
                    // because 128**5 > isize.Max, which means the only problem
                    // that can arise is when isize.Max - 5 <= len <= isize.Max.
                    // This is pretty much guaranteed to be malicious input so we
                    // don't need to care about returning a good error message.
                    if (sizeOf<Int>(typeLayoutT = PrimitiveLayouts.USIZE32) < 8) {
                        val maxAlloc = (UInt.MAX_VALUE / 2u).toInt() - align
                        check(size <= maxAlloc)
                    }
                    // SAFETY: align is not zero, align is a power of two, and
                    // rounding size up to align does not overflow isize.Max.
                    val layout = Layout.fromSizeAlignUnchecked(size, align)
                    // SAFETY: layout's size is nonzero.
                    val ptr = alloc(layout)
                    if (ptr.isNull()) {
                        handleAllocError(layout)
                    }
                    var write = ptr
                    var varintRemaining = len
                    while (varintRemaining > 0) {
                        // SAFETY: size is bytesForVarint(len) bytes + len bytes.
                        // This is writing the first bytesForVarint(len) bytes.
                        write(write, varintRemaining.toUByte() or 0x80u.toUByte())
                        varintRemaining = varintRemaining shr 7
                        // SAFETY: still in bounds of the same allocation.
                        write = write.add(1)
                    }
                    // SAFETY: size is bytesForVarint(len) bytes + len bytes. This
                    // is writing to the last len bytes.
                    copyNonoverlapping<UByte>(string.encodeToByteArray().asPtr(), write, len, typeLayoutT = PrimitiveLayouts.U8)
                    Identifier(head = ptrToRepr(ptr), tail = UByteArray(TAIL_BYTES) { 0u.toUByte() })
                }
                in 0x100000000000000uL..0xffffffffffffffffuL -> {
                    error("please refrain from storing >64 petabytes of text in semver version")
                }
            }
        }
    }
}

// We use heap pointers that are 2-byte aligned, meaning they have an
// insignificant 0 in the least significant bit. We take advantage of that
// unneeded bit to rotate a 1 into the most significant bit to make the repr
// distinguishable from ASCII bytes.
internal fun ptrToRepr(original: MutPtr): NonNull {
    // `mov eax, 1`
    // `shld rax, rdi, 63`
    val modified = (original.rawAddress.toInt() or 1).rotateRight(1u)
    // `original + (modified - original)`, but being mindful of provenance.
    val diff = modified.wrappingSub(original.rawAddress.toInt())
    val modified1 = original.wrappingAdd(diff, PrimitiveLayouts.U8)
    // SAFETY: the most significant bit of repr is known to be set, so the value
    // is not zero.
    return NonNull.newUnchecked(modified1)
}

// Shift out the 1 previously placed into the most significant bit of the least
// significant byte. Shift in a low 0 bit to reconstruct the original 2-byte
// aligned pointer.
internal fun reprToPtr(modified: NonNull): ConstPtr {
    // `lea rax, [rdi + rdi]`
    val modified1 = modified.asPtr()
    val original = (modified1.toInt()) shl 1
    // `modified + (original - modified)`, but being mindful of provenance.
    val diff = original.wrappingSub(modified1.toInt())
    return (modified1.wrappingAdd(diff)).asConstPtr()
}

internal fun reprToPtrMut(repr: NonNull): MutPtr = (reprToPtr(repr)).let { ptrSrc -> MutPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) }

// Compute the length of the inline string, assuming the argument is in short
// string representation. Short strings are stored as 1 to 8 nonzero ASCII
// bytes, followed by \0 padding for the remaining bytes.
//
// SAFETY: the identifier must indeed be in the inline representation.
internal fun inlineLen(repr: Identifier): NonZeroUsize {
    // SAFETY: Identifier's layout is align(8) and at least size 8. We're doing
    // an aligned read of the first 8 bytes from it. The bytes are not all zero
    // because inline strings are at least 1 byte long and cannot contain \0.
    val repr1 = read<NonZeroU64>((constPtrFromRustCast(repr)).let { ptrSrc -> ConstPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) }, typeLayoutT = UnresolvedTypeLayout<NonZeroU64>())
    val zeroBitsOnStringEnd = repr1.leadingZeros()
    val nonzeroBytes = 8 - zeroBitsOnStringEnd.toInt() / 8
    // SAFETY: repr is nonzero, so it has at most 63 zero bits on either end,
    // thus at least one nonzero byte.
    return NonZeroUsize.newUnchecked(nonzeroBytes)
}

// SAFETY: repr must be in the inline representation, i.e. at least 1 and at
// most 8 nonzero ASCII bytes padded on the end with \0 bytes.
internal fun inlineAsStr(repr: Identifier): String {
    val ptr = (constPtrFromRustCast(repr)).let { ptrSrc -> ConstPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) }
    val len = inlineLen(repr).get()
    // SAFETY: we are viewing the nonzero ASCII prefix of the inline repr's
    // contents as a slice of bytes. Input/output scopes are correctly
    // associated.
    val slice = Slice.fromRawParts(ptr, len)
    // SAFETY: the string contents are known to be only ASCII bytes, which are
    // always valid UTF-8.
    return fromUtf8Unchecked(slice)
}

// Decode varint. Varints consist of between one and eight base-128 digits, each
// of which is stored in a byte with most significant bit set. Adjacent to the
// varint in memory there is guaranteed to be at least 9 ASCII bytes, each of
// which has an unset most significant bit.
//
// SAFETY: ptr must be one of our own heap allocations, with the varint header
// already written.
internal fun decodeLen(ptr: ConstPtr): NonZeroUsize {
    // SAFETY: There is at least one byte of varint followed by at least 9 bytes
    // of string content, which is at least 10 bytes total for the allocation,
    // so reading the first two is no problem.
    val (first, second) = read<UByteArray>(ConstPtr(ptr.rawAddress, ptr.rawMeta), typeLayoutT = PrimitiveArrayLayouts.uByteArray((2).toInt()))
    return if (second < 0x80) {
        // SAFETY: the length of this heap allocated string has been encoded as
        // one base-128 digit, so the length is at least 9 and at most 127. It
        // cannot be zero.
        NonZeroUsize.newUnchecked((first and 0x7f).toInt())
    } else {
        // Identifiers 128 bytes or longer. This is not exercised by any crate
        // version currently published to crates.io.
        fun decodeLenCold(ptr1: ConstPtr): NonZeroUsize {
            var ptr12 = ptr1
            var len = 0
            var shift = 0
            while (true) {
                // SAFETY: varint continues while there are bytes having the
                // most significant bit set, i.e. until we start hitting the
                // ASCII string content with msb unset.
                val byte = (PrimitiveLayouts.U8).readNative((ptr12).rawAddress)
                if (byte < 0x80u.toUByte()) {
                    // SAFETY: the string length is known to be 128 bytes or
                    // longer.
                    return NonZeroUsize.newUnchecked(len)
                }
                // SAFETY: still in bounds of the same allocation.
                ptr12 = ptr12.add(1, PrimitiveLayouts.U8)
                len += ((byte and 0x7fu.toUByte()).toInt()) shl shift.toInt()
                shift += 7
            }
        }
        return decodeLenCold(ptr)
    }
}

// SAFETY: repr must be in the heap allocated representation, with varint header
// and string contents already written.
internal fun ptrAsStr(repr: NonNull): String {
    val ptr = reprToPtr(repr)
    val len = decodeLen(ptr)
    val header = bytesForVarint(len)
    val slice = Slice.fromRawParts(ptr.add(header, PrimitiveLayouts.U8), len.get())
    // SAFETY: all identifier contents are ASCII bytes, which are always valid
    // UTF-8.
    return fromUtf8Unchecked(slice)
}

// Number of base-128 digits required for the varint representation of a length.
internal fun bytesForVarint(len: NonZeroUsize): Int {
    val usizeBits = sizeOf<Int>(typeLayoutT = PrimitiveLayouts.USIZE32) * 8
    val lenBits = usizeBits - len.leadingZeros().toInt()
    return (lenBits + 6) / 7
}
