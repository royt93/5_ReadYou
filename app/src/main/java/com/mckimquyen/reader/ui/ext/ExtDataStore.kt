package com.mckimquyen.reader.ui.ext

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mckimquyen.reader.domain.model.account.AccountType
import com.mckimquyen.reader.domain.commute.CommuteSchedulePolicy
import com.mckimquyen.reader.domain.sv.CommuteContentSelector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import java.io.IOException

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

val Context.skipVersionNumber: String
    get() = this.dataStore.get(DataStoreKeys.SkipVersionNumber) ?: ""
val Context.isFirstLaunch: Boolean
    get() = com.mckimquyen.reader.infrastructure.android.FirstLaunchPolicy.isFirstLaunch(this, this.dataStore.get(DataStoreKeys.IsFirstLaunch))
// Trả về default an toàn thay vì !! (tránh NPE/crash khi DataStore ở trạng thái thiếu key,
// vd lần chạy đầu trước khi addDefaultAccount kịp ghi). Default khớp tài khoản mặc định: Local, id 1.
val Context.currentAccountId: Int
    get() = this.dataStore.get(DataStoreKeys.CurrentAccountId) ?: 1
val Context.currentAccountType: Int
    get() = this.dataStore.get(DataStoreKeys.CurrentAccountType) ?: AccountType.Local.id

val Context.initialPage: Int
    get() = this.dataStore.get(DataStoreKeys.InitialPage) ?: 0
val Context.initialFilter: Int
    get() = this.dataStore.get(DataStoreKeys.InitialFilter) ?: 2

val Context.languages: Int
    get() = this.dataStore.get(DataStoreKeys.Languages) ?: 0

val Context.flowStoryClustering: Boolean
    get() = this.dataStore.get(DataStoreKeys.FlowStoryClustering) ?: true

val Context.flowSemanticSearch: Boolean
    get() = this.dataStore.get(DataStoreKeys.FlowSemanticSearch) ?: true

val Context.customGeminiApiKey: String
    get() = this.dataStore.get(DataStoreKeys.CustomGeminiApiKey) ?: ""

val Context.customOpenAiApiKey: String
    get() = this.dataStore.get(DataStoreKeys.CustomOpenAiApiKey) ?: ""

val Context.customDeepSeekApiKey: String
    get() = this.dataStore.get(DataStoreKeys.CustomDeepSeekApiKey) ?: ""

val Context.customGroqApiKey: String
    get() = this.dataStore.get(DataStoreKeys.CustomGroqApiKey) ?: ""

val Context.aiProvider: Int
    get() = this.dataStore.get(DataStoreKeys.AiProvider) ?: 0

val Context.aiSummaryLength: Int
    get() = this.dataStore.get(DataStoreKeys.AiSummaryLength) ?: 0

val Context.commuteTimeBudgetMinutes: Int
    get() = this.dataStore.get(DataStoreKeys.CommuteTimeBudget) ?: CommuteContentSelector.DEFAULT_STANDARD_BUDGET_MINUTES

val Context.dohProviderId: Int
    get() = this.dataStore.get(DataStoreKeys.DohProvider) ?: 0

val Context.urlTrackingCleanEnabled: Boolean
    get() = this.dataStore.get(DataStoreKeys.UrlTrackingClean) ?: true

val Context.htmlAntiTrackerEnabled: Boolean
    get() = this.dataStore.get(DataStoreKeys.HtmlAntiTracker) ?: true

val Context.retractionRadarEnabled: Boolean
    get() = this.dataStore.get(DataStoreKeys.RetractionRadar) ?: true

/**
 * Reactive flow for the shared `Headline signals` toggle. Emits immediately on collection and on every setting change,
 * dropping duplicates so HomeEntry's CompositionLocal does not re-compose for unrelated preference writes.
 */
fun DataStore<Preferences>.headlineSignalsFlow(): Flow<Boolean> =
    this.data
        .map { prefs -> prefs[DataStoreKeys.HeadlineSignals.key] ?: true }
        .distinctUntilChanged()

val Context.headlineSignalsEnabled: Boolean
    get() = this.dataStore.get(DataStoreKeys.HeadlineSignals) ?: true

