package com.hcmus.campusnav.ui

import com.hcmus.campusnav.navigation.PoiSummary
import java.text.Normalizer
import java.util.Locale

/**
 * Normalizes and matches Vietnamese strings with and without diacritics.
 *
 * Supports case-insensitivity, whitespace trimming, multi-token matching, and
 * accent-insensitive matching so users can type either "cong", "cổng", "khu a",
 * or "phong a1" to find "Cổng giả lập", "Phòng giả lập A1", etc.
 *
 * Matching is word-based: every query token must match a complete word or a
 * word prefix in the POI name, zone, aliases, or ID. Single-character tokens
 * must match a complete word, otherwise "Khu C" would match "Cổng" through the
 * letter "c".
 */
object VietnameseTextMatcher {

    private const val MIN_PREFIX_QUERY_LENGTH = 2

    private val diacriticRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val wordSeparatorRegex = Regex("[^\\p{L}\\p{N}]+")

    fun matches(query: String, poi: PoiSummary): Boolean {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return true

        val queryTokens = tokenize(trimmed)
        if (queryTokens.isEmpty()) return true

        val targetTokens = buildList {
            addAll(tokenize(poi.nameVi))
            addAll(tokenize(poi.zone))
            for (alias in poi.aliases) {
                addAll(tokenize(alias))
            }
            addAll(tokenize(poi.id))
        }

        return queryTokens.all { queryToken ->
            targetTokens.any { targetToken -> tokenMatches(queryToken, targetToken) }
        }
    }

    internal fun matchesExactNameOrId(query: String, poi: PoiSummary): Boolean {
        val queryTokens = tokenize(query)
        if (queryTokens.isEmpty()) return false
        return queryTokens == tokenize(poi.nameVi) || queryTokens == tokenize(poi.id)
    }

    internal fun matchesSingleField(query: String, poi: PoiSummary): Boolean {
        val queryTokens = tokenize(query)
        if (queryTokens.isEmpty()) return false

        val fields = buildList {
            add(poi.nameVi)
            add(poi.id)
            add(poi.zone)
            addAll(poi.aliases)
        }
        return fields.any { field ->
            val fieldTokens = tokenize(field)
            fieldTokens.isNotEmpty() && queryTokens.all { queryToken ->
                fieldTokens.any { targetToken -> tokenMatches(queryToken, targetToken) }
            }
        }
    }

    private fun tokenize(text: String): List<String> =
        normalize(text)
            .split(wordSeparatorRegex)
            .filter { it.isNotEmpty() }

    private fun tokenMatches(queryToken: String, targetToken: String): Boolean {
        if (queryToken == targetToken) return true
        return queryToken.length >= MIN_PREFIX_QUERY_LENGTH &&
            targetToken.startsWith(queryToken)
    }

    fun normalize(text: String): String {
        if (text.isEmpty()) return ""
        val nfd = Normalizer.normalize(text, Normalizer.Form.NFD)
        val withoutMarks = diacriticRegex.replace(nfd, "")
        return withoutMarks
            .replace('\u0111', 'd')
            .replace('\u0110', 'D')
            .trim()
            .lowercase(Locale.ROOT)
    }
}
