package com.aiworkbench.app.data

import android.content.Context
import com.aiworkbench.app.core.HistoryCodec
import com.aiworkbench.app.core.HistoryEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * 대화 · 동시 비교 · 3AI 분업 기록을 앱 전용 저장소의 history.json 파일에 영속 저장한다.
 * (Room 없이 JSON 파일 하나로 관리 — 직렬화 로직은 [HistoryCodec] 의 순수 함수)
 */
class HistoryStore(context: Context) {

    private val file = File(context.applicationContext.filesDir, FILE_NAME)

    private val _entries = MutableStateFlow(readFromDisk())
    val entries: StateFlow<List<HistoryEntry>> = _entries.asStateFlow()

    private fun readFromDisk(): List<HistoryEntry> {
        val loaded = runCatching {
            if (file.exists()) HistoryCodec.decode(file.readText()) else emptyList()
        }.getOrDefault(emptyList())
        return loaded.sortedByDescending { it.updatedAt }
    }

    @Synchronized
    fun upsert(entry: HistoryEntry) {
        val next = (_entries.value.filterNot { it.id == entry.id } + entry).sortedByDescending { it.updatedAt }
        _entries.value = next
        persist(next)
    }

    @Synchronized
    fun mutate(id: String, transform: (HistoryEntry) -> HistoryEntry): HistoryEntry? {
        val current = _entries.value.firstOrNull { it.id == id } ?: return null
        val updated = transform(current)
        upsert(updated)
        return updated
    }

    @Synchronized
    fun delete(id: String) {
        val next = _entries.value.filterNot { it.id == id }
        _entries.value = next
        persist(next)
    }

    @Synchronized
    fun clear() {
        _entries.value = emptyList()
        persist(emptyList())
    }

    private fun persist(entries: List<HistoryEntry>) {
        runCatching {
            val tmp = File(file.parentFile, "$FILE_NAME.tmp")
            tmp.writeText(HistoryCodec.encode(entries))
            if (!tmp.renameTo(file)) {
                file.writeText(tmp.readText())
                tmp.delete()
            }
        }
    }

    companion object {
        private const val FILE_NAME = "history.json"
    }
}
