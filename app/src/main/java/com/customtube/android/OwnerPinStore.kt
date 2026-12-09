package com.customtube.android

import android.content.SharedPreferences
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Stores a salted PBKDF2 hash, never the owner PIN itself.
 * This is a casual-access gate, not protection against a rooted/compromised device.
 */
object OwnerPinStore {
    private const val SALT_KEY = "owner_pin_salt"
    private const val HASH_KEY = "owner_pin_hash"
    private const val ITERATIONS = 180_000
    private const val KEY_BITS = 256

    fun hasPin(prefs: SharedPreferences): Boolean =
        prefs.contains(SALT_KEY) && prefs.contains(HASH_KEY)

    fun create(prefs: SharedPreferences, pin: String) {
        require(pin.length in 4..12 && pin.all(Char::isDigit))
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = derive(pin, salt)
        prefs.edit()
            .putString(SALT_KEY, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(HASH_KEY, Base64.encodeToString(hash, Base64.NO_WRAP))
            .apply()
    }

    fun verify(prefs: SharedPreferences, pin: String): Boolean {
        val saltEncoded = prefs.getString(SALT_KEY, null) ?: return false
        val hashEncoded = prefs.getString(HASH_KEY, null) ?: return false
        return try {
            val salt = Base64.decode(saltEncoded, Base64.NO_WRAP)
            val expected = Base64.decode(hashEncoded, Base64.NO_WRAP)
            val actual = derive(pin, salt)
            MessageDigest.isEqual(expected, actual)
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    private fun derive(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
