package com.unera.social.ui.components

import com.unera.social.model.ChatMessage

/**
 * Pure helper utilities for chat message visibility, call log sanitization,
 * and standalone 3D animated reaction emoji extraction.
 */
object ChatMessageUtils {

    private val CALL_EMOJI_REGEX = Regex("[📞🎥📹📵❌]+\\s*")

    /**
     * When User A calls User B and User B misses or declines the call,
     * the missed call message is logged with senderId = User A (isMine == true for caller).
     * Only the callee who missed the call (!isMine) should see the missed call message.
     */
    fun shouldDisplayChatMessage(msg: ChatMessage): Boolean {
        return !(msg.isCallMessage && msg.isMissedCall && msg.isMine)
    }

    /**
     * Strips raw call emojis (e.g. 📞, 🎥) from call log strings so UI renders
     * crisp Material vector icons instead of emojis.
     */
    fun sanitizeCallMessageText(raw: String): String {
        return CALL_EMOJI_REGEX.replace(raw.trim(), "").trim()
    }

    fun isCallPreviewText(raw: String): Boolean {
        val cleaned = sanitizeCallMessageText(raw)
        return cleaned.equals("Missed voice call", ignoreCase = true) ||
            cleaned.equals("Missed video call", ignoreCase = true) ||
            cleaned.equals("Voice call", ignoreCase = true) ||
            cleaned.equals("Video call", ignoreCase = true) ||
            cleaned.contains("missed voice call", ignoreCase = true) ||
            cleaned.contains("missed video call", ignoreCase = true)
    }

    fun isMissedCallPreviewText(raw: String): Boolean {
        val cleaned = sanitizeCallMessageText(raw)
        return cleaned.contains("missed", ignoreCase = true) &&
            cleaned.contains("call", ignoreCase = true)
    }

    /**
     * Extracts 1 to 3 standalone 3D reaction emojis from a message when no other text is present.
     * Normalizes Unicode variation selector U+FE0F so both "❤️" and "❤" match cleanly.
     */
    fun extractStandaloneReactions(raw: String): List<FacebookReaction> {
        val normalized = raw
            .replace("\uFE0F", "")
            .replace("\u200D", "")
            .filterNot { it.isWhitespace() }
        if (normalized.isEmpty()) return emptyList()

        val sortedReactions = FACEBOOK_REACTIONS.map { reaction ->
            reaction to reaction.emoji.replace("\uFE0F", "")
        }.sortedByDescending { it.second.length }

        val matched = mutableListOf<FacebookReaction>()
        var idx = 0
        while (idx < normalized.length) {
            val found = sortedReactions.firstOrNull { (_, token) ->
                token.isNotEmpty() && normalized.startsWith(token, startIndex = idx)
            } ?: return emptyList()

            matched.add(found.first)
            if (matched.size > 3) return emptyList()
            idx += found.second.length
        }
        return matched
    }

    /**
     * Checks if a short text message contains only 1-3 standard Unicode emojis/symbols
     * (no letters or digits) so standalone non-reaction emojis can also render enlarged cleanly.
     */
    fun isStandaloneStandardEmojiText(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.length > 16) return false
        var hasSymbolOrEmoji = false
        var i = 0
        while (i < trimmed.length) {
            val cp = trimmed.codePointAt(i)
            val charCount = Character.charCount(cp)
            val type = Character.getType(cp)
            val isEmojiRange = cp in 0x1F000..0x1FAFF ||
                cp in 0x2600..0x27BF ||
                cp in 0x2300..0x23FF ||
                type == Character.OTHER_SYMBOL.toInt()
            val isJoinerOrSelector = cp == 0xFE0F || cp == 0xFE0E || cp == 0x200D ||
                cp in 0x1F3FB..0x1F3FF
            val isSpace = Character.isWhitespace(cp)

            if (isEmojiRange) {
                hasSymbolOrEmoji = true
            } else if (!isJoinerOrSelector && !isSpace) {
                return false
            }
            i += charCount
        }
        return hasSymbolOrEmoji
    }
}
