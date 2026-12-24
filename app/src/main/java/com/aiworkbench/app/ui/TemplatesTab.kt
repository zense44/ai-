package com.aiworkbench.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aiworkbench.app.core.PromptTemplate
import com.aiworkbench.app.ui.components.ActionButton
import com.aiworkbench.app.ui.components.AppIcons
import com.aiworkbench.app.ui.components.ConfirmActionButton
import com.aiworkbench.app.ui.components.IconButtonRound
import com.aiworkbench.app.ui.components.Pill
import com.aiworkbench.app.ui.theme.WorkbenchTheme

/** 템플릿 탭 — 기본 제공 5개 + 내 템플릿 추가/수정/삭제. */
@Composable
internal fun TemplatesTab(
    viewModel: WorkbenchViewModel,
    onEdit: (String?) -> Unit,
    onUseTemplate: () -> Unit,
) {
    val palette = WorkbenchTheme.colors
    val templates by viewModel.templates.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        item {
            TabHeader(
                title = "템플릿",
                subtitle = "자주 쓰는 프롬프트를 작업실에 바로 넣어요 · 기본 5개 + 내 템플릿",
            )
        }
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ActionButton(
                    text = "새 템플릿 만들기",
                    onClick = { onEdit(null) },
                    icon = AppIcons.Plus,
                    filled = true,
                    modifier = Modifier.weight(1f),
                )
                ConfirmActionButton(
                    text = "기본값 복원",
                    confirmText = "한 번 더 누르면 복원",
                    onConfirm = viewModel::restoreBuiltInTemplates,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        items(templates, key = { it.id }) { template ->
            TemplateCard(
                template = template,
                onUse = {
                    viewModel.useTemplate(template)
                    viewModel.showMessage("'${template.title}' 템플릿을 작업실 프롬프트에 넣었어요")
                    onUseTemplate()
                },
                onEdit = { onEdit(template.id) },
                onDelete = { viewModel.deleteTemplate(template.id) },
            )
        }
    }
}

@Composable
private fun TemplateCard(
    template: PromptTemplate,
    onUse: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = WorkbenchTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.card)
            .border(1.dp, palette.border, shape)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = template.title,
                color = palette.textPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Pill(
                text = if (template.builtIn) "기본" else "내 템플릿",
                color = if (template.builtIn) palette.accent else palette.success,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = template.body,
            color = palette.textSecondary,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ActionButton(
                text = "작업실에 넣기",
                onClick = onUse,
                filled = true,
                accent = palette.accent,
                modifier = Modifier.weight(1.3f),
            )
            IconButtonRound(
                icon = AppIcons.Edit,
                contentDescription = "템플릿 편집",
                onClick = onEdit,
                size = 38.dp,
                iconSize = 17.dp,
            )
            ConfirmActionButton(
                text = "삭제",
                confirmText = "한 번 더",
                accent = palette.danger,
                onConfirm = onDelete,
                modifier = Modifier.weight(0.75f),
            )
        }
    }
}
