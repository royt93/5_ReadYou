package com.mckimquyen.reader.ui.page.setting

import android.app.Activity
import android.content.Intent
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AddCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.StarRate
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.mckimquyen.reader.BuildConfig
import com.mckimquyen.reader.R
import com.mckimquyen.reader.infrastructure.android.AppLog
import com.mckimquyen.reader.infrastructure.pref.EInkModePref
import com.mckimquyen.reader.infrastructure.pref.LocalEInkMode
import com.mckimquyen.reader.infrastructure.pref.LocalNewVersionNumber
import com.mckimquyen.reader.infrastructure.pref.LocalSkipVersionNumber
import com.mckimquyen.reader.ui.component.base.Banner
import com.mckimquyen.reader.ui.component.base.BaseScaffold
import com.mckimquyen.reader.ui.component.base.settingsPageContainerColor
import com.mckimquyen.reader.ui.component.base.DisplayText
import com.mckimquyen.reader.ui.component.base.FeedbackIconButton
import com.mckimquyen.reader.ui.ext.dataStore
import com.mckimquyen.reader.ui.ext.feedAutopilotPendingCountFlow
import com.mckimquyen.reader.ui.ext.getCurrentVersion
import com.mckimquyen.reader.ui.ext.moreApp
import com.mckimquyen.reader.ui.ext.openBrowserPolicy
import com.mckimquyen.reader.ui.ext.openUrlInBrowser
import com.mckimquyen.reader.ui.ext.rateApp
import com.mckimquyen.reader.ui.ext.shareApp
import com.mckimquyen.reader.ui.ext.showToast
import com.mckimquyen.reader.ui.widget.ArticleWidgetPinHelper
import com.mckimquyen.reader.ui.widget.WidgetPinRequestResult
import com.mckimquyen.reader.ui.page.about.AboutActivity
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Inbox
import com.mckimquyen.reader.ui.page.common.RouteName
import com.mckimquyen.reader.ui.page.setting.tip.UpdateDialog
import com.mckimquyen.reader.ui.page.setting.tip.UpdateViewModel
import com.mckimquyen.reader.ui.theme.palette.onLight
/** Groups the long settings list; a header is not clickable and is announced as a heading. */
@Composable
private fun SettingsSectionHeader(text: String) {
    Text(
        text = text,
        modifier = Modifier
            .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 4.dp)
            .semantics { heading() },
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
fun SettingsPage(
    navController: NavHostController,
    updateViewModel: UpdateViewModel = hiltViewModel(),
    activity: Activity,
) {
    val context = LocalContext.current
    val newVersion = LocalNewVersionNumber.current
    val skipVersion = LocalSkipVersionNumber.current
    val currentVersion by remember { mutableStateOf(context.getCurrentVersion()) }
    val eInkMode = LocalEInkMode.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    // No BackHandler: NavHost already pops on Back. A handler that called popBackStack() here also took the Back of any screen opened on top of this one.

    BaseScaffold(
        containerColor = settingsPageContainerColor(),
        navigationIcon = {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                FeedbackIconButton(
                    imageVector = Icons.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = MaterialTheme.colorScheme.onSurface
                ) {
                    navController.popBackStack()
                }
            }
        },
        content = {
            LazyColumn {
                item {
                    DisplayText(text = stringResource(R.string.settings), desc = "")
                }
                // E-Ink turns the whole app white and grey; without a sign on screen it looked like a random background change.
                if (eInkMode.value) {
                    item {
                        Banner(
                            title = stringResource(R.string.eink_active_title),
                            desc = stringResource(R.string.eink_active_desc),
                            icon = Icons.Outlined.Lightbulb,
                        ) {
                            AppLog.event("setting", "eink-banner-off")
                            EInkModePref.OFF.put(context, scope)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
                item {
                    Box {
                        if (newVersion.whetherNeedUpdate(currentVersion, skipVersion)) {
                            Banner(
                                modifier = Modifier.zIndex(1f),
                                title = stringResource(R.string.get_new_updates),
                                desc = stringResource(
                                    R.string.get_new_updates_desc,
                                    newVersion.toString(),
                                ),
                                icon = Icons.Outlined.Lightbulb,
                                action = {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.close),
                                    )
                                },
                            ) {
                                updateViewModel.showDialog()
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                        // Banner(
                        //     title = stringResource(R.string.in_coding),
                        //     desc = stringResource(R.string.coming_soon),
                        //     icon = Icons.Outlined.Lightbulb,
                        // )
                    }
                }
                item {
                    SettingsSectionHeader(stringResource(R.string.general))
                }
                item {
                    SelectableSettingGroupItem(
                        title = stringResource(R.string.privacy_settings_title),
                        desc = stringResource(R.string.privacy_settings_desc),
                        icon = Icons.Outlined.Security,
                    ) {
                        navController.navigate(RouteName.PRIVACY_SETTINGS) {
                            launchSingleTop = true
                        }
                    }
                }
                item {
                    SelectableSettingGroupItem(
                        title = stringResource(R.string.accounts),
                        desc = stringResource(R.string.accounts_desc),
                        icon = Icons.Outlined.AccountCircle,
                    ) {
                        navController.navigate(RouteName.ACCOUNTS) {
                            launchSingleTop = true
                        }
                    }
                }
                item {
                    SelectableSettingGroupItem(
                        title = stringResource(R.string.vip_title),
                        desc = stringResource(R.string.vip_settings_desc),
                        icon = Icons.Outlined.WorkspacePremium,
                    ) {
                        navController.navigate(RouteName.VIP) {
                            launchSingleTop = true
                        }
                    }
                }
                item {
                    SelectableSettingGroupItem(
                        title = stringResource(R.string.local_sync_title),
                        desc = stringResource(R.string.local_sync_send_instructions),
                        icon = Icons.Outlined.CloudSync,
                    ) {
                        navController.navigate(RouteName.LOCAL_SYNC) { launchSingleTop = true }
                    }
                }
                item {
                    SelectableSettingGroupItem(
                        title = stringResource(R.string.webdav_backup_title),
                        desc = stringResource(R.string.webdav_backup_desc),
                        icon = Icons.Outlined.CloudSync,
                    ) {
                        navController.navigate(RouteName.OPML_BACKUP) {
                            launchSingleTop = true
                        }
                    }
                }
                item {
                    SelectableSettingGroupItem(
                        title = stringResource(R.string.feed_health_title),
                        desc = stringResource(R.string.feed_health_desc),
                        icon = Icons.Outlined.HealthAndSafety,
                    ) {
                        navController.navigate(RouteName.FEED_HEALTH) {
                            launchSingleTop = true
                        }
                    }
                }
                item {
                    SettingsSectionHeader(stringResource(R.string.feeds))
                }
                item {
                    val pending by remember(context) { context.dataStore.feedAutopilotPendingCountFlow() }
                        .collectAsState(initial = 0)
                    val baseDesc = stringResource(R.string.feed_autopilot_desc)
                    SelectableSettingGroupItem(
                        title = stringResource(R.string.feed_autopilot_title),
                        desc = if (pending > 0) "$baseDesc\n${stringResource(R.string.feed_autopilot_settings_pending, pending)}" else baseDesc,
                        icon = Icons.Outlined.FilterAlt,
                    ) {
                        navController.navigate(RouteName.FEED_AUTOPILOT) { launchSingleTop = true }
                    }
                }
                item {
                    SelectableSettingGroupItem(
                        title = stringResource(R.string.smart_filter_title),
                        desc = stringResource(R.string.smart_filter_desc),
                        icon = Icons.Outlined.FilterAlt,
                    ) {
                        navController.navigate(RouteName.SMART_FILTER) {
                            launchSingleTop = true
                        }
                    }
                }
                item {
                    SelectableSettingGroupItem(
                        title = stringResource(R.string.watchdog_inbox_title),
                        desc = stringResource(R.string.watchdog_inbox_desc),
                        icon = Icons.Outlined.Inbox,
                    ) {
                        navController.navigate(RouteName.WATCHDOG_INBOX) {
                            launchSingleTop = true
                        }
                    }
                }
                item {
                    SelectableSettingGroupItem(
                        title = stringResource(R.string.archive_query_title),
                        desc = stringResource(R.string.archive_query_desc),
                        icon = Icons.Outlined.History,
                    ) {
                        navController.navigate(RouteName.ARCHIVE_QUERY) { launchSingleTop = true }
                    }
                }
                item {
                    SelectableSettingGroupItem(
                        title = stringResource(R.string.notebook_title),
                        desc = stringResource(R.string.notebook_settings_desc),
                        icon = Icons.Outlined.AutoStories,
                    ) {
                        navController.navigate(RouteName.NOTEBOOK) {
                            launchSingleTop = true
                        }
                    }
                }
                item {
                    SelectableSettingGroupItem(
                        title = stringResource(R.string.second_brain_title),
                        desc = stringResource(R.string.second_brain_settings_desc),
                        icon = Icons.Outlined.Hub,
                    ) {
                        navController.navigate(RouteName.SECOND_BRAIN) {
                            launchSingleTop = true
                        }
                    }
                }
                item {
                    SelectableSettingGroupItem(
                        title = stringResource(R.string.reading_stats_title),
                        desc = stringResource(R.string.reading_stats_settings_desc),
                        icon = Icons.Outlined.BarChart,
                    ) {
                        navController.navigate(RouteName.READING_STATISTICS) {
                            launchSingleTop = true
                        }
                    }
                }
                item {
                    SelectableSettingGroupItem(
                        title = stringResource(R.string.widget_article_name),
                        desc = stringResource(R.string.widget_article_desc),
                        icon = Icons.Outlined.AddCircle,
                    ) {
                        when (ArticleWidgetPinHelper.requestPinResult(context)) {
                            WidgetPinRequestResult.REQUESTED ->
                                context.showToast(context.getString(R.string.widget_article_pin_requested))
                            WidgetPinRequestResult.UNSUPPORTED ->
                                context.showToast(context.getString(R.string.widget_article_pin_unsupported))
                            WidgetPinRequestResult.REJECTED -> Unit
                        }
                    }
                }
                item {
                    SettingsSectionHeader(stringResource(R.string.advanced))
                }
                item {
                    SelectableSettingGroupItem(
                        title = stringResource(R.string.ai_settings_title),
                        desc = stringResource(R.string.ai_settings_desc),
                        icon = Icons.Outlined.AutoAwesome,
                    ) {
                        navController.navigate(RouteName.AI_SETTINGS) {
                            launchSingleTop = true
                        }
                    }
                }
                item {
                    SelectableSettingGroupItem(
                        title = stringResource(R.string.brain_rpg_title),
                        desc = stringResource(R.string.brain_rpg_settings_desc),
                        icon = Icons.Outlined.Psychology,
                    ) {
                        navController.navigate(RouteName.BRAIN_RPG) {
                            launchSingleTop = true
                        }
                    }
                }
                item {
                    SelectableSettingGroupItem(
                        title = stringResource(R.string.zen_settings_title),
                        desc = stringResource(R.string.zen_daily_edition_desc),
                        icon = Icons.Outlined.Spa,
                    ) {
                        navController.navigate(RouteName.ZEN_FOCUS) {
                            launchSingleTop = true
                        }
                    }
                }
                item {
                    SettingsSectionHeader(stringResource(R.string.appearance))
                }
                item {
                    SelectableSettingGroupItem(
                        title = stringResource(R.string.color_and_style),
                        desc = stringResource(R.string.color_and_style_desc),
                        icon = Icons.Outlined.Palette,
                    ) {
                        navController.navigate(RouteName.COLOR_AND_STYLE) {
                            launchSingleTop = true
                        }
                    }
                }
                item {
                    SelectableSettingGroupItem(
                        title = stringResource(R.string.interaction),
                        desc = stringResource(R.string.interaction_desc),
                        icon = Icons.Outlined.TouchApp,
                    ) {
                        navController.navigate(RouteName.INTERACTION) {
                            launchSingleTop = true
                        }
                    }
                }
                item {
                    SelectableSettingGroupItem(
                        title = stringResource(R.string.languages),
                        desc = stringResource(R.string.languages_desc),
                        icon = Icons.Outlined.Language,
                    ) {
                        navController.navigate(RouteName.LANGUAGES) {
                            launchSingleTop = true
                        }
                    }
                }
                item {
                    SettingsSectionHeader(stringResource(R.string.about_title))
                }
                item {
                    SelectableSettingGroupItem(
                        title = stringResource(R.string.version),
                        desc = BuildConfig.VERSION_NAME,
                        icon = Icons.Outlined.Build,
                    ) {
                    }
                }
                item {
                    SelectableSettingGroupItem(
                        title = stringResource(R.string.rate_app),
                        desc = stringResource(R.string.rate_app_desc),
                        icon = Icons.Outlined.StarRate,
                    ) {
                        context.rateApp(packageName = context.packageName)
                    }
                }
                item {
                    SelectableSettingGroupItem(
                        title = stringResource(R.string.more_apps),
                        desc = stringResource(R.string.more_apps_desc),
                        icon = Icons.Outlined.Download,
                    ) {
                        context.moreApp()
                    }
                }
                item {
                    SelectableSettingGroupItem(
                        title = stringResource(R.string.share_app),
                        desc = stringResource(R.string.share_app_desc),
                        icon = Icons.Outlined.Share,
                    ) {
                        context.shareApp()
                    }
                }
                item {
                    SelectableSettingGroupItem(
                        title = stringResource(R.string.term_and_policy),
                        desc = stringResource(R.string.term_and_policy_desc),
                        icon = Icons.Outlined.Policy,
                    ) {
                        context.openBrowserPolicy()
                    }
                }
                item {
                    SelectableSettingGroupItem(
                        title = stringResource(R.string.about_title),
                        desc = stringResource(R.string.about_desc),
                        icon = Icons.Outlined.Info,
                    ) {
                        context.startActivity(Intent(activity, AboutActivity::class.java))
                    }
                }
                item {
                    SelectableSettingGroupItem(
                        title = stringResource(R.string.source_code_original),
                        desc = stringResource(R.string.source_code_desc),
                        icon = Icons.Outlined.Code,
                    ) {
                        context.openUrlInBrowser("https://github.com/Ashinch/ReadYou")
                    }
                }
                item {
                    SelectableSettingGroupItem(
                        title = stringResource(R.string.source_code_current),
                        desc = stringResource(R.string.source_code_desc),
                        icon = Icons.Outlined.Code,
                    ) {
                        context.openUrlInBrowser("https://github.com/royt93/5_ReadYou")
                    }
                }
                item {
                    SelectableSettingGroupItem(
                        title = stringResource(R.string.beta_testing_community),
                        desc = stringResource(R.string.beta_testing_desc),
                        icon = Icons.Outlined.AddCircle,
                    ) {
                        context.rateApp("com.mckimquyen.bemytester")
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        }
    )

    UpdateDialog()
}
