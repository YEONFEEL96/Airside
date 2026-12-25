package dev.badalab.airside.ui

data class ActiveMention(
    val startIndex: Int,
    val endIndex: Int,
    val query: String,
)

data class MentionSpan(
    val start: Int,
    val end: Int,
    val nickname: String,
)

object MentionHelper {
    private val BOUNDARY_PUNCT = setOf(
        '.', ',', '!', '?', '~', ':', ';', ')', ']', '}', '"', '\'', '>', '/',
    )

    private val KOREAN_PARTICLES = listOf(
        "한테서", "에게서", "으로부터", "로부터",
        "한테", "에게", "에서", "부터", "까지", "이랑", "하고", "보다", "처럼", "만큼", "마저", "조차",
        "은", "는", "이", "가", "을", "를", "아", "야", "님", "씨", "도", "만", "로", "의", "와", "과", "랑", "께", "요",
    )

    private val FALLBACK_MENTION_REGEX = Regex("(?<=^|[\\s(\\[{\"'])@([^\\s@.,!?~:;)\\]}\"']{1,24})")

    /**
     * Detects an in-progress `@query` token directly preceding [cursorIndex].
     * Returns null if there is no active `@` token (e.g. email address `a@b` or space after `@`).
     */
    fun extractActiveMention(text: String, cursorIndex: Int): ActiveMention? {
        val safeCursor = cursorIndex.coerceIn(0, text.length)
        var i = safeCursor - 1
        while (i >= 0) {
            val ch = text[i]
            if (ch == '@') {
                val validBoundary = i == 0 || text[i - 1].isWhitespace() || text[i - 1] in setOf('(', '[', '{', '"', '\'')
                if (!validBoundary) return null
                val query = text.substring(i + 1, safeCursor)
                return ActiveMention(startIndex = i, endIndex = safeCursor, query = query)
            }
            if (ch.isWhitespace() || ch == '\n') return null
            i--
        }
        return null
    }

    /**
     * Filters room participants (excluding self) by the active mention query.
     * Prefix matches are ordered ahead of substring matches.
     */
    fun filterCandidates(
        participants: List<String>,
        myNickname: String,
        query: String,
    ): List<String> {
        val trimmedMe = myNickname.trim()
        val unique = participants
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.equals(trimmedMe, ignoreCase = true) }
            .distinct()

        val q = query.trim()
        if (q.isEmpty()) return unique

        val prefixMatches = unique.filter { it.startsWith(q, ignoreCase = true) }
        val containsMatches = unique.filter {
            !it.startsWith(q, ignoreCase = true) && it.contains(q, ignoreCase = true)
        }
        return prefixMatches + containsMatches
    }

    /**
     * Replaces the active `@query` span with `@selectedNickname ` and returns the updated text
     * alongside the new cursor position right after the inserted space.
     */
    fun applyMention(
        text: String,
        active: ActiveMention,
        selectedNickname: String,
    ): Pair<String, Int> {
        val safeStart = active.startIndex.coerceIn(0, text.length)
        val safeEnd = active.endIndex.coerceIn(safeStart, text.length)
        val inserted = "@$selectedNickname "
        val before = text.substring(0, safeStart)
        val after = text.substring(safeEnd)
        val cleanedAfter = if (after.startsWith(" ")) after.substring(1) else after
        val result = before + inserted + cleanedAfter
        return result to (before.length + inserted.length)
    }

    /**
     * Returns true if [body] explicitly mentions [myNickname] via `@myNickname`.
     * Handles whitespace, punctuation, and common Korean particles (e.g. `@민수야`, `@민수님`, `@민수한테`),
     * while avoiding false positives where [myNickname] is merely a prefix of another name (`@민` vs `@민수`).
     */
    fun mentionsMe(body: String, myNickname: String): Boolean {
        val target = myNickname.trim()
        if (target.isEmpty() || !body.contains('@')) return false

        var searchFrom = 0
        while (searchFrom < body.length) {
            val at = body.indexOf('@', searchFrom)
            if (at < 0) break
            searchFrom = at + 1

            val validStart = at == 0 || body[at - 1].isWhitespace() || body[at - 1] in setOf('(', '[', '{', '"', '\'')
            if (!validStart) continue

            val nickStart = at + 1
            val nickEnd = nickStart + target.length
            if (nickEnd > body.length) continue
            if (!body.regionMatches(nickStart, target, 0, target.length, ignoreCase = true)) continue

            if (isValidMentionEnd(body, nickEnd)) {
                return true
            }
        }
        return false
    }

    /**
     * Finds all `@nickname` highlight spans in [body].
     * Prioritizes matching [knownNicknames] (longest-first, supporting names with spaces or Korean particles),
     * and falls back to generic `@word` detection for nicknames not currently in the room.
     */
    fun findMentionRanges(
        body: String,
        knownNicknames: Collection<String> = emptyList(),
    ): List<MentionSpan> {
        if (!body.contains('@')) return emptyList()

        val sortedKnown = knownNicknames
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sortedByDescending { it.length }

        val spans = mutableListOf<MentionSpan>()
        var i = 0
        while (i < body.length) {
            if (body[i] != '@') {
                i++
                continue
            }
            val validStart = i == 0 || body[i - 1].isWhitespace() || body[i - 1] in setOf('(', '[', '{', '"', '\'')
            if (!validStart) {
                i++
                continue
            }

            var matchedKnown: MentionSpan? = null
            for (nick in sortedKnown) {
                val end = i + 1 + nick.length
                if (end <= body.length &&
                    body.regionMatches(i + 1, nick, 0, nick.length, ignoreCase = true) &&
                    isValidMentionEnd(body, end)
                ) {
                    matchedKnown = MentionSpan(start = i, end = end, nickname = body.substring(i + 1, end))
                    break
                }
            }

            if (matchedKnown != null) {
                spans.add(matchedKnown)
                i = matchedKnown.end
                continue
            }

            val fallback = FALLBACK_MENTION_REGEX.matchAt(body, i)
            if (fallback != null) {
                spans.add(
                    MentionSpan(
                        start = fallback.range.first,
                        end = fallback.range.last + 1,
                        nickname = fallback.groupValues[1],
                    ),
                )
                i = fallback.range.last + 1
                continue
            }
            i++
        }
        return spans
    }

    private fun isValidMentionEnd(body: String, endIndex: Int): Boolean {
        if (endIndex >= body.length) return true
        val next = body[endIndex]
        if (next.isWhitespace() || next in BOUNDARY_PUNCT) return true

        val rest = body.substring(endIndex)
        for (particle in KOREAN_PARTICLES) {
            if (rest.startsWith(particle)) {
                val afterParticle = endIndex + particle.length
                if (afterParticle >= body.length) return true
                val ch = body[afterParticle]
                if (ch.isWhitespace() || ch in BOUNDARY_PUNCT) return true
            }
        }
        return false
    }
}
