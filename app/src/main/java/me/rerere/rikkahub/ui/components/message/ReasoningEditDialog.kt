package me.rerere.rikkahub.ui.components.message

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.service.ChatService
import org.koin.compose.koinInject
import kotlin.uuid.Uuid

@Composable
internal fun ReasoningEditDialog(
    conversationId: String,
    messageId: Uuid,
    original: UIMessagePart.Reasoning,
    assistant: Assistant?,
    dismiss: () -> Unit,
) {
    val service = koinInject<ChatService>()
    val scope = rememberCoroutineScope()
    var draft by remember(original) { mutableStateOf(original.displayText) }
    var saveMemory by remember(assistant?.id, assistant?.useGlobalMemory) { mutableStateOf(false) }
    var correction by remember(assistant?.id, assistant?.useGlobalMemory) { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val global = assistant?.useGlobalMemory == true
    val valid = draft.isNotBlank() && if (saveMemory) correction.isNotBlank() else draft != original.displayText

    AlertDialog(
        onDismissRequest = { if (!saving) dismiss() },
        title = { Text("编辑思考文本") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("只改显示和分享内容，保留原始记录。恢复原文不会删除已存的记忆。")
                OutlinedTextField(
                    value = draft, onValueChange = { draft = it },
                    modifier = Modifier.fillMaxWidth(), enabled = !saving,
                    minLines = 3, maxLines = 8, label = { Text("显示内容") },
                )
                if (original.displayOverride != null) {
                    TextButton(enabled = !saving, onClick = {
                        draft = original.reasoning
                        saveMemory = false
                    }) { Text("恢复原文") }
                }
                if (assistant != null) {
                    Row(
                        Modifier.fillMaxWidth().toggleable(
                            value = saveMemory, enabled = !saving, role = Role.Checkbox,
                            onValueChange = { saveMemory = it },
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Checkbox(checked = saveMemory, onCheckedChange = null)
                        Text(if (global) "另存纠正到全局共享记忆" else "另存纠正到当前助手记忆")
                    }
                    if (saveMemory) {
                        OutlinedTextField(
                            value = correction, onValueChange = { correction = it },
                            modifier = Modifier.fillMaxWidth(), enabled = !saving,
                            label = { Text("希望记住什么？") }, minLines = 2, maxLines = 4,
                            supportingText = { Text("只新增这段记忆，后续对话可按需使用。") },
                        )
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = valid && !saving, onClick = {
                if (saving) return@TextButton
                saving = true
                error = null
                scope.launch {
                    try {
                        service.editReasoningDisplay(
                            Uuid.parse(conversationId), messageId, original, draft,
                            assistant?.id, global, correction.takeIf { saveMemory },
                        )
                        dismiss()
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        error = "保存失败，请等回复完成并确认消息和记忆设置未变化后重试。"
                    } finally {
                        saving = false
                    }
                }
            }) { Text(if (saving) "保存中…" else "保存") }
        },
        dismissButton = { TextButton(enabled = !saving, onClick = dismiss) { Text("取消") } },
    )
}
