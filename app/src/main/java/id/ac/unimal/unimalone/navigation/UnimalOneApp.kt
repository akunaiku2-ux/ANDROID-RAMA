/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.navigation

/**
 * Pengatur rute type-safe Navigation Compose, bottom bar/rail adaptif buat HP sampai tablet, dan transisi antar layar utama Unimal One.
 */

import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.BuildConfig
import com.example.R
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.SecureWarningBanner
import id.ac.unimal.unimalone.design.UnimalMotion
import id.ac.unimal.unimalone.design.UnimalOneTheme
import id.ac.unimal.unimalone.domain.SyncMode
import id.ac.unimal.unimalone.feature.AcademicToolsScreen
import id.ac.unimal.unimalone.feature.AccountsManagerSheet
import id.ac.unimal.unimalone.feature.AiAssistantScreen
import id.ac.unimal.unimalone.feature.HomeScreen
import id.ac.unimal.unimalone.feature.OnboardingScreen
import id.ac.unimal.unimalone.feature.PdfViewerDialog
import id.ac.unimal.unimalone.feature.PortalScreen
import id.ac.unimal.unimalone.feature.RamaDetailScreen
import id.ac.unimal.unimalone.feature.RamaListScreen
import id.ac.unimal.unimalone.feature.SettingsScreen
import id.ac.unimal.unimalone.feature.UnimalViewModel
import id.ac.unimal.unimalone.security.AbiCompatibilityChecker
import id.ac.unimal.unimalone.security.AccountService
import java.util.Locale

object Routes {
    const val HOME = "home"
    const val RAMA = "rama"
    const val RAMA_DETAIL = "rama_detail"
    const val PORTAL = "portal"
    const val TOOLS = "tools"
    const val AI_ASSISTANT = "ai_assistant"
    const val SETTINGS = "settings"
}

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val iconOutlined: ImageVector,
    val iconFilled: ImageVector
)

private val topDestinations = listOf(
    NavDestination(Routes.HOME, R.string.nav_home, Icons.Outlined.Home, Icons.Rounded.Home),
    NavDestination(Routes.RAMA, R.string.nav_rama, Icons.Outlined.AutoStories, Icons.Rounded.AutoStories),
    NavDestination(Routes.PORTAL, R.string.nav_portal, Icons.Outlined.School, Icons.Rounded.School),
    NavDestination(Routes.TOOLS, R.string.nav_tools, Icons.Outlined.GridView, Icons.Rounded.GridView),
    NavDestination(Routes.SETTINGS, R.string.nav_settings, Icons.Outlined.Tune, Icons.Rounded.Tune)
)

private val topLevelRouteSet = topDestinations.map { it.route }.toSet()

