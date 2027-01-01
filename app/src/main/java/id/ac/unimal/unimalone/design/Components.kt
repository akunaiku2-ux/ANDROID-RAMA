/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.design

/**
 * Koleksi komponen UI khas Unimal One kayak segmented control, pill filter, monogram akun, dan banner peringatan keamanan biar tampilan konsisten.
 */

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Summarize
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import id.ac.unimal.unimalone.domain.AccessRights
import id.ac.unimal.unimalone.domain.AttachmentTier
import id.ac.unimal.unimalone.domain.RamaAttachment
import id.ac.unimal.unimalone.domain.RamaRecord
import id.ac.unimal.unimalone.domain.RamaSyncProgress
import id.ac.unimal.unimalone.domain.SyncStatus
import id.ac.unimal.unimalone.rama.RamaNormalizer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Quiet Swiss Segmented Control with flat neutral track, raised thumb, clamped chrome density, and haptics.
 */
@Composable
fun SwissSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val thumbColor = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLowest
    ClampedChromeDensity {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            options.forEachIndexed { idx, label ->
                val selected = idx == selectedIndex
                val bg by animateColorAsState(
                    targetValue = if (selected) thumbColor else Color.Transparent,
                    animationSpec = tween(150),
                    label = "seg_bg_$idx"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(bg)
                        .selectable(
                            selected = selected,
                            onClick = {
                                if (!selected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(idx)
                                }
                            },
                            role = Role.Tab
                        )
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Clean minimal borderless filter pill (Carbon Ink active, neutral well inactive) with 48dp touch target.
 */
@Composable
fun MinimalFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    role: Role = Role.RadioButton
) {
    val haptics = LocalHapticFeedback.current
    val bg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    ClampedChromeDensity {
        Box(
            modifier = modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .selectable(
                    selected = selected,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    },
                    role = role
                ),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = bg,
                contentColor = fg,
                shape = RoundedCornerShape(8.dp)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Canonical flat Carbon Ink Primary CTA (10.dp radius, min 48.dp touch target).
 */
@Composable
fun PrimaryInkButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

/**
 * Canonical neutral grouped container with 12.dp outer radius (no card-in-card nesting).
 */
@Composable
fun GroupedHairlineList(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow),
        content = content
    )
}

/**
 * Quiet monochrome Switch honoring Material accessibility and Switch semantics.
 */
@Composable
fun QuietSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
            checkedTrackColor = MaterialTheme.colorScheme.primary,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            uncheckedBorderColor = Color.Transparent
        ),
        modifier = modifier
    )
}

/**
 * Monogram account avatar circle (human, tactile account trigger).
 */
@Composable
fun AccountMonogram(
    initial: String?,
    isActive: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentDescription: String = "Akun",
    modifier: Modifier = Modifier
) {
    val bg = if (isActive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceContainerHigh
    val fg = if (isActive) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface
    val content: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = (initial?.trim()?.firstOrNull()?.uppercaseChar()?.toString() ?: "A"),
                style = MaterialTheme.typography.labelLarge,
                color = fg
            )
        }
    }
    if (onClick != null) {
        IconButton(onClick = onClick, modifier = modifier.size(48.dp)) {
            content()
        }
    } else {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            content()
        }
    }
}

/**
 * Quiet calm entrance choreography.
 */
@Composable
fun StaggeredEntrance(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (index > 0) delay((index.coerceAtMost(4) * 20L))
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMedium))
    ) {
        content()
    }
}

@Composable
fun ExpressiveBackButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.size(48.dp)
    ) {
        Icon(
            imageVector = UnimalIcons.ArrowBack,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(UnimalIconSize.Lg)
        )
    }
}

@Composable
fun ScrollToTopFab(
    visible: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = scaleIn(
            animationSpec = spring(
                dampingRatio = UnimalMotion.SpatialFastDamping,
                stiffness = UnimalMotion.SpatialFastStiffness
            )
        ) + fadeIn(),
        exit = scaleOut(animationSpec = spring(stiffness = Spring.StiffnessMedium)) + fadeOut(),
        modifier = modifier
    ) {
        SmallFloatingActionButton(
            onClick = onClick,
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.testTag("scroll_to_top_fab")
        ) {
            Icon(
                imageVector = UnimalIcons.ChevronUp,
                contentDescription = contentDescription,
                modifier = Modifier.size(UnimalIconSize.Md)
            )
        }
    }
}

