package com.example.engine

/**
 * Gboard Accessibility Morse Code input engine.
 * Supports International Morse Code (A-Z, 0-9, punctuation) plus Vietnamese extended
 * quick sequences so users can type cleanly with just Dot (•) and Dash (—) keys.
 */
object MorseCodeEngine {

    private val morseToChar: Map<String, String> = mapOf(
        // Letters A-Z
        ".-" to "a",
        "-..." to "b",
        "-.-." to "c",
        "-.." to "d",
        "." to "e",
        "..-." to "f",
        "--." to "g",
        "...." to "h",
        ".." to "i",
        ".---" to "j",
        "-.-" to "k",
        ".-.." to "l",
        "--" to "m",
        "-." to "n",
        "---" to "o",
        ".--." to "p",
        "--.-" to "q",
        ".-." to "r",
        "..." to "s",
        "-" to "t",
        "..-" to "u",
        "...-" to "v",
        ".--" to "w",
        "-..-" to "x",
        "-.--" to "y",
        "--.." to "z",
        // Digits 0-9
        "-----" to "0",
        ".----" to "1",
        "..---" to "2",
        "...--" to "3",
        "....-" to "4",
        "....." to "5",
        "-...." to "6",
        "--..." to "7",
        "---.." to "8",
        "----." to "9",
        // Punctuation
        ".-.-.-" to ".",
        "--..--" to ",",
        "..--.." to "?",
        "-.-.--" to "!",
        ".--.-." to "@",
        "-....-" to "-",
        "-..-." to "/",
        "---..." to ":",
        // Vietnamese special letters (extended Morse)
        ".-.-" to "ă",
        ".--.-" to "â",
        "..-.." to "ê",
        "---." to "ô",
        "..--" to "ư",
        "-..--" to "đ"
    )

    fun decode(sequence: String): String? {
        val clean = sequence.trim()
            .replace('•', '.')
            .replace('·', '.')
            .replace('—', '-')
            .replace('–', '-')
        return morseToChar[clean]
    }

    /**
     * Returns preview hints showing what pressing another dot or dash will decode into,
     * displayed in the suggestion strip while composing a Morse sequence.
     */
    fun previewCandidates(currentBuffer: String): List<String> {
        val clean = currentBuffer.trim()
            .replace('•', '.')
            .replace('·', '.')
            .replace('—', '-')
            .replace('–', '-')
        if (clean.isEmpty()) return listOf(". = e", "- = t", ".- = a", "-. = n")

        return buildList {
            morseToChar[clean]?.let { add("$clean → $it") }
            morseToChar["$clean."]?.let { add("$clean. → $it") }
            morseToChar["$clean-"]?.let { add("$clean- → $it") }
        }.take(4)
    }

    fun formatVisual(sequence: String): String {
        return sequence.replace('.', '•').replace('-', '—')
    }
}
