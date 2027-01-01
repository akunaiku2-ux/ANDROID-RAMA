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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import id.ac.unimal.unimalone.design.UnimalBrandMark
import id.ac.unimal.unimalone.design.UnimalIconSize
import id.ac.unimal.unimalone.design.UnimalIcons
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.BuildConfig
import com.example.R
import id.ac.unimal.unimalone.design.ClampedChromeDensity
import id.ac.unimal.unimalone.design.LocalReducedMotion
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
    const val RAMA_DETAIL = "rama_detail/{oaiId}"
    const val RAMA_DETAIL_ARG = "oaiId"

    fun ramaDetail(oaiId: String): String =
        "rama_detail/" + android.net.Uri.encode(oaiId)

    val ramaDetailArguments: List<NamedNavArgument> = listOf(
        navArgument(RAMA_DETAIL_ARG) { type = NavType.StringType }
    )

    val ramaDetailDeepLinks = listOf(
        navDeepLink { uriPattern = "unimalone://rama/{oaiId}" }
    )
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
    NavDestination(Routes.HOME, R.string.nav_home, UnimalIcons.NavHome, UnimalIcons.NavHomeActive),
    NavDestination(Routes.RAMA, R.string.nav_rama, UnimalIcons.NavRama, UnimalIcons.NavRamaActive),
    NavDestination(Routes.PORTAL, R.string.nav_portal, UnimalIcons.NavPortal, UnimalIcons.NavPortalActive),
    NavDestination(Routes.TOOLS, R.string.nav_tools, UnimalIcons.NavTools, UnimalIcons.NavToolsActive),
    NavDestination(Routes.SETTINGS, R.string.nav_settings, UnimalIcons.NavSettings, UnimalIcons.NavSettingsActive)
)

private val topLevelRouteSet = topDestinations.map { it.route }.toSet()

