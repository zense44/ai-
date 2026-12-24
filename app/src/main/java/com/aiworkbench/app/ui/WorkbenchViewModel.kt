package com.aiworkbench.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aiworkbench.app.AiWorkbenchApp
import com.aiworkbench.app.api.AiApiClient
import com.aiworkbench.app.api.ProviderRequest
import com.aiworkbench.app.core.AiProvider
import com.aiworkbench.app.core.ApiPayloads
import com.aiworkbench.app.core.ChatMessage
import com.aiworkbench.app.core.ChatRecord
import com.aiworkbench.app.core.ChatTurn
import com.aiworkbench.app.core.CompareEntry
import com.aiworkbench.app.core.CompareRecord
import com.aiworkbench.app.core.ConnectionTestResult
import com.aiworkbench.app.core.DivisionPipeline
import com.aiworkbench.app.core.DivisionRecord
import com.aiworkbench.app.core.DivisionStageResult
import com.aiworkbench.app.core.DivisionStageStatus
import com.aiworkbench.app.core.Formatters
import com.aiworkbench.app.core.HistoryEntry
import com.aiworkbench.app.core.PromptTemplate
import com.aiworkbench.app.core.PromptTemplates
import com.aiworkbench.app.core.Secrets
import com.aiworkbench.app.core.WorkbenchMode
import com.aiworkbench.app.data.AppSettings
import com.aiworkbench.app.data.AppTheme
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class Notice(
    val id: Long = System.nanoTime(),
    val text: String,
    val isError: Boolean = false,
)

class WorkbenchViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as AiWorkbenchApp).container
    private val settingsRepo = container.settingsRepository
    private val historyStore = container.historyStore
    private val templateStore = container.templateStore
    private val apiClient: AiApiClient = container.apiClient

    val settings: StateFlow<AppSettings> = settingsRepo.settings
    val history: StateFlow<List<HistoryEntry>> = historyStore.entries
    val templates: StateFlow<List<PromptTemplate>> = templateStore.templates

    private val _selectedProviders = MutableStateFlow(AiProvider.workbenchOrder.toSet())
    val selectedProviders: StateFlow<Set<AiProvider>> = _selectedProviders.asStateFlow()

    private val _mode = MutableStateFlow(WorkbenchMode.COMPARE)
    val mode: StateFlow<WorkbenchMode> = _mode.asStateFlow()

    private val _prompt = MutableStateFlow("")
    val prompt: StateFlow<String> = _prompt.asStateFlow()

    private val _notice = MutableStateFlow<Notice?>(null)
    val notice: StateFlow<Notice?> = _notice.asStateFlow()

    private val _chatSendingIds = MutableStateFlow<Set<String>>(emptySet())
    val chatSendingIds: StateFlow<Set<String>> = _chatSendingIds.asStateFlow()

    private val _compareRunningIds = MutableStateFlow<Set<String>>(emptySet())
    val compareRunningIds: StateFlow<Set<String>> = _compareRunningIds.asStateFlow()

    private val _divisionRunningIds = MutableStateFlow<Set<String>>(emptySet())
    val divisionRunningIds: StateFlow<Set<String>> = _divisionRunningIds.asStateFlow()

    private val _testingProvider = MutableStateFlow<AiProvider?>(null)
    val testingProvider: StateFlow<AiProvider?> = _testingProvider.asStateFlow()

    private val _testResults = MutableStateFlow<Map<AiProvider, ConnectionTestResult>>(emptyMap())
    val testResults: StateFlow<Map<AiProvider, ConnectionTestResult>> = _testResults.asStateFlow()

    // ------------------------------------------------------------ 작업실

    fun toggleProvider(provider: AiProvider) {
        val current = _selectedProviders.value
        _selectedProviders.value = if (provider in current) current - provider else current + provider
    }

    fun setMode(mode: WorkbenchMode) {
        _mode.value = mode
    }

    fun setPrompt(text: String) {
        _prompt.value = text
    }

    fun showMessage(text: String, isError: Boolean = false) {
        _notice.value = Notice(text = text, isError = isError)
    }

    fun dismissNotice() {
        _notice.value = null
    }

    // ------------------------------------------------------------ 1:1 대화

    /** 작업실의 1:1 대화 시작. 새 대화 기록을 만들고 첫 질문을 보낸 뒤 기록 id 를 돌려준다. */
    fun startChat(): String? {
        val text = _prompt.value.trim()
        if (text.isEmpty()) {
            showMessage("질문을 입력해 주세요", isError = true)
            return null
        }
        val provider = AiProvider.workbenchOrder.firstOrNull { it in _selectedProviders.value }
        if (provider == null) {
            showMessage("AI를 하나 이상 선택해 주세요", isError = true)
            return null
        }
        val settings = settingsRepo.settings.value
        if (!settings.hasKey(provider)) {
            showMessage("${provider.label} API 키가 없어요. 설정 탭에서 키를 먼저 입력해 주세요.", isError = true)
            return null
        }
        val now = System.currentTimeMillis()
        val record = ChatRecord(
            id = newId("chat"),
            title = Formatters.shortTitle(text),
            providerId = provider.id,
            model = settings.modelFor(provider),
            messages = listOf(
                ChatMessage(
                    id = newId("msg"),
                    role = ChatTurn.ROLE_USER,
                    text = text,
                    timestamp = now,
                )
            ),
            createdAt = now,
            updatedAt = now,
        )
        historyStore.upsert(record)
        _prompt.value = ""
        runChatSend(record.id)
        return record.id
    }

    /** 대화 화면에서 이어지는 질문 전송. */
    fun sendChatMessage(conversationId: String, rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty()) return
        if (conversationId in _chatSendingIds.value) return
        if (historyStore.entries.value.none { it.id == conversationId }) return
        val now = System.currentTimeMillis()
        val userMessage = ChatMessage(
            id = newId("msg"),
            role = ChatTurn.ROLE_USER,
            text = text,
            timestamp = now,
        )
        historyStore.mutate(conversationId) { entry ->
            val chat = entry as? ChatRecord ?: return@mutate entry
            chat.copy(
                title = if (chat.messages.none { it.isUser }) Formatters.shortTitle(text) else chat.title,
                messages = chat.messages + userMessage,
                updatedAt = now,
            )
        }
        runChatSend(conversationId)
    }

    /** 마지막 사용자 질문 이후의 응답(실패 포함)을 지우고 다시 요청한다. */
    fun retryChat(conversationId: String) {
        if (conversationId in _chatSendingIds.value) return
        val chat = historyStore.entries.value.firstOrNull { it.id == conversationId } as? ChatRecord ?: return
        val lastUserIndex = chat.messages.indexOfLast { it.isUser }
        if (lastUserIndex < 0) {
            showMessage("다시 시도할 질문이 없어요", isError = true)
            return
        }
        val trimmed = chat.messages.take(lastUserIndex + 1)
        historyStore.mutate(conversationId) { entry ->
            val current = entry as? ChatRecord ?: return@mutate entry
            current.copy(messages = trimmed, updatedAt = System.currentTimeMillis())
        }
        runChatSend(conversationId)
    }

    private fun runChatSend(conversationId: String) {
        val chat = historyStore.entries.value.firstOrNull { it.id == conversationId } as? ChatRecord ?: return
        val provider = chat.provider
        val settings = settingsRepo.settings.value
        val model = settings.modelFor(provider)
        val turns = chat.contextTurns()
        if (turns.isEmpty() || turns.last().isUser.not()) {
            showMessage("보낼 질문이 없어요", isError = true)
            return
        }
        _chatSendingIds.value = _chatSendingIds.value + conversationId
        viewModelScope.launch {
            val result = apiClient.send(
                ProviderRequest(
                    provider = provider,
                    model = model,
                    apiKey = settingsRepo.apiKey(provider),
                    turns = turns,
                    systemPrompt = ApiPayloads.SYSTEM_PROMPT_CHAT,
                )
            )
            val now = System.currentTimeMillis()
            val reply = if (result.ok) {
                ChatMessage(
                    id = newId("msg"),
                    role = ChatTurn.ROLE_ASSISTANT,
                    text = result.text,
                    providerId = provider.id,
                    model = result.model,
                    timestamp = now,
                    latencyMs = result.latencyMs,
                )
            } else {
                ChatMessage(
                    id = newId("msg"),
                    role = ChatTurn.ROLE_ASSISTANT,
                    text = "",
                    providerId = provider.id,
                    model = result.model,
                    timestamp = now,
                    latencyMs = result.latencyMs,
                    failed = true,
                    error = result.errorMessage ?: "${provider.label} 응답을 받지 못했어요.",
                )
            }
            historyStore.mutate(conversationId) { entry ->
                val current = entry as? ChatRecord ?: return@mutate entry
                current.copy(
                    model = result.model,
                    messages = current.messages + reply,
                    updatedAt = now,
                )
            }
            _chatSendingIds.value = _chatSendingIds.value - conversationId
            if (!result.ok) {
                showMessage(result.errorMessage ?: "${provider.label} 응답을 받지 못했어요", isError = true)
            }
        }
    }

    // ------------------------------------------------------------ 동시 비교

    /** 작업실의 동시 비교 시작. 선택한 AI 들에게 같은 프롬프트를 병렬로 보낸다. */
    fun startCompare(): String? {
        val text = _prompt.value.trim()
        if (text.isEmpty()) {
            showMessage("질문을 입력해 주세요", isError = true)
            return null
        }
        val providers = AiProvider.workbenchOrder.filter { it in _selectedProviders.value }
        if (providers.isEmpty()) {
            showMessage("AI를 하나 이상 선택해 주세요", isError = true)
            return null
        }
        val settings = settingsRepo.settings.value
        val now = System.currentTimeMillis()
        val entries = providers.map { provider ->
            val model = settings.modelFor(provider)
            if (settings.hasKey(provider)) {
                CompareEntry(providerId = provider.id, model = model)
            } else {
                CompareEntry(
                    providerId = provider.id,
                    model = model,
                    keyMissing = true,
                    error = AiApiClient.missingKeyMessage(provider),
                )
            }
        }
        val record = CompareRecord(
            id = newId("compare"),
            prompt = text,
            entries = entries,
            createdAt = now,
            updatedAt = now,
        )
        historyStore.upsert(record)
        _prompt.value = ""
        if (entries.any { !it.keyMissing }) {
            runCompare(record.id)
        } else {
            showMessage("키가 등록된 AI가 없어요. 설정 탭에서 API 키를 입력해 주세요.", isError = true)
        }
        return record.id
    }

    fun retryCompare(recordId: String) {
        if (recordId in _compareRunningIds.value) return
        val settings = settingsRepo.settings.value
        historyStore.mutate(recordId) { entry ->
            val record = entry as? CompareRecord ?: return@mutate entry
            record.copy(
                entries = record.entries.map { old ->
                    val provider = old.provider
                    val model = settings.modelFor(provider)
                    if (settings.hasKey(provider)) {
                        CompareEntry(providerId = provider.id, model = model)
                    } else {
                        CompareEntry(
                            providerId = provider.id,
                            model = model,
                            keyMissing = true,
                            error = AiApiClient.missingKeyMessage(provider),
                        )
                    }
                },
                updatedAt = System.currentTimeMillis(),
            )
        }
        runCompare(recordId)
    }

    private fun runCompare(recordId: String) {
        val record = historyStore.entries.value.firstOrNull { it.id == recordId } as? CompareRecord ?: return
        val settings = settingsRepo.settings.value
        val targets = record.entries.filter { !it.keyMissing && settings.hasKey(it.provider) }
        if (targets.isEmpty()) {
            showMessage("키가 등록된 AI가 없어요. 설정 탭에서 API 키를 입력해 주세요.", isError = true)
            return
        }
        _compareRunningIds.value = _compareRunningIds.value + recordId
        viewModelScope.launch {
            coroutineScope {
                for (target in targets) {
                    launch {
                        val provider = target.provider
                        val result = apiClient.send(
                            ProviderRequest(
                                provider = provider,
                                model = settings.modelFor(provider),
                                apiKey = settingsRepo.apiKey(provider),
                                turns = listOf(ChatTurn.user(record.prompt)),
                                systemPrompt = ApiPayloads.SYSTEM_PROMPT_COMPARE,
                            )
                        )
                        val now = System.currentTimeMillis()
                        historyStore.mutate(recordId) { raw ->
                            val current = raw as? CompareRecord ?: return@mutate raw
                            current.copy(
                                entries = current.entries.map { entry ->
                                    if (entry.providerId == provider.id) {
                                        CompareEntry(
                                            providerId = provider.id,
                                            model = result.model,
                                            ok = result.ok,
                                            text = result.text,
                                            error = result.errorMessage,
                                            latencyMs = result.latencyMs,
                                            totalTokens = result.totalTokens,
                                            keyMissing = result.keyMissing,
                                        )
                                    } else {
                                        entry
                                    }
                                },
                                updatedAt = now,
                            )
                        }
                    }
                }
            }
            _compareRunningIds.value = _compareRunningIds.value - recordId
        }
    }

    // ------------------------------------------------------------ 3AI 분업

    fun startDivision(): String? {
        val topic = _prompt.value.trim()
        if (topic.isEmpty()) {
            showMessage("주제를 입력해 주세요", isError = true)
            return null
        }
        val settings = settingsRepo.settings.value
        val plan = DivisionPipeline.plan(available = settings.configuredKeys, selected = _selectedProviders.value)
        if (!plan.hasAnyRunnable) {
            showMessage("API 키가 하나도 없어요. 설정 탭에서 키를 입력해 주세요.", isError = true)
            return null
        }
        val now = System.currentTimeMillis()
        val record = DivisionRecord(
            id = newId("division"),
            topic = topic,
            stages = plan.plans.map { stage ->
                val assigned = stage.assigned
                DivisionStageResult(
                    index = stage.index,
                    title = stage.title,
                    providerId = assigned?.id ?: stage.preferred.id,
                    model = assigned?.let { settings.modelFor(it) } ?: stage.preferred.defaultModel,
                    status = if (assigned == null) DivisionStageStatus.SKIPPED.id else DivisionStageStatus.PENDING.id,
                    note = stage.note,
                )
            },
            finalReport = "",
            createdAt = now,
            updatedAt = now,
        )
        historyStore.upsert(record)
        _prompt.value = ""
        runDivision(record.id)
        return record.id
    }

    fun retryDivision(recordId: String) {
        if (recordId in _divisionRunningIds.value) return
        val record = historyStore.entries.value.firstOrNull { it.id == recordId } as? DivisionRecord ?: return
        val settings = settingsRepo.settings.value
        val plan = DivisionPipeline.plan(available = settings.configuredKeys, selected = _selectedProviders.value)
        if (!plan.hasAnyRunnable) {
            showMessage("API 키가 하나도 없어요. 설정 탭에서 키를 입력해 주세요.", isError = true)
            return
        }
        val resetStages = plan.plans.map { stage ->
            val assigned = stage.assigned
            DivisionStageResult(
                index = stage.index,
                title = stage.title,
                providerId = assigned?.id ?: stage.preferred.id,
                model = assigned?.let { settings.modelFor(it) } ?: stage.preferred.defaultModel,
                status = if (assigned == null) DivisionStageStatus.SKIPPED.id else DivisionStageStatus.PENDING.id,
                note = stage.note,
            )
        }
        historyStore.mutate(recordId) { raw ->
            val current = raw as? DivisionRecord ?: return@mutate raw
            current.copy(
                topic = record.topic,
                stages = resetStages,
                finalReport = "",
                updatedAt = System.currentTimeMillis(),
            )
        }
        runDivision(recordId)
    }

    private fun runDivision(recordId: String) {
        val record = historyStore.entries.value.firstOrNull { it.id == recordId } as? DivisionRecord ?: return
        _divisionRunningIds.value = _divisionRunningIds.value + recordId
        viewModelScope.launch {
            val previous = HashMap<Int, String>()
            for (stage in record.stages.sortedBy { it.index }) {
                if (stage.skipped) continue
                val provider = stage.provider
                val model = settingsRepo.settings.value.modelFor(provider)
                updateStage(recordId, stage.index) {
                    it.copy(status = DivisionStageStatus.RUNNING.id, model = model, error = null)
                }
                val prompt = DivisionPipeline.stagePrompt(stage.index, record.topic, previous)
                val result = apiClient.send(
                    ProviderRequest(
                        provider = provider,
                        model = model,
                        apiKey = settingsRepo.apiKey(provider),
                        turns = listOf(ChatTurn.user(prompt)),
                        systemPrompt = null,
                        maxOutputTokens = 3072,
                        temperature = 0.4,
                    )
                )
                if (result.ok) {
                    previous[stage.index] = result.text
                    updateStage(recordId, stage.index) {
                        it.copy(
                            status = DivisionStageStatus.DONE.id,
                            text = result.text,
                            error = null,
                            latencyMs = result.latencyMs,
                            totalTokens = result.totalTokens,
                            model = result.model,
                        )
                    }
                } else {
                    updateStage(recordId, stage.index) {
                        it.copy(
                            status = DivisionStageStatus.FAILED.id,
                            error = result.errorMessage ?: "${provider.label} 응답을 받지 못했어요.",
                            latencyMs = result.latencyMs,
                            model = result.model,
                        )
                    }
                }
            }
            historyStore.mutate(recordId) { raw ->
                val current = raw as? DivisionRecord ?: return@mutate raw
                current.copy(
                    finalReport = DivisionPipeline.assembleReport(current.topic, current.stages),
                    updatedAt = System.currentTimeMillis(),
                )
            }
            _divisionRunningIds.value = _divisionRunningIds.value - recordId
            val finished = historyStore.entries.value.firstOrNull { it.id == recordId } as? DivisionRecord
            if (finished != null && finished.doneCount == 0) {
                showMessage("모든 단계가 실패했어요. 설정에서 API 키와 모델을 확인해 주세요.", isError = true)
            }
        }
    }

    private fun updateStage(recordId: String, index: Int, transform: (DivisionStageResult) -> DivisionStageResult) {
        historyStore.mutate(recordId) { raw ->
            val current = raw as? DivisionRecord ?: return@mutate raw
            current.copy(
                stages = current.stages.map { if (it.index == index) transform(it) else it },
                updatedAt = System.currentTimeMillis(),
            )
        }
    }

    // ------------------------------------------------------------ 보관함

    fun toggleFavorite(id: String) {
        historyStore.mutate(id) { entry -> entry.withFavorite(!entry.favorite) }
    }

    fun deleteHistoryEntry(id: String) {
        historyStore.delete(id)
        showMessage("기록을 삭제했어요")
    }

    fun clearAllHistory() {
        historyStore.clear()
        showMessage("보관함의 모든 기록을 삭제했어요")
    }

    // ------------------------------------------------------------ 설정

    fun saveApiKey(provider: AiProvider, rawKey: String) {
        val clean = rawKey.trim()
        if (clean.isEmpty()) {
            showMessage("API 키를 입력해 주세요", isError = true)
            return
        }
        settingsRepo.setApiKey(provider, clean)
        _testResults.value = _testResults.value - provider
        showMessage("${provider.label} API 키를 저장했어요 (${Secrets.mask(clean)})")
    }

    fun clearApiKey(provider: AiProvider) {
        settingsRepo.clearApiKey(provider)
        _testResults.value = _testResults.value - provider
        showMessage("${provider.label} API 키를 삭제했어요")
    }

    /** 빈 문자열이면 기본 모델로 되돌린다. */
    fun setModel(provider: AiProvider, rawModel: String) {
        settingsRepo.setModel(provider, rawModel)
        _testResults.value = _testResults.value - provider
    }

    fun setTheme(theme: AppTheme) {
        settingsRepo.setTheme(theme)
    }

    fun setEdgeSwipeBack(enabled: Boolean) {
        settingsRepo.setEdgeSwipeBack(enabled)
        showMessage(if (enabled) "스와이프 뒤로가기를 켰어요" else "스와이프 뒤로가기를 껐어요")
    }

    fun testConnection(provider: AiProvider) {
        if (_testingProvider.value != null) return
        val settings = settingsRepo.settings.value
        val key = settingsRepo.apiKey(provider)
        if (key.isBlank()) {
            _testResults.value = _testResults.value + (
                provider to ConnectionTestResult(false, "먼저 API 키를 입력하고 저장해 주세요.")
                )
            return
        }
        _testingProvider.value = provider
        viewModelScope.launch {
            val result = apiClient.testConnection(provider, settings.modelFor(provider), key)
            val testResult = if (result.ok) {
                ConnectionTestResult(
                    ok = true,
                    message = "연결 성공 · ${Formatters.formatLatency(result.latencyMs)} · " +
                        "'${result.text.lineSequence().firstOrNull()?.take(40).orEmpty()}'",
                    latencyMs = result.latencyMs,
                )
            } else {
                ConnectionTestResult(
                    ok = false,
                    message = result.errorMessage ?: "연결에 실패했어요.",
                    latencyMs = result.latencyMs,
                )
            }
            _testResults.value = _testResults.value + (provider to testResult)
            _testingProvider.value = null
        }
    }

    // ------------------------------------------------------------ 템플릿

    fun saveTemplate(id: String?, title: String, body: String) {
        val error = PromptTemplates.validate(title, body)
        if (error != null) {
            showMessage(error, isError = true)
            return
        }
        val existing = id?.let { tid -> templateStore.templates.value.firstOrNull { it.id == tid } }
        val now = System.currentTimeMillis()
        val template = if (existing != null) {
            existing.copy(title = title.trim().take(60), body = body.trim(), updatedAt = now)
        } else {
            PromptTemplate(
                id = newId("tpl"),
                title = title.trim().take(60),
                body = body.trim(),
                builtIn = false,
                createdAt = now,
                updatedAt = now,
            )
        }
        templateStore.upsert(template)
        showMessage("템플릿을 저장했어요")
    }

    fun deleteTemplate(id: String) {
        templateStore.delete(id)
        showMessage("템플릿을 삭제했어요")
    }

    fun restoreBuiltInTemplates() {
        templateStore.restoreBuiltIns()
        showMessage("기본 템플릿을 원래대로 되돌렸어요")
    }

    fun useTemplate(template: PromptTemplate) {
        _prompt.value = template.body
    }

    private fun newId(prefix: String): String =
        "${prefix}_${System.currentTimeMillis().toString(36)}_${UUID.randomUUID().toString().take(8)}"
}
