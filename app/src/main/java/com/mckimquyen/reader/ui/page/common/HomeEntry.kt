package com.mckimquyen.reader.ui.page.common

import com.mckimquyen.reader.infrastructure.android.AppLog
import com.mckimquyen.reader.infrastructure.android.BackTrace
import com.mckimquyen.reader.infrastructure.android.AppOpenGuard
import com.mckimquyen.reader.infrastructure.android.AppOpenGuard.Companion.launchGuarded
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.mckimquyen.reader.domain.p2psync.LanAccess
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.mckimquyen.reader.domain.model.general.Filter
import com.mckimquyen.reader.infrastructure.pref.LocalDarkTheme
import com.mckimquyen.reader.infrastructure.pref.LocalEInkMode
import com.mckimquyen.reader.infrastructure.pref.LocalReadingDarkTheme
import com.mckimquyen.reader.infrastructure.android.NotificationHelper
import com.mckimquyen.reader.ui.component.commute.CommuteCastDialog
import androidx.compose.runtime.collectAsState

import com.mckimquyen.reader.ui.ext.animatedComposable
import com.mckimquyen.reader.ui.ext.collectAsStateValue
import com.mckimquyen.reader.ui.ext.findActivity
import com.mckimquyen.reader.ui.ext.initialFilter
import com.mckimquyen.reader.ui.ext.initialPage
import com.mckimquyen.reader.ui.ext.isFirstLaunch
import com.mckimquyen.reader.ui.page.home.HomeViewModel
import com.mckimquyen.reader.ui.page.home.addsources.AddSourceDetailPage
import com.mckimquyen.reader.ui.page.home.addsources.AddSourcesMainPage
import com.mckimquyen.reader.ui.page.home.feed.FeedsPage
import com.mckimquyen.reader.ui.page.home.flow.FlowPage
import com.mckimquyen.reader.ui.page.collection.SmartCollectionDetailPage
import com.mckimquyen.reader.ui.page.collection.SmartCollectionsPage
import com.mckimquyen.reader.ui.page.onthisday.OnThisDayPage
import com.mckimquyen.reader.ui.page.statistics.ReadingStatisticsPage
import com.mckimquyen.reader.ui.page.triage.TriagePage
import com.mckimquyen.reader.ui.page.home.read.ReadingPage
import com.mckimquyen.reader.ui.page.digest.DigestPage
import com.mckimquyen.reader.ui.page.digest.DigestViewModel
import com.mckimquyen.reader.ui.page.notebook.NotebookPage
import com.mckimquyen.reader.ui.page.reels.ReelsPage
import com.mckimquyen.reader.ui.page.secondbrain.SecondBrainPage
import com.mckimquyen.reader.ui.page.secondbrain.SecondBrainViewModel
import com.mckimquyen.reader.ui.page.secondbrain.galaxy.GalaxyViewModel
import androidx.compose.ui.res.stringResource
import com.mckimquyen.reader.R
import com.mckimquyen.reader.ui.component.rpg.StreakRescueDialog
import com.mckimquyen.reader.ui.page.rpg.BrainRpgPage
import com.mckimquyen.reader.ui.page.rpg.StreakRescueUiState
import com.mckimquyen.reader.ui.page.rpg.StreakRescueViewModel
import com.mckimquyen.reader.ui.page.setting.SettingsPage
import com.mckimquyen.reader.ui.page.setting.ai.AiSettingsPage
import com.mckimquyen.reader.ui.page.setting.privacy.PrivacySettingsPage
import com.mckimquyen.reader.ui.page.setting.zen.ZenSettingsPage
import com.mckimquyen.reader.ui.page.setting.acc.AccountDetailsPage
import com.mckimquyen.reader.ui.page.setting.acc.AccountsPage
import com.mckimquyen.reader.ui.page.setting.acc.AddAccountsPage
import com.mckimquyen.reader.ui.page.setting.color.ColorAndStylePage
import com.mckimquyen.reader.ui.page.setting.color.DarkThemePage
import com.mckimquyen.reader.ui.page.setting.color.feed.FeedsPageStylePage
import com.mckimquyen.reader.ui.page.setting.color.flow.FlowPageStylePage
import com.mckimquyen.reader.ui.page.setting.color.reading.ReadingDarkThemePage
import com.mckimquyen.reader.ui.page.setting.color.reading.ReadingImagePage
import com.mckimquyen.reader.ui.page.setting.color.reading.ReadingStylePage
import com.mckimquyen.reader.ui.page.setting.color.reading.ReadingTextPage
import com.mckimquyen.reader.ui.page.setting.color.reading.ReadingTitlePage
import com.mckimquyen.reader.ui.page.setting.color.reading.ReadingVideoPage
import com.mckimquyen.reader.ui.page.setting.interaction.InteractionPage
import com.mckimquyen.reader.ui.page.setting.language.LanguagesPage
import com.mckimquyen.reader.ui.page.setting.tip.TipsAndSupportPage
import com.mckimquyen.reader.ui.page.setting.vip.VipManagementPage
import com.mckimquyen.reader.ui.page.radar.ArticleDiffPage
import com.mckimquyen.reader.ui.component.oracle.OracleBettingSection
import com.mckimquyen.reader.ui.component.oracle.OracleClaimSheet
import com.mckimquyen.reader.ui.page.oracle.LocalOpenOracleClaim
import com.mckimquyen.reader.ui.page.oracle.OracleBettingViewModel
import com.mckimquyen.reader.ui.page.oracle.LocalOracleClaims
import com.mckimquyen.reader.ui.page.oracle.OracleClaimsViewModel
import com.mckimquyen.reader.ui.page.radar.LocalOpenRadarDiff
import com.mckimquyen.reader.ui.page.rpg.LocalOpenPrivacySettings
import com.mckimquyen.reader.ui.page.radar.LocalRadarFlags
import com.mckimquyen.reader.ui.page.headline.LocalHeadlineSignalsEnabled
import com.mckimquyen.reader.ui.page.radar.RadarFlagsViewModel
import com.mckimquyen.reader.ui.page.startup.StartupPage
import com.mckimquyen.reader.ui.page.archivequery.ArchiveQueryPage
import com.mckimquyen.reader.ui.page.archivequery.ArchiveQueryViewModel
import com.mckimquyen.reader.ui.page.p2psync.LocalSyncPage
import com.mckimquyen.reader.ui.page.p2psync.copySyncText
import com.mckimquyen.reader.ui.page.p2psync.LocalSyncViewModel
import com.mckimquyen.reader.ui.ext.currentAccountId
import com.mckimquyen.reader.ui.ext.share
import com.mckimquyen.reader.ui.ext.currentAccountType
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.compose.runtime.DisposableEffect
import com.mckimquyen.reader.ui.theme.AppTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import com.mckimquyen.reader.ui.ext.dataStore
import com.mckimquyen.reader.ui.ext.headlineSignalsFlow
import com.mckimquyen.reader.ui.ext.DataStoreKeys

