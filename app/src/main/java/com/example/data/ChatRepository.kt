package com.example.data

import com.example.data.local.ConversationEntity
import com.example.data.local.JoudDao
import com.example.data.local.MessageEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ChatRepository(private val dao: JoudDao) {
    val conversations: Flow<List<ConversationSummary>> = dao.observeConversations().map { list ->
        list.map { it.toSummary() }
    }

    fun observeMessages(conversationId: Long): Flow<List<ChatMessage>> {
        return dao.observeMessages(conversationId).map { list ->
            list.map { it.toDomain() }
        }
    }

    suspend fun getMessagesSnapshot(conversationId: Long): List<ChatMessage> {
        return dao.getMessagesSnapshot(conversationId).map { it.toDomain() }
    }

    suspend fun createConversation(firstUserPrompt: String, mode: AiMode): Long {
        val now = System.currentTimeMillis()
        val title = buildConversationTitle(firstUserPrompt)
        return dao.insertConversation(
            ConversationEntity(
                title = title,
                createdAt = now,
                updatedAt = now,
                isPinned = false,
                lastMode = mode.key
            )
        )
    }

    suspend fun addMessage(
        conversationId: Long,
        role: MessageRole,
        content: String,
        mode: AiMode,
        isError: Boolean = false,
        errorDetail: String? = null,
        modelTag: String? = null
    ): Long {
        val now = System.currentTimeMillis()
        val id = dao.insertMessage(
            MessageEntity(
                conversationId = conversationId,
                role = role.key,
                content = content,
                timestamp = now,
                modeUsed = mode.key,
                isError = isError,
                errorDetail = errorDetail,
                modelTag = modelTag
            )
        )
        dao.touchConversation(conversationId, now, mode.key)
        return id
    }

    suspend fun updateMessage(
        messageId: Long,
        content: String,
        isError: Boolean,
        errorDetail: String?,
        modelTag: String?
    ) {
        dao.updateMessage(
            messageId = messageId,
            content = content,
            isError = isError,
            errorDetail = errorDetail,
            modelTag = modelTag
        )
    }

    suspend fun deleteMessage(messageId: Long) {
        dao.deleteMessage(messageId)
    }

    suspend fun renameConversation(conversationId: Long, newTitle: String) {
        val trimmed = newTitle.trim().take(60)
        if (trimmed.isNotEmpty()) {
            dao.renameConversation(conversationId, trimmed, System.currentTimeMillis())
        }
    }

    suspend fun togglePin(conversationId: Long, pinned: Boolean) {
        dao.setConversationPinned(conversationId, pinned)
    }

    suspend fun deleteConversation(conversationId: Long) {
        dao.deleteConversation(conversationId)
    }

    suspend fun deleteAllConversations() {
        dao.deleteAllConversations()
    }

    private fun buildConversationTitle(prompt: String): String {
        val singleLine = prompt.replace("\n", " ").trim()
        return if (singleLine.length <= 36) singleLine else singleLine.take(35).trimEnd() + "…"
    }

    private fun ConversationEntity.toSummary() = ConversationSummary(
        id = id,
        title = title,
        updatedAt = updatedAt,
        isPinned = isPinned,
        lastMode = AiMode.fromKey(lastMode)
    )

    private fun MessageEntity.toDomain() = ChatMessage(
        id = id,
        conversationId = conversationId,
        role = MessageRole.fromKey(role),
        content = content,
        timestamp = timestamp,
        modeUsed = AiMode.fromKey(modeUsed),
        isError = isError,
        errorDetail = errorDetail,
        modelTag = modelTag
    )
}
