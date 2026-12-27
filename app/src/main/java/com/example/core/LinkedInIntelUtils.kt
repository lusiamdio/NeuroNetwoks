package com.example.core

import com.example.data.model.ProspectIntel
import com.example.data.model.ProspectSource
import java.net.URI
import java.util.Locale

object LinkedInIntelUtils {
    private val ALLOWED_HOST_REGEX = Regex("^(?:www\\.|[a-z]{2}\\.)?linkedin\\.com$", RegexOption.IGNORE_CASE)
    private val PROFILE_PATH_REGEX = Regex("^/(in|company)/([A-Za-z0-9\\-_%]+)/?.*$", RegexOption.IGNORE_CASE)

    /**
     * Normalizes a user-pasted LinkedIn URL and strictly enforces HTTPS + LinkedIn host
     * + `/in/{slug}` or `/company/{slug}` path. Returns null if invalid or unsafe.
     */
    fun normalizeAndValidateUrl(rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty() || trimmed.contains(' ') || trimmed.contains('\n')) return null

        val lower = trimmed.lowercase(Locale.ROOT)
        if (lower.startsWith("javascript:") || lower.startsWith("data:") || lower.startsWith("file:")) {
            return null
        }

        val withScheme = when {
            lower.startsWith("https://") -> trimmed
            lower.startsWith("http://") -> "https://" + trimmed.removePrefix(trimmed.substring(0, 7))
            lower.startsWith("linkedin.com/") ||
                lower.startsWith("www.linkedin.com/") ||
                Regex("^[a-z]{2}\\.linkedin\\.com/").containsMatchIn(lower) -> "https://$trimmed"
            else -> return null
        }

        return try {
            val uri = URI(withScheme)
            val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return null
            if (scheme != "https") return null
            val host = uri.host?.lowercase(Locale.ROOT) ?: return null
            if (!ALLOWED_HOST_REGEX.matches(host)) return null
            val path = uri.rawPath ?: return null
            val match = PROFILE_PATH_REGEX.matchEntire(path) ?: return null
            val type = match.groupValues[1].lowercase(Locale.ROOT)
            val slug = match.groupValues[2].trim('/').trim()
            if (slug.isEmpty() || slug.length > 160) return null
            "https://www.linkedin.com/$type/$slug"
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Extracts a human-readable hint name from a validated LinkedIn URL slug.
     */
    fun extractNameHint(normalizedUrl: String): String {
        val path = try {
            URI(normalizedUrl).rawPath.orEmpty()
        } catch (_: Exception) {
            ""
        }
        val match = PROFILE_PATH_REGEX.matchEntire(path) ?: return "LinkedIn Prospect"
        val rawSlug = match.groupValues[2]
        val withoutTrailingId = rawSlug.replace(Regex("-[0-9a-f]{6,}$", RegexOption.IGNORE_CASE), "")
        val parts = withoutTrailingId
            .split('-', '_')
            .filter { it.isNotBlank() }
            .filterNot { it.length >= 6 && it.all(Char::isDigit) }
        if (parts.isEmpty()) return "LinkedIn Prospect"
        return parts.joinToString(" ") { word ->
            word.lowercase(Locale.ROOT).replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString()
            }
        }
    }

    /**
     * Parses labeled plain-text sections returned by Gemini Search grounding into a structured
     * [ProspectIntel] model. Always tolerates missing markers and preserves fallback prose.
     */
    fun parseProspectIntel(
        rawText: String,
        url: String,
        sources: List<ProspectSource>
    ): ProspectIntel {
        val sections = mutableMapOf<String, MutableList<String>>()
        val headerKeys = setOf(
            "NAME", "HEADLINE", "COMPANY", "INDUSTRY",
            "HIGHLIGHTS", "COMMON_GROUND", "ICEBREAKERS", "FOLLOW_UP"
        )
        var currentKey: String? = null
        val headerRegex = Regex("^\\**\\s*(NAME|HEADLINE|COMPANY|INDUSTRY|HIGHLIGHTS|COMMON_GROUND|ICEBREAKERS|FOLLOW_UP)\\s*\\**\\s*:\\s*(.*)$", RegexOption.IGNORE_CASE)

        rawText.lines().forEach { line ->
            val trimmed = line.trim()
            val match = headerRegex.matchEntire(trimmed)
            if (match != null) {
                val key = match.groupValues[1].uppercase(Locale.ROOT)
                if (key in headerKeys) {
                    currentKey = key
                    val inlineValue = match.groupValues[2].trim().trim('*').trim()
                    val bucket = sections.getOrPut(key) { mutableListOf() }
                    if (inlineValue.isNotEmpty()) bucket.add(inlineValue)
                    return@forEach
                }
            }
            if (currentKey != null && trimmed.isNotEmpty()) {
                sections.getOrPut(currentKey!!) { mutableListOf() }.add(trimmed)
            }
        }

        fun singleValue(key: String, fallback: String = ""): String {
            return sections[key]
                ?.joinToString(" ")
                ?.replace(Regex("\\s+"), " ")
                ?.trim()
                ?.trim('*')
                ?.ifBlank { fallback }
                ?: fallback
        }

        fun bulletList(key: String): List<String> {
            return sections[key]
                .orEmpty()
                .map { line ->
                    line.replace(Regex("^[-*•\\d.)]+\\s*"), "")
                        .replace("**", "")
                        .trim()
                }
                .filter { it.isNotBlank() }
        }

        val nameHint = extractNameHint(url)
        val parsedName = singleValue("NAME", nameHint)
        val highlights = bulletList("HIGHLIGHTS")
        val commonGround = bulletList("COMMON_GROUND")
        val icebreakers = bulletList("ICEBREAKERS")
        val followUp = sections["FOLLOW_UP"]
            ?.joinToString("\n")
            ?.replace("**", "")
            ?.trim()
            .orEmpty()

        val hasStructured = highlights.isNotEmpty() || icebreakers.isNotEmpty() || followUp.isNotBlank()

        return ProspectIntel(
            url = url,
            fullName = parsedName.ifBlank { nameHint },
            headline = singleValue("HEADLINE"),
            company = singleValue("COMPANY"),
            industry = singleValue("INDUSTRY", "Technology"),
            highlights = highlights,
            commonGround = commonGround,
            icebreakers = icebreakers,
            followUpMessage = followUp,
            sources = sources.filter { it.uri.startsWith("https://") }.distinctBy { it.uri },
            rawFallback = if (hasStructured) "" else rawText.trim()
        )
    }
}
