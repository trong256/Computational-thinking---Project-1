package com.hcmus.campusnav.ui

import com.hcmus.campusnav.navigation.PoiSummary
import java.text.Normalizer
import java.util.Locale

/**
 * Normalizes and matches Vietnamese strings with and without diacritics.
 *
 * Supports case-insensitivity, whitespace trimming, multi-token matching,
 * and accent-insensitive matching so users can type either "cong", "cổng",
 * "khu a", or "phong a1" to find "Cổng giả lập", "Phòng giả lập A1", etc.
 */
object VietnameseTextMatcher {

    private val diacriticRegex = Regex("\\p{InCombiningDiacriticalMarks}+")

    fun matches(query: String, poi: PoiSummary): Boolean {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return true

        val normalizedQuery = normalize(trimmed)
        val tokens = normalizedQuery.split("\\s+".toRegex()).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return true

        val target = buildString {
            append(normalize(poi.nameVi))
            append(' ')
            append(normalize(poi.zone))
            append(' ')
            for (alias in poi.aliases) {
                append(normalize(alias))
                append(' ')
            }
            append(poi.id.lowercase(Locale.ROOT))
        }

        return tokens.all { token -> target.contains(token) }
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
