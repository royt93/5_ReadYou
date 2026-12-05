package com.mckimquyen.reader.domain.sv

import com.mckimquyen.reader.infrastructure.android.AppLog
import android.content.Context
import android.util.Log
import androidx.paging.PagingSource
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker
import androidx.work.WorkManager
import com.mckimquyen.reader.domain.model.article.Article
import com.mckimquyen.reader.domain.model.article.ArticleWithFeed
import com.mckimquyen.reader.domain.model.feed.Feed
import com.mckimquyen.reader.domain.model.feed.FeedWithArticle
import com.mckimquyen.reader.domain.model.group.Group
import com.mckimquyen.reader.domain.model.group.GroupWithFeed
import com.mckimquyen.reader.domain.repository.AccountDao
import com.mckimquyen.reader.domain.repository.ArticleDao
import com.mckimquyen.reader.domain.repository.FeedDao
import com.mckimquyen.reader.domain.repository.FeedHealthDao
import com.mckimquyen.reader.domain.repository.GroupDao
import com.mckimquyen.reader.domain.repository.WidgetRefreshNotifier
import com.mckimquyen.reader.infrastructure.android.NotificationHelper
import com.mckimquyen.reader.infrastructure.articlehistory.RetractionRadarService
import com.mckimquyen.reader.infrastructure.pref.KeepArchivedPreference
import com.mckimquyen.reader.infrastructure.pref.SyncIntervalPref
import com.mckimquyen.reader.infrastructure.rss.RssHelper
import com.mckimquyen.reader.infrastructure.watchdog.WatchdogManager
import com.mckimquyen.reader.ui.ext.currentAccountId
import com.mckimquyen.reader.ui.ext.urlTrackingCleanEnabled
import com.mckimquyen.reader.ui.ext.spacerDollar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext
import java.util.Date
import java.util.UUID

