/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature

/**
 * Beranda ringkas yang langsung nunjukin tile status penting dan pintasan aksi harian mahasiswa tanpa bikin layar penuh sesak.
 */

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Search
import id.ac.unimal.unimalone.design.UnimalIconSize
import id.ac.unimal.unimalone.design.UnimalIcons
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import id.ac.unimal.unimalone.academic.AcademicEngine
import id.ac.unimal.unimalone.app.ExternalIntentHelper
import id.ac.unimal.unimalone.design.AccountMonogram
import id.ac.unimal.unimalone.design.GroupedHairlineList
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.ScrollToTopFab
import id.ac.unimal.unimalone.design.SectionHeader
import id.ac.unimal.unimalone.design.SyncProgressCard
import id.ac.unimal.unimalone.design.TabularNumericStyle
import id.ac.unimal.unimalone.domain.AppLanguage
import id.ac.unimal.unimalone.domain.AppSettings
import id.ac.unimal.unimalone.domain.CampusLink
import id.ac.unimal.unimalone.domain.GpaCourseItem
import id.ac.unimal.unimalone.domain.PortalParseStatus
import id.ac.unimal.unimalone.domain.PortalSelectorProfile
import id.ac.unimal.unimalone.domain.RamaSyncProgress
import id.ac.unimal.unimalone.domain.RamaSyncState
import id.ac.unimal.unimalone.domain.RetakePolicy
import id.ac.unimal.unimalone.domain.ScheduleEntry
import id.ac.unimal.unimalone.security.AccountService
import id.ac.unimal.unimalone.security.AccountSummary
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    settings: AppSettings,
    syncState: RamaSyncState,
    syncProgress: RamaSyncProgress,
    bookmarkCount: Int,
    schedules: List<ScheduleEntry>,
    gradeCount: Int,
    activeGpaCourses: List<GpaCourseItem>,
    retakePolicy: RetakePolicy,
    portalProfile: PortalSelectorProfile,
    campusDirectory: List<CampusLink>,
    accounts: List<AccountSummary>,
    onQuickSync: () -> Unit,
    onPauseSync: () -> Unit,
    onResumeSync: () -> Unit,
    onCancelSync: () -> Unit,
    onOpenRama: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenPortal: () -> Unit,
    onOpenTools: () -> Unit,
    onOpenAccounts: (AccountService) -> Unit,
    onOpenAiAssistant: () -> Unit
) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val gpaResult = remember(activeGpaCourses, retakePolicy) {
        if (activeGpaCourses.isNotEmpty()) AcademicEngine.calculateGpa(activeGpaCourses, retakePolicy) else null
    }
    val activePortal = remember(accounts) {
        accounts.firstOrNull { it.service == AccountService.PORTAL && it.isActive }
    }
    val activeRama = remember(accounts) {
        accounts.firstOrNull { it.service == AccountService.RAMA && it.isActive }
    }
    val primaryAccount = activePortal ?: activeRama
    val dateLabel = remember(settings.language) {
        val locale = if (settings.language == AppLanguage.ENGLISH) Locale.ENGLISH else Locale.forLanguageTag("id-ID")
        SimpleDateFormat("EEEE, d MMM", locale).format(Date())
    }
    val showScrollTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 1 || listState.firstVisibleItemScrollOffset > 380 }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Pure bare porcelain/carbon header (zero colored hero slab)
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle),
                            color = MaterialTheme.colorScheme.outline
                        )
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onQuickSync,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("home_sync_button")
                        ) {
                            Icon(
                                imageVector = UnimalIcons.Sync,
                                contentDescription = stringResource(R.string.action_sync),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(UnimalIconSize.Md)
                            )
                        }
                        AccountMonogram(
                            initial = primaryAccount?.label ?: primaryAccount?.username,
                            isActive = primaryAccount != null,
                            onClick = { onOpenAccounts(AccountService.PORTAL) },
                            contentDescription = stringResource(R.string.accounts_title),
                            modifier = Modifier.testTag("home_accounts_button")
                        )
                    }
                }
            }

            // Quiet borderless search trigger straight to RAMA
            item(key = "search_trigger") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .clickable(onClick = onOpenRama)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.rama_search_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.outline,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Live sync progress only when active
            item(key = "sync_progress") {
                SyncProgressCard(
                    progress = syncProgress,
                    onPause = onPauseSync,
                    onResume = onResumeSync,
                    onCancel = onCancelSync
                )
            }

            // Quiet next class strip (Things 3 style)
            item(key = "next_class") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(
                        title = stringResource(R.string.home_next_class_title),
                        actionLabel = stringResource(R.string.nav_portal),
                        onAction = onOpenPortal
                    )
                    if (schedules.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .clickable(onClick = onOpenPortal)
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.home_next_class_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = UnimalIcons.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(UnimalIconSize.Sm)
                            )
                        }
                    } else {
                        val upcoming = AcademicEngine.findNextUpcomingClass(schedules) ?: schedules.first()
                        val dayLabel = if (settings.language == AppLanguage.ENGLISH) upcoming.dayOfWeek.labelEn else upcoming.dayOfWeek.labelId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .clickable(onClick = onOpenPortal)
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.width(52.dp),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = upcoming.startTime ?: "—",
                                    style = MaterialTheme.typography.titleSmall.merge(TabularNumericStyle),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = upcoming.endTime ?: "—",
                                    style = MaterialTheme.typography.labelSmall.merge(TabularNumericStyle),
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = upcoming.courseName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildList {
                                        add(dayLabel)
                                        upcoming.room?.let { add(it) }
                                        upcoming.lecturer?.let { add(it) }
                                    }.joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Quiet Swiss 2x2 Summary Tile Grid (monochrome icons, zero colored icon boxes)
            item(key = "summary_grid") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SummaryTile(
                            icon = Icons.Outlined.AutoStories,
                            value = "${syncState.totalLocalRecords}",
                            label = stringResource(R.string.home_rama_local_label),
                            footnote = syncState.lastSyncAtUtc?.take(10) ?: stringResource(R.string.home_last_sync_never),
                            isActive = syncState.totalLocalRecords > 0,
                            onClick = onOpenRama,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryTile(
                            icon = Icons.Outlined.Calculate,
                            value = if (gpaResult != null) String.format(Locale.US, "%.2f", gpaResult.gpa) else "—",
                            label = stringResource(R.string.home_gpa_sim_label),
                            footnote = if (gpaResult != null) "${gpaResult.totalCredits} SKS" else "Belum diisi",
                            isActive = gpaResult != null,
                            onClick = onOpenTools,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SummaryTile(
                            icon = UnimalIcons.BookmarkOutline,
                            value = "$bookmarkCount",
                            label = stringResource(R.string.quick_bookmarks),
                            footnote = stringResource(if (bookmarkCount == 0) R.string.home_tile_empty else R.string.home_tile_saved),
                            isActive = bookmarkCount > 0,
                            onClick = onOpenBookmarks,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryTile(
                            icon = Icons.Outlined.ManageAccounts,
                            value = "${accounts.size}",
                            label = stringResource(R.string.quick_accounts),
                            footnote = primaryAccount?.label ?: "Belum ada",
                            isActive = primaryAccount != null,
                            onClick = { onOpenAccounts(AccountService.PORTAL) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Canonical Grouped Hairline List — Alat & layanan
            item(key = "services_group") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = if (settings.language == AppLanguage.ENGLISH) "Tools & services" else "Alat & layanan")
                    GroupedHairlineList {
                        GroupedActionRow(
                            icon = Icons.Outlined.Forum,
                            title = stringResource(R.string.home_ai_card_title),
                            subtitle = stringResource(R.string.home_ai_card_desc),
                            onClick = onOpenAiAssistant,
                            modifier = Modifier.testTag("home_ai_card")
                        )
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = semantic.hairline,
                            modifier = Modifier.padding(start = 48.dp)
                        )
                        GroupedActionRow(
                            icon = Icons.Outlined.School,
                            title = stringResource(R.string.nav_portal),
                            subtitle = if (gradeCount > 0) "$gradeCount nilai tersimpan lokal" else stringResource(R.string.home_portal_unverified),
                            trailingValue = if (portalProfile.status == PortalParseStatus.VERIFIED) "Terhubung" else "Browser",
                            trailingColor = if (portalProfile.status == PortalParseStatus.VERIFIED) semantic.success else MaterialTheme.colorScheme.outline,
                            onClick = onOpenPortal
                        )
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = semantic.hairline,
                            modifier = Modifier.padding(start = 48.dp)
                        )
                        GroupedActionRow(
                            icon = Icons.AutoMirrored.Outlined.TrendingUp,
                            title = if (settings.language == AppLanguage.ENGLISH) "Target GPA & tools" else "Kalkulator target IPK",
                            subtitle = if (settings.language == AppLanguage.ENGLISH) "GPA scenarios, cache, and campus links" else "Skenario IPK, cache, dan utilitas kampus",
                            onClick = onOpenTools
                        )
                    }
                }
            }

            // Official Campus Directory — clean grouped rows
            item(key = "directory_group") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = stringResource(R.string.home_shortcuts_title))
                    GroupedHairlineList {
                        campusDirectory.forEachIndexed { idx, link ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        ExternalIntentHelper.openCampusUrl(context, link.url, settings.allowPortalHttp)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        text = link.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (settings.language == AppLanguage.ENGLISH) link.subtitleEn else link.subtitleId,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            if (idx < campusDirectory.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = semantic.hairline,
                                    modifier = Modifier.padding(start = 14.dp)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(Modifier.height(16.dp))
            }
        }

        ScrollToTopFab(
            visible = showScrollTop,
            contentDescription = if (settings.language == AppLanguage.ENGLISH) "Scroll to top" else "Kembali ke atas",
            onClick = { scope.launch { listState.animateScrollToItem(0) } },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }
}

@Composable
private fun SummaryTile(
    icon: ImageVector,
    value: String,
    label: String,
    footnote: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticColors.current
    Column(
        modifier = modifier
            .heightIn(min = 96.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isActive) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(semantic.success)
                    )
                }
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall.merge(TabularNumericStyle).copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = footnote,
                style = MaterialTheme.typography.labelSmall.merge(TabularNumericStyle),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GroupedActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingValue: String? = null,
    trailingColor: Color = MaterialTheme.colorScheme.outline
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!trailingValue.isNullOrBlank()) {
            Text(
                text = trailingValue,
                style = MaterialTheme.typography.labelMedium,
                color = trailingColor,
                maxLines = 1
            )
        }
        Icon(
            imageVector = UnimalIcons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(UnimalIconSize.Sm)
        )
    }
}
