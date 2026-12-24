package com.aiworkbench.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aiworkbench.app.core.PromptTemplates
import com.aiworkbench.app.ui.components.ActionButton
import com.aiworkbench.app.ui.components.AppIcons
import com.aiworkbench.app.ui.components.MissingRecordCard
import com.aiworkbench.app.ui.components.ScreenTopBar
import com.aiworkbench.app.ui.components.SectionCard
import com.aiworkbench.app.ui.components.WorkbenchField

/** 템플릿 추가/편집 화면 — 제목과 프롬프트 본문. */
@Composable
internal fun TemplateEditScreen(
    viewModel: WorkbenchViewModel,
    templateId: String?,
    onBack: () -> Unit,
) {
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val existing = templateId?.let { id -> templates.firstOrNull { it.id == id } }

    if (templateId != null && existing == null) {
        MissingRecordCard("템플릿을 찾을 수 없어요. 삭제되었을 수 있어요.", onBack)
        return
    }

    var title by remember(templateId) { mutableStateOf(existing?.title.orEmpty()) }
    var body by remember(templateId) { mutableStateOf(existing?.body.orEmpty()) }
    val canSave = title.isNotBlank() && body.isNotBlank()

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(
            title = if (existing == null) "새 템플릿" else "템플릿 편집",
            subtitle = when {
                existing == null -> "내가 자주 쓰는 프롬프트를 저장해요"
                existing.builtIn -> "기본 템플릿 · 저장하면 이 기기에서만 바뀌어요"
                else -> "내가 만든 템플릿"
            },
            onBack = onBack,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionCard(title = "제목") {
                WorkbenchField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = "예: 회의록 요약",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            SectionCard(
                title = "프롬프트 내용",
                subtitle = "내용을 채워 넣을 자리는 [대괄호]로 표시해 두면 작업실에서 불러온 뒤 채우기 쉬워요.",
            ) {
                WorkbenchField(
                    value = body,
                    onValueChange = { body = it },
                    placeholder = "프롬프트를 입력하세요",
                    singleLine = false,
                    maxLines = 14,
                    minHeight = 200.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            ActionButton(
                text = if (existing == null) "템플릿 저장" else "수정 내용 저장",
                onClick = {
                    if (PromptTemplates.validate(title, body) == null) {
                        viewModel.saveTemplate(templateId, title, body)
                        onBack()
                    } else {
                        viewModel.saveTemplate(templateId, title, body)
                    }
                },
                filled = true,
                icon = AppIcons.Check,
                enabled = canSave,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(20.dp))
        }
    }
}
