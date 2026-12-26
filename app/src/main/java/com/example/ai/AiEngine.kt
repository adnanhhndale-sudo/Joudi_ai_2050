package com.example.ai

import com.example.data.ChatMessage
import kotlinx.coroutines.flow.Flow

sealed interface AiStreamEvent {
    data class Delta(val accumulatedText: String, val modelTag: String) : AiStreamEvent
    data class Completed(val fullText: String, val modelTag: String) : AiStreamEvent
    data class Failure(
        val userMessageAr: String,
        val technicalDetail: String? = null,
        val isNetworkIssue: Boolean = false
    ) : AiStreamEvent
}

interface AiEngine {
    fun generateReply(
        prompt: String,
        history: List<ChatMessage>
    ): Flow<AiStreamEvent>
}
