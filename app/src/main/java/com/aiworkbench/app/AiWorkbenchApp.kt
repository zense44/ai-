package com.aiworkbench.app

import android.app.Application
import android.content.Context
import com.aiworkbench.app.api.AiApiClient
import com.aiworkbench.app.data.HistoryStore
import com.aiworkbench.app.data.SettingsRepository
import com.aiworkbench.app.data.TemplateStore

/** 수동 DI 컨테이너 — 작은 앱이라 DI 프레임워크 없이 구성한다. */
class AppContainer(context: Context) {
    private val appContext: Context = context.applicationContext

    val settingsRepository: SettingsRepository = SettingsRepository(appContext)
    val historyStore: HistoryStore = HistoryStore(appContext)
    val templateStore: TemplateStore = TemplateStore(appContext)
    val apiClient: AiApiClient = AiApiClient()
}

class AiWorkbenchApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
