/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature

/**
 * Sheet pencarian dan filter riwayat obrolan AI lengkap dengan format waktu relatif Bahasa Indonesia, tinggal ketuk buat lanjutin diskusi lama.
 */

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ac.unimal.unimalone.ai.AiConversationKind
import id.ac.unimal.unimalone.ai.AiConversationSummary
import androidx.annotation.StringRes
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.example.R
import id.ac.unimal.unimalone.design.ConfirmationDialog
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.MinimalFilterPill
import java.text.SimpleDateFormat
import java.util.Date

private enum class HistoryFilter(@StringRes val labelRes: Int) {
    ALL(R.string.ai_filter_all),
    SUMMARY(R.string.ai_filter_summary),
    CHAT(R.string.ai_filter_chat)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiHistorySheet(
    conversations: List<AiConversationSummary>,
    activeConversationId: String?,
    onSelect: (String) -> Unit,
    onDelete: (String) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = LocalSemanticColors.current
    var filter by remember { mutableStateOf(HistoryFilter.ALL) }
    var confirmClear by rememberSaveable { mutableStateOf(false) }

    val filtered = remember(conversations, filter) {
        when (filter) {
            HistoryFilter.ALL -> conversations
            HistoryFilter.SUMMARY -> conversations.filter { it.kind == AiConversationKind.SUMMARY }
            HistoryFilter.CHAT -> conversations.filter { it.kind == AiConversationKind.CHAT }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.ai_history_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.ai_history_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (conversations.isNotEmpty()) {
                    TextButton(
                        onClick = { confirmClear = true },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("ai_history_clear_all_button")
                    ) {
                        Text(
                            text = stringResource(R.string.ai_history_clear_all),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            if (conversations.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HistoryFilter.entries.forEach { tab ->
                        val count = when (tab) {
                            HistoryFilter.ALL -> conversations.size
                            HistoryFilter.SUMMARY -> conversations.count { it.kind == AiConversationKind.SUMMARY }
                            HistoryFilter.CHAT -> conversations.count { it.kind == AiConversationKind.CHAT }
                        }
                        MinimalFilterPill(
                            label = "${stringResource(tab.labelRes)} ($count)",
                            selected = filter == tab,
                            onClick = { filter = tab },
                            modifier = Modifier.testTag("ai_history_filter_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)

            if (filtered.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = stringResource(
                            if (conversations.isEmpty()) R.string.ai_history_empty else R.string.ai_history_empty_category
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        AiHistoryRowCard(
                            item = item,
                            isActive = item.id == activeConversationId,
                            onOpen = {
                                onSelect(item.id)
                                onDismiss()
                            },
                            onDelete = { onDelete(item.id) }
                        )
                    }
                }
            }
        }
    }

    if (confirmClear) {
        ConfirmationDialog(
            title = stringResource(R.string.ai_history_delete_all_title),
            body = stringResource(R.string.ai_history_delete_all_body),
            confirmLabel = stringResource(R.string.action_delete),
            dismissLabel = stringResource(R.string.action_cancel),
            onConfirm = {
                confirmClear = false
                onClearAll()
                onDismiss()
            },
            onDismiss = { confirmClear = false },
            isDestructive = true
        )
    }
}

@Composable
fun RecentAiHistoryPreview(
    conversations: List<AiConversationSummary>,
    onSelect: (String) -> Unit,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (conversations.isEmpty()) return
    val recent = remember(conversations) { conversations.take(3) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.ai_history_continue),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (conversations.size > 3) {
                TextButton(
                    onClick = onViewAll,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("ai_recent_view_all_button")
                ) {
                    Text(stringResource(R.string.ai_history_view_all, conversations.size))
                }
            }
        }
        recent.forEach { item ->
            AiHistoryRowCard(
                item = item,
                isActive = false,
                onOpen = { onSelect(item.id) },
                onDelete = null
            )
        }
    }
}

@Composable
private fun AiHistoryRowCard(
    item: AiConversationSummary,
    isActive: Boolean,
    onOpen: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val semantic = LocalSemanticColors.current
    val isSummary = item.kind == AiConversationKind.SUMMARY
    val container = if (isActive) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val borderColor = if (isActive) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
    } else {
        semantic.hairline
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = container,
        border = BorderStroke(if (isActive) 1.dp else 0.75.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onOpen)
            .testTag("ai_history_item_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 11.dp, bottom = 11.dp, end = if (onDelete != null) 4.dp else 12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSummary) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isSummary) Icons.Outlined.Description else Icons.Outlined.ChatBubbleOutline,
                    contentDescription = stringResource(if (isSummary) R.string.ai_history_kind_summary_cd else R.string.ai_filter_chat),
                    tint = if (isSummary) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(if (isSummary) R.string.ai_filter_summary else R.string.ai_filter_chat),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (isSummary) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Text(
                        text = "• ${formatRelativeTime(item.updatedAtMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isActive) {
                        Text(
                            text = stringResource(R.string.ai_history_active_badge),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.previewText.isNotBlank()) {
                    Text(
                        text = item.previewText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (onDelete != null) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ai_history_delete_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.ai_history_delete_cd),
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun formatRelativeTime(timestampMs: Long): String {
    val locale = LocalConfiguration.current.locales[0]
    val diffMs = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
    val minutes = diffMs / 60_000L
    val hours = diffMs / 3_600_000L
    val days = diffMs / 86_400_000L
    return when {
        minutes < 1 -> stringResource(R.string.ai_time_just_now)
        minutes < 60 -> stringResource(R.string.ai_time_minutes_ago, minutes)
        hours < 24 -> stringResource(R.string.ai_time_hours_ago, hours)
        days < 7 -> stringResource(R.string.ai_time_days_ago, days)
        else -> SimpleDateFormat("d MMM yyyy", locale).format(Date(timestampMs))
    }
}