@Composable
fun AnimatedBookmarkIconButton(
    isBookmarked: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    inactiveTint: Color = MaterialTheme.colorScheme.outline
) {
    val semantic = LocalSemanticColors.current
    val haptics = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (isBookmarked) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = UnimalMotion.SpatialFastDamping,
            stiffness = UnimalMotion.SpatialFastStiffness
        ),
        label = "bookmark_scale"
    )
    IconButton(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        modifier = modifier
    ) {
        Icon(
            imageVector = if (isBookmarked) UnimalIcons.BookmarkActive else UnimalIcons.BookmarkOutline,
            contentDescription = contentDescription,
            tint = if (isBookmarked) semantic.warning else inactiveTint,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
        )
    }
}

@Composable
fun StatusBadge(
    label: String,
    containerColor: Color,
    contentColor: Color,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(6.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        ) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(12.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Quiet human sentence-case section heading (no ALL-CAPS mono spam).
 */
@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction, shape = MaterialTheme.shapes.small, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

/**
 * Quiet inline footnote / notice (replaces loud colored warning boxes everywhere).
 */
@Composable
fun SecureWarningBanner(
    title: String,
    body: String,
    isError: Boolean = false,
    icon: ImageVector = Icons.Outlined.WarningAmber,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticColors.current
    val tint = if (isError) MaterialTheme.colorScheme.error else semantic.warning
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isError) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.surfaceContainerLow
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(15.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    actionTestTag: String? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(28.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onAction,
                shape = MaterialTheme.shapes.medium,
                modifier = (if (actionTestTag != null) Modifier.testTag(actionTestTag) else Modifier).heightIn(min = 48.dp)
            ) {
                Text(actionLabel, maxLines = 1)
            }
        }
    }
}

@Composable
fun LoadingStateCard(
    message: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.secondary,
            strokeCap = StrokeCap.Round
        )
        Text(text = message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun ErrorStateCard(
    message: String,
    retryLabel: String? = null,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(17.dp)
            )
            Text(text = message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
        }
        if (retryLabel != null && onRetry != null) {
            OutlinedButton(onClick = onRetry, shape = MaterialTheme.shapes.small, modifier = Modifier.heightIn(min = 48.dp)) { Text(retryLabel) }
        }
    }
}

@Composable
fun SyncProgressCard(
    progress: RamaSyncProgress,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = progress.status != SyncStatus.IDLE,
        enter = expandVertically(spring(dampingRatio = UnimalMotion.SpatialDefaultDamping)) + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier
    ) {
        val semantic = LocalSemanticColors.current
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (progress.status) {
                            SyncStatus.RUNNING -> "Menyinkronkan RAMA · hal. ${progress.pagesProcessed}"
                            SyncStatus.PAUSED -> "Sinkronisasi dijeda · hal. ${progress.pagesProcessed}"
                            SyncStatus.COMPLETED -> "Sinkronisasi selesai · ${progress.pagesProcessed} hal."
                            SyncStatus.CANCELLED -> "Sinkronisasi dibatalkan"
                            SyncStatus.ERROR -> "Sinkronisasi bermasalah"
                            SyncStatus.IDLE -> ""
                        },
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "+${progress.recordsAdded} baru, ${progress.recordsUpdated} ubah, ${progress.recordsDeleted} hapus",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (progress.status == SyncStatus.COMPLETED) {
                    Icon(UnimalIcons.CheckCircle, contentDescription = null, tint = semantic.success, modifier = Modifier.size(UnimalIconSize.Sm))
                }
            }

            if (progress.status == SyncStatus.RUNNING) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    strokeCap = StrokeCap.Round
                )
            }

            if (!progress.lastErrorMessage.isNullOrBlank()) {
                Text(
                    text = progress.lastErrorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (progress.status == SyncStatus.RUNNING || progress.status == SyncStatus.PAUSED) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (progress.status == SyncStatus.RUNNING) {
                        OutlinedButton(
                            onClick = onPause,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.testTag("sync_pause_button").heightIn(min = 48.dp)
                        ) {
                            Icon(UnimalIcons.Pause, contentDescription = null, modifier = Modifier.size(UnimalIconSize.Sm))
                            Spacer(Modifier.width(4.dp))
                            Text("Jeda")
                        }
                    } else {
                        Button(
                            onClick = onResume,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.testTag("sync_resume_button").heightIn(min = 48.dp)
                        ) {
                            Icon(UnimalIcons.Play, contentDescription = null, modifier = Modifier.size(UnimalIconSize.Sm))
                            Spacer(Modifier.width(4.dp))
                            Text("Lanjut")
                        }
                    }
                    TextButton(
                        onClick = onCancel,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.testTag("sync_cancel_button").heightIn(min = 48.dp)
                    ) {
                        Icon(UnimalIcons.Stop, contentDescription = null, modifier = Modifier.size(UnimalIconSize.Sm))
                        Spacer(Modifier.width(4.dp))
                        Text("Batal")
                    }
                }
            }
        }
    }
}

