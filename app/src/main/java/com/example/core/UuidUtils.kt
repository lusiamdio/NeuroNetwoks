package com.example.core

import java.nio.charset.StandardCharsets
import java.util.UUID

private val RFC4122_REGEX = Regex(
    "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[1-5][0-9a-fA-F]{3}-[89abAB][0-9a-fA-F]{3}-[0-9a-fA-F]{12}$"
)

fun isValidUUID(value: String?): Boolean {
    if (value.isNullOrBlank()) return false
    return RFC4122_REGEX.matches(value)
}

/**
 * Guarantees a valid RFC4122 UUID. If [raw] is already a valid UUID it is returned lowercased;
 * otherwise a deterministic UUIDv3 is derived from [raw] so offline/cloud keys stay aligned.
 */
fun ensureUUID(raw: String?): String {
    if (raw.isNullOrBlank()) return UUID.randomUUID().toString()
    val trimmed = raw.trim()
    if (isValidUUID(trimmed)) return trimmed.lowercase()
    return UUID.nameUUIDFromBytes(trimmed.toByteArray(StandardCharsets.UTF_8)).toString()
}

fun newUUID(): String = UUID.randomUUID().toString()
