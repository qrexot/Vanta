package com.stenograf.app.asr

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class CustomVocabEntry(
    val term: String,
    val aliases: String = ""
) {
    fun parsedAliases(): List<String> = aliases
        .split(',', ';', '\n')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
}

/**
 * Custom Vocabulary & Auto-Replacement Engine.
 * - Normalizes domain terms, surnames, and abbreviations in transcripts (both live & file ASR).
 * - Feeds active terms into Groq Whisper `prompt` context for higher recognition accuracy.
 */
object CustomVocabularyEngine {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
    }

    @Volatile
    var activeEntries: List<CustomVocabEntry> = emptyList()
        private set

    @Volatile
    private var compiledRules: List<Pair<Regex, String>> = emptyList()

    fun updateActive(entries: List<CustomVocabEntry>) {
        val cleaned = entries
            .map { CustomVocabEntry(it.term.trim(), it.aliases.trim()) }
            .filter { it.term.isNotEmpty() }
        activeEntries = cleaned
        compiledRules = compileRules(cleaned)
    }

    fun encode(entries: List<CustomVocabEntry>): String {
        val cleaned = entries
            .map { CustomVocabEntry(it.term.trim(), it.aliases.trim()) }
            .filter { it.term.isNotEmpty() }
        if (cleaned.isEmpty()) return ""
        return runCatching { json.encodeToString(cleaned) }.getOrDefault("")
    }

    fun decode(raw: String?): List<CustomVocabEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            json.decodeFromString<List<CustomVocabEntry>>(raw)
                .map { CustomVocabEntry(it.term.trim(), it.aliases.trim()) }
                .filter { it.term.isNotEmpty() }
        }.getOrDefault(emptyList())
    }

    fun applyToText(text: String, entries: List<CustomVocabEntry>? = null): String {
        if (text.isBlank()) return text
        val rules = if (entries == null) compiledRules else compileRules(entries)
        if (rules.isEmpty()) return text
        var result = text
        for ((regex, replacement) in rules) {
            result = regex.replace(result, replacement)
        }
        return result
    }

    fun applyToWords(words: List<TranscriptWord>, entries: List<CustomVocabEntry>? = null): List<TranscriptWord> {
        if (words.isEmpty()) return words
        val rules = if (entries == null) compiledRules else compileRules(entries)
        if (rules.isEmpty()) return words
        return words.map { w ->
            val updated = applyToText(w.text, entries)
            if (updated == w.text) w else w.copy(text = updated)
        }
    }

    /**
     * Appends user vocabulary terms to Whisper's prompt hint while staying within
     * Whisper's 224-token prompt budget (~600 chars safe cap).
     */
    fun buildGroqPrompt(basePrompt: String?, entries: List<CustomVocabEntry> = activeEntries): String? {
        val terms = entries.map { it.term.trim() }.filter { it.isNotEmpty() }.distinct()
        if (terms.isEmpty()) return basePrompt?.takeIf { it.isNotBlank() }

        val sb = StringBuilder()
        if (!basePrompt.isNullOrBlank()) {
            sb.append(basePrompt.trim()).append(' ')
        }
        sb.append("Vocabulary: ")
        val maxLen = 620
        var first = true
        for (term in terms) {
            val sep = if (first) "" else ", "
            if (sb.length + sep.length + term.length > maxLen) break
            sb.append(sep).append(term)
            first = false
        }
        return sb.toString().trim().takeIf { it.isNotEmpty() }
    }

    private fun compileRules(entries: List<CustomVocabEntry>): List<Pair<Regex, String>> {
        if (entries.isEmpty()) return emptyList()
        val rawPairs = ArrayList<Pair<String, String>>(entries.size * 2)
        for (entry in entries) {
            val canonical = entry.term.trim()
            if (canonical.isEmpty()) continue
            for (alias in entry.parsedAliases()) {
                rawPairs.add(alias to canonical)
            }
            // Also normalize case of the canonical term itself
            rawPairs.add(canonical to canonical)
        }
        // Longest pattern first to prevent partial replacements of multi-word terms
        rawPairs.sortByDescending { it.first.length }

        val seen = HashSet<String>(rawPairs.size)
        val compiled = ArrayList<Pair<Regex, String>>(rawPairs.size)
        for ((pattern, replacement) in rawPairs) {
            val key = pattern.lowercase()
            if (!seen.add(key)) continue
            val regex = Regex(
                pattern = "(?<![\\p{L}\\p{N}_])${Regex.escape(pattern)}(?![\\p{L}\\p{N}_])",
                option = RegexOption.IGNORE_CASE
            )
            compiled.add(regex to Regex.escapeReplacement(replacement))
        }
        return compiled
    }
}
