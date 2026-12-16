package com.example.data.validation

import java.text.Normalizer

sealed interface NicknameValidationResult {
    data object Valid : NicknameValidationResult
    data class Invalid(val message: String) : NicknameValidationResult
}

object NicknameValidator {

    const val MIN_LENGTH = 3
    const val MAX_LENGTH = 12

    private val allowedPattern = Regex("^[a-zA-Z0-9_]{3,12}$")

    // Exact blocked terms and substrings (after normalization + leetspeak decoding)
    private val blockedTerms = setOf(
        // Portuguese profanity & offensive terms
        "puta", "puto", "putaria", "caralho", "krl", "kct", "cacete",
        "porra", "merda", "bosta", "foda", "foder", "fodase", "fdp", "pqp",
        "vsf", "tnc", "cuzao", "cuzona", "arrombado", "arrombada",
        "viado", "bicha", "boiola", "babaca", "idiota", "imbecil",
        "otario", "otaria", "corno", "corna", "vagabundo", "vagabunda",
        "piranha", "safado", "safada", "desgraca", "desgracado",
        "buceta", "xoxota", "piroca", "pinto", "punheta", "siririca",
        "macaco", "pretoimundo", "nazista", "nazi", "hitler",
        "estupro", "estuprador", "pedofilo", "suicidio",
        // English profanity & offensive terms
        "fuck", "fucker", "fucking", "shit", "bitch", "asshole",
        "dick", "cock", "pussy", "whore", "slut", "nigger", "nigga",
        "faggot", "retard", "cunt", "bastard", "motherfucker", "porn", "sex"
    )

    fun validate(rawInput: String): NicknameValidationResult {
        val trimmed = rawInput.trim()

        if (trimmed.length < MIN_LENGTH) {
            return NicknameValidationResult.Invalid("O nickname deve ter pelo menos $MIN_LENGTH caracteres.")
        }
        if (trimmed.length > MAX_LENGTH) {
            return NicknameValidationResult.Invalid("O nickname deve ter no máximo $MAX_LENGTH caracteres.")
        }
        if (!allowedPattern.matches(trimmed)) {
            return NicknameValidationResult.Invalid("Use apenas letras, números e underline (_), sem espaços ou símbolos.")
        }
        val letterCount = trimmed.count { it.isLetter() }
        if (letterCount < 2) {
            return NicknameValidationResult.Invalid("O nickname deve conter pelo menos 2 letras.")
        }

        if (containsInappropriateContent(trimmed)) {
            return NicknameValidationResult.Invalid("Este nickname contém termos impróprios. Escolha outro nome.")
        }

        return NicknameValidationResult.Valid
    }

    internal fun containsInappropriateContent(input: String): Boolean {
        val asciiLower = Normalizer.normalize(input, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase()

        // Normalize common numeric leetspeak substitutions & strip underscores
        val decoded = buildString(asciiLower.length) {
            for (ch in asciiLower) {
                when (ch) {
                    '_' -> Unit
                    '0' -> append('o')
                    '1' -> append('i')
                    '2' -> append('z')
                    '3' -> append('e')
                    '4' -> append('a')
                    '5' -> append('s')
                    '6' -> append('g')
                    '7' -> append('t')
                    '8' -> append('b')
                    '9' -> append('g')
                    else -> append(ch)
                }
            }
        }

        val collapsed = collapseRepeatedChars(decoded)
        val rawAlphaOnly = asciiLower.filter { it.isLetter() }
        val collapsedAlphaOnly = collapseRepeatedChars(rawAlphaOnly)

        val candidates = setOf(decoded, collapsed, rawAlphaOnly, collapsedAlphaOnly)
        return candidates.any { candidate ->
            blockedTerms.any { term -> candidate.contains(term) }
        }
    }

    private fun collapseRepeatedChars(text: String): String {
        if (text.isEmpty()) return text
        val sb = StringBuilder(text.length)
        var prev: Char? = null
        for (ch in text) {
            if (ch != prev) {
                sb.append(ch)
                prev = ch
            }
        }
        return sb.toString()
    }
}
