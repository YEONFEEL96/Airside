package dev.badalab.airside

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CryptoTest {
    @Test
    fun roomKey_roundTripAndUniqueGeneration() {
        val k1 = Crypto.generateRoomKey()
        val k2 = Crypto.generateRoomKey()
        assertFalse(k1.encoded.contentEquals(k2.encoded))

        val encoded = Crypto.encodeKey(k1)
        val decoded = Crypto.decodeKey(encoded)
        assertNotNull(decoded)
        assertArrayEquals(k1.encoded, decoded!!.encoded)
    }

    @Test
    fun aesGcm_encryptDecryptAndTamperDetection() {
        val key = Crypto.generateRoomKey()
        val plain = "비행 중에도, 우리의 대화는 계속되어야 하니까.".toByteArray(Charsets.UTF_8)
        val c1 = Crypto.encrypt(key, plain)
        val c2 = Crypto.encrypt(key, plain)

        // Fresh random IV per encryption
        assertFalse(c1.contentEquals(c2))
        assertArrayEquals(plain, Crypto.decrypt(key, c1))
        assertArrayEquals(plain, Crypto.decrypt(key, c2))

        // Flip 1 bit in ciphertext -> GCM tag verification must fail
        val tampered = c1.copyOf()
        tampered[tampered.lastIndex] = (tampered[tampered.lastIndex].toInt() xor 0x01).toByte()
        assertNull(Crypto.decrypt(key, tampered))
    }

    @Test
    fun ecdhHandshake_publicRoomDerivesIdenticalKey() {
        val alice = Crypto.generateEphemeralKeyPair()
        val bob = Crypto.generateEphemeralKeyPair()
        val salt = Crypto.generateSalt()

        val aliceKey = Crypto.deriveHandshakeKey(alice.private, Crypto.encodePublicKey(bob), joinKey = null, roomSalt = salt)
        val bobKey = Crypto.deriveHandshakeKey(bob.private, Crypto.encodePublicKey(alice), joinKey = null, roomSalt = salt)

        assertNotNull(aliceKey)
        assertNotNull(bobKey)
        assertArrayEquals(aliceKey!!.encoded, bobKey!!.encoded)

        val roomKey = Crypto.generateRoomKey()
        val wrapped = Crypto.encrypt(aliceKey, Crypto.encodeKey(roomKey).toByteArray(Charsets.UTF_8))
        val unwrapped = Crypto.decrypt(bobKey, wrapped)
        assertNotNull(unwrapped)
        assertEquals(Crypto.encodeKey(roomKey), String(unwrapped!!, Charsets.UTF_8))
    }

    @Test
    fun ecdhHandshake_privateRoomRejectsWrongPassword() {
        val host = Crypto.generateEphemeralKeyPair()
        val guest = Crypto.generateEphemeralKeyPair()
        val salt = Crypto.generateSalt()
        val roomId = "room-123"

        val hostJoin = Crypto.deriveJoinKey("KE703", "secret1234", roomId, salt)
        val guestRightJoin = Crypto.deriveJoinKey("KE703", "secret1234", roomId, salt)
        val guestWrongJoin = Crypto.deriveJoinKey("KE703", "wrongpass", roomId, salt)

        val hostHs = Crypto.deriveHandshakeKey(host.private, Crypto.encodePublicKey(guest), hostJoin, salt)!!
        val guestRightHs = Crypto.deriveHandshakeKey(guest.private, Crypto.encodePublicKey(host), guestRightJoin, salt)!!
        val guestWrongHs = Crypto.deriveHandshakeKey(guest.private, Crypto.encodePublicKey(host), guestWrongJoin, salt)!!

        assertArrayEquals(hostHs.encoded, guestRightHs.encoded)
        assertFalse(hostHs.encoded.contentEquals(guestWrongHs.encoded))

        val authPayload = """{"type":"AUTH","since":0}""".toByteArray(Charsets.UTF_8)
        val badAuth = Crypto.encrypt(guestWrongHs, authPayload)
        assertNull(Crypto.decrypt(hostHs, badAuth))
    }

    @Test
    fun deriveJoinKey_randomSaltProducesDistinctKeysForSamePassword() {
        val s1 = Crypto.generateSalt()
        val s2 = Crypto.generateSalt()
        val k1 = Crypto.deriveJoinKey("KE703", "samepw", "rid-1", s1)
        val k2 = Crypto.deriveJoinKey("KE703", "samepw", "rid-1", s2)
        assertFalse(k1.encoded.contentEquals(k2.encoded))
    }

    @Test
    fun fileEncryptDecrypt_roundTripAndTamperRejection() {
        val dir = Files.createTempDirectory("airside-crypto-test").toFile()
        try {
            val plainFile = File(dir, "plain.bin").apply { writeBytes(ByteArray(4096) { (it * 31).toByte() }) }
            val encFile = File(dir, "enc.bin")
            val decFile = File(dir, "dec.bin")
            val key = Crypto.generateRoomKey()

            Crypto.encryptFile(key, plainFile, encFile)
            assertTrue(Crypto.decryptFile(key, encFile, decFile))
            assertArrayEquals(plainFile.readBytes(), decFile.readBytes())

            // Corrupt encrypted file
            val bad = encFile.readBytes()
            bad[bad.size / 2] = (bad[bad.size / 2].toInt() xor 0xFF).toByte()
            encFile.writeBytes(bad)
            assertFalse(Crypto.decryptFile(key, encFile, decFile))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun fingerprint_isDeterministicEightHexFormatted() {
        val k1 = Crypto.generateRoomKey()
        val k2 = Crypto.generateRoomKey()
        val fp1 = Crypto.fingerprint(k1)
        assertEquals(fp1, Crypto.fingerprint(k1))
        assertTrue(fp1.matches(Regex("^[0-9A-F]{4}-[0-9A-F]{4}$")))
        assertNotEquals(fp1, Crypto.fingerprint(k2))
    }

    @Test
    fun advertisePayload_staysStrictlyWithinNearbyByteLimit() {
        val normal = AdvertisePayload.encode(
            roomName = "KE703 도쿄행 ✈️",
            hostNick = "연수",
            hasPassword = true,
            roomId = "550e8400-e29b-41d4-a716-446655440000",
            hostEpoch = 1,
        )
        assertTrue(
            "Normal advertiseInfo exceeded 124 bytes: ${normal.toByteArray(Charsets.UTF_8).size}",
            normal.toByteArray(Charsets.UTF_8).size <= AdvertisePayload.MAX_UTF8_BYTES,
        )

        val huge = AdvertisePayload.encode(
            roomName = "아주아주긴한국어비행기게이트이름테스트용문자열입니다✈️",
            hostNick = "아주긴닉네임사용자이름입니다",
            hasPassword = false,
            roomId = "550e8400-e29b-41d4-a716-446655440000",
            hostEpoch = 12,
        )
        assertTrue(
            "Huge advertiseInfo exceeded 124 bytes: ${huge.toByteArray(Charsets.UTF_8).size}",
            huge.toByteArray(Charsets.UTF_8).size <= AdvertisePayload.MAX_UTF8_BYTES,
        )
    }
}
