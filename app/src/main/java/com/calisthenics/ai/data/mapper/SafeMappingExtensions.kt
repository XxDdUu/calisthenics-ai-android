package com.calisthenics.ai.data.mapper

import com.calisthenics.ai.data.remote.api.ResponseMappingException
import com.calisthenics.ai.data.remote.api.ResponseParsingException
import com.google.gson.JsonParseException
import com.google.gson.stream.MalformedJsonException

/**
 * Safely transforms a Gson-deserialized collection that may be null or contain null elements
 * at runtime despite Kotlin constructors or non-null declarations.
 */
@Suppress("USELESS_ELVIS", "SENSELESS_COMPARISON")
internal inline fun <T, R> List<T>?.safeMap(transform: (T) -> R): List<R> {
    if (this == null) return emptyList()
    val result = ArrayList<R>(size)
    for (item in this) {
        if ((item as Any?) != null) {
            result.add(transform(item))
        }
    }
    return result
}

@Suppress("USELESS_ELVIS", "SENSELESS_COMPARISON")
internal inline fun <T, R> List<T>?.safeMapNotNull(transform: (T) -> R?): List<R> {
    if (this == null) return emptyList()
    val result = ArrayList<R>(size)
    for (item in this) {
        if ((item as Any?) != null) {
            val mapped = transform(item)
            if (mapped != null) {
                result.add(mapped)
            }
        }
    }
    return result
}

@Suppress("USELESS_ELVIS", "SENSELESS_COMPARISON")
internal inline fun <T, R> List<T>?.safeMapIndexedNotNull(transform: (Int, T) -> R?): List<R> {
    if (this == null) return emptyList()
    val result = ArrayList<R>(size)
    var index = 0
    for (item in this) {
        if ((item as Any?) != null) {
            val mapped = transform(index, item)
            if (mapped != null) {
                result.add(mapped)
            }
        }
        index++
    }
    return result
}

@Suppress("USELESS_ELVIS", "SENSELESS_COMPARISON")
internal fun List<String>?.safeStrings(): List<String> {
    if (this == null) return emptyList()
    val result = ArrayList<String>(size)
    for (item in this) {
        if ((item as Any?) != null) {
            result.add(item)
        }
    }
    return result
}

@Suppress("USELESS_ELVIS", "SENSELESS_COMPARISON")
internal fun <T> List<T>?.safeFilterNotNull(): List<T> {
    if (this == null) return emptyList()
    val result = ArrayList<T>(size)
    for (item in this) {
        if ((item as Any?) != null) {
            result.add(item)
        }
    }
    return result
}

@Suppress("USELESS_ELVIS", "SENSELESS_COMPARISON")
internal fun <K, V> Map<K, V>?.safeMapValues(): Map<K, V> {
    if (this == null) return emptyMap()
    val result = LinkedHashMap<K, V>(size)
    for ((key, value) in entries) {
        if ((key as Any?) != null && (value as Any?) != null) {
            result[key] = value
        }
    }
    return result
}

internal fun <T> requireMappedField(value: T?, fieldName: String, message: String): T =
    value ?: throw ResponseMappingException(message = message, fieldName = fieldName)

internal fun requireMappedNotBlank(value: String?, fieldName: String, message: String): String =
    value?.takeIf { it.isNotBlank() }
        ?: throw ResponseMappingException(message = message, fieldName = fieldName)

internal inline fun <T> mapWithValidation(context: String, block: () -> T): T {
    return try {
        block()
    } catch (e: ResponseMappingException) {
        throw e
    } catch (e: ResponseParsingException) {
        throw e
    } catch (e: JsonParseException) {
        throw ResponseParsingException("Invalid JSON format in $context response.", e)
    } catch (e: MalformedJsonException) {
        throw ResponseParsingException("Malformed JSON in $context response.", e)
    } catch (e: NullPointerException) {
        throw ResponseMappingException(
            message = "Received an incomplete $context response from the server.",
            cause = e
        )
    }
}
