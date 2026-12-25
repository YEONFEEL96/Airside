package dev.badalab.airside

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.spec.ECGenParameterSpec
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.CipherOutputStream
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object Crypto {
    private const val PBKDF2_ITERATIONS = 120_000
    private const val KEY_BITS = 256
    private const val KEY_BYTES = 32
    private const val SALT_BYTES = 16
    private const val IV_LEN = 12
    private const val TAG_BITS = 128
    private const val EC_CURVE = "secp256r1"
    private val HANDSHAKE_INFO = "airside-ecdh-handshake-v2".toByteArray(Charsets.UTF_8)

    private val secureRandom = SecureRandom()

    fun generateRoomKey(): SecretKeySpec {
        val bytes = ByteArray(KEY_BYTES)
        secureRandom.nextBytes(bytes)
        return SecretKeySpec(bytes, "AES")
    }

    fun generateSalt(): String {
        val bytes = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(bytes)
        return Base64.getEncoder().encodeToString(bytes)
    }

    fun encodeKey(key: SecretKeySpec): String =
        Base64.getEncoder().encodeToString(key.encoded)

    fun decodeKey(encoded: String): SecretKeySpec? = runCatching {
        val bytes = Base64.getDecoder().decode(encoded)
        if (bytes.size != KEY_BYTES) return null
        SecretKeySpec(bytes, "AES")
    }.getOrNull()

    /**
     * Derives a 256-bit password join key using PBKDF2-HMAC-SHA256 with a per-room random salt.
     */
    fun deriveJoinKey(roomName: String, password: String, roomId: String, roomSalt: String): SecretKeySpec {
        val saltInput = if (roomSalt.isNotEmpty()) {
            "airside:$roomId:$roomSalt"
        } else {
            "airside:$roomName"
        }
        val spec = PBEKeySpec(
            password.toCharArray(),
            saltInput.toByteArray(Charsets.UTF_8),
            PBKDF2_ITERATIONS,
            KEY_BITS,
        )
        val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(spec)
            .encoded
        return SecretKeySpec(bytes, "AES")
    }

    /**
     * Generates an ephemeral P-256 ECDH key pair for a single peer handshake (forward secrecy).
     */
    fun generateEphemeralKeyPair(): KeyPair {
        val kpg = KeyPairGenerator.getInstance("EC")
        kpg.initialize(ECGenParameterSpec(EC_CURVE), secureRandom)
        return kpg.generateKeyPair()
    }

    fun encodePublicKey(keyPair: KeyPair): String =
        Base64.getEncoder().encodeToString(keyPair.public.encoded)

    /**
     * Performs ECDH key agreement and derives a 256-bit AES-GCM handshake key via HKDF-SHA256.
     * When [joinKey] is non-null (password-protected room), both the ephemeral ECDH secret and
     * the password-derived [joinKey] are bound into the HKDF input keying material.
     */
    fun deriveHandshakeKey(
        myPrivateKey: PrivateKey,
        peerPublicKeyBase64: String,
        joinKey: SecretKeySpec?,
        roomSalt: String,
    ): SecretKeySpec? = runCatching {
        val peerPubBytes = Base64.getDecoder().decode(peerPublicKeyBase64)
        val peerPub = KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(peerPubBytes))
        val ka = KeyAgreement.getInstance("ECDH")
        ka.init(myPrivateKey)
        ka.doPhase(peerPub, true)
        val sharedSecret = ka.generateSecret()

        val ikm = if (joinKey != null) {
            sharedSecret + joinKey.encoded
        } else {
            sharedSecret
        }
        val saltBytes = if (roomSalt.isNotEmpty()) {
            roomSalt.toByteArray(Charsets.UTF_8)
        } else {
            ByteArray(KEY_BYTES)
        }
        val derived = hkdfSha256(ikm, saltBytes, HANDSHAKE_INFO, KEY_BYTES)
        SecretKeySpec(derived, "AES")
    }.getOrNull()

    /**
     * Computes a human-verifiable 8-hex-character fingerprint (e.g. `4B9E-2F1A`) of the room key.
     */
    fun fingerprint(key: SecretKeySpec): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(key.encoded)
        val hex = digest.take(4).joinToString("") { "%02X".format(it) }
        return "${hex.substring(0, 4)}-${hex.substring(4, 8)}"
    }

    fun encrypt(key: SecretKeySpec, plain: ByteArray): ByteArray {
        val iv = ByteArray(IV_LEN)
        secureRandom.nextBytes(iv)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        return iv + cipher.doFinal(plain)
    }

    fun decrypt(key: SecretKeySpec, blob: ByteArray): ByteArray? = runCatching {
        if (blob.size <= IV_LEN) return null
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, blob, 0, IV_LEN))
        cipher.doFinal(blob, IV_LEN, blob.size - IV_LEN)
    }.getOrNull()

    fun encryptFile(key: SecretKeySpec, input: File, output: File) {
        val iv = ByteArray(IV_LEN)
        secureRandom.nextBytes(iv)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        FileOutputStream(output).use { out ->
            out.write(iv)
            CipherOutputStream(out, cipher).use { cos ->
                FileInputStream(input).use { it.copyTo(cos) }
            }
        }
    }

    fun decryptFile(key: SecretKeySpec, input: File, output: File): Boolean = runCatching {
        FileInputStream(input).use { fis ->
            val iv = ByteArray(IV_LEN)
            if (fis.read(iv) != IV_LEN) return false
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
            FileOutputStream(output).use { fos ->
                val buf = ByteArray(8192)
                while (true) {
                    val read = fis.read(buf)
                    if (read <= 0) break
                    val chunk = cipher.update(buf, 0, read)
                    if (chunk != null && chunk.isNotEmpty()) {
                        fos.write(chunk)
                    }
                }
                val finalChunk = cipher.doFinal()
                if (finalChunk != null && finalChunk.isNotEmpty()) {
                    fos.write(finalChunk)
                }
            }
        }
        true
    }.getOrElse {
        output.delete()
        false
    }

    private fun hkdfSha256(ikm: ByteArray, salt: ByteArray, info: ByteArray, length: Int): ByteArray {
        val prk = hmacSha256(if (salt.isEmpty()) ByteArray(KEY_BYTES) else salt, ikm)
        val result = ByteArray(length)
        var t = ByteArray(0)
        var offset = 0
        var counter = 1
        while (offset < length) {
            val input = t + info + byteArrayOf(counter.toByte())
            t = hmacSha256(prk, input)
            val copyLen = minOf(t.size, length - offset)
            System.arraycopy(t, 0, result, offset, copyLen)
            offset += copyLen
            counter++
        }
        return result
    }

    private fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(data)
    }
}