@Composable
fun UnimalOneApp(
    viewModel: UnimalViewModel,
    onRequestBiometricUnlock: ((onSuccess: () -> Unit, onFailure: (String) -> Unit) -> Unit)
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

    var lockInitialized by rememberSaveable { mutableStateOf(false) }
    var isAppUnlocked by remember { mutableStateOf(!settings.appLockEnabled) }
    var lockErrorMessage by remember { mutableStateOf<String?>(null) }
    var showAccountsSheet by rememberSaveable { mutableStateOf(false) }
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
            dynamicColor = settings.dynamicColorEnabled,
            highContrast = settings.highContrastEnabled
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
                        UnimalBrandMark(
                            size = UnimalIconSize.Hero,
                            showTile = true,
                            contentDescription = stringResource(R.string.app_name)
                        )
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(UnimalIconSize.Md)
                        )
                        Text(stringResource(R.string.settings_lock_title), style = MaterialTheme.typography.headlineSmall)
                        Text(
                            stringResource(R.string.settings_lock_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        if (lockErrorMessage != null) {
                            Text(
                                lockErrorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier
                                    .padding(horizontal = 12.dp)
                                    .testTag("biometric_lock_error")
                            )
                        }
                        Button(
                            onClick = {
                                lockErrorMessage = null
                                onRequestBiometricUnlock(
                                    { isAppUnlocked = true },
                                    { message -> lockErrorMessage = message }
                                )
                            },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.testTag("biometric_unlock_button").heightIn(min = 48.dp)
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
            val appScope = rememberCoroutineScope()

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
                val useRail = maxWidth >= 600.dp || maxHeight < 480.dp
                val isExpanded = maxWidth >= 840.dp

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (showChrome && !useRail) {
                            ClampedChromeDensity {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.background)
                                        .windowInsetsPadding(WindowInsets.navigationBars)
                                ) {
                                    HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(60.dp)
                                            .selectableGroup(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        topDestinations.forEach { dest ->
                                            val selected = currentRoute == dest.route
                                            val label = stringResource(dest.labelRes)
                                            val tint = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .heightIn(min = 48.dp)
                                                    .selectable(
                                                        selected = selected,
                                                        role = Role.Tab,
                                                        onClick = { navigateTopLevel(dest.route) }
                                                    )
                                                    .testTag("nav_${dest.route}")
                                            ) {
                                                if (selected) {
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.TopCenter)
                                                            .width(24.dp)
                                                            .height(1.5.dp)
                                                            .background(MaterialTheme.colorScheme.onSurface)
                                                    )
                                                }
                                                Column(
                                                    modifier = Modifier
                                                        .align(Alignment.Center)
                                                        .padding(horizontal = 2.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (selected) dest.iconFilled else dest.iconOutlined,
                                                        contentDescription = label,
                                                        tint = tint,
                                                        modifier = Modifier.size(UnimalIconSize.Md)
                                                    )
                                                    Text(
                                                        text = label,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        color = tint,
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                                        )
                                                    )
                                                }
                                            }
                                        }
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
                            ClampedChromeDensity {
                                Column(
                                    modifier = Modifier
                                        .width(76.dp)
                                        .fillMaxHeight()
                                        .background(MaterialTheme.colorScheme.background)
                                        .padding(vertical = 12.dp)
                                        .selectableGroup(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    topDestinations.forEach { dest ->
                                        val selected = currentRoute == dest.route
                                        val label = stringResource(dest.labelRes)
                                        val tint = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 56.dp)
                                                .selectable(
                                                    selected = selected,
                                                    role = Role.Tab,
                                                    onClick = { navigateTopLevel(dest.route) }
                                                )
                                                .testTag("nav_rail_${dest.route}")
                                        ) {
                                            if (selected) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.CenterStart)
                                                        .width(2.dp)
                                                        .height(22.dp)
                                                        .background(MaterialTheme.colorScheme.onSurface)
                                                )
                                            }
                                            Column(
                                                modifier = Modifier
                                                    .align(Alignment.Center)
                                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (selected) dest.iconFilled else dest.iconOutlined,
                                                    contentDescription = label,
                                                    tint = tint,
                                                    modifier = Modifier.size(UnimalIconSize.Md)
                                                )
                                                Text(
                                                    text = label,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    color = tint,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                                    )
                                                )
                                            }
                                        }
                                    }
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

                            val reducedMotion = LocalReducedMotion.current
                            val enterDurationMs = if (reducedMotion) 0 else UnimalMotion.EnterDurationMs
                            val exitDurationMs = if (reducedMotion) 0 else UnimalMotion.ExitDurationMs
                            NavHost(
                                navController = navController,
                                startDestination = Routes.HOME,
                                modifier = Modifier.weight(1f),
                                enterTransition = {
                                    val fromTop = initialState.destination.route in topLevelRouteSet
                                    val toTop = targetState.destination.route in topLevelRouteSet
                                    if (fromTop && toTop) {
                                        fadeIn(tween(enterDurationMs))
                                    } else {
                                        slideInHorizontally(
                                            initialOffsetX = { (it * 0.16f).toInt() },
                                            animationSpec = tween(enterDurationMs)
                                        ) + fadeIn(tween(enterDurationMs))
                                    }
                                },
                                exitTransition = {
                                    val fromTop = initialState.destination.route in topLevelRouteSet
                                    val toTop = targetState.destination.route in topLevelRouteSet
                                    if (fromTop && toTop) {
                                        fadeOut(tween(exitDurationMs))
                                    } else {
                                        slideOutHorizontally(
                                            targetOffsetX = { -(it * 0.08f).toInt() },
                                            animationSpec = tween(exitDurationMs)
                                        ) + fadeOut(tween(exitDurationMs))
                                    }
                                },
                                popEnterTransition = {
                                    val fromTop = initialState.destination.route in topLevelRouteSet
                                    val toTop = targetState.destination.route in topLevelRouteSet
                                    if (fromTop && toTop) {
                                        fadeIn(tween(enterDurationMs))
                                    } else {
                                        slideInHorizontally(
                                            initialOffsetX = { -(it * 0.08f).toInt() },
                                            animationSpec = tween(enterDurationMs)
                                        ) + fadeIn(tween(enterDurationMs))
                                    }
                                },
                                popExitTransition = {
                                    val fromTop = initialState.destination.route in topLevelRouteSet
                                    val toTop = targetState.destination.route in topLevelRouteSet
                                    if (fromTop && toTop) {
                                        fadeOut(tween(exitDurationMs))
                                    } else {
                                        slideOutHorizontally(
                                            targetOffsetX = { (it * 0.16f).toInt() },
                                            animationSpec = tween(exitDurationMs)
                                        ) + fadeOut(tween(exitDurationMs)) + scaleOut(
                                            targetScale = 0.98f,
                                            animationSpec = tween(exitDurationMs)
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
                                                navController.navigate(Routes.ramaDetail(rec.oaiIdentifier))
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

                                composable(
                                    route = Routes.RAMA_DETAIL,
                                    arguments = Routes.ramaDetailArguments,
                                    deepLinks = Routes.ramaDetailDeepLinks
                                ) { entry ->
                                    val oaiId = entry.arguments?.getString(Routes.RAMA_DETAIL_ARG).orEmpty()
                                    val record = selectedRecord?.takeIf { it.oaiIdentifier == oaiId }
                                    if (record == null && oaiId.isNotBlank()) {
                                        LaunchedEffect(oaiId) {
                                            viewModel.restoreRecordByOaiId(oaiId)
                                        }
                                    }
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
                                                navController.navigate(Routes.ramaDetail(related.oaiIdentifier)) {
                                                    launchSingleTop = true
                                                }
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
                                        Surface(modifier = Modifier.fillMaxSize()) {
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                                    Text(
                                                        text = stringResource(R.string.rama_detail_loading),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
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
                                        onShowMessage = { viewModel.showMessage(it) },
                                        onShowUndoMessage = { msg, actionLabel, undo ->
                                            appScope.launch {
                                                val result = snackbarHostState.showSnackbar(
                                                    message = msg,
                                                    actionLabel = actionLabel,
                                                    duration = SnackbarDuration.Long
                                                )
                                                if (result == SnackbarResult.ActionPerformed) undo()
                                            }
                                        }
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
                                        onHighContrastChange = { viewModel.setHighContrast(it) },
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