/**
 * Clean Readwise/Scholar-inspired open-canvas publication row.
 */
@Composable
fun RamaRecordCard(
    record: RamaRecord,
    onClick: () -> Unit,
    onToggleBookmark: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val alpha by animateFloatAsState(
        targetValue = if (isPressed) 0.65f else 1f,
        animationSpec = spring(stiffness = UnimalMotion.SpatialFastStiffness),
        label = "rec_alpha"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { this.alpha = alpha }
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .testTag("rama_record_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = remember(record.titleClean) { RamaNormalizer.toAcademicTitleCase(record.titleClean) },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                val metaParts = buildList {
                    if (record.authors.isNotEmpty()) {
                        add(record.authors.first().display)
                    }
                    record.publicationYear?.let { add(it.toString()) }
                    record.qualificationLevel?.let { add(it.name) }
                    if (!record.prodiName.isNullOrBlank()) {
                        add(record.prodiName)
                    }
                }.joinToString(" · ")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (record.tier == AttachmentTier.FULL_PDF) {
                        val pdfFullLabel = stringResource(R.string.rama_pdf_full_available)
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(semantic.success)
                                .semantics { contentDescription = pdfFullLabel }
                        )
                    }
                    Text(
                        text = metaParts.ifBlank { "Repositori RAMA" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            AnimatedBookmarkIconButton(
                isBookmarked = record.isBookmarked,
                contentDescription = if (record.isBookmarked) "Hapus bookmark" else "Bookmark karya",
                onClick = onToggleBookmark,
                modifier = Modifier.testTag("bookmark_button")
            )
        }
        HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)
    }
}

@Composable
fun AttachmentRow(
    attachment: RamaAttachment,
    isDownloading: Boolean,
    downloadProgress: id.ac.unimal.unimalone.rama.DownloadProgress? = null,
    downloadError: String? = null,
    isRamaSignedIn: Boolean = false,
    hasSavedRamaAccount: Boolean = false,
    onDownloadOrOpen: () -> Unit,
    onCancelDownload: (() -> Unit)? = null,
    onRetryDownload: (() -> Unit)? = null,
    onSummarizeAttachment: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticColors.current
    val isPublic = attachment.accessRights == AccessRights.PUBLIC
    val isUnlockedViaSession = !isPublic && isRamaSignedIn
    val canAutoUnlock = !isPublic && (isRamaSignedIn || hasSavedRamaAccount)
    val isDownloaded = attachment.localPath?.let { java.io.File(it).exists() } == true
    val extLower = attachment.extension.lowercase()
    val isImage = extLower in setOf("jpg", "jpeg", "png")
    val isWordDoc = extLower in setOf("doc", "docx")
    val canSummarize = onSummarizeAttachment != null &&
        (isPublic || canAutoUnlock || isDownloaded) &&
        (extLower == "pdf" || extLower == "docx")

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onDownloadOrOpen)
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = when {
                    isImage -> Icons.Outlined.Image
                    isPublic -> Icons.Outlined.Description
                    canAutoUnlock -> Icons.Outlined.LockOpen
                    else -> Icons.Outlined.Lock
                },
                contentDescription = null,
                tint = when {
                    downloadError != null -> MaterialTheme.colorScheme.error
                    isPublic -> MaterialTheme.colorScheme.secondary
                    canAutoUnlock -> semantic.success
                    else -> semantic.warning
                },
                modifier = Modifier.size(19.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = attachment.fileName,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitleText = when {
                    isDownloading -> {
                        val p = downloadProgress
                        if (p != null && p.downloadedBytes > 0L) {
                            val dl = formatCompactBytes(p.downloadedBytes)
                            val tot = if (p.totalBytes > 0L) " / ${formatCompactBytes(p.totalBytes)}" else ""
                            val pct = p.percent?.let { " · $it%" } ?: ""
                            "Mengunduh $dl$tot$pct"
                        } else {
                            "Menghubungkan ke server RAMA…"
                        }
                    }
                    isDownloaded && isImage -> "Tersimpan · pratinjau gambar aman"
                    isDownloaded && isWordDoc -> "Tersimpan · buka di aplikasi Word/Dokumen"
                    isDownloaded -> "Tersimpan di perangkat"
                    isImage && isPublic -> "Publik · pratinjau gambar (${extLower.uppercase()})"
                    isWordDoc && isPublic -> "Publik · buka eksternal (${extLower.uppercase()})"
                    isPublic -> "Publik · siap diunduh"
                    isUnlockedViaSession -> "Terbuka via akun RAMA"
                    hasSavedRamaAccount -> "Siap dibuka via akun RAMA tersimpan"
                    attachment.accessRights == AccessRights.RESTRICTED -> "Terkunci · perlu login RAMA"
                    else -> "Akses terbatas / embargo"
                }
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = when {
                        isDownloading -> MaterialTheme.colorScheme.primary
                        isDownloaded || canAutoUnlock -> semantic.success
                        isPublic -> MaterialTheme.colorScheme.onSurfaceVariant
                        else -> semantic.warning
                    }
                )
                if (isDownloading) {
                    val fraction = downloadProgress?.percent?.let { it / 100f }
                    if (fraction != null) {
                        LinearProgressIndicator(
                            progress = { fraction.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            strokeCap = StrokeCap.Round
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            strokeCap = StrokeCap.Round
                        )
                    }
                }
            }
            if (canSummarize && !isDownloading) {
                IconButton(
                    onClick = { onSummarizeAttachment() },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Summarize,
                        contentDescription = stringResource(R.string.cd_summarize_doc),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            if (isDownloading) {
                IconButton(
                    onClick = { onCancelDownload?.invoke() },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("attachment_cancel_button")
                ) {
                    Icon(
                        imageVector = UnimalIcons.Close,
                        contentDescription = stringResource(R.string.cd_cancel_download),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(UnimalIconSize.Md)
                    )
                }
            } else {
                Icon(
                    imageVector = if (isDownloaded) Icons.AutoMirrored.Outlined.OpenInNew else Icons.Outlined.Download,
                    contentDescription = if (isDownloaded) "Buka lampiran" else "Unduh lampiran",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
        if (!isDownloading && !downloadError.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = downloadError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f)
                )
                if (onRetryDownload != null) {
                    TextButton(
                        onClick = onRetryDownload,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("attachment_retry_button")
                    ) {
                        Icon(
                            imageVector = UnimalIcons.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(UnimalIconSize.Sm)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Coba Lagi")
                    }
                }
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)
    }
}

private fun formatCompactBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(java.util.Locale.US, "%.0f KB", kb)
    val mb = kb / 1024.0
    return String.format(java.util.Locale.US, "%.2f MB", mb)
}

