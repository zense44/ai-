package com.aiworkbench.app.data

import android.content.Context
import com.aiworkbench.app.core.PromptTemplate
import com.aiworkbench.app.core.PromptTemplates
import com.aiworkbench.app.core.TemplateCodec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/** 프롬프트 템플릿 저장소. 첫 실행 때 기본 템플릿 5개를 심는다. */
class TemplateStore(context: Context) {

    private val file = File(context.applicationContext.filesDir, FILE_NAME)

    private val _templates = MutableStateFlow(load())
    val templates: StateFlow<List<PromptTemplate>> = _templates.asStateFlow()

    private fun load(): List<PromptTemplate> {
        val stored = runCatching {
            if (file.exists()) TemplateCodec.decode(file.readText()) else emptyList()
        }.getOrDefault(emptyList())
        if (stored.isNotEmpty()) return sort(stored)
        val seeded = PromptTemplates.builtIns(System.currentTimeMillis())
        persist(seeded)
        return sort(seeded)
    }

    private fun sort(list: List<PromptTemplate>): List<PromptTemplate> {
        val builtIn = list.filter { it.builtIn }.sortedBy { PromptTemplates.builtInIndex(it.id) }
        val custom = list.filterNot { it.builtIn }.sortedByDescending { it.updatedAt }
        return builtIn + custom
    }

    @Synchronized
    fun upsert(template: PromptTemplate) {
        val next = sort(_templates.value.filterNot { it.id == template.id } + template)
        _templates.value = next
        persist(next)
    }

    @Synchronized
    fun delete(id: String) {
        val next = _templates.value.filterNot { it.id == id }
        _templates.value = next
        persist(next)
    }

    /** 기본 템플릿을 원래 문구로 되돌리고, 사용자가 만든 템플릿은 그대로 둔다. */
    @Synchronized
    fun restoreBuiltIns() {
        val now = System.currentTimeMillis()
        val custom = _templates.value.filterNot { it.builtIn }
        val next = sort(PromptTemplates.builtIns(now) + custom)
        _templates.value = next
        persist(next)
    }

    private fun persist(templates: List<PromptTemplate>) {
        runCatching {
            val tmp = File(file.parentFile, "$FILE_NAME.tmp")
            tmp.writeText(TemplateCodec.encode(templates))
            if (!tmp.renameTo(file)) {
                file.writeText(tmp.readText())
                tmp.delete()
            }
        }
    }

    companion object {
        private const val FILE_NAME = "templates.json"
    }
}
