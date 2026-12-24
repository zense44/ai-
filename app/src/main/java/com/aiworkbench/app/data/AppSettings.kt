package com.aiworkbench.app.data

import android.content.Context
import android.content.SharedPreferences
import com.aiworkbench.app.core.AiProvider
import com.aiworkbench.app.core.Secrets
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 설정 탭에서 고르는 테마. */
enum class AppTheme(
    val id: String,
    val label: String,
) {
    PREMIUM_DARK("premium_dark", "프리미엄 다크"),
    PASTEL_PINK_DARK("pastel_pink_dark", "파스텔 핑크 다크"),
    ;

    companion object {
        fun fromId(id: String?): AppTheme = entries.firstOrNull { it.id == id } ?: PREMIUM_DARK
    }
}

/**
 * 화면이 구독하는 설정값. API 키 원문은 여기 담지 않고 [configuredKeys] 와 마스킹 문자열만 노출한다.
 */
data class AppSettings(
    val theme: AppTheme = AppTheme.PREMIUM_DARK,
    val edgeSwipeBack: Boolean = true,
    val models: Map<AiProvider, String> = emptyMap(),
    val configuredKeys: Set<AiProvider> = emptySet(),
    val maskedKeys: Map<AiProvider, String> = emptyMap(),
) {
    /** 사용자가 직접 입력한 모델(없으면 기본 모델). */
    fun modelFor(provider: AiProvider): String =
        models[provider]?.trim()?.takeIf { it.isNotEmpty() } ?: provider.defaultModel

    fun isCustomModel(provider: AiProvider): Boolean {
        val m = models[provider]?.trim().orEmpty()
        return m.isNotEmpty() && m != provider.defaultModel
    }

    fun hasKey(provider: AiProvider): Boolean = provider in configuredKeys

    fun maskedKey(provider: AiProvider): String = maskedKeys[provider].orEmpty()
}

class SettingsRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** 복호화된 API 키는 메모리에만 둔다. */
    private val keys = HashMap<AiProvider, String>()

    private val _settings = MutableStateFlow(loadInitial())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun loadInitial(): AppSettings {
        for (provider in AiProvider.entries) {
            val stored = prefs.getString(keyPref(provider), "").orEmpty()
            keys[provider] = if (stored.isBlank()) "" else SecretCipher.decrypt(stored)
        }
        return rebuild()
    }

    fun apiKey(provider: AiProvider): String = keys[provider].orEmpty()

    fun setApiKey(provider: AiProvider, rawKey: String) {
        val clean = rawKey.trim()
        keys[provider] = clean
        val stored = if (clean.isEmpty()) "" else SecretCipher.encrypt(clean)
        prefs.edit().putString(keyPref(provider), stored).apply()
        publish()
    }

    fun clearApiKey(provider: AiProvider) {
        setApiKey(provider, "")
    }

    /** 빈 문자열을 넣으면 기본 모델로 되돌린다. */
    fun setModel(provider: AiProvider, rawModel: String) {
        val clean = rawModel.trim().take(80)
        prefs.edit().putString(modelPref(provider), clean).apply()
        publish()
    }

    fun setTheme(theme: AppTheme) {
        prefs.edit().putString(KEY_THEME, theme.id).apply()
        publish()
    }

    fun setEdgeSwipeBack(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_EDGE_SWIPE, enabled).apply()
        publish()
    }

    private fun publish() {
        _settings.value = rebuild()
    }

    private fun rebuild(): AppSettings {
        val models = LinkedHashMap<AiProvider, String>()
        val configured = LinkedHashSet<AiProvider>()
        val masked = LinkedHashMap<AiProvider, String>()
        for (provider in AiProvider.entries) {
            val model = prefs.getString(modelPref(provider), "").orEmpty().trim()
            if (model.isNotEmpty()) models[provider] = model
            val key = keys[provider].orEmpty()
            if (Secrets.isConfigured(key)) {
                configured.add(provider)
                masked[provider] = Secrets.mask(key)
            }
        }
        return AppSettings(
            theme = AppTheme.fromId(prefs.getString(KEY_THEME, AppTheme.PREMIUM_DARK.id)),
            edgeSwipeBack = prefs.getBoolean(KEY_EDGE_SWIPE, true),
            models = models,
            configuredKeys = configured,
            maskedKeys = masked,
        )
    }

    companion object {
        private const val PREFS_NAME = "ai_workbench_settings"
        private const val KEY_THEME = "theme"
        private const val KEY_EDGE_SWIPE = "edge_swipe_back"

        private fun keyPref(provider: AiProvider): String = "api_key_${provider.id}"
        private fun modelPref(provider: AiProvider): String = "model_${provider.id}"
    }
}
