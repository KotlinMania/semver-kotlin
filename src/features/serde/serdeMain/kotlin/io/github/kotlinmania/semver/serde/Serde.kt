// port-lint: source serde.rs
package io.github.kotlinmania.semver.serde

import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.semver.Comparator
import io.github.kotlinmania.semver.Version
import io.github.kotlinmania.semver.VersionReq
import io.github.kotlinmania.serde.de.Error
import io.github.kotlinmania.serdecore.de.Deserialize
import io.github.kotlinmania.serdecore.de.Deserializer
import io.github.kotlinmania.serdecore.de.Visitor
import io.github.kotlinmania.serdecore.ser.Serialize
import io.github.kotlinmania.serdecore.ser.Serializer

public typealias Value = Version

public fun <S> Version.serialize(serializer: S): Result<Ok, Error> where S : Serializer = serializer.collectStr(this)

public fun <S> VersionReq.serialize(serializer: S): Result<Ok, Error> where S : Serializer = serializer.collectStr(this)

public fun <S> Comparator.serialize(serializer: S): Result<Ok, Error> where S : Serializer = serializer.collectStr(this)

public fun <D> deserializeVersion(deserializer: D): Result<Version, Error> where D : Deserializer {
    open class VersionVisitor : Visitor {
        public open fun expecting(formatter: StringBuilder): Result<Unit, io.github.kotlinmania.rustlang.core.fmt.Error> = run { formatter.append("semver version"); Result.Ok<Unit, io.github.kotlinmania.rustlang.core.fmt.Error>(Unit) }

        public open fun <E> visitStr(string: String): Result<Version, E> where E : Error = string.parse().mapErr(Error::custom)
    }
    return deserializer.deserializeStr(VersionVisitor())
}

public fun <D> deserializeVersionReq(deserializer: D): Result<VersionReq, Error> where D : Deserializer {
    open class VersionReqVisitor : Visitor {
        public open fun expecting(formatter: StringBuilder): Result<Unit, io.github.kotlinmania.rustlang.core.fmt.Error> = run { formatter.append("semver version"); Result.Ok<Unit, io.github.kotlinmania.rustlang.core.fmt.Error>(Unit) }

        public open fun <E> visitStr(string: String): Result<VersionReq, E> where E : Error = string.parse().mapErr(Error::custom)
    }
    return deserializer.deserializeStr(VersionReqVisitor())
}

public fun <D> deserializeComparator(deserializer: D): Result<Comparator, Error> where D : Deserializer {
    open class ComparatorVisitor : Visitor {
        public open fun expecting(formatter: StringBuilder): Result<Unit, io.github.kotlinmania.rustlang.core.fmt.Error> = run { formatter.append("semver comparator"); Result.Ok<Unit, io.github.kotlinmania.rustlang.core.fmt.Error>(Unit) }

        public open fun <E> visitStr(string: String): Result<Comparator, E> where E : Error = string.parse().mapErr(Error::custom)
    }
    return deserializer.deserializeStr(ComparatorVisitor())
}
