package com.unera.social

import com.unera.social.model.ChatMessage
import com.unera.social.ui.components.ChatMessageUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatImprovementsTest {

    @Test
    fun missedCallMessage_hiddenForCallerAndShownForCallee() {
        val callerMissed = ChatMessage(
            id = "101",
            senderId = 10L,
            recipientId = 20L,
            text = "Missed voice call",
            timestamp = "Just now",
            isMine = true,
            isCallMessage = true,
            callType = "voice",
            isMissedCall = true
        )
        val calleeMissed = callerMissed.copy(isMine = false)
        val completedCall = callerMissed.copy(isMissedCall = false, text = "Voice call")

        assertFalse("Caller must not see outgoing missed call", ChatMessageUtils.shouldDisplayChatMessage(callerMissed))
        assertTrue("Callee must see missed call", ChatMessageUtils.shouldDisplayChatMessage(calleeMissed))
        assertTrue("Completed call remains visible", ChatMessageUtils.shouldDisplayChatMessage(completedCall))
    }

    @Test
    fun sanitizeCallMessageText_removesRawEmojis() {
        assertEquals("Missed video call", ChatMessageUtils.sanitizeCallMessageText("🎥 Missed video call"))
        assertEquals("Missed voice call", ChatMessageUtils.sanitizeCallMessageText("📞 Missed voice call"))
        assertEquals("Voice call", ChatMessageUtils.sanitizeCallMessageText("📞 Voice call"))
        assertTrue(ChatMessageUtils.isCallPreviewText("🎥 Missed video call"))
        assertTrue(ChatMessageUtils.isMissedCallPreviewText("Missed voice call"))
        assertFalse(ChatMessageUtils.isMissedCallPreviewText("Voice call"))
    }

    @Test
    fun extractStandaloneReactions_handlesSingleMultiAndMixedText() {
        val loveFull = ChatMessageUtils.extractStandaloneReactions("❤️")
        assertEquals(1, loveFull.size)
        assertEquals("love", loveFull.first().type)

        val loveNoSelector = ChatMessageUtils.extractStandaloneReactions("❤")
        assertEquals(1, loveNoSelector.size)
        assertEquals("love", loveNoSelector.first().type)

        val multi = ChatMessageUtils.extractStandaloneReactions("👍 ❤️ 🥰")
        assertEquals(listOf("like", "love", "care"), multi.map { it.type })

        assertTrue("More than 3 emojis should use regular bubble", ChatMessageUtils.extractStandaloneReactions("👍👍👍👍").isEmpty())
        assertTrue("Mixed text + emoji should use regular bubble", ChatMessageUtils.extractStandaloneReactions("👍 nice!").isEmpty())
        assertTrue("Empty text should return empty", ChatMessageUtils.extractStandaloneReactions("   ").isEmpty())
    }

    @Test
    fun isStandaloneStandardEmojiText_detectsPureEmojiVsText() {
        assertTrue(ChatMessageUtils.isStandaloneStandardEmojiText("🎉"))
        assertTrue(ChatMessageUtils.isStandaloneStandardEmojiText("🎂🎉"))
        assertFalse(ChatMessageUtils.isStandaloneStandardEmojiText("Happy birthday 🎉"))
        assertFalse(ChatMessageUtils.isStandaloneStandardEmojiText("Hello"))
    }
}
