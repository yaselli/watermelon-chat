package me.rerere.rikkahub.data.model

import me.rerere.ai.ui.UIMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class MessageQuoteTest {
    @Test
    fun quoteOnlyAppearsInRequestForItsOwnTurn() {
        val reply = UIMessage.user("是这句").copy(localMetadata = quoteMetadata("沈渡：几点见？"))
        val next = UIMessage.user("我们聊点别的")
        assertEquals(reply.parts.size + 1, reply.withQuoteForRequest(reply.id).parts.size)
        assertSame(reply, reply.withQuoteForRequest(next.id))
        assertSame(reply, reply.withQuoteForRequest(null))
        assertEquals("沈渡：几点见？", reply.quotePreview())
    }
}