abstract class AbstractRssRepository(
    private val context: Context,
    private val accountDao: AccountDao,
    private val articleDao: ArticleDao,
    private val groupDao: GroupDao,
    private val feedDao: FeedDao,
    private val workManager: WorkManager,
    private val rssHelper: RssHelper,
    private val notificationHelper: NotificationHelper,
    private val dispatcherIO: CoroutineDispatcher,
    private val dispatcherDefault: CoroutineDispatcher,
    private val watchdogManager: WatchdogManager,
    private val feedHealthDao: FeedHealthDao,
    private val smartFilterManager: com.mckimquyen.reader.infrastructure.filter.SmartFilterManager,
    private val smartCollectionMatcher: SmartCollectionMatcher,
    private val widgetRefreshNotifier: WidgetRefreshNotifier,
    protected val retractionRadar: RetractionRadarService,
) {

    open val subscribe: Boolean = true
    open val move: Boolean = true
    open val delete: Boolean = true
    open val update: Boolean = true

    open suspend fun validCredentials(): Boolean = true

    open suspend fun subscribe(feed: Feed, articles: List<Article>) {
        articleDao.insertFeedWithArticles(feed, articles)
    }

    open suspend fun addGroup(name: String): String {
        context.currentAccountId.let { accountId ->
            return accountId.spacerDollar(UUID.randomUUID().toString()).also {
                groupDao.insert(
                    Group(
                        id = it,
                        name = name,
                        accountId = accountId
                    )
                )
            }
        }
    }

    open suspend fun sync(coroutineWorker: CoroutineWorker): ListenableWorker.Result =
        supervisorScope {
            coroutineWorker.setProgress(SyncWorker.setIsSyncing(true))
            @Suppress("UNUSED_VARIABLE")
            val preTime = System.currentTimeMillis()
            val accountId = context.currentAccountId
            var feedsTried = 0
            var feedsFetched = 0
            feedDao.queryAll(accountId)
                .chunked(6)
                .forEach { chunk ->
                    val fetched = chunk.map { feed -> async { syncFeed(feed) } }.awaitAll()
                    feedsTried += fetched.size
                    feedsFetched += fetched.count { it != null }
                    fetched
                        .filterNotNull()
                        .forEach {
                            val filteredArticles = smartFilterManager.applyRules(it.articles)
                            val insertedArticles = articleDao.insertListIfNotExist(filteredArticles, context.urlTrackingCleanEnabled)
                            retractionRadar.recordBaselines(insertedArticles)
                            watchdogManager.checkAndNotify(insertedArticles, it.feed)
                            if (it.feed.isNotification && !shouldSilenceNotification()) {
                                notificationHelper.notify(it.apply {
                                    articles = insertedArticles
                                })
                            }
                            if (insertedArticles.isNotEmpty()) {
                                runCatching {
                                    val candidates = insertedArticles.map { article -> ArticleWithFeed(article, it.feed) }
                                    smartCollectionMatcher.matchNewArticles(accountId, candidates)
                                }.onFailure { error ->
                                    if (error is CancellationException) throw error
                                    Log.w("RLog", "SmartCollection matching failed", error)
                                }
                            }
                        }
                }

//            Log.i("RlOG", "onCompletion: ${System.currentTimeMillis() - preTime}")
            accountDao.queryById(accountId)?.let { account ->
                accountDao.update(account.apply { updateAt = Date() })
            }
            coroutineWorker.setProgress(SyncWorker.setIsSyncing(false))
            // Every feed failed (no network, DNS down): say so, so WorkManager retries with backoff and the worker does not go on to WebDAV and precache as if it had synced.
            if (SyncOutcome.allFailed(feedsTried, feedsFetched)) {
                AppLog.event("sync", "all-feeds-failed", "feeds" to feedsTried)
                ListenableWorker.Result.retry()
            } else {
                ListenableWorker.Result.success()
            }
        }

    open suspend fun markAsRead(
        groupId: String?,
        feedId: String?,
        articleId: String?,
        before: Date?,
        isUnread: Boolean,
    ) {
        val accountId = context.currentAccountId
        when {
            groupId != null -> {
                articleDao.markAllAsReadByGroupId(
                    accountId = accountId,
                    groupId = groupId,
                    isUnread = isUnread,
                    before = before ?: Date(Long.MAX_VALUE)
                )
            }

            feedId != null -> {
                articleDao.markAllAsReadByFeedId(
                    accountId = accountId,
                    feedId = feedId,
                    isUnread = isUnread,
                    before = before ?: Date(Long.MAX_VALUE)
                )
            }

            articleId != null -> {
                articleDao.markAsReadByArticleId(accountId, articleId, isUnread)
            }

            else -> {
                articleDao.markAllAsRead(accountId, isUnread, before ?: Date(Long.MAX_VALUE))
            }
        }
        if (!isUnread) widgetRefreshNotifier.refresh()
    }

    open suspend fun markAsStarred(articleId: String, isStarred: Boolean) {
        val accountId = context.currentAccountId
        articleDao.markAsStarredByArticleId(accountId, articleId, isStarred)
    }

    open suspend fun updateArticleAiSummary(articleId: String, aiSummary: String?) {
        withContext(dispatcherIO) {
            articleDao.updateAiSummary(articleId, aiSummary)
        }
    }

    open suspend fun queryArticleAiSummary(articleId: String): String? {
        return withContext(dispatcherIO) {
            articleDao.queryAiSummaryByArticleId(articleId)
        }
    }

    protected open suspend fun queryFeedArticles(feed: Feed, latestLink: String?): List<Article> =
        rssHelper.queryRssXml(feed, latestLink)

    /** True for backends that re-read the whole feed each sync, so edits and removals can be detected. */
    protected open val scansFullFeedForRadar: Boolean = false

    suspend fun syncSingleFeed(feed: Feed): FeedWithArticle? {
        val startTime = System.currentTimeMillis()
        return runCatching {
            val latest = articleDao.queryLatestByFeedId(context.currentAccountId, feed.id)
            val articles = fetchNewArticles(feed, latest)
            if (feed.icon == null) {
                try {
                    rssHelper.queryRssIcon(feedDao, feed)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            val result = FeedWithArticle(
                feed = feed.apply { isNotification = feed.isNotification && articles.isNotEmpty() },
                articles = articles
            )
            feedHealthDao.upsert(
                com.mckimquyen.reader.domain.model.feed.FeedHealthRecord(
                    feedId = feed.id,
                    lastSuccessTime = System.currentTimeMillis(),
                    lastLatencyMs = System.currentTimeMillis() - startTime,
                )
            )
            result
        }.getOrElse { e ->
            e.printStackTrace()
            val previous = feedHealthDao.queryByFeedId(feed.id)
            feedHealthDao.upsert(
                com.mckimquyen.reader.domain.model.feed.FeedHealthRecord(
                    feedId = feed.id,
                    lastSuccessTime = previous?.lastSuccessTime,
                    lastLatencyMs = System.currentTimeMillis() - startTime,
                    lastErrorType = com.mckimquyen.reader.domain.model.feed.FeedErrorClassifier.classify(e),
                    lastErrorMessage = e.message,
                    lastErrorTime = System.currentTimeMillis(),
                )
            )
            null
        }
    }

    /**
     * With the radar on, the whole feed is read once: stored articles are checked for edits/removal, and only the
     * entries newer than [latestLink] are returned for insertion (the same set the incremental read returned, so
     * archived-and-cleaned old entries are never re-inserted).
     */
    private suspend fun fetchNewArticles(feed: Feed, latest: Article?): List<Article> {
        val latestLink = latest?.link
        if (latestLink == null || !scansFullFeedForRadar || !retractionRadar.isEnabled()) {
            return RssCut.onlyNotOlderThanStored(feed, latest, queryFeedArticles(feed, latestLink))
        }
        val full = queryFeedArticles(feed, null)
        retractionRadar.processFetched(feed, full, context.urlTrackingCleanEnabled)
        return RssCut.onlyNotOlderThanStored(feed, latest, full)
    }

    private suspend fun syncFeed(feed: Feed): FeedWithArticle? = syncSingleFeed(feed)

    suspend fun retryFeedSync(feed: Feed): Boolean {
        val result = syncSingleFeed(feed) ?: return false
        val filtered = smartFilterManager.applyRules(result.articles)
        retractionRadar.recordBaselines(articleDao.insertListIfNotExist(filtered, context.urlTrackingCleanEnabled))
        return true
    }

    suspend fun clearKeepArchivedArticles() {
        retractionRadar.purge()
        // Use ?. safe-call instead of !! to avoid NPE if account doesn't exist yet
        accountDao.queryById(context.currentAccountId)
            ?.takeIf { it.keepArchived != KeepArchivedPreference.Always }
            ?.let {
                articleDao.deleteAllArchivedBeforeThan(
                    it.id!!,
                    Date(System.currentTimeMillis() - it.keepArchived.value)
                )
            }
    }

    fun cancelSync() {
        // Only cancel the sync job, not every WorkManager job in the queue
        workManager.cancelUniqueWork(SyncWorker.WORK_NAME)
        workManager.cancelUniqueWork(SyncWorker.ONE_TIME_WORK_NAME)
    }

    suspend fun doSync(isOnStart: Boolean = false) {
        // Only cancel the sync job, not every WorkManager job in the queue. The one-time work is deliberately NOT cancelled here: it is unique with KEEP, so a request
        // made while a sync runs is ignored instead of running a second SyncWorker, and cancelling it would let the start-up sync be cut by the first refresh.
        workManager.cancelUniqueWork(SyncWorker.WORK_NAME)
        accountDao.queryById(context.currentAccountId)?.let {
            if (isOnStart) {
                if (it.syncOnStart.value) {
                    SyncWorker.enqueueOneTimeWork(workManager)
                }
                if (it.syncInterval.value != SyncIntervalPref.Manually.value) {
                    SyncWorker.enqueuePeriodicWork(
                        workManager = workManager,
                        syncInterval = it.syncInterval,
                        syncOnlyWhenCharging = it.syncOnlyWhenCharging,
                        syncOnlyOnWiFi = it.syncOnlyOnWiFi,
                    )
                }
            } else {
                SyncWorker.enqueueOneTimeWork(workManager)
                if (it.syncInterval.value != SyncIntervalPref.Manually.value) {
                    SyncWorker.enqueuePeriodicWork(
                        workManager = workManager,
                        syncInterval = it.syncInterval,
                        syncOnlyWhenCharging = it.syncOnlyWhenCharging,
                        syncOnlyOnWiFi = it.syncOnlyOnWiFi,
                    )
                }
            }
        }
    }

    fun pullGroups(): Flow<MutableList<Group>> =
        groupDao.queryAllGroup(context.currentAccountId).flowOn(dispatcherIO)

    fun pullFeeds(): Flow<MutableList<GroupWithFeed>> =
        groupDao.queryAllGroupWithFeedAsFlow(context.currentAccountId).flowOn(dispatcherIO)

    fun pullArticles(
        groupId: String?,
        feedId: String?,
        isStarred: Boolean,
        isUnread: Boolean,
    ): PagingSource<Int, ArticleWithFeed> {
        val accountId = context.currentAccountId
//        Log.i(
//            "RLog",
//            "pullArticles: accountId: ${accountId}, groupId: ${groupId}, feedId: ${feedId}, isStarred: ${isStarred}, isUnread: ${isUnread}"
//        )
        return when {
            groupId != null -> when {
                isStarred -> articleDao.queryArticleWithFeedByGroupIdWhenIsStarred(accountId, groupId, true)
                isUnread -> articleDao.queryArticleWithFeedByGroupIdWhenIsUnread(accountId, groupId, true)
                else -> articleDao.queryArticleWithFeedByGroupIdWhenIsAll(accountId, groupId)
            }

            feedId != null -> when {
                isStarred -> articleDao.queryArticleWithFeedByFeedIdWhenIsStarred(accountId, feedId, true)
                isUnread -> articleDao.queryArticleWithFeedByFeedIdWhenIsUnread(accountId, feedId, true)
                else -> articleDao.queryArticleWithFeedByFeedIdWhenIsAll(accountId, feedId)
            }

            else -> when {
                isStarred -> articleDao.queryArticleWithFeedWhenIsStarred(accountId, true)
                isUnread -> articleDao.queryArticleWithFeedWhenIsUnread(accountId, true)
                else -> articleDao.queryArticleWithFeedWhenIsAll(accountId)
            }
        }
    }

@OptIn(ExperimentalCoroutinesApi::class)
     fun pullImportant(
        isStarred: Boolean,
        isUnread: Boolean,
    ): Flow<Map<String, Int>> {
        val accountId = context.currentAccountId
//        Log.i(
//            "RLog",
//            "pullImportant: accountId: ${accountId}, isStarred: ${isStarred}, isUnread: ${isUnread}"
//        )
        return when {
            isStarred -> articleDao.queryImportantCountWhenIsStarred(accountId, true)
            isUnread -> articleDao.queryImportantCountWhenIsUnread(accountId, true)
            else -> articleDao.queryImportantCountWhenIsAll(accountId)
        }.mapLatest {
            mapOf(
                // Groups
                *(it.groupBy { it.groupId }.map { it.key to it.value.sumOf { it.important } }.toTypedArray()),
                // Feeds
                *(it.map { it.feedId to it.important }.toTypedArray()),
                // All summary
                "sum" to it.sumOf { it.important }
            )
        }.flowOn(dispatcherDefault)
    }

    suspend fun findFeedById(id: String): Feed? = feedDao.queryById(id)

    suspend fun findGroupById(id: String): Group? = groupDao.queryById(id)

    suspend fun findArticleById(id: String): ArticleWithFeed? = articleDao.queryById(id)

    suspend fun isFeedExist(url: String): Boolean = feedDao.queryByLink(context.currentAccountId, url).isNotEmpty()

    suspend fun isFeedSourceExist(sourceUrl: String): Boolean = feedDao.queryBySourceUrl(context.currentAccountId, sourceUrl).isNotEmpty()

    suspend fun updateGroup(group: Group) {
        groupDao.update(group)
    }

    suspend fun updateFeed(feed: Feed) {
        feedDao.update(feed)
    }

    suspend fun deleteGroup(group: Group) {
        deleteArticles(group = group)
        feedDao.deleteByGroupId(context.currentAccountId, group.id)
        groupDao.delete(group)
    }

    suspend fun deleteFeed(feed: Feed) {
        deleteArticles(feed = feed)
        feedDao.delete(feed)
    }

    suspend fun deleteArticles(group: Group? = null, feed: Feed? = null) {
        when {
            group != null -> articleDao.deleteByGroupId(context.currentAccountId, group.id)
            feed != null -> articleDao.deleteByFeedId(context.currentAccountId, feed.id)
        }
    }

    suspend fun deleteAccountArticles(accountId: Int) {
        articleDao.deleteByAccountId(accountId)
    }

    suspend fun groupParseFullContent(group: Group, isFullContent: Boolean) {
        feedDao.updateIsFullContentByGroupId(context.currentAccountId, group.id, isFullContent)
    }

    suspend fun groupAllowNotification(group: Group, isNotification: Boolean) {
        feedDao.updateIsNotificationByGroupId(context.currentAccountId, group.id, isNotification)
    }

    suspend fun groupMoveToTargetGroup(group: Group, targetGroup: Group) {
        feedDao.updateTargetGroupIdByGroupId(context.currentAccountId, group.id, targetGroup.id)
    }

    fun searchArticles(
        content: String,
        groupId: String?,
        feedId: String?,
        isStarred: Boolean,
        isUnread: Boolean,
    ): PagingSource<Int, ArticleWithFeed> {
        val accountId = context.currentAccountId
        val query = com.mckimquyen.reader.domain.repository.ArticleSearchQuery.toMatchQuery(content)
        return when {
            groupId != null -> when {
                isStarred -> articleDao.searchArticleByGroupIdWhenIsStarred(accountId, query, groupId, true)
                isUnread -> articleDao.searchArticleByGroupIdWhenIsUnread(accountId, query, groupId, true)
                else -> articleDao.searchArticleByGroupIdWhenAll(accountId, query, groupId)
            }

            feedId != null -> when {
                isStarred -> articleDao.searchArticleByFeedIdWhenIsStarred(accountId, query, feedId, true)
                isUnread -> articleDao.searchArticleByFeedIdWhenIsUnread(accountId, query, feedId, true)
                else -> articleDao.searchArticleByFeedIdWhenAll(accountId, query, feedId)
            }

            else -> when {
                isStarred -> articleDao.searchArticleWhenIsStarred(accountId, query, true)
                isUnread -> articleDao.searchArticleWhenIsUnread(accountId, query, true)
                else -> articleDao.searchArticleWhenAll(accountId, query)
            }
        }
    }

    private fun shouldSilenceNotification(): Boolean {
        val prefs = context.getSharedPreferences("zen_daily_edition_prefs", Context.MODE_PRIVATE)
        return prefs.getBoolean("key_daily_edition_enabled", false) &&
                prefs.getBoolean("key_daily_edition_batch_silence", true)
    }
}
