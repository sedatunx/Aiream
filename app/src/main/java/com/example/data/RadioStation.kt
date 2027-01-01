package com.example.data

import java.text.Collator
import java.util.Locale

val TurkishLocale: Locale = Locale.forLanguageTag("tr-TR")

data class RadioStation(
    val name: String,
    val streamUrl: String,
    val normalizedName: String = normalizeTurkish(name),
    val initialLetter: String = extractInitial(name)
)

/**
 * Normalizes Turkish characters (ı/i, İ/I, ş/s, ç/c, ğ/g, ö/o, ü/u)
 * and lowercases for insensitive matching.
 */
fun normalizeTurkish(input: String): String {
    if (input.isEmpty()) return ""
    val sb = StringBuilder(input.length)
    for (ch in input) {
        val mapped = when (ch) {
            'ı', 'I', 'İ', 'i', 'î', 'Î', 'ï', 'Ï' -> 'i'
            'ş', 'Ş', 's', 'S' -> 's'
            'ç', 'Ç', 'c', 'C' -> 'c'
            'ğ', 'Ğ', 'g', 'G' -> 'g'
            'ö', 'Ö', 'o', 'O' -> 'o'
            'ü', 'Ü', 'u', 'U', 'û', 'Û' -> 'u'
            'â', 'Â' -> 'a'
            else -> ch.lowercaseChar()
        }
        sb.append(mapped)
    }
    return sb.toString()
}

private fun extractInitial(name: String): String {
    val trimmed = name.trim()
    val firstLetter = trimmed.firstOrNull { it.isLetter() }
        ?: trimmed.firstOrNull { it.isDigit() }
        ?: return "R"
    return firstLetter.toString().uppercase(TurkishLocale).take(1)
}

fun turkishCollator(): Collator = Collator.getInstance(TurkishLocale).apply {
    strength = Collator.PRIMARY
}
