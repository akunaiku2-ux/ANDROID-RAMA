/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature

/**
 * Layar pengaturan app dari tema, kunci biometrik, izin pengingat, sampai API key eksternal yang dikelompokkan rapi biar gak bikin bingung nyari.
 */

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import id.ac.unimal.unimalone.design.UnimalBrandMark
import id.ac.unimal.unimalone.design.UnimalIconSize
import id.ac.unimal.unimalone.design.UnimalIcons
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import id.ac.unimal.unimalone.design.rememberSaveableScrollState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.biometric.BiometricManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import id.ac.unimal.unimalone.core.AppConstants
import id.ac.unimal.unimalone.database.DiagnosticEventEntity
import id.ac.unimal.unimalone.design.GroupedHairlineList
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import id.ac.unimal.unimalone.design.ConfirmationDialog
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.MinimalFilterPill
import id.ac.unimal.unimalone.design.QuietSwitch
import id.ac.unimal.unimalone.design.SwissSegmentedControl
import id.ac.unimal.unimalone.design.TabularNumericStyle
import id.ac.unimal.unimalone.design.paletteSwatchColor
import id.ac.unimal.unimalone.domain.AppLanguage
import id.ac.unimal.unimalone.domain.AppSettings
import id.ac.unimal.unimalone.domain.ColorPalette
import id.ac.unimal.unimalone.domain.ThemeMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    accountCount: Int,
    hasStoredCredential: Boolean,
    isKeystoreAvailable: Boolean,
    diagnostics: List<DiagnosticEventEntity>,
    onOpenAccounts: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onColorPaletteChange: (ColorPalette) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onHighContrastChange: (Boolean) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onAppLockChange: (Boolean) -> Unit,
    onFlagSecureChange: (Boolean) -> Unit,
    onAllowPortalHttpChange: (Boolean) -> Unit,
    onClearCredentials: () -> Unit,
    onRateLimitChange: (Long) -> Unit,
    onPublishedOnlyChange: (Boolean) -> Unit,
    onWifiOnlyChange: (Boolean) -> Unit,
    onClassRemindersChange: (Boolean, Int) -> Unit,
    onCacheLimitChange: (Int) -> Unit,
    onExportDiagnostics: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val semantic = LocalSemanticColors.current
    val context = LocalContext.current
    var showLicensesDialog by rememberSaveable { mutableStateOf(false) }
    var pendingClearCredentials by remember { mutableStateOf(false) }
    val clearCredentialsFocusRequester = remember { FocusRequester() }
    var clearCredentialsClicked by remember { mutableStateOf(false) }
    LaunchedEffect(pendingClearCredentials) {
        if (!pendingClearCredentials && clearCredentialsClicked) {
            runCatching { clearCredentialsFocusRequester.requestFocus() }
            clearCredentialsClicked = false
        }
    }
    var rateLimitSlider by rememberSaveable(settings.ramaRateLimitMs) { mutableFloatStateOf(settings.ramaRateLimitMs.toFloat()) }
    var cacheLimitSlider by rememberSaveable(settings.cacheLimitMb) { mutableFloatStateOf(settings.cacheLimitMb.toFloat()) }
    val lockUnavailableMessage = stringResource(R.string.settings_lock_unavailable)
    val notifPermDeniedMessage = stringResource(R.string.settings_notif_perm_denied)
    val dynamicOffSwitchedFormat = stringResource(R.string.settings_dynamic_off_switched)

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onClassRemindersChange(true, settings.reminderLeadMinutes)
        } else {
            onShowMessage(notifPermDeniedMessage)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            item(key = "header") {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            item(key = "appearance") {
                val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                val dynamicActive = settings.dynamicColorEnabled && supportsDynamicColor

                SettingsGroup(title = stringResource(R.string.settings_appearance)) {
                    // Flat inline theme preview strip (no card-in-card border)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val activeLabel = when {
                            dynamicActive -> stringResource(R.string.settings_palette_dynamic)
                            else -> stringResource(settings.colorPalette.labelRes)
                        }
                        val themeLabel = when (settings.themeMode) {
                            ThemeMode.SYSTEM -> stringResource(R.string.settings_theme_mode_system)
                            ThemeMode.LIGHT -> stringResource(R.string.settings_theme_mode_light)
                            ThemeMode.DARK -> stringResource(R.string.settings_theme_mode_dark)
                            ThemeMode.AMOLED -> "AMOLED"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.settings_preview_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$themeLabel · $activeLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(MaterialTheme.shapes.small)
                                    .background(MaterialTheme.colorScheme.primary)
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_role_primary),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(MaterialTheme.shapes.small)
                                    .background(MaterialTheme.colorScheme.secondary)
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_role_signal),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSecondary,
                                    maxLines = 1
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(MaterialTheme.shapes.small)
                                    .background(MaterialTheme.colorScheme.background)
                                    .border(0.5.dp, semantic.hairline, MaterialTheme.shapes.small)
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_role_canvas),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    GroupDivider(semantic.hairline)

                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.bodyMedium)
                        val themeOptions = ThemeMode.entries
                        val themeLabels = themeOptions.map { mode ->
                            when (mode) {
                                ThemeMode.SYSTEM -> stringResource(R.string.settings_theme_mode_system)
                                ThemeMode.LIGHT -> stringResource(R.string.settings_theme_mode_light)
                                ThemeMode.DARK -> stringResource(R.string.settings_theme_mode_dark)
                                ThemeMode.AMOLED -> "AMOLED"
                            }
                        }
                        SwissSegmentedControl(
                            options = themeLabels,
                            selectedIndex = themeOptions.indexOf(settings.themeMode).coerceAtLeast(0),
                            onSelect = { idx -> onThemeChange(themeOptions[idx]) },
                            modifier = Modifier.testTag("settings_theme_segmented")
                        )
                    }

                    GroupDivider(semantic.hairline)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(R.string.settings_dynamic_color),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when {
                                    !supportsDynamicColor ->
                                        stringResource(R.string.settings_dynamic_requires_android12)
                                    dynamicActive ->
                                        stringResource(R.string.settings_dynamic_active_hint)
                                    else ->
                                        stringResource(R.string.settings_dynamic_off_hint)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (dynamicActive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                            )
                        }
                        QuietSwitch(
                            checked = dynamicActive,
                            enabled = supportsDynamicColor,
                            onCheckedChange = onDynamicColorChange,
                            modifier = Modifier.testTag("settings_dynamic_color_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(R.string.settings_high_contrast),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.settings_high_contrast_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        QuietSwitch(
                            checked = settings.highContrastEnabled,
                            onCheckedChange = onHighContrastChange,
                            modifier = Modifier.testTag("settings_high_contrast_switch")
                        )
                    }

                    GroupDivider(semantic.hairline)

                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.settings_signal_palette),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (dynamicActive) {
                                Text(
                                    text = stringResource(R.string.settings_wallpaper_mode),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ColorPalette.entries.forEach { palette ->
                                val paletteLabel = stringResource(palette.labelRes)
                                val selected = settings.colorPalette == palette && !dynamicActive
                                val swatchColor = paletteSwatchColor(palette)
                                val checkTint = if (swatchColor.luminance() > 0.45f) id.ac.unimal.unimalone.design.QuietCarbonInk else Color.White
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .alpha(if (dynamicActive) 0.65f else 1f)
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable {
                                            onColorPaletteChange(palette)
                                            if (dynamicActive) {
                                                onShowMessage(dynamicOffSwitchedFormat.format(paletteLabel))
                                            }
                                        }
                                        .padding(horizontal = 6.dp, vertical = 6.dp)
                                        .testTag("palette_${palette.name.lowercase()}")
                                ) {
                                    // Crisp solid circular swatch + 1.5dp Carbon Ink selection ring (zero gradient)
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .border(
                                                width = if (selected) 1.5.dp else 0.dp,
                                                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                                shape = CircleShape
                                            )
                                            .padding(if (selected) 4.dp else 2.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = UnimalIcons.Check,
                                                contentDescription = paletteLabel,
                                                tint = checkTint,
                                                modifier = Modifier.size(UnimalIconSize.Sm)
                                            )
                                        }
                                    }
                                    Text(
                                        text = paletteLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    GroupDivider(semantic.hairline)

                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(stringResource(R.string.settings_language), style = MaterialTheme.typography.bodyMedium)
                        val langOptions = listOf(AppLanguage.INDONESIAN, AppLanguage.ENGLISH)
                        SwissSegmentedControl(
                            options = listOf("Indonesia", "English"),
                            selectedIndex = langOptions.indexOf(settings.language).coerceAtLeast(0),
                            onSelect = { idx -> onLanguageChange(langOptions[idx]) },
                            modifier = Modifier.testTag("settings_language_segmented")
                        )
                    }
                }
            }

            item(key = "security") {
                SettingsGroup(
                    title = stringResource(R.string.settings_security),
                    footnote = if (isKeystoreAvailable) {
                        stringResource(R.string.settings_security_note_encrypted)
                    } else {
                        stringResource(R.string.settings_security_note_no_keystore)
                    }
                ) {
                    SettingsChevronRow(
                        label = stringResource(R.string.accounts_title),
                        trailing = "$accountCount akun",
                        onClick = onOpenAccounts,
                        modifier = Modifier.testTag("settings_manage_accounts_button")
                    )
                    GroupDivider(semantic.hairline)
                    SettingsToggleRow(
                        label = stringResource(R.string.settings_app_lock),
                        supportingText = stringResource(R.string.settings_app_lock_desc),
                        checked = settings.appLockEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
                                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
                                if (BiometricManager.from(context).canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
                                    onShowMessage(lockUnavailableMessage)
                                } else {
                                    onAppLockChange(true)
                                }
                            } else {
                                onAppLockChange(false)
                            }
                        }
                    )
                    GroupDivider(semantic.hairline)
                    SettingsToggleRow(
                        label = stringResource(R.string.settings_flag_secure),
                        supportingText = stringResource(R.string.settings_flag_secure_desc),
                        checked = settings.flagSecureEnabled,
                        onCheckedChange = onFlagSecureChange
                    )
                    GroupDivider(semantic.hairline)
                    SettingsToggleRow(
                        label = stringResource(R.string.settings_allow_portal_http),
                        supportingText = stringResource(R.string.settings_allow_portal_http_desc),
                        checked = settings.allowPortalHttp,
                        onCheckedChange = onAllowPortalHttpChange
                    )
                    GroupDivider(semantic.hairline)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(clearCredentialsFocusRequester)
                            .clickable(onClick = {
                                clearCredentialsClicked = true
                                pendingClearCredentials = true
                            })
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                            .testTag("clear_credentials_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.settings_clear_credentials),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (hasStoredCredential) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item(key = "sync") {
                SettingsGroup(title = stringResource(R.string.settings_sync)) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "${stringResource(R.string.settings_rate_limit)}: ${rateLimitSlider.toLong().coerceAtLeast(AppConstants.MIN_SYNC_DELAY_MS)} ms",
                            style = MaterialTheme.typography.bodyMedium.merge(TabularNumericStyle)
                        )
                        Slider(
                            value = rateLimitSlider,
                            onValueChange = { rateLimitSlider = it },
                            onValueChangeFinished = {
                                onRateLimitChange(rateLimitSlider.toLong().coerceAtLeast(AppConstants.MIN_SYNC_DELAY_MS))
                            },
                            valueRange = 1000f..5000f,
                            steps = 7
                        )
                    }
                    GroupDivider(semantic.hairline)
                    SettingsToggleRow(
                        label = stringResource(R.string.settings_published_only),
                        checked = settings.publishedOnlyDefault,
                        onCheckedChange = onPublishedOnlyChange
                    )
                    GroupDivider(semantic.hairline)
                    SettingsToggleRow(
                        label = stringResource(R.string.settings_wifi_only),
                        checked = settings.wifiOnlySync,
                        onCheckedChange = onWifiOnlyChange
                    )
                }
            }

            item(key = "reminders") {
                SettingsGroup(title = stringResource(R.string.settings_reminders)) {
                    SettingsToggleRow(
                        label = stringResource(R.string.settings_reminders),
                        checked = settings.classRemindersEnabled,
                        onCheckedChange = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onClassRemindersChange(enable, settings.reminderLeadMinutes)
                            }
                        }
                    )
                    GroupDivider(semantic.hairline)
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(stringResource(R.string.settings_reminder_interval), style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(10, 15, 30).forEach { min ->
                                MinimalFilterPill(
                                    label = stringResource(R.string.settings_reminder_minutes, min),
                                    selected = settings.reminderLeadMinutes == min,
                                    onClick = { onClassRemindersChange(settings.classRemindersEnabled, min) }
                                )
                            }
                        }
                    }
                    GroupDivider(semantic.hairline)
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "${stringResource(R.string.settings_cache_limit)}: ${cacheLimitSlider.toInt().coerceIn(256, 4096)} MiB",
                            style = MaterialTheme.typography.bodyMedium.merge(TabularNumericStyle)
                        )
                        Slider(
                            value = cacheLimitSlider,
                            onValueChange = { cacheLimitSlider = it },
                            onValueChangeFinished = {
                                onCacheLimitChange(cacheLimitSlider.toInt().coerceIn(256, 4096))
                            },
                            valueRange = 256f..4096f,
                            steps = 14
                        )
                    }
                }
            }

            item(key = "diagnostics") {
                SettingsGroup(
                    title = stringResource(R.string.settings_diagnostics),
                    footnote = stringResource(R.string.settings_diagnostics_footnote, diagnostics.size),
                ) {
                    SettingsChevronRow(
                        label = stringResource(R.string.settings_export_diagnostics),
                        onClick = onExportDiagnostics,
                        modifier = Modifier.testTag("export_diagnostics_button")
                    )
                }
            }

            item(key = "about") {
                SettingsGroup(
                    title = stringResource(R.string.settings_about),
                    footnote = stringResource(R.string.disclaimer_text)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            UnimalBrandMark(
                                size = 28.dp,
                                showTile = true,
                                contentDescription = null
                            )
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Text(
                            text = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle),
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                    GroupDivider(semantic.hairline)
                    SettingsChevronRow(
                        label = stringResource(R.string.settings_licenses_title),
                        onClick = { showLicensesDialog = true },
                        modifier = Modifier.testTag("licenses_button")
                    )
                }
            }
        }
    }

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text(stringResource(R.string.settings_licenses_title), style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    modifier = Modifier.verticalScroll(rememberSaveableScrollState()),
                    text = """
                        Unimal One · Lisensi Target: Apache-2.0
                        
                        Komponen utama:
                        • Kotlin & Coroutines (Apache-2.0)
                        • AndroidX Compose Material 3, Navigation, Room, WorkManager, DataStore, Browser, Biometric (Apache-2.0)
                        • OkHttp & Moshi (Apache-2.0)
                        • Firebase AI Logic & App Check (Apache-2.0): opsional, khusus data akademik publik non-pribadi
                        • Fonts: Lora, Plus Jakarta Sans, JetBrains Mono (SIL OFL)
                        
                        Sumber data publik: RAMA Repository Universitas Malikussaleh (OAI-PMH 2.0, format uketd_dc). Hak cipta karya tetap milik penulis/institusi.
                    """.trimIndent(),
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                TextButton(onClick = { showLicensesDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }

    if (pendingClearCredentials) {
        ConfirmationDialog(
            title = stringResource(R.string.confirm_delete_title),
            body = stringResource(R.string.confirm_delete_named_body, stringResource(R.string.settings_clear_credentials)),
            confirmLabel = stringResource(R.string.settings_clear_credentials),
            dismissLabel = stringResource(R.string.action_cancel),
            isDestructive = true,
            onConfirm = {
                pendingClearCredentials = false
                onClearCredentials()
            },
            onDismiss = { pendingClearCredentials = false }
        )
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    footnote: String? = null,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp)
        )
        GroupedHairlineList {
            content()
        }
        if (!footnote.isNullOrBlank()) {
            Text(
                text = footnote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

@Composable
private fun GroupDivider(color: androidx.compose.ui.graphics.Color) {
    HorizontalDivider(
        thickness = 0.5.dp,
        color = color,
        modifier = Modifier.padding(start = 14.dp)
    )
}

@Composable
private fun SettingsToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    supportingText: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            if (supportingText != null) {
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        QuietSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsChevronRow(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: String? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (!trailing.isNullOrBlank()) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle),
                color = MaterialTheme.colorScheme.outline
            )
        }
        Icon(
            imageVector = UnimalIcons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(UnimalIconSize.Md)
        )
    }
}