@Composable
fun HomeEntry(
    homeViewModel: HomeViewModel = hiltViewModel(),
    activity: Activity,
) {
    val context = LocalContext.current
    val eInk = LocalEInkMode.current.value
    var isReadingPage by rememberSaveable { mutableStateOf(false) }
    val filterUiState = homeViewModel.filterUiState.collectAsStateValue()
    val navController = rememberNavController()

    val intent by rememberSaveable { mutableStateOf(context.findActivity()?.intent) }
    var openArticleId by rememberSaveable {
        mutableStateOf(intent?.extras?.getString(ExtraName.ARTICLE_ID) ?: "")
    }
    var initialRoute by rememberSaveable {
        mutableStateOf(intent?.getStringExtra(NotificationHelper.EXTRA_INITIAL_ROUTE).orEmpty())
    }
    // Read before replaceExtras(null) below: the LaunchedEffect that used to read the extra ran after it, so the "Morning Radio ready" notification never opened the player.
    var startCommute by rememberSaveable {
        mutableStateOf(intent?.getBooleanExtra(NotificationHelper.EXTRA_START_COMMUTE, false) == true)
    }
    intent?.replaceExtras(null)
    val notificationRoute = initialRoute.takeIf(String::isNotBlank)

    val showCommuteCast by homeViewModel.showCommuteCast.collectAsState()

    LaunchedEffect(Unit) {
        if (startCommute) {
            startCommute = false
            AppLog.event("commute", "open-from-notification")
            homeViewModel.openCommuteCast()
        }
    }

    LaunchedEffect(Unit) {
        // Load initial page asynchronously to avoid blocking
        val initialPage = withContext(Dispatchers.IO) {
            context.dataStore.data.map { prefs ->
                prefs[DataStoreKeys.InitialPage.key] ?: 0
            }.first()
        }

        resolveInitialRoute(notificationRoute, initialPage)?.let { route ->
            navController.navigate(route) { launchSingleTop = true }
            if (route == RouteName.BRAIN_RPG) initialRoute = ""
        }

        // Load initial filter asynchronously to avoid blocking
        val initialFilter = withContext(Dispatchers.IO) {
            context.dataStore.data.map { prefs ->
                prefs[DataStoreKeys.InitialFilter.key] ?: 2
            }.first()
        }

        homeViewModel.changeFilter(
            filterUiState.copy(
                filter = when (initialFilter) {
                    0 -> Filter.Starred
                    1 -> Filter.Unread
                    2 -> Filter.All
                    3 -> Filter.AddSources
                    else -> Filter.All
                }
            )
        )

        // This is finally
        navController.currentBackStackEntryFlow.collectLatest {
            Log.i("RLog", "currentBackStackEntry: ${navController.currentDestination?.route}")
            AppLog.event("nav", "screen", "route" to navController.currentDestination?.route)
            BackTrace.nav(
                route = navController.currentDestination?.route,
                depth = navController.currentBackStack.value.count { it.destination.route != null },
                previous = navController.previousBackStackEntry?.destination?.route,
                stack = navController.currentBackStack.value.mapNotNull { it.destination.route }.joinToString(">"),
                state = navController.currentBackStackEntry?.lifecycle?.currentState?.name,
                hasBackCallbacks = context.findActivity()?.let { (it as? androidx.activity.ComponentActivity)?.onBackPressedDispatcher?.hasEnabledCallbacks() } ?: false,
            )
            // Animation duration takes 310 ms
            delay(310L)
            isReadingPage = navController.currentDestination?.route == "${RouteName.READING}/{articleId}"
        }
    }

    LaunchedEffect(openArticleId) {
        if (openArticleId.isNotEmpty()) {
            navController.navigate(RouteName.FLOW) {
                launchSingleTop = true
            }
            navController.navigate(readingRoute(openArticleId)) {
                launchSingleTop = true
            }
            openArticleId = ""
        }
    }

    val useDarkTheme = !eInk && if (isReadingPage) {
        LocalReadingDarkTheme.current.isDarkTheme()
    } else {
        LocalDarkTheme.current.isDarkTheme()
    }

    AppTheme(useDarkTheme = useDarkTheme) {

        // MainActivity.enableEdgeToEdge() owns transparent system bars; only icon contrast changes here.
        LaunchedEffect(useDarkTheme) {
            activity.window.decorView.let { decorView ->
                androidx.core.view.WindowCompat.getInsetsController(activity.window, decorView).run {
                    isAppearanceLightStatusBars = !useDarkTheme
                    isAppearanceLightNavigationBars = !useDarkTheme
                }
            }
        }

        CommuteCastDialog(
            visible = showCommuteCast,
            onDismiss = { homeViewModel.closeCommuteCast() },
        )

        // RPG-03: offer to save or restart a broken streak, at most once per UTC day (see StreakRescuePolicy).
        val streakRescueViewModel: StreakRescueViewModel = hiltViewModel()
        val streakRescueState by streakRescueViewModel.state.collectAsState()
        LaunchedEffect(Unit) { streakRescueViewModel.checkOnStartup() }
        (streakRescueState as? StreakRescueUiState.Prompt)?.let { rescue ->
            val adFailedMessage = if (rescue.adFailed) stringResource(R.string.streak_rescue_ad_failed) else null
            StreakRescueDialog(
                offer = rescue.offer,
                isLoadingAd = rescue.isLoadingAd,
                errorMessage = adFailedMessage,
                onRescueWithAd = { streakRescueViewModel.onRescueWithAd(activity) },
                onRestartFromScratch = { streakRescueViewModel.onRestartFromScratch() },
                onDismissLater = { streakRescueViewModel.onDismissLater() },
            )
        }

        val radarFlagsViewModel: RadarFlagsViewModel = hiltViewModel()
        val radarFlags by radarFlagsViewModel.flags.collectAsState()
        val oracleClaimsViewModel: OracleClaimsViewModel = hiltViewModel()
        val oracleClaims by oracleClaimsViewModel.claims.collectAsState()
        var openOracleArticleId by remember { mutableStateOf<String?>(null) }
        val oracleBettingViewModel: OracleBettingViewModel = hiltViewModel()
        val oracleBetState by oracleBettingViewModel.state.collectAsState()
        val oracleBetFailed by oracleBettingViewModel.failed.collectAsState()
        val oracleEvidence by oracleBettingViewModel.evidence.collectAsState()
        // DataStore flow phản ứng tức thời khi người dùng bật/tắt trong Cài đặt; không đọc một lần qua get().
        val headlineSignalsReactive by remember(context) {
            context.dataStore.headlineSignalsFlow()
        }.collectAsState(initial = true)
        CompositionLocalProvider(
            LocalRadarFlags provides radarFlags,
            LocalOracleClaims provides oracleClaims,
            LocalOpenOracleClaim provides { articleId ->
                openOracleArticleId = articleId
                oracleClaims[articleId]?.let(oracleBettingViewModel::open)
            },
            LocalHeadlineSignalsEnabled provides headlineSignalsReactive,
            LocalOpenRadarDiff provides { articleId ->
                navController.navigate(articleDiffRoute(articleId)) { launchSingleTop = true }
            },
            LocalOpenPrivacySettings provides {
                navController.navigate(RouteName.PRIVACY_SETTINGS) { launchSingleTop = true }
            },
        ) {
            OracleClaimSheet(
                card = openOracleArticleId?.let { oracleClaims[it] },
                onDismiss = {
                    openOracleArticleId = null
                    oracleBettingViewModel.close()
                },
                footer = {
                    oracleBetState?.let { betState ->
                        OracleBettingSection(
                            state = betState,
                            failed = oracleBetFailed,
                            onPlaceBet = oracleBettingViewModel::placeBet,
                            onSettle = oracleBettingViewModel::settle,
                            evidence = oracleEvidence,
                            onOpenArticle = { id ->
                                openOracleArticleId = null
                                oracleBettingViewModel.close()
                                navController.navigate(readingRoute(id)) { launchSingleTop = true }
                            },
                        )
                    }
                },
            )
        // Chosen once. It used to be evaluated on every recomposition: after the user agreed to the Terms the flag turned false, the start destination changed from STARTUP
        // to FEEDS, NavHost built a new graph and reset the back stack, so the first article opened after a fresh install jumped back to Feeds 0.4 s later.
        val startDestination = remember { if (context.isFirstLaunch) RouteName.STARTUP else RouteName.FEEDS }
        NavHost(
            modifier = Modifier.background(MaterialTheme.colorScheme.surface),
            navController = navController,
            startDestination = startDestination,
        ) {
            // Startup
            animatedComposable(route = RouteName.STARTUP, eInk = eInk) {
                StartupPage(navController)
            }

            // Home
            animatedComposable(route = RouteName.FEEDS, eInk = eInk) {
                FeedsPage(navController = navController, homeViewModel = homeViewModel)
            }
            animatedComposable(route = RouteName.FLOW, eInk = eInk) {
                FlowPage(
                    navController = navController,
                    homeViewModel = homeViewModel,
                )
            }
            animatedComposable(route = RouteName.SMART_COLLECTIONS, eInk = eInk) {
                SmartCollectionsPage(navController = navController)
            }
            animatedComposable(route = RouteName.ON_THIS_DAY, eInk = eInk) {
                OnThisDayPage(navController = navController)
            }
            animatedComposable(route = RouteName.READING_STATISTICS, eInk = eInk) {
                ReadingStatisticsPage(navController = navController)
            }
            animatedComposable(route = RouteName.SMART_COLLECTION_DETAIL, eInk = eInk) { backStackEntry ->
                val collectionId = backStackEntry.arguments?.getString("collectionId").orEmpty()
                SmartCollectionDetailPage(navController = navController, collectionId = collectionId)
            }
            animatedComposable(route = RouteName.DAILY_DIGEST, eInk = eInk) {
                val digestViewModel: DigestViewModel = hiltViewModel()
                val state by digestViewModel.state.collectAsState()
                DigestPage(
                    state = state,
                    onGenerate = { digestViewModel.generate() },
                    onRetry = { digestViewModel.generate() },
                    onOpenSource = { articleId ->
                        navController.navigate(readingRoute(articleId)) { launchSingleTop = true }
                    },
                    onSelectDigest = { id -> digestViewModel.selectDigest(id) },
                    onBack = { navController.popBackStack() },
                )
            }
            animatedComposable(route = "${RouteName.READING}/{articleId}", eInk = eInk) {
                ReadingPage(navController = navController, homeViewModel = homeViewModel)
            }
            animatedComposable(route = RouteName.ADD_SOURCES, eInk = eInk) {
                AddSourcesMainPage(navController = navController)
            }

            // News Reels
            animatedComposable(route = RouteName.REELS, eInk = eInk) {
                ReelsPage(navController = navController)
            }

            // Feed Zero Triage (EXC-14)
            animatedComposable(route = RouteName.FEED_ZERO_TRIAGE, eInk = eInk) {
                TriagePage(
                    navController = navController,
                    onBack = { navController.popBackStack() },
                )
            }
            animatedComposable(route = "${RouteName.ADD_SOURCES_DETAIL}/{countryCode}", eInk = eInk) { backStackEntry ->
                val countryCode = backStackEntry.arguments?.getString("countryCode") ?: "en"
                AddSourceDetailPage(navController = navController, countryCode = countryCode)
            }

            // Settings
            animatedComposable(route = RouteName.SETTINGS, eInk = eInk) {
                SettingsPage(navController = navController, activity = activity)
            }

            // AI Settings & BYOK
            animatedComposable(route = RouteName.AI_SETTINGS, eInk = eInk) {
                AiSettingsPage(navController = navController, activity = activity)
            }

            animatedComposable(route = RouteName.PRIVACY_SETTINGS, eInk = eInk) {
                PrivacySettingsPage(navController = navController)
            }

            // Zen Focus & Speed Reading
            animatedComposable(route = RouteName.ZEN_FOCUS, eInk = eInk) {
                ZenSettingsPage(navController = navController, activity = activity)
            }

            // Feed Health Center
            animatedComposable(route = RouteName.FEED_HEALTH, eInk = eInk) {
                com.mckimquyen.reader.ui.page.setting.feedhealth.FeedHealthPage(
                    navController = navController,
                    activity = activity
                )
            }

            // Smart Filter Rules
            animatedComposable(route = RouteName.SMART_FILTER, eInk = eInk) {
                com.mckimquyen.reader.ui.page.setting.filter.SmartFilterPage(
                    navController = navController,
                    activity = activity
                )
            }

            // WebDAV Cloud Backup
            animatedComposable(route = RouteName.OPML_BACKUP, eInk = eInk) {
                com.mckimquyen.reader.ui.page.setting.backup.WebDavBackupPage(
                    navController = navController,
                    activity = activity
                )
            }
            animatedComposable(route = RouteName.ARCHIVE_QUERY, eInk = eInk) {
                val archiveViewModel: ArchiveQueryViewModel = hiltViewModel()
                val archiveState by archiveViewModel.state.collectAsState()
                ArchiveQueryPage(
                    state = archiveState,
                    onBack = { navController.popBackStack() },
                    onSubmit = archiveViewModel::submit,
                    onRetry = archiveViewModel::retry,
                    onOpenArticle = { id -> navController.navigate(readingRoute(id)) { launchSingleTop = true } },
                )
            }
            animatedComposable(route = RouteName.FEED_AUTOPILOT, eInk = eInk) {
                val autopilotViewModel: com.mckimquyen.reader.ui.page.autopilot.FeedAutopilotViewModel = hiltViewModel()
                val autopilotState by autopilotViewModel.state.collectAsState()
                val pendingUnsubscribe by autopilotViewModel.pendingUnsubscribe.collectAsState()
                val autopilotEnabled by autopilotViewModel.enabled.collectAsState()
                com.mckimquyen.reader.ui.page.autopilot.FeedAutopilotPage(
                    state = autopilotState,
                    enabled = autopilotEnabled,
                    pendingUnsubscribe = pendingUnsubscribe,
                    onBack = { navController.popBackStack() },
                    onToggleEnabled = autopilotViewModel::toggleEnabled,
                    onRequestUnsubscribe = autopilotViewModel::requestUnsubscribe,
                    onSnooze = autopilotViewModel::snoozeFeed,
                    onKeep = autopilotViewModel::keepFeed,
                    onConfirmUnsubscribe = autopilotViewModel::confirmUnsubscribe,
                    onCancelUnsubscribe = autopilotViewModel::cancelUnsubscribe,
                    onRetry = autopilotViewModel::refresh,
                )
            }
            animatedComposable(route = RouteName.LOCAL_SYNC, eInk = eInk) {
                val syncViewModel: LocalSyncViewModel = hiltViewModel()
                val syncState by syncViewModel.state.collectAsState()
                val pairedPeers by syncViewModel.pairedPeers.collectAsState()
                val nearbyPeers by syncViewModel.discovered.collectAsState()
                val replyPeer by syncViewModel.replyPeer.collectAsState()
                // Usable only while the stored pairing still opens; otherwise the page shows no send-back action.
                val replyLabel = replyPeer?.let { reply ->
                    pairedPeers.firstOrNull { it.peerId == reply.peerId && !it.needsRepair }?.label
                }
                val lanPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                    AppOpenGuard.shared.onResult()
                    if (granted) syncViewModel.startFindingPeers()
                }
                LaunchedEffect(syncViewModel) {
                    syncViewModel.refreshPeers()
                    syncViewModel.startFindingPeers()
                }
                // EXC-05d: one paired device and one broadcaster on an idle Local screen start a receive by themselves (preview only, no Apply).
                val isLocalAccount = context.currentAccountType == com.mckimquyen.reader.domain.model.account.AccountType.Local.id
                LaunchedEffect(pairedPeers, nearbyPeers, syncState, isLocalAccount) {
                    syncViewModel.maybeAutoReceive(context.currentAccountId, isLocalAccount)
                }
                val processLifecycle = ProcessLifecycleOwner.get().lifecycle
                DisposableEffect(syncViewModel) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_STOP) syncViewModel.onScreenStopped()
                    }
                    processLifecycle.addObserver(observer)
                    onDispose {
                        processLifecycle.removeObserver(observer)
                        syncViewModel.onScreenStopped()
                    }
                }
                LocalSyncPage(
                    state = syncState,
                    isLocal = context.currentAccountType == com.mckimquyen.reader.domain.model.account.AccountType.Local.id,
                    onBack = { navController.popBackStack() },
                    onStartSend = { syncViewModel.startSend(context.currentAccountId) },
                    onLoadPreview = { url, secret -> syncViewModel.loadPreview(context.currentAccountId, url, secret) },
                    onLoadPreviewAndPair = { url, secret, label -> syncViewModel.loadPreview(context.currentAccountId, url, secret, label) },
                    onCancel = syncViewModel::cancelPreview,
                    onStopSend = syncViewModel::stopSend,
                    onApply = { syncViewModel.applyPreview(context.currentAccountId) },
                    onCopyUrl = { context.copySyncText(it) },
                    onCopySecret = { context.copySyncText(it) },
                    onShareUrl = syncViewModel::shareServerUrl,
                    onShareSecret = syncViewModel::sharePairingSecret,
                    pairedPeers = pairedPeers,
                    nearby = nearbyPeers,
                    onPairNew = { label -> syncViewModel.startPairedSend(context.currentAccountId, label) },
                    onReceiveFromPeer = { peerId, peer ->
                        syncViewModel.receiveFromPaired(context.currentAccountId, peerId, peer.host, peer.port, peer.nonce)
                    },
                    onForgetPeer = syncViewModel::forgetPeer,
                    onServePeer = { peerId -> syncViewModel.servePaired(context.currentAccountId, peerId) },
                    replyPeerLabel = replyLabel,
                    onWaitForReply = syncViewModel::waitForReply,
                    onReplyToPeer = { syncViewModel.replyToPeer(context.currentAccountId) },
                    onConfirmPeer = syncViewModel::confirmPeer,
                    onOpenSettings = {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    },
                    onRequestLanPermission = { lanPermissionLauncher.launchGuarded(LanAccess.PERMISSION) },
                )
                LaunchedEffect(syncViewModel) {
                    syncViewModel.shareUrl.collect { context.share(it) }
                }
                LaunchedEffect(syncViewModel) {
                    syncViewModel.shareSecret.collect { context.share(it) }
                }
            }

            // Watchdog Alert Inbox (REEL-06)
            animatedComposable(route = RouteName.WATCHDOG_INBOX, eInk = eInk) {
                com.mckimquyen.reader.ui.page.watchdog.WatchdogInboxPage(
                    navController = navController,
                    activity = activity
                )
            }

            // Brain RPG
            animatedComposable(route = RouteName.BRAIN_RPG, eInk = eInk) {
                BrainRpgPage(navController = navController, activity = activity)
            }

            // Notebook (Second Brain)
            animatedComposable(route = RouteName.NOTEBOOK, eInk = eInk) {
                NotebookPage(navController = navController)
            }

            // Second Brain graph (EXC-08)
            animatedComposable(route = RouteName.SECOND_BRAIN, eInk = eInk) {
                val secondBrainViewModel: SecondBrainViewModel = hiltViewModel()
                val state by secondBrainViewModel.state.collectAsState()
                val galaxyViewModel: GalaxyViewModel = hiltViewModel()
                val galaxyState by galaxyViewModel.state.collectAsState()
                SecondBrainPage(
                    state = state,
                    onSelectNode = secondBrainViewModel::selectNode,
                    onRangeChange = secondBrainViewModel::setRange,
                    onOpenArticle = { id -> navController.navigate(readingRoute(id)) { launchSingleTop = true } },
                    onRetry = secondBrainViewModel::refresh,
                    galaxyState = galaxyState,
                    onSelectStar = galaxyViewModel::selectStar,
                    onGalaxyRangeChange = galaxyViewModel::setRange,
                    onGalaxyRetry = galaxyViewModel::refresh,
                    onBack = { navController.popBackStack() },
                )
            }

            // VIP
            animatedComposable(route = RouteName.VIP, eInk = eInk) {
                VipManagementPage(navController = navController)
            }

            // Accounts
            animatedComposable(route = RouteName.ACCOUNTS, eInk = eInk) {
                AccountsPage(navController)
            }

            animatedComposable(route = "${RouteName.ACCOUNT_DETAILS}/{accountId}", eInk = eInk) {
                AccountDetailsPage(navController)
            }

            animatedComposable(route = RouteName.ADD_ACCOUNTS, eInk = eInk) {
                AddAccountsPage(navController)
            }

            // Color & Style
            animatedComposable(route = RouteName.COLOR_AND_STYLE, eInk = eInk) {
                ColorAndStylePage(navController)
            }
            animatedComposable(route = RouteName.DARK_THEME, eInk = eInk) {
                DarkThemePage(navController)
            }
            animatedComposable(route = RouteName.FEEDS_PAGE_STYLE, eInk = eInk) {
                FeedsPageStylePage(navController)
            }
            animatedComposable(route = RouteName.FLOW_PAGE_STYLE, eInk = eInk) {
                FlowPageStylePage(navController)
            }
            animatedComposable(route = RouteName.READING_PAGE_STYLE, eInk = eInk) {
                ReadingStylePage(navController)
            }
            animatedComposable(route = RouteName.READING_DARK_THEME, eInk = eInk) {
                ReadingDarkThemePage(navController)
            }
            animatedComposable(route = RouteName.READING_PAGE_TITLE, eInk = eInk) {
                ReadingTitlePage(navController)
            }
            animatedComposable(route = RouteName.READING_PAGE_TEXT, eInk = eInk) {
                ReadingTextPage(navController)
            }
            animatedComposable(route = RouteName.READING_PAGE_IMAGE, eInk = eInk) {
                ReadingImagePage(navController)
            }
            animatedComposable(route = RouteName.READING_PAGE_VIDEO, eInk = eInk) {
                ReadingVideoPage(navController)
            }

            // Interaction
            animatedComposable(route = RouteName.INTERACTION, eInk = eInk) {
                InteractionPage(navController)
            }

            // Languages
            animatedComposable(route = RouteName.LANGUAGES, eInk = eInk) {
                LanguagesPage(navController = navController)
            }

            // Tips & Support
            animatedComposable(route = RouteName.TIPS_AND_SUPPORT, eInk = eInk) {
                TipsAndSupportPage(navController)
            }

            // Retraction Radar diff (EXC-10)
            animatedComposable(route = RouteName.ARTICLE_DIFF, eInk = eInk) { backStackEntry ->
                ArticleDiffPage(
                    navController = navController,
                    articleId = backStackEntry.arguments?.getString("articleId").orEmpty(),
                )
            }
        }
        }
    }
}

/** Reader route for one article id; shared so tests pin the exact destination. */
/** The id goes into one path segment; Google Reader ids hold `/`, `$`, `,` and `:`, so it is percent-encoded here and Navigation decodes it again. */
internal fun readingRoute(articleId: String): String = "${RouteName.READING}/${android.net.Uri.encode(articleId)}"

internal fun articleDiffRoute(articleId: String): String = "${RouteName.ARTICLE_DIFF_PREFIX}/${android.net.Uri.encode(articleId)}"
