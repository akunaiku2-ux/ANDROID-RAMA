/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature
import id.ac.unimal.unimalone.design.UnimalRadii

/**
 * Integrasi layar Portal Akademik lengkap sama manajemen sesi, peringatan keamanan HTTP kalau terpaksa, dan impor jadwal biar gak perlu buka browser terus.
 */

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import id.ac.unimal.unimalone.design.rememberSaveableScrollState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import id.ac.unimal.unimalone.academic.AcademicEngine
import id.ac.unimal.unimalone.app.ExternalIntentHelper
import id.ac.unimal.unimalone.core.AppConstants
import id.ac.unimal.unimalone.design.AccountMonogram
import id.ac.unimal.unimalone.design.ClampedChromeDensity
import id.ac.unimal.unimalone.design.ConfirmationDialog
import id.ac.unimal.unimalone.design.EmptyStateCard
import id.ac.unimal.unimalone.design.GroupedHairlineList
import id.ac.unimal.unimalone.design.LocalReducedMotion
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.MinimalFilterPill
import id.ac.unimal.unimalone.design.SectionHeader
import id.ac.unimal.unimalone.design.SecureWarningBanner
import id.ac.unimal.unimalone.design.SwissSegmentedControl
import id.ac.unimal.unimalone.design.TabularNumericStyle
import id.ac.unimal.unimalone.design.UnimalMotion
import id.ac.unimal.unimalone.domain.AppLanguage
import id.ac.unimal.unimalone.domain.AppSettings
import id.ac.unimal.unimalone.domain.DayOfWeekId
import id.ac.unimal.unimalone.domain.PortalParseStatus
import id.ac.unimal.unimalone.domain.PortalSelectorProfile
import id.ac.unimal.unimalone.domain.ScheduleEntry
import id.ac.unimal.unimalone.security.AccountService
import id.ac.unimal.unimalone.security.AccountSummary
import java.io.ByteArrayOutputStream

