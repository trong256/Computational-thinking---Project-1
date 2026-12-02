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
    private const val MIN_CONTAINED_SINGLE_TOKEN_LENGTH = 2

    private val diacriticRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val wordSeparatorRegex = Regex("[^\\p{L}\\p{N}]+")

    private data class TokenPair(
        val rawLower: String,
        val normalized: String,
    )

    private val naturalSpeechPrefixes: List<List<String>> = listOf(
        // 4-word carrier phrases
        listOf("cho", "toi", "di", "den"),
        listOf("cho", "toi", "di", "toi"),
        listOf("cho", "minh", "di", "den"),
        listOf("cho", "minh", "di", "toi"),
        listOf("cho", "em", "di", "den"),
        listOf("cho", "em", "di", "toi"),
        listOf("toi", "muon", "di", "den"),
        listOf("toi", "muon", "di", "toi"),
        listOf("minh", "muon", "di", "den"),
        listOf("minh", "muon", "di", "toi"),
        listOf("em", "muon", "di", "den"),
        listOf("em", "muon", "di", "toi"),
        listOf("toi", "dang", "dung", "o"),
        listOf("toi", "dang", "dung", "tai"),
        listOf("minh", "dang", "dung", "o"),
        listOf("minh", "dang", "dung", "tai"),
        listOf("hien", "tai", "toi", "dang"),
        listOf("lam", "on", "chi", "duong"),
        // 3-word carrier phrases
        listOf("cho", "toi", "den"),
        listOf("cho", "toi", "toi"),
        listOf("cho", "toi", "qua"),
        listOf("cho", "toi", "ve"),
        listOf("cho", "toi", "sang"),
        listOf("cho", "minh", "den"),
        listOf("cho", "minh", "toi"),
        listOf("cho", "minh", "qua"),
        listOf("cho", "em", "den"),
        listOf("cho", "em", "toi"),
        listOf("toi", "muon", "den"),
        listOf("toi", "muon", "toi"),
        listOf("toi", "muon", "qua"),
        listOf("toi", "muon", "di"),
        listOf("minh", "muon", "den"),
        listOf("minh", "muon", "toi"),
        listOf("minh", "muon", "qua"),
        listOf("minh", "muon", "di"),
        listOf("em", "muon", "den"),
        listOf("em", "muon", "toi"),
        listOf("toi", "dang", "o"),
        listOf("toi", "dang", "tai"),
        listOf("minh", "dang", "o"),
        listOf("minh", "dang", "tai"),
        listOf("em", "dang", "o"),
        listOf("em", "dang", "tai"),
        listOf("chi", "duong", "den"),
        listOf("chi", "duong", "toi"),
        listOf("dan", "duong", "den"),
        listOf("dan", "duong", "toi"),
        listOf("dan", "toi", "den"),
        listOf("dan", "toi", "toi"),
        listOf("dan", "minh", "den"),
        listOf("dan", "minh", "toi"),
        listOf("dua", "toi", "den"),
        listOf("dua", "toi", "toi"),
        listOf("tim", "duong", "den"),
        listOf("tim", "duong", "toi"),
        listOf("xuat", "phat", "tu"),
        listOf("bat", "dau", "tu"),
        listOf("dang", "dung", "o"),
        listOf("dang", "dung", "tai"),
        listOf("muon", "di", "den"),
        listOf("muon", "di", "toi"),
        listOf("hien", "tai", "dang"),
        listOf("bay", "gio", "dang"),
        listOf("vui", "long", "cho"),
        // 2-word carrier phrases
        listOf("cho", "toi"),
        listOf("cho", "minh"),
        listOf("cho", "em"),
        listOf("toi", "o"),
        listOf("minh", "o"),
        listOf("em", "o"),
        listOf("dang", "o"),
        listOf("dang", "tai"),
        listOf("dung", "o"),
        listOf("dung", "tai"),
        listOf("di", "den"),
        listOf("di", "toi"),
        listOf("di", "qua"),
        listOf("di", "sang"),
        listOf("di", "ve"),
        listOf("di", "tu"),
        listOf("muon", "den"),
        listOf("muon", "toi"),
        listOf("muon", "qua"),
        listOf("muon", "di"),
        listOf("chi", "duong"),
        listOf("dan", "duong"),
        listOf("dan", "toi"),
        listOf("dan", "minh"),
        listOf("lam", "on"),
        listOf("vui", "long"),
        listOf("hien", "tai"),
        listOf("bay", "gio"),
        listOf("truoc", "cua"),
        // 1-word prepositions / verbs
        listOf("den"),
        listOf("toi"),
        listOf("tu"),
        listOf("o"),
        listOf("tai"),
        listOf("qua"),
        listOf("sang"),
        listOf("ve"),
        listOf("di"),
        listOf("chon"),
        listOf("la"),
    )

    private val naturalSpeechSuffixes: List<List<String>> = listOf(
        listOf("giup", "toi"),
        listOf("giup", "minh"),
        listOf("giup", "em"),
        listOf("dum", "toi"),
        listOf("dum", "minh"),
        listOf("duoc", "khong"),
        listOf("nhe"),
        listOf("nha"),
        listOf("voi"),
        listOf("nhi"),
        listOf("hen"),
        listOf("di"),
    )

    // Polite particles that only count as fillers when carrying Vietnamese tone marks,
    // preventing plain "a" (e.g. "Tòa A" / "toa a") from ever being stripped.
    private val diacriticExactSuffixes: Set<String> = setOf("ạ")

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

    internal fun stripNaturalSpeechWrappers(query: String): String {
        val pairs = tokenizeWithRaw(query)
        if (pairs.isEmpty()) return ""

        var start = 0
        var end = pairs.size

        var strippedPrefix = true
        while (strippedPrefix && start < end) {
            strippedPrefix = false
            val remaining = end - start
            for (prefix in naturalSpeechPrefixes) {
                if (prefix.size <= remaining &&
                    prefix.indices.all { idx -> pairs[start + idx].normalized == prefix[idx] }
                ) {
                    start += prefix.size
                    strippedPrefix = true
                    break
                }
            }
        }

        var strippedSuffix = true
        while (strippedSuffix && start < end) {
            strippedSuffix = false
            val lastRaw = pairs[end - 1].rawLower
            if (lastRaw in diacriticExactSuffixes) {
                end -= 1
                strippedSuffix = true
                continue
            }
            val remaining = end - start
            for (suffix in naturalSpeechSuffixes) {
                if (suffix.size <= remaining &&
                    suffix.indices.all { idx -> pairs[end - suffix.size + idx].normalized == suffix[idx] }
                ) {
                    end -= suffix.size
                    strippedSuffix = true
                    break
                }
            }
        }

        if (start >= end) return ""
        return pairs.subList(start, end).joinToString(" ") { it.normalized }
    }

    internal fun findContainedPoiPhrases(query: String, pois: List<PoiSummary>): List<PoiSummary> {
        val queryTokens = tokenize(query)
        if (queryTokens.isEmpty()) return emptyList()

        data class PhraseHit(
            val poi: PoiSummary,
            val startIndex: Int,
            val endExclusive: Int,
        )

        val hits = mutableListOf<PhraseHit>()
        for (poi in pois) {
            val phrases = buildList {
                add(tokenize(poi.nameVi))
                addAll(poi.aliases.map { tokenize(it) })
                add(tokenize(poi.id))
            }.filter { phrase ->
                phrase.isNotEmpty() &&
                    (phrase.size >= 2 || phrase.single().length >= MIN_CONTAINED_SINGLE_TOKEN_LENGTH)
            }

            var bestForPoi: PhraseHit? = null
            for (phrase in phrases) {
                if (phrase.size > queryTokens.size) continue
                for (start in 0..(queryTokens.size - phrase.size)) {
                    val matched = phrase.indices.all { idx -> queryTokens[start + idx] == phrase[idx] }
                    if (matched) {
                        val candidate = PhraseHit(poi, start, start + phrase.size)
                        val existing = bestForPoi
                        if (existing == null ||
                            (candidate.endExclusive - candidate.startIndex) > (existing.endExclusive - existing.startIndex)
                        ) {
                            bestForPoi = candidate
                        }
                        break
                    }
                }
            }
            if (bestForPoi != null) {
                hits.add(bestForPoi)
            }
        }

        if (hits.size <= 1) return hits.map { it.poi }

        // Drop phrase hits strictly contained inside a longer hit span
        // (e.g. "tòa c" inside "lối vào tòa i gần tòa c").
        val nonSubsumed = hits.filter { hit ->
            hits.none { other ->
                other !== hit &&
                    other.startIndex <= hit.startIndex &&
                    other.endExclusive >= hit.endExclusive &&
                    (other.endExclusive - other.startIndex) > (hit.endExclusive - hit.startIndex)
            }
        }

        return nonSubsumed
            .sortedBy { it.startIndex }
            .map { it.poi }
            .distinctBy { it.id }
    }

    private fun tokenizeWithRaw(text: String): List<TokenPair> =
        Normalizer.normalize(text, Normalizer.Form.NFC)
            .trim()
            .lowercase(Locale.ROOT)
            .split(wordSeparatorRegex)
            .filter { it.isNotEmpty() }
            .mapNotNull { raw ->
                val norm = normalize(raw)
                if (norm.isEmpty()) null else TokenPair(raw, norm)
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
