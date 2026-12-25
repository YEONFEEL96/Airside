package dev.badalab.airside.ui

import dev.badalab.airside.ChatMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SenderVisualsTest {

    @Test
    fun encodeAndParseAvatarRoundTrip() {
        val encoded = SenderVisuals.encodeAvatar("rabbit", 3)
        assertEquals("rabbit:3", encoded)
        assertEquals(AvatarSpec("rabbit", 3), SenderVisuals.parseAvatar(encoded))
        assertEquals(16, SenderVisuals.IconOptions.size)
        for (opt in SenderVisuals.IconOptions) {
            val code = SenderVisuals.encodeAvatar(opt.id, 2)
            assertEquals(AvatarSpec(opt.id, 2), SenderVisuals.parseAvatar(code))
        }
    }

    @Test
    fun invalidAvatarFallsBackSafely() {
        assertNull(SenderVisuals.parseAvatar(null))
        assertNull(SenderVisuals.parseAvatar(""))
        assertNull(SenderVisuals.parseAvatar("unknown:2"))
        assertNull(SenderVisuals.parseAvatar("plane:99"))
        assertEquals("${SenderVisuals.DEFAULT_ICON_ID}:0", SenderVisuals.encodeAvatar("invalid_icon", -5))
        assertEquals("turtle:7", SenderVisuals.encodeAvatar("turtle", 99))
    }

    @Test
    fun resolveColorIndexPrefersExplicitAvatarOverNickHash() {
        assertEquals(4, SenderVisuals.resolveColorIndex("민수", "coffee:4"))
        assertEquals(SenderVisuals.colorIndexFor("민수"), SenderVisuals.resolveColorIndex("민수", null))
    }

    @Test
    fun colorIndexIsDeterministicAndWithinPaletteRange() {
        val idx1 = SenderVisuals.colorIndexFor("민수")
        val idx2 = SenderVisuals.colorIndexFor("민수")
        assertEquals(idx1, idx2)
        assertTrue(idx1 in 0..7)
        assertEquals(0, SenderVisuals.colorIndexFor(""))
    }

    @Test
    fun initialExtractsFirstCharSafely() {
        assertEquals("민", SenderVisuals.initialFor("민수"))
        assertEquals("A", SenderVisuals.initialFor("  alice "))
        assertEquals("?", SenderVisuals.initialFor("   "))
    }

    @Test
    fun consecutiveMessagesFromSameSenderWithinWindowHideHeader() {
        val m1 = ChatMessage("1", "민수", "안녕", 1_000L, isMine = false)
        val m2 = ChatMessage("2", "민수", "잘 지내?", 30_000L, isMine = false)
        assertTrue(SenderVisuals.shouldShowSenderHeader(null, m1))
        assertFalse(SenderVisuals.shouldShowSenderHeader(m1, m2))
        assertFalse(SenderVisuals.needsSenderChangeSpacing(m1, m2))
    }

    @Test
    fun differentSenderOrTimeGapShowsHeaderAndAddsSpacing() {
        val m1 = ChatMessage("1", "민수", "안녕", 1_000L, isMine = false)
        val m2 = ChatMessage("2", "지윤", "안녕!", 5_000L, isMine = false)
        val m3 = ChatMessage("3", "지윤", "1분 지남", 100_000L, isMine = false)
        assertTrue(SenderVisuals.shouldShowSenderHeader(m1, m2))
        assertTrue(SenderVisuals.needsSenderChangeSpacing(m1, m2))
        assertTrue(SenderVisuals.shouldShowSenderHeader(m2, m3))
        assertFalse(SenderVisuals.needsSenderChangeSpacing(m2, m3))
    }

    @Test
    fun systemMessageResetsHeaderGrouping() {
        val m1 = ChatMessage("1", "민수", "안녕", 1_000L, isMine = false)
        val sys = ChatMessage("s", "", "지윤 님이 들어왔어요", 2_000L, isMine = false, isSystem = true)
        val m2 = ChatMessage("2", "민수", "어서와", 3_000L, isMine = false)
        assertFalse(SenderVisuals.shouldShowSenderHeader(m1, sys))
        assertTrue(SenderVisuals.shouldShowSenderHeader(sys, m2))
    }
}
