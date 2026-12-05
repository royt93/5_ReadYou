package com.mckimquyen.reader.ui.page.home.read

import com.mckimquyen.reader.domain.model.article.Article
import com.mckimquyen.reader.domain.model.article.ArticleWithFeed
import com.mckimquyen.reader.domain.model.article.DeepReadSender
import com.mckimquyen.reader.domain.model.feed.Feed
import com.mckimquyen.reader.domain.sv.AbstractRssRepository
import com.mckimquyen.reader.domain.sv.RssSv
import com.mckimquyen.reader.infrastructure.ai.GeminiSummaryService
import com.mckimquyen.reader.infrastructure.audio.TtsManager
import com.mckimquyen.reader.infrastructure.audio.TtsState
import com.mckimquyen.reader.infrastructure.audio.ambient.ZenAudioManager
import com.mckimquyen.reader.infrastructure.rss.RssHelper
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Date

/** Nothing about the article may go to Google Gemini until the user has said yes to the shared reading AI question. */
@OptIn(ExperimentalCoroutinesApi::class)
class ReadingViewModelGeminiConsentTest {

    private val testDispatcher = StandardTestDispatcher()
    private val rssService = mockk<RssSv>(relaxed = true)
    private val repo = mockk<AbstractRssRepository>(relaxed = true)
    private val rssHelper = mockk<RssHelper>(relaxed = true)
    private val ttsManager = mockk<TtsManager>(relaxed = true)
    private val summaryService = mockk<GeminiSummaryService>(relaxed = true)
    private val zenAudioManager = mockk<ZenAudioManager>(relaxed = true)

