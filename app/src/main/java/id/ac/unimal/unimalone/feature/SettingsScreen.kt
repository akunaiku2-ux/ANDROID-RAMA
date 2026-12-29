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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import id.ac.unimal.unimalone.core.AppConstants
import id.ac.unimal.unimalone.database.DiagnosticEventEntity
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.MinimalFilterPill
import id.ac.unimal.unimalone.design.TabularNumericStyle
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import id.ac.unimal.unimalone.design.paletteSecondarySwatchColor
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
    var showLicensesDialog by remember { mutableStateOf(false) }
    var rateLimitSlider by remember(settings.ramaRateLimitMs) { mutableFloatStateOf(settings.ramaRateLimitMs.toFloat()) }
    var cacheLimitSlider by remember(settings.cacheLimitMb) { mutableFloatStateOf(settings.cacheLimitMb.toFloat()) }
    val isEnglish = settings.language == AppLanguage.ENGLISH

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onClassRemindersChange(true, settings.reminderLeadMinutes)
        } else {
            onShowMessage(
                if (isEnglish) "Notification permission denied. Class reminders remain disabled."
                else "Izin notifikasi ditolak. Pengingat kelas tetap nonaktif."
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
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
                    // Live theme preview strip
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val activeLabel = when {
                            dynamicActive -> if (isEnglish) "Dynamic (Wallpaper)" else "Dinamis (Wallpaper)"
                            isEnglish -> settings.colorPalette.labelEn
                            else -> settings.colorPalette.labelId
                        }
                        val themeLabel = when (settings.themeMode) {
                            ThemeMode.SYSTEM -> if (isEnglish) "System" else "Sistem"
                            ThemeMode.LIGHT -> if (isEnglish) "Light" else "Terang"
                            ThemeMode.DARK -> if (isEnglish) "Dark" else "Gelap"
                            ThemeMode.AMOLED -> "AMOLED"
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.background,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, semantic.hairline, RoundedCornerShape(14.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isEnglish) "Live preview" else "Pratinjau langsung",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "$themeLabel · $activeLabel",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.primary)
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = if (isEnglish) "Primary" else "Utama",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.secondary)
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = if (isEnglish) "Accent" else "Aksen",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSecondary
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = if (isEnglish) "Surface" else "Latar",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    GroupDivider(semantic.hairline)

                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.bodyMedium)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                val label = when (mode) {
                                    ThemeMode.SYSTEM -> if (isEnglish) "System" else "Sistem"
                                    ThemeMode.LIGHT -> if (isEnglish) "Light" else "Terang"
                                    ThemeMode.DARK -> if (isEnglish) "Dark" else "Gelap"
                                    ThemeMode.AMOLED -> "AMOLED"
                                }
                                MinimalFilterPill(
                                    label = label,
                                    selected = settings.themeMode == mode,
                                    onClick = { onThemeChange(mode) }
                                )
                            }
                        }
                    }

                    GroupDivider(semantic.hairline)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
                                            if (isEnglish) "Requires Android 12 or newer."
                                            else "Memerlukan Android 12 ke atas."
                                        dynamicActive ->
                                            if (isEnglish) "Active: follows device wallpaper. Tap any palette below to switch manually."
                                            else "Aktif: mengikuti warna wallpaper. Ketuk palet di bawah untuk memakai warna manual."
                                        else ->
                                            if (isEnglish) "When enabled, wallpaper colors replace custom palettes."
                                            else "Jika aktif, warna wallpaper menggantikan pilihan palet manual."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (dynamicActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                )
                            }
                            Switch(
                                checked = dynamicActive,
                                enabled = supportsDynamicColor,
                                onCheckedChange = onDynamicColorChange,
                                modifier = Modifier.testTag("settings_dynamic_color_switch")
                            )
                        }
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
                                text = if (isEnglish) "Color palette" else "Palet warna",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (dynamicActive) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (isEnglish) "Wallpaper mode" else "Diambil dari wallpaper",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ColorPalette.entries.forEach { palette ->
                                val selected = settings.colorPalette == palette && !dynamicActive
                                val primarySwatch = paletteSwatchColor(palette)
                                val accentSwatch = paletteSecondarySwatchColor(palette)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .alpha(if (dynamicActive) 0.72f else 1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.surfaceContainerHigh
                                            else Color.Transparent
                                        )
                                        .clickable {
                                            onColorPaletteChange(palette)
                                            if (dynamicActive) {
                                                onShowMessage(
                                                    if (isEnglish) "Dynamic Color turned off · switched to ${palette.labelEn}"
                                                    else "Dynamic Color dimatikan · beralih ke ${palette.labelId}"
                                                )
                                            }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 8.dp)
                                        .testTag("palette_${palette.name.lowercase()}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    colors = listOf(primarySwatch, primarySwatch, accentSwatch)
                                                )
                                            )
                                            .border(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.onSurface
                                                else MaterialTheme.colorScheme.outlineVariant,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = if (isEnglish) palette.labelEn else palette.labelId,
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (isEnglish) palette.labelEn else palette.labelId,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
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
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MinimalFilterPill(
                                label = "Indonesia",
                                selected = settings.language == AppLanguage.INDONESIAN,
                                onClick = { onLanguageChange(AppLanguage.INDONESIAN) }
                            )
                            MinimalFilterPill(
                                label = "English",
                                selected = settings.language == AppLanguage.ENGLISH,
                                onClick = { onLanguageChange(AppLanguage.ENGLISH) }
                            )
                        }
                    }
                }
            }

            item(key = "security") {
                SettingsGroup(
                    title = stringResource(R.string.settings_security),
                    footnote = if (isKeystoreAvailable) {
                        if (isEnglish) "Stored locally in encrypted form on this device."
                        else "Tersimpan terenkripsi di perangkat ini."
                    } else {
                        if (isEnglish) "Android Keystore is unavailable on this device."
                        else "Android Keystore tidak tersedia di perangkat ini."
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
                        checked = settings.appLockEnabled,
                        onCheckedChange = onAppLockChange
                    )
                    GroupDivider(semantic.hairline)
                    SettingsToggleRow(
                        label = stringResource(R.string.settings_flag_secure),
                        checked = settings.flagSecureEnabled,
                        onCheckedChange = onFlagSecureChange
                    )
                    GroupDivider(semantic.hairline)
                    SettingsToggleRow(
                        label = stringResource(R.string.settings_allow_portal_http),
                        checked = settings.allowPortalHttp,
                        onCheckedChange = onAllowPortalHttpChange
                    )
                    GroupDivider(semantic.hairline)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onClearCredentials)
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
                                    label = if (isEnglish) "$min min" else "$min mnt",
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
                    footnote = if (isEnglish) "${diagnostics.size} local log entries."
                    else "${diagnostics.size} catatan lokal tersimpan."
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
                        Text(
                            text = if (isEnglish) "Version" else "Versi",
                            style = MaterialTheme.typography.bodyMedium
                        )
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
            shape = RoundedCornerShape(20.dp),
            title = { Text(stringResource(R.string.settings_licenses_title), style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    text = """
                        Unimal One — Lisensi Target: Apache-2.0
                        
                        Komponen utama:
                        • Kotlin & Coroutines (Apache-2.0)
                        • AndroidX Compose Material 3, Navigation, Room, WorkManager, DataStore, Browser, Biometric (Apache-2.0)
                        • OkHttp & Moshi (Apache-2.0)
                        • Firebase AI Logic & App Check (Apache-2.0) — opsional, khusus data akademik publik non-pribadi
                        • Fonts: Lora, Plus Jakarta Sans, JetBrains Mono (SIL OFL)
                        
                        Sumber data publik: RAMA Repository Universitas Malikussaleh (OAI-PMH 2.0, format uketd_dc). Hak cipta karya tetap milik penulis/institusi.
                    """.trimIndent(),
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                TextButton(onClick = { showLicensesDialog = false }) {
                    Text(stringResource(R.string.action_close))
                }
            }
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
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
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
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
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(18.dp)
        )
    }
}
