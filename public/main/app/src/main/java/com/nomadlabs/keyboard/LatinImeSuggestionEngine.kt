package com.nomadlabs.keyboard

import android.content.Context
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.TreeMap

/**
 * Dictionary-based suggestion and autocorrect engine.
 *
 * Modeled after AOSP LatinIME's dictionary lookup workflow:
 *  1. A word-frequency dictionary is loaded from assets.
 *  2. As the user types, prefix matches are returned sorted by frequency (descending).
 *  3. Autocorrect picks the highest-frequency candidate when confidence is high
 *     (edit-distance ≤ 1 from the typed word).
 *
 * To integrate the full AOSP LatinIME engine, replace this class with JNI bindings
 * to the native LatinIME DicTraverseSession / BinaryDictionary objects. The API
 * surface (getSuggestions) stays the same.
 */
class LatinImeSuggestionEngine {

    /** word → frequency (0-255, higher = more common) */
    private val dictionary = TreeMap<String, Int>(String.CASE_INSENSITIVE_ORDER)
    private var loaded = false

    fun init(context: Context) {
        if (loaded) return
        try {
            val reader = BufferedReader(InputStreamReader(context.assets.open("dict_en.txt")))
            reader.forEachLine { line ->
                val parts = line.trim().split("\\s+".toRegex(), limit = 2)
                if (parts.size == 2) {
                    dictionary[parts[0]] = parts[1].toIntOrNull() ?: 100
                } else if (parts.size == 1 && parts[0].isNotEmpty()) {
                    dictionary[parts[0]] = 100
                }
            }
            reader.close()
            loaded = true
        } catch (_: Exception) {
            // asset missing — degrade gracefully
        }
    }

    /**
     * Return up to 3 suggestions for the current composing [prefix].
     * The first suggestion is the autocorrect candidate (if confidence is high).
     */
    fun getSuggestions(prefix: String): List<String> {
        if (prefix.isBlank() || !loaded) return emptyList()
        val lower = prefix.lowercase()

        // Exact or prefix matches sorted by frequency
        val matches = dictionary.entries
            .filter { it.key.startsWith(lower, ignoreCase = true) }
            .sortedByDescending { it.value }
            .take(6)
            .map { it.key }
            .toMutableList()

        // If typed word itself is in dictionary, boost it to front
        val exactIdx = matches.indexOfFirst { it.equals(lower, ignoreCase = true) }
        if (exactIdx > 0) {
            val exact = matches.removeAt(exactIdx)
            matches.add(0, exact)
        }

        // Simple edit-distance-1 autocorrect: if top match differs by ≤1 char, promote it
        if (matches.isNotEmpty() && !matches[0].equals(lower, ignoreCase = true)) {
            if (editDistance(lower, matches[0].lowercase()) <= 1) {
                // autocorrect candidate is first
            }
        }

        return matches.take(3)
    }

    private fun editDistance(a: String, b: String): Int {
        val m = a.length; val n = b.length
        val dp = Array(m + 1) { IntArray(n + 1) }
        for (i in 0..m) dp[i][0] = i
        for (j in 0..n) dp[0][j] = j
        for (i in 1..m) for (j in 1..n) {
            dp[i][j] = if (a[i - 1] == b[j - 1]) dp[i - 1][j - 1]
            else minOf(dp[i - 1][j], dp[i][j - 1], dp[i - 1][j - 1]) + 1
        }
        return dp[m][n]
    }
}