val Context.feedAutopilotEnabled: Boolean
    get() = this.dataStore.get(DataStoreKeys.FeedAutopilotEnabled) ?: true

/** Settings row re-composes when the weekly worker or the Autopilot screen changes the count. */
fun DataStore<Preferences>.feedAutopilotPendingCountFlow(): Flow<Int> =
    this.data
        .map { prefs -> prefs[DataStoreKeys.FeedAutopilotPendingCount.key] ?: 0 }
        .distinctUntilChanged()

val Context.feedAutopilotPendingCount: Int
    get() = this.dataStore.get(DataStoreKeys.FeedAutopilotPendingCount) ?: 0

/** EXC-02: null until the user answers the Gemini consent dialog; then true (send to Gemini) or false (offline script). */
val Context.podcastStudioGeminiConsent: Boolean?
    get() = this.dataStore.get(DataStoreKeys.PodcastStudioGeminiConsent)

suspend fun Context.setPodcastStudioGeminiConsent(agreed: Boolean) {
    this.dataStore.put(DataStoreKeys.PodcastStudioGeminiConsent, agreed)
}

/** RPG-02: null until the user answers the quiz card's Gemini question; then true (AI quiz) or false (no AI quiz). */
val Context.quizGeminiConsent: Boolean?
    get() = this.dataStore.get(DataStoreKeys.QuizGeminiConsent)

suspend fun Context.setQuizGeminiConsent(agreed: Boolean) {
    this.dataStore.put(DataStoreKeys.QuizGeminiConsent, agreed)
}

/** FRONT-01: null until the user answers the Deep Dive sheet's Gemini question; then true (allowed) or false (declined). */
val Context.deepDiveGeminiConsent: Boolean?
    get() = this.dataStore.get(DataStoreKeys.DeepDiveGeminiConsent)

suspend fun Context.setDeepDiveGeminiConsent(agreed: Boolean) {
    this.dataStore.put(DataStoreKeys.DeepDiveGeminiConsent, agreed)
}

/** null until the user answers the reading AI question (summary, mind map, Deep Read chat, daily digest); then true (send to Gemini) or false (offline only). */
val Context.aiReadingGeminiConsent: Boolean?
    get() = this.dataStore.get(DataStoreKeys.AiReadingGeminiConsent)

suspend fun Context.setAiReadingGeminiConsent(agreed: Boolean) {
    this.dataStore.put(DataStoreKeys.AiReadingGeminiConsent, agreed)
}

/** ORACLE-01: null until the user decides about background prediction finding; true only when explicitly agreed. */
val Context.oracleClaimsGeminiConsent: Boolean?
    get() = this.dataStore.get(DataStoreKeys.OracleClaimsGeminiConsent)

suspend fun Context.setOracleClaimsGeminiConsent(agreed: Boolean) {
    this.dataStore.put(DataStoreKeys.OracleClaimsGeminiConsent, agreed)
}

/** ORACLE-03: the bets the user was already reminded about, newest last; absent until the first reminder. */
val Context.oracleRemindedBets: String?
    get() = this.dataStore.get(DataStoreKeys.OracleRemindedBets)

suspend fun Context.setOracleRemindedBets(encoded: String) {
    this.dataStore.put(DataStoreKeys.OracleRemindedBets, encoded)
}

/** STRAT-01: true only when the user agreed that the morning episode may be written with Gemini; null = never asked. */
val Context.commuteScriptGeminiConsent: Boolean?
    get() = this.dataStore.get(DataStoreKeys.CommuteScriptGeminiConsent)

suspend fun Context.setCommuteScriptGeminiConsent(agreed: Boolean) {
    this.dataStore.put(DataStoreKeys.CommuteScriptGeminiConsent, agreed)
}

val Context.commuteListenMinuteOfDay: Int
    get() = CommuteSchedulePolicy.clampListenMinute(this.dataStore.get(DataStoreKeys.CommuteListenMinuteOfDay))

suspend fun Context.setCommuteListenMinuteOfDay(minute: Int) {
    this.dataStore.put(DataStoreKeys.CommuteListenMinuteOfDay, minute)
}

