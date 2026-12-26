package com.example.data.local

import android.content.Context
import com.example.data.AiMode
import com.example.data.LocalModelRef
import com.example.data.VoiceLanguage

class PreferencesStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getSelectedMode(): AiMode = AiMode.fromKey(prefs.getString(KEY_MODE, AiMode.ONLINE.key))

    fun setSelectedMode(mode: AiMode) {
        prefs.edit().putString(KEY_MODE, mode.key).apply()
    }

    fun getVoiceLanguage(): VoiceLanguage =
        VoiceLanguage.fromTag(prefs.getString(KEY_VOICE_LANG, VoiceLanguage.AR_SA.tag))

    fun setVoiceLanguage(language: VoiceLanguage) {
        prefs.edit().putString(KEY_VOICE_LANG, language.tag).apply()
    }

    fun getLocalModelRef(): LocalModelRef? {
        val name = prefs.getString(KEY_MODEL_NAME, null) ?: return null
        val uri = prefs.getString(KEY_MODEL_URI, null) ?: return null
        val size = prefs.getLong(KEY_MODEL_SIZE, 0L)
        val linkedAt = prefs.getLong(KEY_MODEL_LINKED_AT, 0L)
        return LocalModelRef(
            displayName = name,
            sizeBytes = size,
            uriString = uri,
            linkedAt = linkedAt
        )
    }

    fun setLocalModelRef(ref: LocalModelRef?) {
        val editor = prefs.edit()
        if (ref == null) {
            editor.remove(KEY_MODEL_NAME)
                .remove(KEY_MODEL_URI)
                .remove(KEY_MODEL_SIZE)
                .remove(KEY_MODEL_LINKED_AT)
        } else {
            editor.putString(KEY_MODEL_NAME, ref.displayName)
                .putString(KEY_MODEL_URI, ref.uriString)
                .putLong(KEY_MODEL_SIZE, ref.sizeBytes)
                .putLong(KEY_MODEL_LINKED_AT, ref.linkedAt)
        }
        editor.apply()
    }

    companion object {
        private const val PREFS_NAME = "joud_ai_2050_prefs"
        private const val KEY_MODE = "selected_mode"
        private const val KEY_VOICE_LANG = "voice_language"
        private const val KEY_MODEL_NAME = "local_model_name"
        private const val KEY_MODEL_URI = "local_model_uri"
        private const val KEY_MODEL_SIZE = "local_model_size"
        private const val KEY_MODEL_LINKED_AT = "local_model_linked_at"
    }
}
