package com.example.distlamp

import java.security.SecureRandom

/** Code à usage unique qui permet à un compte d'ajouter ce téléphone. */
object PairingCode {
    const val LENGTH = 8

    // Sans I, O, 0 ni 1, faciles à confondre. Les règles de la base imposent ce même alphabet.
    const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    private val random = SecureRandom()

    fun generate(): String =
        String(CharArray(LENGTH) { ALPHABET[random.nextInt(ALPHABET.length)] })

    /** K7QF3MXP devient K7QF-3MXP, plus facile à lire et à dicter. */
    fun format(code: String): String = code.chunked(LENGTH / 2).joinToString("-")
}