/** STRAT-01b: true once the daily schedule has been replaced with the battery condition; absent means an older schedule may still be queued. */
val Context.commuteBatteryConditionApplied: Boolean
    get() = this.dataStore.get(DataStoreKeys.CommuteBatteryConditionApplied) ?: false

suspend fun Context.setCommuteBatteryConditionApplied(applied: Boolean) {
    this.dataStore.put(DataStoreKeys.CommuteBatteryConditionApplied, applied)
}

val Context.commuteAutoPlayOnHeadset: Boolean
    get() = this.dataStore.get(DataStoreKeys.CommuteAutoPlayOnHeadset) ?: false

suspend fun Context.setCommuteAutoPlayOnHeadset(on: Boolean) {
    this.dataStore.put(DataStoreKeys.CommuteAutoPlayOnHeadset, on)
}

val Context.commuteLastAutoPlayEpochDay: Long?
    get() = this.dataStore.get(DataStoreKeys.CommuteLastAutoPlayEpochDay)

suspend fun Context.setCommuteLastAutoPlayEpochDay(day: Long) {
    this.dataStore.put(DataStoreKeys.CommuteLastAutoPlayEpochDay, day)
}

suspend fun <T> DataStore<Preferences>.put(dataStoreKeys: DataStoreKeys<T>, value: T) {
    this.edit {
        withContext(Dispatchers.IO) {
            it[dataStoreKeys.key] = value
        }
    }
}

fun <T> DataStore<Preferences>.putBlocking(dataStoreKeys: DataStoreKeys<T>, value: T) {
    runBlocking {
        this@putBlocking.edit {
            it[dataStoreKeys.key] = value
        }
    }
}

