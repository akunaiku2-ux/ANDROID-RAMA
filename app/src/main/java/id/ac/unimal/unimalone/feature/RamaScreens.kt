/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature

/**
 * Layar jelajah daftar dan detail repositori RAMA Unimal lengkap sama filter bertingkat, badge akses, progres unduhan lampiran, dan ekspor sitasi cepat.
 */

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Summarize
import id.ac.unimal.unimalone.design.UnimalIconSize
import id.ac.unimal.unimalone.design.UnimalIcons
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import id.ac.unimal.unimalone.design.rememberSaveableScrollState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import id.ac.unimal.unimalone.app.ExternalIntentHelper
import id.ac.unimal.unimalone.design.AccountMonogram
import id.ac.unimal.unimalone.design.AnimatedBookmarkIconButton
import id.ac.unimal.unimalone.design.AttachmentRow
import id.ac.unimal.unimalone.design.EmptyStateCard
import id.ac.unimal.unimalone.design.ExpressiveBackButton
import id.ac.unimal.unimalone.design.LoadingStateCard
import id.ac.unimal.unimalone.design.LocalReducedMotion
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.LoraFontFamily
import id.ac.unimal.unimalone.design.MinimalFilterPill
import id.ac.unimal.unimalone.design.RamaRecordCard
import id.ac.unimal.unimalone.design.ScrollToTopFab
import id.ac.unimal.unimalone.design.SectionHeader
import id.ac.unimal.unimalone.design.SecureWarningBanner
import id.ac.unimal.unimalone.design.SwissSegmentedControl
import id.ac.unimal.unimalone.design.SyncProgressCard
import id.ac.unimal.unimalone.design.TabularNumericStyle
import id.ac.unimal.unimalone.domain.AccessRights
import id.ac.unimal.unimalone.domain.AttachmentTier
import id.ac.unimal.unimalone.domain.QualificationLevel
import id.ac.unimal.unimalone.domain.RamaAttachment
import id.ac.unimal.unimalone.domain.RamaRecord
import id.ac.unimal.unimalone.domain.RamaSearchQuery
import id.ac.unimal.unimalone.domain.RamaSearchResult
import id.ac.unimal.unimalone.domain.RamaSessionState
import id.ac.unimal.unimalone.domain.RamaSortOption
import id.ac.unimal.unimalone.domain.RamaSyncProgress
import id.ac.unimal.unimalone.domain.SyncMode
import id.ac.unimal.unimalone.rama.RamaNormalizer
import id.ac.unimal.unimalone.security.AccountService
import id.ac.unimal.unimalone.security.AccountSummary
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RamaListScreen(
    query: RamaSearchQuery,
    result: RamaSearchResult,
    isSearching: Boolean,
    syncProgress: RamaSyncProgress,
    accounts: List<AccountSummary>,
    ramaSessionState: RamaSessionState = RamaSessionState(),
    onQueryChange: ((RamaSearchQuery) -> RamaSearchQuery) -> Unit,
    onResetFilters: () -> Unit = {},
    onRefreshLiveFilters: () -> Unit = {},
    onLoadMore: () -> Unit,
    onRecordClick: (RamaRecord) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onStartSync: (SyncMode) -> Unit,
    onPauseSync: () -> Unit,
    onResumeSync: () -> Unit,
    onCancelSync: () -> Unit,
    onOpenAccounts: () -> Unit,
    onLoadMoreLive: () -> Unit = {},
    onSyncLiveToOffline: () -> Unit = {}
) {
    val semantic = LocalSemanticColors.current
    var showSyncSheet by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val activeRama = remember(accounts) {
        accounts.firstOrNull { it.service == AccountService.RAMA && it.isActive }
    }
    val showScrollTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 3 }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 36.dp)
        ) {
            // Flat clean Readwise/Linear header
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = stringResource(R.string.rama_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.rama_results_count, result.totalCount),
                            style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle),
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { showSyncSheet = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("rama_sync_fab")
                        ) {
                            Icon(
                                imageVector = UnimalIcons.Sync,
                                contentDescription = stringResource(R.string.action_sync),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(UnimalIconSize.Md)
                            )
                        }
                        AccountMonogram(
                            initial = activeRama?.label ?: activeRama?.username,
                            isActive = activeRama != null,
                            onClick = onOpenAccounts,
                            contentDescription = stringResource(R.string.accounts_title),
                            modifier = Modifier.testTag("rama_accounts_button")
                        )
                    }
                }
            }

            // Borderless soft search field
            item(key = "search_bar") {
                TextField(
                    value = query.text,
                    onValueChange = { text -> onQueryChange { it.copy(text = text, offset = 0) } },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.rama_search_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.outline,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    trailingIcon = {
                        if (query.text.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange { it.copy(text = "", offset = 0) } }) {
                                Icon(
                                    imageVector = UnimalIcons.Close,
                                    contentDescription = stringResource(R.string.rama_clear_search),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(UnimalIconSize.Sm)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rama_search_input")
                )
                Spacer(Modifier.height(12.dp))
            }

            // Row 1: status/collection filter pills (Carbon Ink active, neutral well inactive)
            item(key = "filter_pills") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            MinimalFilterPill(
                                label = stringResource(if (query.publishedOnly) R.string.rama_filter_published else R.string.rama_filter_all_status),
                                selected = query.publishedOnly,
                                onClick = { onQueryChange { it.copy(publishedOnly = !it.publishedOnly) } }
                            )
                        }
                        item {
                            MinimalFilterPill(
                                label = stringResource(R.string.rama_filter_bookmark),
                                selected = query.bookmarkedOnly,
                                onClick = { onQueryChange { it.copy(bookmarkedOnly = !it.bookmarkedOnly) } }
                            )
                        }
                        item {
                            MinimalFilterPill(
                                label = stringResource(R.string.rama_filter_full_pdf),
                                selected = query.tier == AttachmentTier.FULL_PDF,
                                onClick = {
                                    onQueryChange {
                                        it.copy(tier = if (it.tier == AttachmentTier.FULL_PDF) null else AttachmentTier.FULL_PDF)
                                    }
                                }
                            )
                        }
                        item {
                            val nextSort = when (query.sort) {
                                RamaSortOption.NEWEST_YEAR -> RamaSortOption.OLDEST_YEAR
                                RamaSortOption.OLDEST_YEAR -> RamaSortOption.TITLE_ASC
                                RamaSortOption.TITLE_ASC -> RamaSortOption.RECENTLY_UPDATED
                                RamaSortOption.RECENTLY_UPDATED -> RamaSortOption.NEWEST_YEAR
                            }
                            val sortLabel = stringResource(
                                when (query.sort) {
                                    RamaSortOption.NEWEST_YEAR -> R.string.rama_sort_newest
                                    RamaSortOption.OLDEST_YEAR -> R.string.rama_sort_oldest
                                    RamaSortOption.TITLE_ASC -> R.string.rama_sort_title_asc
                                    RamaSortOption.RECENTLY_UPDATED -> R.string.rama_sort_updated
                                }
                            )
                            MinimalFilterPill(
                                label = sortLabel,
                                selected = query.sort != RamaSortOption.NEWEST_YEAR,
                                onClick = { onQueryChange { it.copy(sort = nextSort) } }
                            )
                        }
                    }

                    // Row 2: joined Segmented Control for degree level (Semua | D3 | S1 | S2 | S3)
                    val levelOptions = listOf(null, QualificationLevel.D3, QualificationLevel.S1, QualificationLevel.S2, QualificationLevel.S3)
                    val allShortLabel = stringResource(R.string.rama_filter_all_short)
                    val levelLabels = levelOptions.map { it?.name ?: allShortLabel }
                    val selectedLevelIndex = levelOptions.indexOf(query.level).coerceAtLeast(0)
                    SwissSegmentedControl(
                        options = levelLabels,
                        selectedIndex = selectedLevelIndex,
                        onSelect = { idx -> onQueryChange { it.copy(level = levelOptions[idx]) } },
                        modifier = Modifier.testTag("rama_level_segmented")
                    )
                }
            }

            item(key = "cascading_filters") {
                Spacer(Modifier.height(10.dp))
                CascadingRamaFilters(
                    selectedFaculty = query.facultyName,
                    selectedProdi = query.prodiName,
                    selectedYear = query.year,
                    availableFaculties = result.availableFaculties,
                    availableProdi = result.availableProdi,
                    availableYears = result.availableYears,
                    yearsFromWeb = result.yearsFromWeb,
                    isLoadingLiveYears = result.isLoadingLiveYears,
                    isLoadingLiveRecords = result.isLoadingLiveRecords,
                    onSelectFaculty = { fac ->
                        onQueryChange { it.copy(facultyName = fac, prodiName = null, year = null) }
                    },
                    onSelectProdi = { prodi ->
                        onQueryChange { it.copy(prodiName = prodi, year = null) }
                    },
                    onSelectYear = { yr ->
                        onQueryChange { it.copy(year = yr) }
                    },
                    onRefreshLive = onRefreshLiveFilters,
                    onReset = onResetFilters
                )
            }

            item(key = "sync_progress") {
                SyncProgressCard(
                    progress = syncProgress,
                    onPause = onPauseSync,
                    onResume = onResumeSync,
                    onCancel = onCancelSync,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }

            item(key = "live_diagnostic_and_cache") {
                if (!result.liveDiagnostic.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    SecureWarningBanner(
                        title = stringResource(R.string.rama_live_diagnostic_title),
                        body = result.liveDiagnostic,
                        isError = false
                    )
                }
                if (result.liveTotalCount > 0 && result.records.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = onSyncLiveToOffline,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("rama_cache_live_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CloudSync,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.rama_save_offline),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1
                                )
                            }
                        }
                        if (result.liveHasMore) {
                            Surface(
                                onClick = onLoadMoreLive,
                                enabled = !result.isLoadingLiveRecords,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("rama_load_more_live_button")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                    Text(
                                        text = stringResource(if (result.isLoadingLiveRecords) R.string.rama_loading_short else R.string.rama_load_more_live),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "divider_top") {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)
            }

            if (isSearching && result.records.isEmpty()) {
                item(key = "loading") { LoadingStateCard(stringResource(R.string.state_loading)) }
            } else if (result.records.isEmpty()) {
                item(key = "empty") {
                    EmptyStateCard(
                        icon = Icons.Outlined.AutoStories,
                        title = stringResource(R.string.rama_empty_title),
                        description = stringResource(R.string.rama_empty_desc),
                        actionLabel = stringResource(R.string.rama_sync_quick),
                        onAction = { onStartSync(SyncMode.QUICK_90_DAYS) },
                        actionTestTag = "rama_empty_sync_button"
                    )
                }
            } else {
                items(result.records, key = { it.oaiIdentifier }) { record ->
                    RamaRecordCard(
                        record = record,
                        onClick = { onRecordClick(record) },
                        onToggleBookmark = { onToggleBookmark(record.oaiIdentifier) },
                        modifier = if (LocalReducedMotion.current) Modifier else Modifier.animateItem()
                    )
                }
                if (result.records.size < result.totalCount) {
                    item(key = "load_more") {
                        Spacer(Modifier.height(16.dp))
                        Surface(
                            onClick = onLoadMore,
                            enabled = !isSearching,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("rama_load_more_button")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 12.dp)) {
                                Text(
                                    text = if (isSearching) stringResource(R.string.state_loading)
                                    else stringResource(R.string.rama_load_more_fmt, result.records.size, result.totalCount),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        ScrollToTopFab(
            visible = showScrollTop,
            contentDescription = stringResource(R.string.rama_scroll_top),
            onClick = { scope.launch { listState.animateScrollToItem(0) } },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }

    if (showSyncSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSyncSheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(stringResource(R.string.rama_sync_sheet_title), style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = stringResource(R.string.rama_sync_sheet_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = {
                        showSyncSheet = false
                        onStartSync(SyncMode.QUICK_90_DAYS)
                    },
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("sync_quick_button")
                ) {
                    Icon(Icons.Outlined.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.rama_sync_quick))
                }
                Surface(
                    onClick = {
                        showSyncSheet = false
                        onStartSync(SyncMode.INCREMENTAL)
                    },
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("sync_incremental_button")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 12.dp)) {
                        Text(
                            text = stringResource(R.string.rama_sync_incremental),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Surface(
                    onClick = {
                        showSyncSheet = false
                        onStartSync(SyncMode.FULL)
                    },
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("sync_full_button")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 12.dp)) {
                        Text(
                            text = stringResource(R.string.rama_sync_full),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RamaDetailScreen(
    record: RamaRecord,
    advisorRecords: List<RamaRecord>,
    downloadingAttachmentUrl: String?,
    downloadProgressMap: Map<String, id.ac.unimal.unimalone.rama.DownloadProgress> = emptyMap(),
    downloadErrorsMap: Map<String, id.ac.unimal.unimalone.core.AppError> = emptyMap(),
    allowPortalHttp: Boolean,
    ramaSessionState: RamaSessionState = RamaSessionState(),
    hasSavedRamaAccount: Boolean = false,
    onBack: () -> Unit,
    onToggleBookmark: () -> Unit,
    onAdvisorClick: (String) -> Unit,
    onAdvisorRecordClick: (RamaRecord) -> Unit,
    onDownloadOrOpen: (RamaAttachment) -> Unit,
    onCancelDownload: (String) -> Unit = {},
    onExportCitation: (String) -> Unit,
    onSummarizeWithAi: (RamaRecord, RamaAttachment?) -> Unit,
    onOpenRamaAccounts: () -> Unit = {},
    onReconnectRama: () -> Unit = {}
) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    var activeAdvisorSheet by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Quiet minimal top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ExpressiveBackButton(
                contentDescription = stringResource(R.string.action_back),
                onClick = onBack,
                modifier = Modifier.testTag("detail_back_button")
            )
            Text(
                text = stringResource(R.string.rama_detail_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
            )
            AnimatedBookmarkIconButton(
                isBookmarked = record.isBookmarked,
                contentDescription = stringResource(R.string.rama_bookmark_cd),
                onClick = onToggleBookmark,
                inactiveTint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("detail_bookmark_button")
            )
        }
        HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberSaveableScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Quiet single-line publication metadata
                val metaLine = buildList {
                    record.qualificationLevel?.let { add(it.name) }
                    add(record.status.name.lowercase().replaceFirstChar { it.uppercase() })
                    record.publicationYear?.let { add(it.toString()) }
                    add(record.source.name)
                }.joinToString(" · ")
                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )

                // Authentic academic serif reserved specifically for thesis/paper title
                val normalizedTitle = remember(record.titleClean) {
                    RamaNormalizer.toAcademicTitleCase(record.titleClean)
                }
                Text(
                    text = normalizedTitle,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = LoraFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 32.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (record.titleIsOcrNoisy) {
                    SecureWarningBanner(
                        title = stringResource(R.string.rama_ocr_noise_title),
                        body = stringResource(R.string.rama_detail_ocr_warning)
                    )
                }

                // Author & Prodi metadata
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = record.authors.joinToString(", ") { it.display }.ifBlank { stringResource(R.string.rama_no_author) },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!record.prodiName.isNullOrBlank()) {
                        Text(
                            text = "${record.prodiName}${record.prodiCode?.let { " ($it)" } ?: ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = record.oaiIdentifier,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }

                // Clean AI CTA + borderless citation pills
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onSummarizeWithAi(record, null) },
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("detail_ai_summary_button")
                    ) {
                        Icon(Icons.Outlined.Summarize, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.rama_detail_ai_summary))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CitationPill(
                            label = stringResource(R.string.rama_detail_export_ris),
                            onClick = { onExportCitation("RIS") },
                            modifier = Modifier.weight(1f).testTag("export_ris_button")
                        )
                        CitationPill(
                            label = stringResource(R.string.rama_detail_export_bibtex),
                            onClick = { onExportCitation("BIBTEX") },
                            modifier = Modifier.weight(1f).testTag("export_bibtex_button")
                        )
                        CitationPill(
                            label = stringResource(R.string.rama_detail_export_csv),
                            onClick = { onExportCitation("CSV") },
                            modifier = Modifier.weight(1f).testTag("export_csv_button")
                        )
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)

                // Calm reading measure abstract
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = stringResource(R.string.rama_detail_abstract))
                    Text(
                        text = record.abstractClean?.ifBlank { null } ?: stringResource(R.string.rama_no_abstract),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.5.sp,
                            lineHeight = 25.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (record.advisors.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader(title = stringResource(R.string.rama_detail_advisors))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            record.advisors.forEach { adv ->
                                MinimalFilterPill(
                                    label = adv.display,
                                    selected = false,
                                    onClick = {
                                        onAdvisorClick(adv.display)
                                        activeAdvisorSheet = adv.display
                                    }
                                )
                            }
                        }
                    }
                }

                if (record.subjects.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader(title = stringResource(R.string.rama_detail_subjects))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            record.subjects.forEach { subj ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        text = subj.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionHeader(title = stringResource(R.string.rama_detail_attachments))
                    val hasLocked = record.attachments.any { it.accessRights != AccessRights.PUBLIC }
                    if (hasLocked) {
                        val isSignedIn = ramaSessionState.isSignedIn
                        val bannerColor = if (isSignedIn) semantic.successContainer else MaterialTheme.colorScheme.surfaceContainerLow
                        val bannerTint = if (isSignedIn) semantic.success else MaterialTheme.colorScheme.primary
                        val bannerText = when {
                            isSignedIn -> stringResource(R.string.rama_session_active, ramaSessionState.accountLabel ?: "saved")
                            hasSavedRamaAccount -> stringResource(R.string.rama_session_saved)
                            else -> stringResource(R.string.rama_session_prompt)
                        }
                        Surface(
                            onClick = {
                                if (hasSavedRamaAccount && !isSignedIn) onReconnectRama()
                                else onOpenRamaAccounts()
                            },
                            color = bannerColor,
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("detail_rama_login_prompt")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LockOpen,
                                    contentDescription = null,
                                    tint = bannerTint,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = bannerText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSignedIn) semantic.onSuccessContainer else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    if (record.attachments.isEmpty()) {
                        Text(
                            text = stringResource(R.string.rama_no_attachments),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Spacer(Modifier.height(2.dp))
                        HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)
                        record.attachments.forEach { att ->
                            val isActiveDl = downloadingAttachmentUrl == att.url || downloadProgressMap.containsKey(att.url)
                            AttachmentRow(
                                attachment = att,
                                isDownloading = isActiveDl,
                                downloadProgress = downloadProgressMap[att.url],
                                downloadError = downloadErrorsMap[att.url]?.userMessage,
                                isRamaSignedIn = ramaSessionState.isSignedIn,
                                hasSavedRamaAccount = hasSavedRamaAccount,
                                onDownloadOrOpen = { onDownloadOrOpen(att) },
                                onCancelDownload = { onCancelDownload(att.url) },
                                onRetryDownload = { onDownloadOrOpen(att) },
                                onSummarizeAttachment = { onSummarizeWithAi(record, att) }
                            )
                        }
                    }
                }

                record.eprintUrl?.let { sourceUrl ->
                    Surface(
                        onClick = { ExternalIntentHelper.openCampusUrl(context, sourceUrl, allowPortalHttp) },
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("detail_open_source_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.rama_detail_source),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.rama_source_footer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (activeAdvisorSheet != null) {
        val advisorName = activeAdvisorSheet.orEmpty()
        val topics = remember(advisorRecords) { RamaNormalizer.aggregateAdvisorTopics(advisorRecords, 10) }
        ModalBottomSheet(
            onDismissRequest = { activeAdvisorSheet = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberSaveableScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.rama_advisor_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(advisorName, style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = stringResource(R.string.rama_advisor_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (topics.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        topics.forEach { (kw, count) ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = "$kw ($count)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
                Text(stringResource(R.string.rama_advisor_local_count, advisorRecords.size), style = MaterialTheme.typography.titleSmall)
                HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)
                advisorRecords.take(8).forEach { rec ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                activeAdvisorSheet = null
                                onAdvisorRecordClick(rec)
                            }
                            .padding(vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = remember(rec.titleClean) { RamaNormalizer.toAcademicTitleCase(rec.titleClean) },
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = LoraFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            maxLines = 2
                        )
                        Text(
                            text = "${rec.publicationYear ?: "—"} · ${rec.prodiName.orEmpty()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun CitationPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Share,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CascadingRamaFilters(
    selectedFaculty: String?,
    selectedProdi: String?,
    selectedYear: Int?,
    availableFaculties: List<String>,
    availableProdi: List<String>,
    availableYears: List<Int>,
    yearsFromWeb: Boolean,
    isLoadingLiveYears: Boolean,
    isLoadingLiveRecords: Boolean,
    onSelectFaculty: (String?) -> Unit,
    onSelectProdi: (String?) -> Unit,
    onSelectYear: (Int?) -> Unit,
    onRefreshLive: () -> Unit,
    onReset: () -> Unit
) {
    val hasActive = selectedFaculty != null || selectedProdi != null || selectedYear != null
    val allFaculties = stringResource(R.string.rama_filter_all_faculty)
    val allProdi = stringResource(R.string.rama_filter_all_prodi)
    val allYears = stringResource(R.string.rama_filter_all_years)
    val allShort = stringResource(R.string.rama_filter_all_short)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterDropdownBox(
            label = stringResource(R.string.rama_filter_faculty),
            value = selectedFaculty ?: allFaculties,
            isSelected = selectedFaculty != null,
            options = listOf<String?>(null) + availableFaculties,
            optionLabel = { it ?: allFaculties },
            onSelect = onSelectFaculty,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("rama_filter_faculty")
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterDropdownBox(
                label = stringResource(R.string.rama_filter_prodi),
                value = selectedProdi ?: allProdi,
                isSelected = selectedProdi != null,
                options = listOf<String?>(null) + availableProdi,
                optionLabel = { it ?: allProdi },
                onSelect = onSelectProdi,
                modifier = Modifier
                    .weight(1.6f)
                    .testTag("rama_filter_prodi")
            )
            FilterDropdownBox(
                label = stringResource(if (isLoadingLiveYears) R.string.rama_filter_year_loading else R.string.rama_filter_year),
                value = selectedYear?.toString() ?: allShort,
                isSelected = selectedYear != null,
                options = listOf<Int?>(null) + availableYears,
                optionLabel = { it?.toString() ?: allYears },
                onSelect = onSelectYear,
                modifier = Modifier
                    .weight(1f)
                    .testTag("rama_filter_year")
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val statusText = when {
                isLoadingLiveRecords -> stringResource(R.string.rama_live_fetching_records)
                isLoadingLiveYears -> stringResource(R.string.rama_live_loading_years)
                yearsFromWeb && availableYears.isNotEmpty() ->
                    stringResource(R.string.rama_years_live_fmt, availableYears.size)
                availableYears.isNotEmpty() ->
                    stringResource(R.string.rama_years_local_fmt, availableYears.size)
                else -> stringResource(R.string.rama_years_waiting)
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall.merge(TabularNumericStyle),
                color = MaterialTheme.colorScheme.outline,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .semantics { liveRegion = LiveRegionMode.Polite }
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (hasActive) {
                    TextButton(
                        onClick = onReset,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("rama_reset_filters_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_reset),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                TextButton(
                    onClick = onRefreshLive,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rama_refresh_live_years_button")
                ) {
                    Text(
                        text = stringResource(R.string.rama_refresh_years_short),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}

@Composable
private fun <T> FilterDropdownBox(
    label: String,
    value: String,
    isSelected: Boolean,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box(modifier = modifier) {
        Surface(
            onClick = { if (options.size > 1) expanded = true },
            color = if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                        maxLines = 1
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = UnimalIcons.ArrowDropDown,
                    contentDescription = stringResource(R.string.rama_pick_label_cd, label),
                    modifier = Modifier.size(UnimalIconSize.Md)
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier.heightIn(max = 320.dp)
        ) {
            options.forEach { option ->
                val text = optionLabel(option)
                DropdownMenuItem(
                    text = {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    }
                )
            }
        }
    }
}

