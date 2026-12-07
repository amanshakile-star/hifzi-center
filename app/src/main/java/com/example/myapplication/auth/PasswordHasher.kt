package com.example.myapplication.auth

import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

object PasswordHasher {

    private const val ITERATIONS = 10000
    private const val KEY_LENGTH = 256

    fun generateSalt(): String {
        val random = SecureRandom()
        val saltBytes = ByteArray(16)
        random.nextBytes(saltBytes)
        return bytesToBase64(saltBytes)
    }

    fun hashPassword(password: String, saltBase64: String): String {
        val saltBytes = base64ToBytes(saltBase64)
        val spec = PBEKeySpec(password.toCharArray(), saltBytes, ITERATIONS, KEY_LENGTH)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val hash = factory.generateSecret(spec).encoded
        return bytesToBase64(hash)
    }

    fun verifyPassword(password: String, saltBase64: String, expectedHashBase64: String): Boolean {
        val hash = hashPassword(password, saltBase64)
        return hash == expectedHashBase64
    }

    @OptIn(ExperimentalEncodingApi::class)
    private fun bytesToBase64(bytes: ByteArray): String {
        return Base64.encode(bytes)
    }

    @OptIn(ExperimentalEncodingApi::class)
    private fun base64ToBytes(base64: String): ByteArray {
        return Base64.decode(base64)
    }
}