@Suppress("UNCHECKED_CAST")
fun <T> DataStore<Preferences>.get(dataStoreKeys: DataStoreKeys<T>): T? {
    return runBlocking {
        this@get.data.catch { exception ->
            if (exception is IOException) {
                Log.e("RLog", "Get data store error $exception")
                exception.printStackTrace()
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }.map {
            it[dataStoreKeys.key]
        }.first() as T
    }
}

sealed class DataStoreKeys<T> {

    abstract val key: Preferences.Key<T>

    // Version
    object IsFirstLaunch : DataStoreKeys<Boolean>() {

        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("isFirstLaunch")
    }

    object NewVersionPublishDate : DataStoreKeys<String>() {

        override val key: Preferences.Key<String>
            get() = stringPreferencesKey("newVersionPublishDate")
    }

    object NewVersionLog : DataStoreKeys<String>() {

        override val key: Preferences.Key<String>
            get() = stringPreferencesKey("newVersionLog")
    }

    object NewVersionSize : DataStoreKeys<String>() {

        override val key: Preferences.Key<String>
            get() = stringPreferencesKey("newVersionSizeString")
    }

    object NewVersionDownloadUrl : DataStoreKeys<String>() {

        override val key: Preferences.Key<String>
            get() = stringPreferencesKey("newVersionDownloadUrl")
    }

    object NewVersionNumber : DataStoreKeys<String>() {

        override val key: Preferences.Key<String>
            get() = stringPreferencesKey("newVersionNumber")
    }

    object SkipVersionNumber : DataStoreKeys<String>() {

        override val key: Preferences.Key<String>
            get() = stringPreferencesKey("skipVersionNumber")
    }

    object CurrentAccountId : DataStoreKeys<Int>() {

        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("currentAccountId")
    }

    object CurrentAccountType : DataStoreKeys<Int>() {

        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("currentAccountType")
    }

    object ThemeIndex : DataStoreKeys<Int>() {

        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("themeIndex")
    }

    object CustomPrimaryColor : DataStoreKeys<String>() {

        override val key: Preferences.Key<String>
            get() = stringPreferencesKey("customPrimaryColor")
    }

    object DarkTheme : DataStoreKeys<Int>() {

        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("darkTheme")
    }

    object AmoledDarkTheme : DataStoreKeys<Boolean>() {

        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("amoledDarkTheme")
    }

    object AmoledUnlocked : DataStoreKeys<Boolean>() {

        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("amoledUnlocked")
    }

    object BasicFonts : DataStoreKeys<Int>() {

        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("basicFonts")
    }

    // Feeds page
    object FeedsFilterBarStyle : DataStoreKeys<Int>() {

        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("feedsFilterBarStyle")
    }

    object FeedsFilterBarFilled : DataStoreKeys<Boolean>() {

        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("feedsFilterBarFilled")
    }

    object FeedsFilterBarPadding : DataStoreKeys<Int>() {

        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("feedsFilterBarPadding")
    }

    object FeedsFilterBarTonalElevation : DataStoreKeys<Int>() {

        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("feedsFilterBarTonalElevation")
    }

    object FeedsTopBarTonalElevation : DataStoreKeys<Int>() {

        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("feedsTopBarTonalElevation")
    }

    object FeedsGroupListExpand : DataStoreKeys<Boolean>() {

        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("feedsGroupListExpand")
    }

    object FeedsGroupListTonalElevation : DataStoreKeys<Int>() {

        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("feedsGroupListTonalElevation")
    }

    // Flow page
    object FlowFilterBarStyle : DataStoreKeys<Int>() {

        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("flowFilterBarStyle")
    }

    object FlowFilterBarFilled : DataStoreKeys<Boolean>() {

        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("flowFilterBarFilled")
    }

    object FlowFilterBarPadding : DataStoreKeys<Int>() {

        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("flowFilterBarPadding")
    }

    object FlowFilterBarTonalElevation : DataStoreKeys<Int>() {

        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("flowFilterBarTonalElevation")
    }

    object FlowTopBarTonalElevation : DataStoreKeys<Int>() {

        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("flowTopBarTonalElevation")
    }

    object FlowStoryClustering : DataStoreKeys<Boolean>() {

        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("flowStoryClustering")
    }

    object FlowSemanticSearch : DataStoreKeys<Boolean>() {

        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("flowSemanticSearch")
    }

    object FlowArticleListFeedIcon : DataStoreKeys<Boolean>() {

        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("flowArticleListFeedIcon")
    }

    object FlowArticleListFeedName : DataStoreKeys<Boolean>() {

        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("flowArticleListFeedName")
    }

    object FlowArticleListImage : DataStoreKeys<Boolean>() {

        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("flowArticleListImage")
    }

    object FlowArticleListDesc : DataStoreKeys<Boolean>() {

        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("flowArticleListDesc")
    }

    object FlowArticleListTime : DataStoreKeys<Boolean>() {

        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("flowArticleListTime")
    }

    object FlowArticleListDateStickyHeader : DataStoreKeys<Boolean>() {

        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("flowArticleListDateStickyHeader")
    }

    object FlowArticleListTonalElevation : DataStoreKeys<Int>() {

        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("flowArticleListTonalElevation")
    }

    // Reading page
    object ReadingDarkTheme : DataStoreKeys<Int>() {

        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("readingDarkTheme")
    }

    object ReadingPageTonalElevation : DataStoreKeys<Int>() {

        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("ReadingPageTonalElevation")
    }

    object ReadingTextFontSize : DataStoreKeys<Int>() {

        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("readingTextFontSize")
    }

    object ReadingLetterSpacing : DataStoreKeys<Double>() {

        override val key: Preferences.Key<Double>
            get() = doublePreferencesKey("readingLetterSpacing")
    }

    object ReadingTextHorizontalPadding : DataStoreKeys<Int>() {

        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("readingTextHorizontalPadding")
    }

    object ReadingTextBold : DataStoreKeys<Boolean>() {

        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("readingTextBold")
    }

    object ReadingTextAlign : DataStoreKeys<Int>() {

        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("readingTextAlign")
    }

    object ReadingTitleAlign : DataStoreKeys<Int>() {

        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("readingTitleAlign")
    }

    object ReadingSubheadAlign : DataStoreKeys<Int>() {

        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("readingSubheadAlign")
    }

    object ReadingTheme : DataStoreKeys<Int>() {

        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("readingTheme")
    }

    object ReadingFonts : DataStoreKeys<Int>() {

        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("readingFonts")
    }

    object ReadingAutoHideToolbar : DataStoreKeys<Boolean>() {

        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("readingAutoHideToolbar")
    }

    object ReadingVideoAutoplay : DataStoreKeys<Boolean>() {

        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("readingVideoAutoplay")
    }

    object ReadingBionic : DataStoreKeys<Boolean>() {

        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("readingBionic")
    }

    object ReadPositionSync : DataStoreKeys<Boolean>() {

        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("readPositionSync")
    }

    object EInkMode : DataStoreKeys<Boolean>() {

        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("eInkMode")
    }

    object ReadingBilingual : DataStoreKeys<Boolean>() {

        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("readingBilingual")
    }

    object ReadingBilingualTarget : DataStoreKeys<String>() {

        override val key: Preferences.Key<String>
            get() = stringPreferencesKey("readingBilingualTarget")
    }

    object ReadingTitleBold : DataStoreKeys<Boolean>() {

        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("readingTitleBold")
    }

    object ReadingSubheadBold : DataStoreKeys<Boolean>() {

        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("ReadingSubheadBold")
    }

    object ReadingTitleUpperCase : DataStoreKeys<Boolean>() {

        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("readingTitleUpperCase")
    }

    object ReadingSubheadUpperCase : DataStoreKeys<Boolean>() {

        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("ReadingSubheadUpperCase")
    }

    object ReadingImageMaximize : DataStoreKeys<Boolean>() {

        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("readingImageMaximize")
    }

    object ReadingImageHorizontalPadding : DataStoreKeys<Int>() {

        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("readingImageHorizontalPadding")
    }

    object ReadingImageRoundedCorners : DataStoreKeys<Int>() {

        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("readingImageRoundedCorners")
    }

    // Interaction
    object InitialPage : DataStoreKeys<Int>() {

        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("initialPage")
    }

    object InitialFilter : DataStoreKeys<Int>() {

        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("initialFilter")
    }

    object OpenLink : DataStoreKeys<Int>() {

        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("openLink")
    }

    object OpenLinkAppSpecificBrowser : DataStoreKeys<String>() {

        override val key: Preferences.Key<String>
            get() = stringPreferencesKey("openLppSpecificBrowser")
    }

    object AutoTts : DataStoreKeys<Boolean>() {

        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("autoTts")
    }

    // Languages
    object Languages : DataStoreKeys<Int>() {

        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("languages")
    }

    // AI & BYOK
    object CustomGeminiApiKey : DataStoreKeys<String>() {
        override val key: Preferences.Key<String>
            get() = stringPreferencesKey("customGeminiApiKey")
    }

    object CustomOpenAiApiKey : DataStoreKeys<String>() {
        override val key: Preferences.Key<String>
            get() = stringPreferencesKey("customOpenAiApiKey")
    }

    object CustomDeepSeekApiKey : DataStoreKeys<String>() {
        override val key: Preferences.Key<String>
            get() = stringPreferencesKey("customDeepSeekApiKey")
    }

    object CustomGroqApiKey : DataStoreKeys<String>() {
        override val key: Preferences.Key<String>
            get() = stringPreferencesKey("customGroqApiKey")
    }

    object AiProvider : DataStoreKeys<Int>() {
        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("aiProvider")
    }

    object AiSummaryLength : DataStoreKeys<Int>() {
        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("aiSummaryLength")
    }

    object CommuteTimeBudget : DataStoreKeys<Int>() {
        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("commuteTimeBudget")
    }

    object DohProvider : DataStoreKeys<Int>() {
        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("doh_provider")
    }

    object UrlTrackingClean : DataStoreKeys<Boolean>() {
        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("url_tracking_clean")
    }

    object HtmlAntiTracker : DataStoreKeys<Boolean>() {
        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("html_anti_tracker")
    }

    object RetractionRadar : DataStoreKeys<Boolean>() {
        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("retraction_radar")
    }

    object HeadlineSignals : DataStoreKeys<Boolean>() {
        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("headline_signals_enabled")
    }

    /** UTC epoch day on which the broken-streak dialog was last shown, so it appears at most once per day. */
    object StreakRescueLastPromptDay : DataStoreKeys<Long>() {
        override val key: Preferences.Key<Long>
            get() = longPreferencesKey("streak_rescue_last_prompt_day")
    }

    /** Speed the user accepted from the RSVP calibration (ZEN-07). Unset means never calibrated. */
    object RsvpSuggestedWpm : DataStoreKeys<Int>() {
        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("rsvp_suggested_wpm")
    }

    object RsvpPunctuationDelayScale : DataStoreKeys<Float>() {
        override val key: Preferences.Key<Float>
            get() = floatPreferencesKey("rsvp_punctuation_delay_scale")
    }

    /** EXC-12: master switch of Feed Autopilot (weekly analysis and the Settings hint). Default on. */
    object FeedAutopilotEnabled : DataStoreKeys<Boolean>() {
        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("feed_autopilot_enabled")
    }

    /** EXC-12: JSON map feedId -> user decision (snooze or keep forever). See FeedAutopilotDecisionsCodec. */
    object FeedAutopilotDecisions : DataStoreKeys<String>() {
        override val key: Preferences.Key<String>
            get() = stringPreferencesKey("feed_autopilot_decisions")
    }

    /** EXC-12: number of rarely read feeds found by the last analysis, shown as text in the Settings row. */
    object FeedAutopilotPendingCount : DataStoreKeys<Int>() {
        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("feed_autopilot_pending_count")
    }

    /** EXC-02: answer to the one-time "send title and short preview to Gemini?" dialog. Absent means not asked yet. */
    object PodcastStudioGeminiConsent : DataStoreKeys<Boolean>() {
        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("podcast_studio_gemini_consent")
    }

    /** RPG-02: answer to "send title and short preview to Gemini to write a quiz?". Absent means not asked yet. */
    object QuizGeminiConsent : DataStoreKeys<Boolean>() {
        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("quiz_gemini_consent")
    }

    /** Answer to "send the article text to Gemini for a summary, mind map, Deep Read answer or daily digest?". Absent means not asked yet. */
    object AiReadingGeminiConsent : DataStoreKeys<Boolean>() {
        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("ai_reading_gemini_consent")
    }

    /** FRONT-01: answer to "send the title and up to 6000 characters of the article to Gemini for a Deep Dive?". Absent means not asked yet. */
    object DeepDiveGeminiConsent : DataStoreKeys<Boolean>() {
        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("deep_dive_gemini_consent")
    }

    /** ORACLE-01: answer to "send the title and a short description of up to 5 new articles per sync to Gemini to find predictions?". Absent means not asked yet; off by default. */
    object OracleClaimsGeminiConsent : DataStoreKeys<Boolean>() {
        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("oracle_claims_gemini_consent")
    }

    /** ORACLE-03: ids of the bets already announced as due (see OracleRemindedCodec). */
    object OracleRemindedBets : DataStoreKeys<String>() {
        override val key: Preferences.Key<String>
            get() = stringPreferencesKey("oracle_reminded_bets")
    }

    /** STRAT-01: separate from every other AI consent; absent means the user was never asked. */
    object CommuteScriptGeminiConsent : DataStoreKeys<Boolean>() {
        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("commute_script_gemini_consent")
    }

    object CommuteBatteryConditionApplied : DataStoreKeys<Boolean>() {
        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("commute_battery_condition_applied")
    }

    object CommuteListenMinuteOfDay : DataStoreKeys<Int>() {
        override val key: Preferences.Key<Int>
            get() = intPreferencesKey("commute_listen_minute_of_day")
    }

    object CommuteAutoPlayOnHeadset : DataStoreKeys<Boolean>() {
        override val key: Preferences.Key<Boolean>
            get() = booleanPreferencesKey("commute_auto_play_on_headset")
    }

    object CommuteLastAutoPlayEpochDay : DataStoreKeys<Long>() {
        override val key: Preferences.Key<Long>
            get() = longPreferencesKey("commute_last_auto_play_epoch_day")
    }
}