private const val MAX_TOML_IMPORT_BYTES = 262_144

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PortalScreen(
    settings: AppSettings,
    profile: PortalSelectorProfile,
    tomlDiagnostic: id.ac.unimal.unimalone.portal.TomlDiagnosticReport? = null,
    probeMessage: String?,
    showHttpConsentDialog: Boolean,
    schedules: List<ScheduleEntry>,
    accounts: List<AccountSummary>,
    onProbeHttps: () -> Unit,
    onAcceptHttpConsent: () -> Unit,
    onDismissHttpConsent: () -> Unit,
    onImportToml: (String) -> Unit,
    onPreviewTomlWithHtml: (String) -> Unit = {},
    onImportSchedules: (String, String) -> Unit = { _, _ -> },
    onShowMessage: (String) -> Unit,
    onAddSchedule: (code: String, name: String, day: DayOfWeekId, start: String, end: String, room: String, lecturer: String) -> Unit,
    onUpdateSchedule: (ScheduleEntry) -> Unit = {},
    onDeleteSchedule: (Long) -> Unit,
    onOpenAccounts: () -> Unit,
    onCopyUsername: (String) -> Unit
) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showAddScheduleDialog by rememberSaveable { mutableStateOf(false) }
    var editingSchedule by remember { mutableStateOf<ScheduleEntry?>(null) }
    var pendingDeleteSchedule by remember { mutableStateOf<ScheduleEntry?>(null) }
    var weeklyGridMode by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = selectedTab != 0) {
        selectedTab = 0
    }

    val schedulePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val readResult = runCatching {
                val displayName = uri.lastPathSegment.orEmpty()
                val text = context.contentResolver.openInputStream(uri)?.use { input ->
                    val buffer = ByteArray(4096)
                    val out = ByteArrayOutputStream()
                    var total = 0
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        total += read
                        if (total > MAX_TOML_IMPORT_BYTES) {
                            throw IllegalArgumentException("Ukuran file jadwal melebihi batas 256 KB.")
                        }
                        out.write(buffer, 0, read)
                    }
                    out.toString(Charsets.UTF_8.name())
                } ?: throw IllegalStateException("File jadwal tidak dapat dibuka.")
                text to displayName
            }
            readResult.onSuccess { (text, name) ->
                onImportSchedules(text, name)
            }.onFailure { err ->
                onShowMessage("Gagal membaca file jadwal CSV/.ics.")
            }
        }
    }

    val tomlPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val readResult = runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    val buffer = ByteArray(4096)
                    val out = ByteArrayOutputStream()
                    var total = 0
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        total += read
                        if (total > MAX_TOML_IMPORT_BYTES) {
                            throw IllegalArgumentException("Ukuran file TOML melebihi batas 256 KB.")
                        }
                        out.write(buffer, 0, read)
                    }
                    out.toString(Charsets.UTF_8.name())
                } ?: throw IllegalStateException("File tidak dapat dibuka.")
            }
            readResult.onSuccess { text ->
                onImportToml(text)
            }.onFailure { err ->
                onShowMessage("Gagal membaca file selector TOML.")
            }
        }
    }

    val scheduleDayLabels = DayOfWeekId.entries.associateWith { stringResource(it.labelRes) }
    val scheduleAnalysis = remember(schedules, scheduleDayLabels) {
        AcademicEngine.detectScheduleConflicts(schedules) { scheduleDayLabels[it] ?: it.name }
    }
    val activePortal = remember(accounts) {
        accounts.firstOrNull { it.service == AccountService.PORTAL && it.isActive }
    }
    val tabs = listOf(
        stringResource(R.string.portal_tab_schedule),
        stringResource(R.string.portal_tab_krs),
        stringResource(R.string.portal_tab_khs),
        stringResource(R.string.portal_tab_transcript),
        stringResource(R.string.portal_tab_web)
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            // Flat clean Swiss header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = stringResource(R.string.portal_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (profile.status == PortalParseStatus.VERIFIED) stringResource(R.string.portal_status_connected)
                        else stringResource(R.string.portal_status_browser_access),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (profile.status == PortalParseStatus.VERIFIED) semantic.success else MaterialTheme.colorScheme.outline
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (selectedTab == 0) {
                        IconButton(
                            onClick = { showAddScheduleDialog = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("portal_add_schedule_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = stringResource(R.string.portal_add_schedule),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    AccountMonogram(
                        initial = activePortal?.label ?: activePortal?.username,
                        isActive = activePortal != null,
                        onClick = onOpenAccounts,
                        contentDescription = stringResource(R.string.accounts_title),
                        modifier = Modifier.testTag("portal_accounts_button")
                    )
                }
            }

            // Quiet 1-line active account row inside borderless surface
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .clickable(onClick = onOpenAccounts)
                    .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (activePortal != null) "${activePortal.label} · ${activePortal.username}"
                    else stringResource(R.string.accounts_none_active),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (activePortal != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (activePortal != null) {
                    IconButton(
                        onClick = { onCopyUsername(activePortal.id) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("portal_copy_user_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(R.string.accounts_copy_user),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                TextButton(
                    onClick = onOpenAccounts,
                    modifier = Modifier.testTag("portal_switch_account_button").heightIn(min = 48.dp)
                ) {
                    Text(
                        text = if (activePortal != null) stringResource(R.string.accounts_manage_short)
                        else stringResource(R.string.accounts_add_button),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            if (settings.allowPortalHttp) {
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = semantic.warning,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.portal_http_insecure_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = semantic.warning
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Row 1: compact text-tab strip with crisp 1.5dp Carbon Ink active underline
            ClampedChromeDensity {
                Column(modifier = Modifier.fillMaxWidth()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        itemsIndexed(tabs, key = { idx, title -> "${idx}_$title" }) { idx, title ->
                            val selected = selectedTab == idx
                            Column(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .selectable(
                                        selected = selected,
                                        onClick = { selectedTab = idx },
                                        role = Role.Tab
                                    )
                                    .padding(horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .width(24.dp)
                                        .height(1.5.dp)
                                        .background(if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent)
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)
                }
            }

            Spacer(Modifier.height(12.dp))

            val reducedMotion = LocalReducedMotion.current
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    if (reducedMotion) {
                        ContentTransform(EnterTransition.None, ExitTransition.None)
                    } else {
                        fadeIn(tween(UnimalMotion.EnterDurationMs)) togetherWith
                            fadeOut(tween(UnimalMotion.ExitDurationMs))
                    }
                },
                label = "portal_tab_transition",
                modifier = Modifier.weight(1f)
            ) { tab ->
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding(),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (tab) {
                        0 -> {
                            if (scheduleAnalysis.conflicts.isNotEmpty()) {
                                item(key = "conflicts") {
                                    SecureWarningBanner(
                                        title = stringResource(R.string.portal_schedule_conflict_warning, scheduleAnalysis.conflicts.size),
                                        body = scheduleAnalysis.conflicts.joinToString("\n") { "• ${it.reason}" },
                                        isError = true
                                    )
                                }
                            }
                            if (scheduleAnalysis.incompleteEntries.isNotEmpty()) {
                                item(key = "incomplete") {
                                    SecureWarningBanner(
                                        title = stringResource(R.string.portal_schedule_incomplete_title),
                                        body = stringResource(R.string.portal_schedule_incomplete)
                                    )
                                }
                            }
                            item(key = "sched_controls") {
                                // Row 2: distinct 2-way joined segmented control + quiet import link
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SwissSegmentedControl(
                                        options = listOf(
                                            stringResource(R.string.portal_view_list),
                                            stringResource(R.string.portal_view_weekly)
                                        ),
                                        selectedIndex = if (weeklyGridMode) 1 else 0,
                                        onSelect = { idx -> weeklyGridMode = idx == 1 },
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = {
                                            schedulePicker.launch(
                                                arrayOf("text/csv", "text/calendar", "text/plain", "*/*")
                                            )
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("portal_import_schedule_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.UploadFile,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "CSV/.ics",
                                            color = MaterialTheme.colorScheme.secondary,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                            if (schedules.isEmpty()) {
                                item(key = "empty_sched") {
                                    EmptyStateCard(
                                        icon = Icons.Outlined.CalendarMonth,
                                        title = "Belum ada jadwal lokal",
                                        description = "Tambahkan manual atau impor file CSV/.ics untuk deteksi bentrok dan pengingat kelas.",
                                        actionLabel = stringResource(R.string.portal_add_schedule),
                                        onAction = { showAddScheduleDialog = true }
                                    )
                                }
                            } else if (weeklyGridMode) {
                                item(key = "sched_weekly_grid") {
                                    SectionHeader(title = "Grid Mingguan (${schedules.size} jadwal)")
                                    Spacer(Modifier.height(8.dp))
                                    WeeklyScheduleGrid(
                                        schedules = schedules,
                                        language = settings.language,
                                        onEditSchedule = { editingSchedule = it }
                                    )
                                }
                            } else {
                                item(key = "sched_header") {
                                    SectionHeader(title = "Jadwal lokal (${schedules.size}) · ketuk untuk edit")
                                }
                                item(key = "sched_group") {
                                    GroupedHairlineList {
                                        schedules.forEachIndexed { idx, entry ->
                                            val dayLabel = stringResource(entry.dayOfWeek.labelRes)
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { editingSchedule = entry }
                                                    .height(IntrinsicSize.Min)
                                                    .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)
                                                    .testTag("portal_edit_schedule_${entry.id}"),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Column(
                                                    modifier = Modifier.width(50.dp),
                                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                                ) {
                                                    Text(
                                                        text = entry.startTime ?: "—",
                                                        style = MaterialTheme.typography.titleSmall.merge(TabularNumericStyle),
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = entry.endTime ?: "—",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.outline
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .width(2.dp)
                                                        .fillMaxHeight()
                                                        .background(MaterialTheme.colorScheme.secondary)
                                                )
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        text = entry.courseName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = buildList {
                                                            add(dayLabel)
                                                            entry.room?.let { add("R. $it") }
                                                            entry.courseCode.takeIf { it.isNotBlank() }?.let { add(it) }
                                                        }.joinToString(" · "),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (!entry.lecturer.isNullOrBlank()) {
                                                        Text(
                                                            text = entry.lecturer,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.outline,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                IconButton(
                                                    onClick = { pendingDeleteSchedule = entry },
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .testTag("portal_delete_schedule_${entry.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.DeleteOutline,
                                                        contentDescription = stringResource(R.string.portal_delete_schedule_cd),
                                                        tint = MaterialTheme.colorScheme.outline,
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                }
                                                pendingDeleteSchedule?.let { pending ->
                                                    ConfirmationDialog(
                                                        title = stringResource(R.string.confirm_delete_title),
                                                        body = stringResource(R.string.confirm_delete_named_body, pending.courseName),
                                                        confirmLabel = stringResource(R.string.action_delete),
                                                        dismissLabel = stringResource(R.string.action_cancel),
                                                        onConfirm = { pendingDeleteSchedule = null; onDeleteSchedule(pending.id) },
                                                        onDismiss = { pendingDeleteSchedule = null },
                                                        isDestructive = true
                                                    )
                                                }
                                            }
                                            if (idx < schedules.lastIndex) {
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
                        }

                        1, 2, 3 -> {
                            item(key = "unverified_academic_$tab") {
                                EmptyStateCard(
                                    icon = Icons.Outlined.Security,
                                    title = tabs[tab],
                                    description = "Buka Portal Akademik resmi melalui browser untuk melihat ${tabs[tab]}.",
                                    actionLabel = stringResource(R.string.portal_open_external_btn),
                                    onAction = {
                                        val target = if (settings.allowPortalHttp) AppConstants.PORTAL_HTTP_URL else AppConstants.PORTAL_HTTPS_URL
                                        ExternalIntentHelper.openCampusUrl(context, target, settings.allowPortalHttp)
                                    },
                                    actionTestTag = "portal_open_browser_button"
                                )
                            }
                        }

                        4 -> {
                            item(key = "web_controls") {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(UnimalRadii.dense)
                                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "Koneksi HTTPS-first Portal",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = probeMessage ?: "Status HTTPS belum diperiksa pada sesi ini.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Button(
                                            onClick = onProbeHttps,
                                            shape = MaterialTheme.shapes.large,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("portal_probe_https_button")
                                        ) {
                                            Text(stringResource(R.string.portal_https_check_btn))
                                        }
                                        Surface(
                                            onClick = {
                                                val url = if (settings.allowPortalHttp) AppConstants.PORTAL_HTTP_URL else AppConstants.PORTAL_HTTPS_URL
                                                ExternalIntentHelper.openCampusUrl(context, url, settings.allowPortalHttp)
                                            },
                                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                            shape = MaterialTheme.shapes.large,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("portal_web_open_button")
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = stringResource(R.string.portal_open_external_btn),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                        Surface(
                                            onClick = { tomlPicker.launch(arrayOf("text/plain", "application/octet-stream", "*/*")) },
                                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                            shape = MaterialTheme.shapes.large,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("portal_import_selector_button")
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.UploadFile,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = stringResource(R.string.portal_import_selector_btn),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                    if (tomlDiagnostic != null) {
                                        PortalTomlDiagnosticCard(
                                            diagnostic = tomlDiagnostic,
                                            onPreviewWithHtml = onPreviewTomlWithHtml,
                                            onShowMessage = onShowMessage
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.portal_services_note),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.padding(horizontal = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showHttpConsentDialog) {
        ConfirmationDialog(
            title = stringResource(R.string.portal_http_warning_title),
            body = stringResource(R.string.portal_http_warning_body),
            confirmLabel = stringResource(R.string.action_understand_continue),
            dismissLabel = stringResource(R.string.action_cancel),
            onConfirm = onAcceptHttpConsent,
            onDismiss = onDismissHttpConsent,
            isDestructive = true
        )
    }

    if (showAddScheduleDialog || editingSchedule != null) {
        val editing = editingSchedule
        var code by rememberSaveable(editing) { mutableStateOf(editing?.courseCode.orEmpty()) }
        var name by rememberSaveable(editing) { mutableStateOf(editing?.courseName.orEmpty()) }
        var day by rememberSaveable(editing) { mutableStateOf(editing?.dayOfWeek ?: DayOfWeekId.MONDAY) }
        var start by rememberSaveable(editing) { mutableStateOf(editing?.startTime ?: "08:00") }
        var end by rememberSaveable(editing) { mutableStateOf(editing?.endTime ?: "09:40") }
        var room by rememberSaveable(editing) { mutableStateOf(editing?.room.orEmpty()) }
        var lecturer by rememberSaveable(editing) { mutableStateOf(editing?.lecturer.orEmpty()) }

        val focusManager = LocalFocusManager.current
        val trimmedStart = start.trim()
        val trimmedEnd = end.trim()
        val parsedStart = if (trimmedStart.isBlank()) null else AcademicEngine.parseTimeMinutes(trimmedStart)
        val parsedEnd = if (trimmedEnd.isBlank()) null else AcademicEngine.parseTimeMinutes(trimmedEnd)
        val startFormatInvalid = trimmedStart.isNotBlank() && parsedStart == null
        val endFormatInvalid = trimmedEnd.isNotBlank() && parsedEnd == null
        val rangeInvalid = parsedStart != null && parsedEnd != null && parsedEnd <= parsedStart
        val nameInvalid = name.isBlank()
        val canSave = !nameInvalid && !startFormatInvalid && !endFormatInvalid && !rangeInvalid

        val fieldColors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            errorIndicatorColor = Color.Transparent
        )

        AlertDialog(
            onDismissRequest = {
                showAddScheduleDialog = false
                editingSchedule = null
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = MaterialTheme.shapes.extraLarge,
            title = {
                Text(
                    text = if (editing != null) "Edit Jadwal" else stringResource(R.string.portal_add_schedule),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberSaveableScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nama mata kuliah") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        isError = nameInvalid,
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextField(
                        value = code,
                        onValueChange = { code = it },
                        label = { Text("Kode (opsional)") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        DayOfWeekId.entries.forEach { d ->
                            val shortLabel = stringResource(d.labelRes).take(3)
                            MinimalFilterPill(
                                label = shortLabel,
                                selected = day == d,
                                onClick = { day = d }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(
                            value = start,
                            onValueChange = { start = it },
                            label = { Text("Mulai") },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                            isError = startFormatInvalid,
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        TextField(
                            value = end,
                            onValueChange = { end = it },
                            label = { Text("Selesai") },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                            isError = endFormatInvalid || rangeInvalid,
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (startFormatInvalid || endFormatInvalid) {
                        Text(
                            text = "Format jam harus HH:mm (contoh 08:00), atau kosongkan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else if (rangeInvalid) {
                        Text(
                            text = "Jam selesai harus lebih akhir daripada jam mulai.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    TextField(
                        value = room,
                        onValueChange = { room = it },
                        label = { Text("Ruang (opsional)") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextField(
                        value = lecturer,
                        onValueChange = { lecturer = it },
                        label = { Text("Dosen (opsional)") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = canSave,
                    shape = MaterialTheme.shapes.medium,
                    onClick = {
                        if (editing != null) {
                            onUpdateSchedule(
                                editing.copy(
                                    courseCode = code.trim(),
                                    courseName = name.trim(),
                                    dayOfWeek = day,
                                    startTime = trimmedStart.ifBlank { null },
                                    endTime = trimmedEnd.ifBlank { null },
                                    room = room.trim().ifBlank { null },
                                    lecturer = lecturer.trim().ifBlank { null }
                                )
                            )
                        } else {
                            onAddSchedule(code.trim(), name.trim(), day, trimmedStart, trimmedEnd, room.trim(), lecturer.trim())
                        }
                        showAddScheduleDialog = false
                        editingSchedule = null
                    },
                    modifier = Modifier.testTag("portal_save_schedule_button").heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddScheduleDialog = false
                    editingSchedule = null
                }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
