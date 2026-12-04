package com.example.info3245groupproject.backend

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Turns passwords into salted PBKDF2 hashes, so the real password is never stored.
 * Every password gets its own random salt, which means two people with the same password get different hashes.
 */
class PasswordHasher(
    private val iterations: Int = DEFAULT_ITERATIONS,
    private val random: SecureRandom = SecureRandom(),
) {
    data class Hashed(val hash: String, val salt: String)

    fun hash(password: String): Hashed {
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        return Hashed(hash = encode(derive(password, salt)), salt = encode(salt))
    }

    /** Checks a typed password against a stored salt and hash, in constant time. */
    fun matches(password: String, salt: String, expectedHash: String): Boolean {
        val computed = derive(password, decode(salt))
        return MessageDigest.isEqual(computed, decode(expectedHash))
    }

    private fun derive(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun encode(bytes: ByteArray): String = Base64.getEncoder().encodeToString(bytes)
    private fun decode(text: String): ByteArray = Base64.getDecoder().decode(text)

    companion object {
        /** Needs API 26+ on Android. */
        private const val ALGORITHM = "PBKDF2WithHmacSHA256"
        const val DEFAULT_ITERATIONS = 120_000
        private const val SALT_BYTES = 16
        private const val KEY_BITS = 256
    }
}

/** Registration and login. Passwords are only ever stored as salted hashes. */
class AuthService(
    private val users: UserRepository,
    private val hasher: PasswordHasher,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {

    suspend fun register(username: String, password: String): User = withContext(dispatcher) {
        val name = username.trim()
        if (!USERNAME_PATTERN.matches(name)) {
            throw ValidationException("Usernames are 3 to 30 characters: letters, numbers, dot, dash or underscore.")
        }
        if (password.length < MIN_PASSWORD_LENGTH) {
            throw ValidationException("Passwords need at least $MIN_PASSWORD_LENGTH characters.")
        }
        val hashed = hasher.hash(password)
        val record = users.add(name, hashed.hash, hashed.salt)
        User(record.id, record.username)
    }

    suspend fun login(username: String, password: String): User = withContext(dispatcher) {
        val record = users.findByUsername(username.trim())
        // Unknown users still pay for one hash check, so response time doesn't reveal which usernames exist.
        val passwordOk = if (record != null) {
            hasher.matches(password, record.salt, record.passwordHash)
        } else {
            hasher.matches(password, DUMMY_SALT, DUMMY_HASH)
            false
        }
        if (record == null || !passwordOk) throw AuthException("Wrong username or password.")
        User(record.id, record.username)
    }

    private companion object {
        val USERNAME_PATTERN = Regex("[A-Za-z0-9._-]{3,30}")
        const val MIN_PASSWORD_LENGTH = 8
        const val DUMMY_SALT = "AAAAAAAAAAAAAAAAAAAAAA=="
        const val DUMMY_HASH = "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA="
    }
}