@Composable
fun UnimalOneApp(
    viewModel: UnimalViewModel,
    onRequestBiometricUnlock: (() -> Unit) -> Unit
) {
    val loadedSettings by viewModel.settingsOrNull.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val syncProgress by viewModel.syncProgress.collectAsStateWithLifecycle()
    val bookmarkCount by viewModel.bookmarkCount.collectAsStateWithLifecycle()
    val schedules by viewModel.schedules.collectAsStateWithLifecycle()
    val grades by viewModel.grades.collectAsStateWithLifecycle()
    val activeGpaCourses by viewModel.activeGpaCourses.collectAsStateWithLifecycle()
    val retakePolicy by viewModel.retakePolicy.collectAsStateWithLifecycle()
    val gpaScenarios by viewModel.gpaScenarios.collectAsStateWithLifecycle()
    val targetEstimate by viewModel.targetEstimate.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResult by viewModel.searchResult.collectAsStateWithLifecycle()
    val isSearching by viewModel.isSearching.collectAsStateWithLifecycle()
    val selectedRecord by viewModel.selectedRecord.collectAsStateWithLifecycle()
    val advisorRecords by viewModel.advisorRecords.collectAsStateWithLifecycle()
    val downloadingUrl by viewModel.downloadingAttachmentUrl.collectAsStateWithLifecycle()
    val pdfFile by viewModel.pdfFileToView.collectAsStateWithLifecycle()
    val portalProfile by viewModel.portalProfile.collectAsStateWithLifecycle()
    val portalTomlDiagnostic by viewModel.portalTomlDiagnostic.collectAsStateWithLifecycle()
    val portalProbeMessage by viewModel.portalProbeMessage.collectAsStateWithLifecycle()
    val showHttpConsent by viewModel.showHttpConsentDialog.collectAsStateWithLifecycle()
    val downloadedFiles by viewModel.downloadedFiles.collectAsStateWithLifecycle()
    val totalDownloadBytes by viewModel.totalDownloadBytes.collectAsStateWithLifecycle()
    val diagnostics by viewModel.diagnostics.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val hasStoredCredential by viewModel.hasStoredCredential.collectAsStateWithLifecycle()
    val ramaSessionState by viewModel.ramaSessionState.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val aiMode by viewModel.aiMode.collectAsStateWithLifecycle()
    val aiMessages by viewModel.aiMessages.collectAsStateWithLifecycle()
    val aiConversations by viewModel.aiConversations.collectAsStateWithLifecycle()
    val activeAiConversationId by viewModel.activeAiConversationId.collectAsStateWithLifecycle()
    val downloadProgressMap by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val downloadErrorsMap by viewModel.downloadErrors.collectAsStateWithLifecycle()
    val imagePreviewFile by viewModel.imageFileToView.collectAsStateWithLifecycle()

    val isArm64 = remember { AbiCompatibilityChecker.isArm64Supported() }
    val primaryAbi = remember { AbiCompatibilityChecker.primaryAbi() }

    val settings = loadedSettings
    if (settings == null) {
        UnimalOneTheme {
            Surface(modifier = Modifier.fillMaxSize()) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.secondary,
                        strokeCap = StrokeCap.Round
                    )
                }
            }
        }
        return
    }

    var lockInitialized by remember { mutableStateOf(false) }
    var isAppUnlocked by remember { mutableStateOf(!settings.appLockEnabled) }
    var showAccountsSheet by remember { mutableStateOf(false) }
    var accountsInitialService by remember { mutableStateOf(AccountService.PORTAL) }

    if (!lockInitialized) {
        lockInitialized = true
        isAppUnlocked = !settings.appLockEnabled
    }

    LaunchedEffect(settings.appLockEnabled) {
        if (!settings.appLockEnabled) isAppUnlocked = true
    }

    // Apply selected language immediately across Compose stringResource calls
    // while preserving Activity-scoped owners (ActivityResultRegistryOwner, OnBackPressedDispatcherOwner, etc.).
    val baseContext = LocalContext.current
    val baseConfig = LocalConfiguration.current
    val activityResultOwner = LocalActivityResultRegistryOwner.current
    val backDispatcherOwner = LocalOnBackPressedDispatcherOwner.current
    val targetLocale = remember(settings.language.code) { Locale.forLanguageTag(settings.language.code) }
    val localizedConfig = remember(baseConfig, targetLocale) {
        Configuration(baseConfig).apply {
            setLocale(targetLocale)
            setLayoutDirection(targetLocale)
        }
    }
    val localizedContext = remember(baseContext, localizedConfig) {
        val configResources = baseContext.createConfigurationContext(localizedConfig).resources
        object : ContextWrapper(baseContext) {
            override fun getResources(): Resources = configResources
            override fun getAssets(): AssetManager = configResources.assets
        }
    }

    val providedLocals = remember(localizedConfig, localizedContext, activityResultOwner, backDispatcherOwner) {
        buildList<ProvidedValue<*>> {
            add(LocalConfiguration provides localizedConfig)
            add(LocalContext provides localizedContext)
            activityResultOwner?.let { add(LocalActivityResultRegistryOwner provides it) }
            backDispatcherOwner?.let { add(LocalOnBackPressedDispatcherOwner provides it) }
        }.toTypedArray()
    }

    CompositionLocalProvider(*providedLocals) {
        UnimalOneTheme(
            themeMode = settings.themeMode,
            colorPalette = settings.colorPalette,
            dynamicColor = settings.dynamicColorEnabled
        ) {
            val semantic = LocalSemanticColors.current

            if (!isArm64 && !BuildConfig.DEBUG) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(stringResource(R.string.abi_unsupported_title), style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "${stringResource(R.string.abi_unsupported_desc)} (ABI: $primaryAbi)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
                return@UnimalOneTheme
            }

            if (settings.appLockEnabled && !isAppUnlocked) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(stringResource(R.string.settings_lock_title), style = MaterialTheme.typography.headlineSmall)
                        Button(
                            onClick = { onRequestBiometricUnlock { isAppUnlocked = true } },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.testTag("biometric_unlock_button")
                        ) {
                            Text(stringResource(R.string.settings_lock_unlock))
                        }
                    }
                }
                return@UnimalOneTheme
            }

            if (!settings.onboardingCompleted) {
                OnboardingScreen(
                    onComplete = { mode, publishedOnly ->
                        viewModel.completeOnboarding(mode, publishedOnly)
                    }
                )
                return@UnimalOneTheme
            }

            val navController = rememberNavController()
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = navBackStackEntry?.destination?.route ?: Routes.HOME
            val showChrome = currentRoute in topLevelRouteSet
            val snackbarHostState = remember { SnackbarHostState() }

            fun navigateTopLevel(route: String) {
                navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            LaunchedEffect(statusMessage) {
                val msg = statusMessage
                if (!msg.isNullOrBlank()) {
                    snackbarHostState.showSnackbar(msg)
                    viewModel.clearStatusMessage()
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp
                val isExpanded = maxWidth >= 840.dp

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (showChrome && !useRail) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.background,
                                    tonalElevation = 0.dp,
                                    windowInsets = WindowInsets.navigationBars
                                ) {
                                    topDestinations.forEach { dest ->
                                        val selected = currentRoute == dest.route
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateTopLevel(dest.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) dest.iconFilled else dest.iconOutlined,
                                                    contentDescription = stringResource(dest.labelRes),
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = stringResource(dest.labelRes),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                                    )
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                                indicatorColor = Color.Transparent,
                                                unselectedIconColor = MaterialTheme.colorScheme.outline,
                                                unselectedTextColor = MaterialTheme.colorScheme.outline
                                            ),
                                            modifier = Modifier.testTag("nav_${dest.route}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (showChrome && useRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.background
                            ) {
                                topDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTopLevel(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.iconFilled else dest.iconOutlined,
                                                contentDescription = stringResource(dest.labelRes),
                                                modifier = Modifier.size(22.dp)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(dest.labelRes),
                                                maxLines = 1,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                                )
                                            )
                                        },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = Color.Transparent,
                                            unselectedIconColor = MaterialTheme.colorScheme.outline,
                                            unselectedTextColor = MaterialTheme.colorScheme.outline
                                        ),
                                        modifier = Modifier.testTag("nav_rail_${dest.route}")
                                    )
                                }
                            }
                            VerticalDivider(thickness = 0.5.dp, color = semantic.hairline)
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            if (!isArm64 && BuildConfig.DEBUG) {
                                SecureWarningBanner(
                                    title = "Diagnostik ABI",
                                    body = stringResource(R.string.abi_debug_banner, primaryAbi),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                            }

                            NavHost(
                                navController = navController,
                                startDestination = Routes.HOME,
                                modifier = Modifier.weight(1f),
                                enterTransition = {
                                    val fromTop = initialState.destination.route in topLevelRouteSet
                                    val toTop = targetState.destination.route in topLevelRouteSet
                                    if (fromTop && toTop) {
                                        fadeIn(tween(UnimalMotion.EnterDurationMs))
                                    } else {
                                        slideInHorizontally(
                                            initialOffsetX = { (it * 0.16f).toInt() },
                                            animationSpec = tween(UnimalMotion.EnterDurationMs)
                                        ) + fadeIn(tween(UnimalMotion.EnterDurationMs))
                                    }
                                },
                                exitTransition = {
                                    val fromTop = initialState.destination.route in topLevelRouteSet
                                    val toTop = targetState.destination.route in topLevelRouteSet
                                    if (fromTop && toTop) {
                                        fadeOut(tween(UnimalMotion.ExitDurationMs))
                                    } else {
                                        slideOutHorizontally(
                                            targetOffsetX = { -(it * 0.08f).toInt() },
                                            animationSpec = tween(UnimalMotion.ExitDurationMs)
                                        ) + fadeOut(tween(UnimalMotion.ExitDurationMs))
                                    }
                                },
                                popEnterTransition = {
                                    val fromTop = initialState.destination.route in topLevelRouteSet
                                    val toTop = targetState.destination.route in topLevelRouteSet
                                    if (fromTop && toTop) {
                                        fadeIn(tween(UnimalMotion.EnterDurationMs))
                                    } else {
                                        slideInHorizontally(
                                            initialOffsetX = { -(it * 0.08f).toInt() },
                                            animationSpec = tween(UnimalMotion.EnterDurationMs)
                                        ) + fadeIn(tween(UnimalMotion.EnterDurationMs))
                                    }
                                },
                                popExitTransition = {
                                    val fromTop = initialState.destination.route in topLevelRouteSet
                                    val toTop = targetState.destination.route in topLevelRouteSet
                                    if (fromTop && toTop) {
                                        fadeOut(tween(UnimalMotion.ExitDurationMs))
                                    } else {
                                        slideOutHorizontally(
                                            targetOffsetX = { (it * 0.16f).toInt() },
                                            animationSpec = tween(UnimalMotion.ExitDurationMs)
                                        ) + fadeOut(tween(UnimalMotion.ExitDurationMs)) + scaleOut(
                                            targetScale = 0.98f,
                                            animationSpec = tween(UnimalMotion.ExitDurationMs)
                                        )
                                    }
                                }
                            ) {
                                composable(Routes.HOME) {
                                    HomeScreen(
                                        settings = settings,
                                        syncState = syncState,
                                        syncProgress = syncProgress,
                                        bookmarkCount = bookmarkCount,
                                        schedules = schedules,
                                        gradeCount = grades.size,
                                        activeGpaCourses = activeGpaCourses,
                                        retakePolicy = retakePolicy,
                                        portalProfile = portalProfile,
                                        campusDirectory = viewModel.campusDirectory,
                                        accounts = accounts,
                                        onQuickSync = { viewModel.startRamaSync(SyncMode.QUICK_90_DAYS) },
                                        onPauseSync = { viewModel.pauseRamaSync() },
                                        onResumeSync = { viewModel.startRamaSync(SyncMode.INCREMENTAL) },
                                        onCancelSync = { viewModel.cancelRamaSync() },
                                        onOpenRama = { navigateTopLevel(Routes.RAMA) },
                                        onOpenBookmarks = {
                                            viewModel.filterRamaBookmarked()
                                            navigateTopLevel(Routes.RAMA)
                                        },
                                        onOpenPortal = { navigateTopLevel(Routes.PORTAL) },
                                        onOpenTools = { navigateTopLevel(Routes.TOOLS) },
                                        onOpenAccounts = { svc ->
                                            accountsInitialService = svc
                                            showAccountsSheet = true
                                        },
                                        onOpenAiAssistant = {
                                            navController.navigate(Routes.AI_ASSISTANT) { launchSingleTop = true }
                                        }
                                    )
                                }

                                composable(Routes.RAMA) {
                                    if (isExpanded) {
                                        Row(modifier = Modifier.fillMaxSize()) {
                                            Box(modifier = Modifier.weight(0.42f)) {
                                                RamaListScreen(
                                                    query = searchQuery,
                                                    result = searchResult,
                                                    isSearching = isSearching,
                                                    syncProgress = syncProgress,
                                                    accounts = accounts,
                                                    ramaSessionState = ramaSessionState,
                                                    onQueryChange = { viewModel.updateSearchQuery(it) },
                                                    onResetFilters = { viewModel.resetRamaFilters() },
                                                    onRefreshLiveFilters = { viewModel.refreshRamaLiveFilters(forceRefresh = true) },
                                                    onLoadMore = { viewModel.loadMoreSearchResults() },
                                                    onRecordClick = { rec -> viewModel.selectRecord(rec) },
                                                    onToggleBookmark = { viewModel.toggleBookmark(it) },
                                                    onStartSync = { viewModel.startRamaSync(it) },
                                                    onPauseSync = { viewModel.pauseRamaSync() },
                                                    onResumeSync = { viewModel.startRamaSync(SyncMode.INCREMENTAL) },
                                                    onCancelSync = { viewModel.cancelRamaSync() },
                                                    onOpenAccounts = {
                                                        accountsInitialService = AccountService.RAMA
                                                        showAccountsSheet = true
                                                    },
                                                    onLoadMoreLive = { viewModel.loadMoreLiveRecords() },
                                                    onSyncLiveToOffline = { viewModel.syncLiveRecordsToOfflineCache() }
                                                )
                                            }
                                            VerticalDivider(thickness = 0.5.dp, color = semantic.hairline)
                                            Box(modifier = Modifier.weight(0.58f), contentAlignment = Alignment.Center) {
                                                val paneRecord = selectedRecord
                                                if (paneRecord != null) {
                                                    RamaDetailScreen(
                                                        record = paneRecord,
                                                        advisorRecords = advisorRecords,
                                                        downloadingAttachmentUrl = downloadingUrl,
                                                        downloadProgressMap = downloadProgressMap,
                                                        downloadErrorsMap = downloadErrorsMap,
                                                        allowPortalHttp = settings.allowPortalHttp,
                                                        ramaSessionState = ramaSessionState,
                                                        hasSavedRamaAccount = accounts.any { it.service == AccountService.RAMA },
                                                        onBack = { viewModel.selectRecord(null) },
                                                        onToggleBookmark = { viewModel.toggleBookmark(paneRecord.oaiIdentifier) },
                                                        onAdvisorClick = { viewModel.loadAdvisorProfile(it) },
                                                        onAdvisorRecordClick = { related -> viewModel.selectRecord(related) },
                                                        onDownloadOrOpen = { att -> viewModel.downloadOrOpenAttachment(paneRecord.oaiIdentifier, att) },
                                                        onCancelDownload = { url -> viewModel.cancelAttachmentDownload(url) },
                                                        onExportCitation = { format -> viewModel.exportCitation(paneRecord, format) },
                                                        onSummarizeWithAi = { targetRecord, targetAttachment ->
                                                            viewModel.startRamaSummary(targetRecord, targetAttachment)
                                                            navController.navigate(Routes.AI_ASSISTANT) { launchSingleTop = true }
                                                        },
                                                        onOpenRamaAccounts = {
                                                            accountsInitialService = AccountService.RAMA
                                                            showAccountsSheet = true
                                                        },
                                                        onReconnectRama = { viewModel.signInRama() }
                                                    )
                                                } else {
                                                    Text(
                                                        text = stringResource(R.string.rama_select_empty_pane),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(32.dp)
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        RamaListScreen(
                                            query = searchQuery,
                                            result = searchResult,
                                            isSearching = isSearching,
                                            syncProgress = syncProgress,
                                            accounts = accounts,
                                            ramaSessionState = ramaSessionState,
                                            onQueryChange = { viewModel.updateSearchQuery(it) },
                                            onResetFilters = { viewModel.resetRamaFilters() },
                                            onRefreshLiveFilters = { viewModel.refreshRamaLiveFilters(forceRefresh = true) },
                                            onLoadMore = { viewModel.loadMoreSearchResults() },
                                            onRecordClick = { rec ->
                                                viewModel.selectRecord(rec)
                                                navController.navigate(Routes.RAMA_DETAIL)
                                            },
                                            onToggleBookmark = { viewModel.toggleBookmark(it) },
                                            onStartSync = { viewModel.startRamaSync(it) },
                                            onPauseSync = { viewModel.pauseRamaSync() },
                                            onResumeSync = { viewModel.startRamaSync(SyncMode.INCREMENTAL) },
                                            onCancelSync = { viewModel.cancelRamaSync() },
                                            onOpenAccounts = {
                                                accountsInitialService = AccountService.RAMA
                                                showAccountsSheet = true
                                            },
                                            onLoadMoreLive = { viewModel.loadMoreLiveRecords() },
                                            onSyncLiveToOffline = { viewModel.syncLiveRecordsToOfflineCache() }
                                        )
                                    }
                                }

                                composable(Routes.RAMA_DETAIL) {
                                    val record = selectedRecord
                                    if (record != null) {
                                        RamaDetailScreen(
                                            record = record,
                                            advisorRecords = advisorRecords,
                                            downloadingAttachmentUrl = downloadingUrl,
                                            downloadProgressMap = downloadProgressMap,
                                            downloadErrorsMap = downloadErrorsMap,
                                            allowPortalHttp = settings.allowPortalHttp,
                                            ramaSessionState = ramaSessionState,
                                            hasSavedRamaAccount = accounts.any { it.service == AccountService.RAMA },
                                            onBack = { navController.popBackStack() },
                                            onToggleBookmark = { viewModel.toggleBookmark(record.oaiIdentifier) },
                                            onAdvisorClick = { viewModel.loadAdvisorProfile(it) },
                                            onAdvisorRecordClick = { related ->
                                                viewModel.selectRecord(related)
                                            },
                                            onDownloadOrOpen = { att -> viewModel.downloadOrOpenAttachment(record.oaiIdentifier, att) },
                                            onCancelDownload = { url -> viewModel.cancelAttachmentDownload(url) },
                                            onExportCitation = { format -> viewModel.exportCitation(record, format) },
                                            onSummarizeWithAi = { targetRecord, targetAttachment ->
                                                viewModel.startRamaSummary(targetRecord, targetAttachment)
                                                navController.navigate(Routes.AI_ASSISTANT) { launchSingleTop = true }
                                            },
                                            onOpenRamaAccounts = {
                                                accountsInitialService = AccountService.RAMA
                                                showAccountsSheet = true
                                            },
                                            onReconnectRama = { viewModel.signInRama() }
                                        )
                                    } else {
                                        LaunchedEffect(Unit) {
                                            navController.popBackStack()
                                        }
                                    }
                                }

                                composable(Routes.PORTAL) {
                                    PortalScreen(
                                        settings = settings,
                                        profile = portalProfile,
                                        tomlDiagnostic = portalTomlDiagnostic,
                                        probeMessage = portalProbeMessage,
                                        showHttpConsentDialog = showHttpConsent,
                                        schedules = schedules,
                                        accounts = accounts,
                                        onProbeHttps = { viewModel.probePortalHttps() },
                                        onAcceptHttpConsent = { viewModel.acceptPortalHttpConsent() },
                                        onDismissHttpConsent = { viewModel.dismissHttpConsentDialog() },
                                        onImportToml = { viewModel.importSelectorToml(it) },
                                        onPreviewTomlWithHtml = { viewModel.previewPortalSelectorWithHtml(it) },
                                        onImportSchedules = { raw, fileName -> viewModel.importScheduleRaw(raw, fileName) },
                                        onShowMessage = { viewModel.showMessage(it) },
                                        onAddSchedule = { code, name, day, start, end, room, lecturer ->
                                            viewModel.addScheduleEntry(code, name, day, start, end, room, lecturer)
                                        },
                                        onUpdateSchedule = { viewModel.updateScheduleEntry(it) },
                                        onDeleteSchedule = { viewModel.deleteScheduleEntry(it) },
                                        onOpenAccounts = {
                                            accountsInitialService = AccountService.PORTAL
                                            showAccountsSheet = true
                                        },
                                        onCopyUsername = { viewModel.copyAccountUsername(it) }
                                    )
                                }

                                composable(Routes.TOOLS) {
                                    AcademicToolsScreen(
                                        settings = settings,
                                        activeCourses = activeGpaCourses,
                                        retakePolicy = retakePolicy,
                                        savedScenarios = gpaScenarios,
                                        targetEstimate = targetEstimate,
                                        campusDirectory = viewModel.campusDirectory,
                                        totalDownloadBytes = totalDownloadBytes,
                                        downloadedFileCount = downloadedFiles.size,
                                        bookmarkCount = bookmarkCount,
                                        onAddCourse = { name, credits, grade, sem, code ->
                                            viewModel.addGpaCourse(name, credits, grade, sem, code)
                                        },
                                        onRemoveCourse = { viewModel.removeGpaCourse(it) },
                                        onSetRetakePolicy = { viewModel.setRetakePolicy(it) },
                                        onResetGpa = { viewModel.resetGpaCalculator() },
                                        onSaveScenario = { viewModel.saveActiveGpaScenario(it) },
                                        onLoadScenario = { viewModel.loadGpaScenario(it) },
                                        onDeleteScenario = { viewModel.deleteGpaScenario(it) },
                                        onCalculateTarget = { c, done, rem, tgt ->
                                            viewModel.calculateTargetGpa(c, done, rem, tgt)
                                        },
                                        onClearDownloads = { viewModel.clearDownloadedCache() },
                                        onClearDiagnostics = { viewModel.clearDiagnostics() },
                                        onShowMessage = { viewModel.showMessage(it) }
                                    )
                                }

                                composable(Routes.AI_ASSISTANT) {
                                    AiAssistantScreen(
                                        messages = aiMessages,
                                        conversations = aiConversations,
                                        activeConversationId = activeAiConversationId,
                                        aiState = aiState,
                                        aiMode = aiMode,
                                        onModeChange = { viewModel.setAiMode(it) },
                                        onSendPrompt = { viewModel.sendAiPrompt(it) },
                                        onNewChat = { viewModel.startNewAiChat() },
                                        onOpenConversation = { viewModel.openAiConversation(it) },
                                        onDeleteConversation = { viewModel.deleteAiConversation(it) },
                                        onClearHistory = { viewModel.clearAllAiHistory() },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(Routes.SETTINGS) {
                                    SettingsScreen(
                                        settings = settings,
                                        accountCount = accounts.size,
                                        hasStoredCredential = hasStoredCredential,
                                        isKeystoreAvailable = viewModel.isKeystoreAvailable,
                                        diagnostics = diagnostics,
                                        onOpenAccounts = {
                                            accountsInitialService = AccountService.PORTAL
                                            showAccountsSheet = true
                                        },
                                        onThemeChange = { viewModel.setThemeMode(it) },
                                        onColorPaletteChange = { viewModel.setColorPalette(it) },
                                        onDynamicColorChange = { viewModel.setDynamicColor(it) },
                                        onLanguageChange = { viewModel.setLanguage(it) },
                                        onAppLockChange = { viewModel.setAppLock(it) },
                                        onFlagSecureChange = { viewModel.setFlagSecure(it) },
                                        onAllowPortalHttpChange = { viewModel.setAllowPortalHttp(it) },
                                        onClearCredentials = { viewModel.clearStoredCredentials() },
                                        onRateLimitChange = { viewModel.setRamaRateLimitMs(it) },
                                        onPublishedOnlyChange = { viewModel.setPublishedOnlyDefault(it) },
                                        onWifiOnlyChange = { viewModel.setWifiOnlySync(it) },
                                        onClassRemindersChange = { enabled, lead -> viewModel.setClassReminders(enabled, lead) },
                                        onCacheLimitChange = { viewModel.setCacheLimitMb(it) },
                                        onExportDiagnostics = { viewModel.exportDiagnosticBundle() },
                                        onShowMessage = { viewModel.showMessage(it) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showAccountsSheet) {
                AccountsManagerSheet(
                    accounts = accounts,
                    initialService = accountsInitialService,
                    allowPortalHttp = settings.allowPortalHttp,
                    isKeystoreAvailable = viewModel.isKeystoreAvailable,
                    ramaSessionState = ramaSessionState,
                    onSignInRama = { viewModel.signInRama() },
                    onSignOutRama = { viewModel.signOutRama() },
                    onDismiss = { showAccountsSheet = false },
                    onUpsertAccount = { id, svc, label, user, pass, makeActive ->
                        viewModel.upsertAccount(id, svc, label, user, pass, makeActive)
                    },
                    onSwitchAccount = { svc, id -> viewModel.switchActiveAccount(svc, id) },
                    onDeleteAccount = { id -> viewModel.deleteAccount(id) },
                    onCopyUsername = { id -> viewModel.copyAccountUsername(id) },
                    onCopyPassword = { id -> viewModel.copyAccountPassword(id) }
                )
            }

            pdfFile?.let { file ->
                PdfViewerDialog(file = file, onDismiss = { viewModel.closePdfViewer() })
            }
            imagePreviewFile?.let { file ->
                id.ac.unimal.unimalone.feature.ImagePreviewDialog(
                    file = file,
                    onDismiss = { viewModel.closeImagePreview() }
                )
            }
        }
    }
}
