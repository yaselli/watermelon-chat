package me.rerere.rikkahub.data.model

import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import kotlin.uuid.Uuid

private const val QUOTE_KEY = "replyQuote"

internal fun quoteMetadata(text: String) = buildJsonObject { put(QUOTE_KEY, JsonPrimitive(text)) }

internal fun UIMessage.quotePreview(): String? =
    (localMetadata?.get(QUOTE_KEY) as? JsonPrimitive)?.content

internal fun UIMessage.withQuoteForRequest(target: Uuid?): UIMessage {
    if (id != target) return this
    val quote = quotePreview() ?: return this
    return copy(parts = listOf(UIMessagePart.Text("引用消息：\n$quote")) + parts)
}
