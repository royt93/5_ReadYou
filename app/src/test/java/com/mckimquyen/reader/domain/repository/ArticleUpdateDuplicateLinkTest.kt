package com.mckimquyen.reader.domain.repository

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mckimquyen.reader.domain.model.article.Article
import com.mckimquyen.reader.domain.model.feed.Feed
import com.mckimquyen.reader.domain.model.group.Group
import com.mckimquyen.reader.infrastructure.db.AndroidDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Date

/**
 * An older build stored the link as the feed gave it, utm_* and all. The current build stores it cleaned, so after an update the first sync used to insert the newest
 * article of every such feed a second time. These tests run the real Room engine, so the SQL in queryLinksWithQuery is checked as well.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ArticleUpdateDuplicateLinkTest {
    private lateinit var db: AndroidDatabase

    @Before
    fun open() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AndroidDatabase::class.java).allowMainThreadQueries().build()
    }

    @After
    fun close() = db.close()

    private fun article(id: String, link: String, feedId: String = "f1") = Article(
        id = id, date = Date(1_000L), title = "t", rawDescription = "", shortDescription = "", link = link, feedId = feedId, accountId = 1,
    )

    private suspend fun seed(storedLink: String): ArticleDao {
        db.groupDao().insert(Group(id = "g1", name = "G", accountId = 1))
        db.feedDao().insert(Feed(id = "f1", name = "Feed", url = "https://x/feed", groupId = "g1", accountId = 1))
        db.feedDao().insert(Feed(id = "f2", name = "Other", url = "https://y/feed", groupId = "g1", accountId = 1))
        return db.articleDao().also { it.insert(article("old", storedLink)) }
    }

    @Test
    fun aCleanedLinkMatchesAnOldRawLinkAndIsNotInsertedAgain() = runBlocking {
        val dao = seed("https://x/post?id=7&utm_source=rss&utm_medium=feed")
        val refetched = article("new", "https://x/post?id=7")
        assertEquals(0, dao.insertListIfNotExist(listOf(refetched)).size)
    }

    @Test
    fun anOldRawLinkWithOnlyTrackingParamsStillMatches() = runBlocking {
        val dao = seed("https://x/post?utm_campaign=spring")
        assertEquals(0, dao.insertListIfNotExist(listOf(article("new", "https://x/post"))).size)
    }

    @Test
    fun aDifferentArticleOfTheSameFeedIsStillInserted() = runBlocking {
        val dao = seed("https://x/post?utm_source=rss")
        val inserted = dao.insertListIfNotExist(listOf(article("fresh", "https://x/another-post")))
        assertEquals(listOf("fresh"), inserted.map { it.id })
    }

    @Test
    fun disablingUrlCleanDoesNotMergeTwoDistinctTrackingLinks() = runBlocking {
        val dao = seed("https://x/post?utm_source=first")
        val inserted = dao.insertListIfNotExist(listOf(article("second", "https://x/post?utm_source=second")), cleanTrackingUrls = false)
        assertEquals(listOf("second"), inserted.map { it.id })
    }

    @Test
    fun withUrlCleanOffAFeedLinkWithTrackingStillMatchesAnAlreadyCleanedStoredLink() = runBlocking {
        val dao = seed("https://x/post")
        val inserted = dao.insertListIfNotExist(listOf(article("again", "https://x/post?utm_source=rss")), cleanTrackingUrls = false)
        assertEquals(0, inserted.size)
    }

    @Test
    fun theSameCleanedLinkInAnotherFeedIsStillInserted() = runBlocking {
        val dao = seed("https://x/post?utm_source=rss")
        val inserted = dao.insertListIfNotExist(listOf(article("other-feed", "https://x/post", feedId = "f2")))
        assertEquals(listOf("other-feed"), inserted.map { it.id })
    }

    @Test
    fun aRealQueryParameterIsNotTreatedAsTracking() = runBlocking {
        val dao = seed("https://x/post?id=7")
        val inserted = dao.insertListIfNotExist(listOf(article("seven-eight", "https://x/post?id=8")))
        assertEquals(listOf("seven-eight"), inserted.map { it.id })
    }

    @Test
    fun aFeedWithNoQueryLinksStillWorks() = runBlocking {
        val dao = seed("https://x/plain")
        assertEquals(0, dao.insertListIfNotExist(listOf(article("again", "https://x/plain"))).size)
        assertEquals(listOf("brand-new"), dao.insertListIfNotExist(listOf(article("brand-new", "https://x/brand-new"))).map { it.id })
    }
}
