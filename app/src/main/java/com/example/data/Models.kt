package com.example.data

enum class AiMode(val key: String) {
    ONLINE("online"),
    OFFLINE("offline");

    companion object {
        fun fromKey(key: String?): AiMode = entries.firstOrNull { it.key == key } ?: ONLINE
    }
}

enum class MessageRole(val key: String) {
    USER("user"),
    ASSISTANT("assistant");

    companion object {
        fun fromKey(key: String?): MessageRole = entries.firstOrNull { it.key == key } ?: ASSISTANT
    }
}

enum class VoiceLanguage(val tag: String, val labelAr: String) {
    AR_SA("ar-SA", "العربية (الفصحى)"),
    AR_EG("ar-EG", "العربية (المصرية)"),
    AR_AE("ar-AE", "العربية (الخليجية)"),
    EN_US("en-US", "English (US)");

    companion object {
        fun fromTag(tag: String?): VoiceLanguage = entries.firstOrNull { it.tag == tag } ?: AR_SA
    }
}

data class ChatMessage(
    val id: Long,
    val conversationId: Long,
    val role: MessageRole,
    val content: String,
    val timestamp: Long,
    val modeUsed: AiMode,
    val isError: Boolean = false,
    val errorDetail: String? = null,
    val isStreaming: Boolean = false,
    val modelTag: String? = null
)

data class ConversationSummary(
    val id: Long,
    val title: String,
    val updatedAt: Long,
    val isPinned: Boolean,
    val lastMode: AiMode
)

data class LocalModelRef(
    val displayName: String,
    val sizeBytes: Long,
    val uriString: String,
    val linkedAt: Long
)

data class DeviceReadinessInfo(
    val totalRamGb: Double,
    val availableRamGb: Double,
    val freeStorageGb: Double,
    val primaryAbi: String,
    val androidSdk: Int,
    val isRecommendedForLocalLlm: Boolean,
    val bundledModelsCount: Int,
    val localModelRef: LocalModelRef?
)
