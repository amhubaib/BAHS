package com.example.core

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * PBKDF2-HMAC-SHA256 password hasher for Teacher & Office Staff accounts.
 * Plaintext passwords are never stored in Firestore or local preferences.
 */
object PasswordHasher {
  private const val ITERATIONS = 120_000
  private const val KEY_LENGTH_BITS = 256
  private const val SALT_BYTES = 16

  data class HashedPassword(val saltBase64: String, val hashBase64: String)

  fun hashNew(password: String): HashedPassword {
    val salt = ByteArray(SALT_BYTES)
    SecureRandom().nextBytes(salt)
    val hash = derive(password, salt)
    return HashedPassword(
      saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP),
      hashBase64 = Base64.encodeToString(hash, Base64.NO_WRAP),
    )
  }

  fun verify(password: String, saltBase64: String, expectedHashBase64: String): Boolean {
    return runCatching {
      val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
      val expected = Base64.decode(expectedHashBase64, Base64.NO_WRAP)
      val actual = derive(password, salt)
      MessageDigest.isEqual(actual, expected)
    }.getOrDefault(false)
  }

  fun normalizeUsername(raw: String): String =
    raw.trim().lowercase().replace(Regex("[^a-z0-9._-]"), "")

  private fun derive(password: String, salt: ByteArray): ByteArray {
    val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
    return try {
      SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    } finally {
      spec.clearPassword()
    }
  }
}
