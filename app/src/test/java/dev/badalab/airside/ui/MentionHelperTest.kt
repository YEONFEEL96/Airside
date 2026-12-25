package dev.badalab.airside.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MentionHelperTest {
    @Test
    fun extractActiveMention_detectsAtStartAndAfterSpace() {
        val m1 = MentionHelper.extractActiveMention("@", 1)
        assertNotNull(m1)
        assertEquals(0, m1!!.startIndex)
        assertEquals("", m1.query)

        val m2 = MentionHelper.extractActiveMention("안녕 @민", 5)
        assertNotNull(m2)
        assertEquals(3, m2!!.startIndex)
        assertEquals(5, m2.endIndex)
        assertEquals("민", m2.query)
    }

    @Test
    fun extractActiveMention_ignoresEmailOrCompletedSpace() {
        assertNull(MentionHelper.extractActiveMention("test@example.com", 16))
        assertNull(MentionHelper.extractActiveMention("@민수 안녕", 6))
    }

    @Test
    fun filterCandidates_excludesSelfAndOrdersPrefixFirst() {
        val list = listOf("연수", "민수", "지윤", "수민", "민수")
        val filtered = MentionHelper.filterCandidates(list, myNickname = "연수", query = "수")
        assertEquals(listOf("수민", "민수"), filtered)

        val all = MentionHelper.filterCandidates(list, myNickname = "연수", query = "")
        assertEquals(listOf("민수", "지윤", "수민"), all)
    }

    @Test
    fun applyMention_replacesTokenAndAddsTrailingSpace() {
        val active = MentionHelper.extractActiveMention("지금 @민", 5)!!
        val (next, cursor) = MentionHelper.applyMention("지금 @민", active, "민수")
        assertEquals("지금 @민수 ", next)
        assertEquals(7, cursor)
    }

    @Test
    fun mentionsMe_matchesExactPunctuationAndKoreanParticles() {
        assertTrue(MentionHelper.mentionsMe("@연수 창가 자리야?", "연수"))
        assertTrue(MentionHelper.mentionsMe("야 @연수!", "연수"))
        assertTrue(MentionHelper.mentionsMe("@연수야 면세점 들렀어?", "연수"))
        assertTrue(MentionHelper.mentionsMe("@연수님 여권 챙겼어요?", "연수"))
        assertTrue(MentionHelper.mentionsMe("사진 @연수한테 보냈어", "연수"))
    }

    @Test
    fun mentionsMe_doesNotFalseMatchPrefixOrEmail() {
        assertFalse(MentionHelper.mentionsMe("@연수진 어디야", "연수"))
        assertFalse(MentionHelper.mentionsMe("contact@연수.com", "연수"))
        assertFalse(MentionHelper.mentionsMe("연수 어디야", "연수"))
    }

    @Test
    fun findMentionRanges_highlightsKnownNamesCleanlyBeforeKoreanParticles() {
        val body = "@민수야 @지윤 이랑 같이 가자"
        val spans = MentionHelper.findMentionRanges(body, listOf("민수", "지윤"))
        assertEquals(2, spans.size)
        assertEquals("@민수", body.substring(spans[0].start, spans[0].end))
        assertEquals("@지윤", body.substring(spans[1].start, spans[1].end))
    }
}