@Composable
fun ConfirmationDialog(
    title: String,
    body: String,
    confirmLabel: String,
    dismissLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isDestructive: Boolean = false
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(body, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.testTag("dialog_confirm_button").heightIn(min = 48.dp)
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.testTag("dialog_cancel_button").heightIn(min = 48.dp)
            ) {
                Text(dismissLabel)
            }
        }
    )
}

/**
 * Scroll state yang bertahan melewati rotasi dan process-death lewat
 * SaveableStateRegistry (Fase 1 audit U-01): posisi gulir layar tidak lagi
 * reset hanya karena layar diputar atau proses dibunuh sistem.
 */
@Composable
fun rememberSaveableScrollState(initial: Int = 0): ScrollState =
    rememberSaveable(saver = ScrollState.Saver) { ScrollState(initial) }

/**
 * Gulir-ke-field-aktif untuk semua formulir alat (bukti rollout X13/Fase 1):
 * setiap field yang menerima fokus dibawa ke tampilan lewat
 * BringIntoViewRequester sehingga field aktif tidak tertutup keyboard atau
 * terpotong di luar viewport kontainer gulir (LazyColumn/Column scroll).
 * Tanpa efek samping lain — aman dipasang pada setiap TextField formulir.
 */
@Composable
fun Modifier.bringFieldIntoViewOnFocus(): Modifier {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    return this
        .bringIntoViewRequester(bringIntoViewRequester)
        .onFocusChanged { state ->
            if (state.isFocused) {
                scope.launch { runCatching { bringIntoViewRequester.bringIntoView() } }
            }
        }
}

/**
 * Autofocus field pertama formulir alat + gulir-ke-field-aktif: meminta fokus
 * sekali saat field pertama kali terkomposisi, lalu berlaku sama seperti
 * [bringFieldIntoViewOnFocus] untuk pemindahan fokus berikutnya. Pola sama
 * dengan autofocus SampleSize (batch awal Fase 1), kini generik untuk semua
 * formulir alat — [requester] dideklarasikan pemanggil via `remember`.
 */
@Composable
fun Modifier.autoFocusFieldOnShow(requester: FocusRequester): Modifier {
    LaunchedEffect(Unit) { runCatching { requester.requestFocus() } }
    return this.focusRequester(requester).bringFieldIntoViewOnFocus()
}