    private val article = Article(
        id = "art_consent_1",
        date = Date(),
        title = "Consent test",
        author = "A",
        rawDescription = "<p>Some text the reader may or may not send to Gemini.</p>",
        shortDescription = "Some text",
        fullContent = "<p>Some text the reader may or may not send to Gemini.</p>",
        link = "https://example.test/consent",
        feedId = "feed_1",
        accountId = 1,
        isUnread = false,
    )
    private val feed = Feed(id = "feed_1", name = "F", url = "https://example.test/feed", groupId = "g", accountId = 1, isFullContent = false)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        io.mockk.mockkStatic(android.util.Log::class)
        every { android.util.Log.d(any(), any()) } returns 0
        every { android.util.Log.e(any(), any()) } returns 0
        every { android.util.Log.e(any(), any(), any()) } returns 0
        every { android.util.Log.w(any(), any<String>()) } returns 0
        every { android.util.Log.i(any(), any()) } returns 0
        io.mockk.mockkStatic(androidx.core.text.HtmlCompat::class)
        val spanned = mockk<android.text.Spanned>()
        every { spanned.toString() } returns "Some text the reader may or may not send to Gemini. It has enough words to summarise."
        every { androidx.core.text.HtmlCompat.fromHtml(any(), any()) } returns spanned
        every { rssService.get() } returns repo
        every { ttsManager.ttsState } returns MutableStateFlow(TtsState.IDLE)
        every { zenAudioManager.isPlaying } returns MutableStateFlow(false)
        coEvery { repo.findArticleById("art_consent_1") } returns ArticleWithFeed(article, feed)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        io.mockk.unmockkStatic(android.util.Log::class)
        io.mockk.unmockkStatic(androidx.core.text.HtmlCompat::class)
    }

    private fun TestScope.openedViewModel(): ReadingViewModel {
        val vm = ReadingViewModel(rssService, rssHelper, ttsManager, summaryService, zenAudioManager, testDispatcher)
        vm.initData("art_consent_1", autoTtsEnabled = false)
        advanceUntilIdle()
        return vm
    }

    @Test
    fun summary_beforeAnyAnswer_asksAndDoesNotCallGemini() = runTest(testDispatcher) {
        coEvery { summaryService.readingConsent() } returns null
        val vm = openedViewModel()

        vm.openSummary()
        advanceUntilIdle()

        assertTrue(vm.readingUiState.value.summaryState is SummaryState.AwaitingConsent)
        coVerify(exactly = 0) { summaryService.extractHighlights(any(), any(), any()) }
    }

    @Test
    fun summary_afterAgreeing_callsGemini() = runTest(testDispatcher) {
        coEvery { summaryService.readingConsent() } returns true
        val vm = openedViewModel()

        vm.requestSummary()
        advanceUntilIdle()

        coVerify(exactly = 1) { summaryService.extractHighlights(any(), any(), any()) }
    }

    @Test
    fun summary_afterDeclining_usesTheOfflineVersionAndNeverCallsGemini() = runTest(testDispatcher) {
        coEvery { summaryService.readingConsent() } returns false
        val vm = openedViewModel()

        vm.requestSummary()
        advanceUntilIdle()

        val state = vm.readingUiState.value.summaryState
        assertTrue(state is SummaryState.Success)
        assertTrue((state as SummaryState.Success).highlights.isOfflineFallback)
        coVerify(exactly = 0) { summaryService.extractHighlights(any(), any(), any()) }
    }

    @Test
    fun mindMap_beforeAnyAnswer_asksAndDoesNotCallGemini() = runTest(testDispatcher) {
        coEvery { summaryService.readingConsent() } returns null
        val vm = openedViewModel()

        vm.openMindMap()
        advanceUntilIdle()

        assertTrue(vm.readingUiState.value.mindMapState is MindMapState.AwaitingConsent)
        coVerify(exactly = 0) { summaryService.generateMindMap(any(), any(), any()) }
    }

    @Test
    fun mindMap_afterDeclining_usesTheOfflineVersionAndNeverCallsGemini() = runTest(testDispatcher) {
        coEvery { summaryService.readingConsent() } returns false
        val vm = openedViewModel()

        vm.requestMindMap()
        advanceUntilIdle()

        val state = vm.readingUiState.value.mindMapState
        assertTrue(state is MindMapState.Success)
        assertTrue((state as MindMapState.Success).mindMap.isOfflineFallback)
        coVerify(exactly = 0) { summaryService.generateMindMap(any(), any(), any()) }
    }

    @Test
    fun deepRead_beforeAnyAnswer_asksInsteadOfOpeningTheChat() = runTest(testDispatcher) {
        coEvery { summaryService.readingConsent() } returns null
        val vm = openedViewModel()

        vm.openDeepRead()
        advanceUntilIdle()

        assertTrue(vm.readingUiState.value.deepReadState is DeepReadState.AwaitingConsent)
    }

    @Test
    fun deepRead_afterDeclining_answersOfflineAndNeverCallsGemini() = runTest(testDispatcher) {
        coEvery { summaryService.readingConsent() } returns false
        val vm = openedViewModel()
        vm.openDeepRead()
        advanceUntilIdle()

        vm.sendDeepReadQuestion("What is this about?")
        advanceUntilIdle()

        coVerify(exactly = 0) { summaryService.askArticleQuestion(any(), any(), any(), any(), any()) }
        val active = vm.readingUiState.value.deepReadState as DeepReadState.Active
        assertFalse(active.isSending)
        // welcome message, the user's question and the offline answer
        assertEquals(3, active.session.messages.size)
        assertEquals(DeepReadSender.ASSISTANT, active.session.messages.last().sender)
        assertTrue(active.session.messages.last().isOfflineFallback)
    }

    @Test
    fun agreeing_storesTheAnswerAndContinuesTheSummaryThatWasWaiting() = runTest(testDispatcher) {
        coEvery { summaryService.readingConsent() } returnsMany listOf(null, true)
        val vm = openedViewModel()
        vm.openSummary()
        advanceUntilIdle()
        assertTrue(vm.readingUiState.value.summaryState is SummaryState.AwaitingConsent)

        vm.onReadingConsent(true)
        advanceUntilIdle()

        coVerify(exactly = 1) { summaryService.setReadingConsent(true) }
        coVerify(exactly = 1) { summaryService.extractHighlights(any(), any(), any()) }
    }

    @Test
    fun notNow_storesNothingAndClosesTheSheet() = runTest(testDispatcher) {
        coEvery { summaryService.readingConsent() } returns null
        val vm = openedViewModel()
        vm.openSummary()
        advanceUntilIdle()

        vm.onReadingConsentLater()

        coVerify(exactly = 0) { summaryService.setReadingConsent(any()) }
        assertFalse(vm.readingUiState.value.showSummarySheet)
        assertTrue(vm.readingUiState.value.summaryState is SummaryState.Idle)
    }
    @Test
    fun dismissingSummaryWhileWaitingDoesNotResumeItWhenMindMapIsAllowed() = runTest(testDispatcher) {
        var consent: Boolean? = null
        coEvery { summaryService.readingConsent() } answers { consent }
        coEvery { summaryService.setReadingConsent(any()) } coAnswers { consent = firstArg() }
        val vm = openedViewModel()
        vm.openSummary()
        advanceUntilIdle()
        assertTrue(vm.readingUiState.value.summaryState is SummaryState.AwaitingConsent)

        vm.dismissSummary()
        vm.openMindMap()
        advanceUntilIdle()
        vm.onReadingConsent(true)
        advanceUntilIdle()

        assertTrue(vm.readingUiState.value.summaryState is SummaryState.Idle)
        assertFalse(vm.readingUiState.value.showSummarySheet)
        coVerify(exactly = 0) { summaryService.extractHighlights(any(), any(), any()) }
        coVerify(exactly = 1) { summaryService.generateMindMap(any(), any(), any()) }
    }

    @Test
    fun dismissingMindMapAndChatClearsTheirPendingConsent() = runTest(testDispatcher) {
        coEvery { summaryService.readingConsent() } returns null
        val vm = openedViewModel()
        vm.openMindMap()
        advanceUntilIdle()
        vm.dismissMindMap()
        assertTrue(vm.readingUiState.value.mindMapState is MindMapState.Idle)

        vm.openDeepRead()
        advanceUntilIdle()
        vm.dismissDeepRead()
        assertTrue(vm.readingUiState.value.deepReadState is DeepReadState.Idle)
        assertFalse(vm.readingUiState.value.showDeepReadSheet)
    }

    @Test
    fun closingTheSheetBeforeTheConsentReadFinishesLeavesNoStaleQuestion() = runTest(testDispatcher) {
        coEvery { summaryService.readingConsent() } returns null
        val vm = openedViewModel()

        vm.openSummary()
        vm.dismissSummary()
        advanceUntilIdle()

        assertFalse(vm.readingUiState.value.showSummarySheet)
        assertTrue("a closed sheet must not keep a pending question", vm.readingUiState.value.summaryState !is SummaryState.AwaitingConsent)
    }

    @Test
    fun closingTheMindMapBeforeTheConsentReadFinishesLeavesNoStaleQuestion() = runTest(testDispatcher) {
        coEvery { summaryService.readingConsent() } returns null
        val vm = openedViewModel()

        vm.openMindMap()
        vm.dismissMindMap()
        advanceUntilIdle()

        assertTrue(vm.readingUiState.value.mindMapState !is MindMapState.AwaitingConsent)
    }

}
