package com.example.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Calendar

object PinHasher {
    private const val SALT_BYTES = 16
    private const val ITERATIONS = 1200

    data class SaltedHash(
        val saltBase64: String,
        val hashBase64: String
    )

    fun hashPin(pin: String): SaltedHash {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val digest = computeDigest(pin, salt)
        return SaltedHash(
            saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP),
            hashBase64 = Base64.encodeToString(digest, Base64.NO_WRAP)
        )
    }

    fun verifyPin(pin: String, saltBase64: String?, hashBase64: String?): Boolean {
        if (saltBase64.isNullOrBlank() || hashBase64.isNullOrBlank()) return false
        return try {
            val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
            val expected = Base64.decode(hashBase64, Base64.NO_WRAP)
            val actual = computeDigest(pin, salt)
            MessageDigest.isEqual(expected, actual)
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    private fun computeDigest(pin: String, salt: ByteArray): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        var current = salt + pin.toByteArray(Charsets.UTF_8)
        repeat(ITERATIONS) {
            md.reset()
            md.update(salt)
            current = md.digest(current)
        }
        return current
    }

    fun calculateAgeYears(dobIso: String): Int? {
        val parts = dobIso.trim().split("-")
        if (parts.size != 3) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].toIntOrNull() ?: return null
        if (year < 1900 || month !in 1..12 || day !in 1..31) return null

        val today = Calendar.getInstance()
        var age = today.get(Calendar.YEAR) - year
        val currentMonth = today.get(Calendar.MONTH) + 1
        val currentDay = today.get(Calendar.DAY_OF_MONTH)
        if (currentMonth < month || (currentMonth == month && currentDay < day)) {
            age--
        }
        return age.coerceAtLeast(0)
    }
}
