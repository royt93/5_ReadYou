package com.mckimquyen.reader.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The Terms say article text goes to Google Gemini only after the user agrees. A behaviour test cannot see a new caller that forgets to ask, so this reads the source:
 * every feature that sends article text to Gemini must be gated by its own consent flag, and the reading features by the shared one.
 */
class GeminiConsentSourceTest {
    private val root = listOf(File("src/main/java/com/mckimquyen/reader"), File("app/src/main/java/com/mckimquyen/reader")).first { it.exists() }
    private fun text(path: String) = root.resolve(path).readText()

    // Every file that builds a Gemini request, mapped to the consent it must read (the shared reading flag, a feature flag, or the user's own key).
    private val gated = mapOf(
        "ui/page/home/read/ReadingViewModel.kt" to "readingConsent",
        "ui/page/digest/DigestViewModel.kt" to "aiReadingGeminiConsent",
        "ui/page/home/read/deepdive/DeepDiveViewModel.kt" to "deepDiveGeminiConsent",
        "ui/page/rpg/BrainRpgViewModel.kt" to "quizGeminiConsent",
        "ui/page/home/read/podcaststudio/PodcastStudioViewModel.kt" to "podcastStudioGeminiConsent",
        "infrastructure/ai/OracleClaimExtractor.kt" to "oracleClaimsGeminiConsent",
        "domain/sv/CommuteEpisodePreparer.kt" to "commuteScriptGeminiConsent",
    )

    @Test fun everyFeatureThatSendsArticleTextReadsItsConsent() {
        val missing = gated.filter { (file, flag) -> flag !in text(file) }.keys
        assertEquals("these files no longer read their Gemini consent: $missing", emptySet<String>(), missing)
    }

    @Test fun noNewFileCallsGeminiWithoutBeingListedHere() {
        val callers = root.walkTopDown().filter { it.extension == "kt" }
            .filter { f -> f.readText().let { "gateway.execute(" in it || "generativelanguage.googleapis.com" in it } }
            .map { it.relativeTo(root).path.replace(File.separatorChar, '/') }.toSet()
        // The services below are called only from the gated view models above, or take the user's own key (Bounty).
        val services = setOf(
            "infrastructure/ai/AiRequestGateway.kt", "infrastructure/ai/GeminiSummaryService.kt", "infrastructure/ai/DailyDigestService.kt",
            "infrastructure/ai/OracleClaimExtractor.kt", "domain/sv/AiDeepDiveService.kt", "domain/sv/AiQuizService.kt",
            "domain/sv/PodcastStudioScriptService.kt", "domain/sv/CommuteScriptService.kt",
        )
        val unknown = callers - services
        assertEquals("a new file calls Gemini; gate it and list it in this test: $unknown", emptySet<String>(), unknown)
    }

    @Test fun summaryMindMapAndDeepReadAskBeforeTheFirstRequest() {
        val vm = text("ui/page/home/read/ReadingViewModel.kt")
        listOf("fun requestSummary", "fun requestMindMap", "fun openDeepRead").forEach { fn ->
            val body = vm.substringAfter(fn).substringBefore("\n    fun ")
            assertTrue("$fn must ask before it sends anything", "readingConsent()" in body)
        }
    }

    @Test fun aPersonalKeyDoesNotBypassBountyConsent() {
        val body = text("ui/page/home/read/ReadingViewModel.kt")
            .substringAfter("fun requestBountyAiContext()")
            .substringBefore("private fun analyzeEchoSignals")
        assertTrue("Bounty must read shared consent before sending local results", "readingConsent()" in body)
        assertTrue("Bounty needs an unanswered and declined state", "BountyAiState.AwaitingConsent" in body && "BountyAiState.ConsentDeclined" in body)
        assertTrue("consent check must precede the cloud call", body.indexOf("readingConsent()") < body.indexOf("summarizeBountyContext("))
    }

    @Test fun theDigestAsksBeforeItWrites() {
        val body = text("ui/page/digest/DigestViewModel.kt").substringAfter("fun generate()").substringBefore("fun onConsent")
        assertTrue("generate() must read the consent first", "aiReadingGeminiConsent" in body && "AwaitingConsent" in body)
    }

    @Test fun theConsentQuestionAndTheReportButtonAreWiredIntoTheSheets() {
        assertTrue(ReadingAiConsentUsed(text("ui/page/home/read/ReadingPage.kt")))
        assertTrue(ReadingAiConsentUsed(text("ui/page/digest/DigestPage.kt")))
        listOf(
            "ui/page/home/read/SummarySheet.kt", "ui/page/home/read/MindMapSheet.kt", "ui/page/home/read/DeepReadChatSheet.kt",
            "ui/page/digest/DigestPage.kt", "ui/page/home/read/deepdive/DeepDiveSheet.kt",
            "ui/page/home/read/bounty/BountyInvestigationSheetContent.kt", "ui/component/rpg/BrainQuizHost.kt",
            "ui/page/home/read/podcaststudio/PodcastStudioSheet.kt",
        ).forEach {
            assertTrue("$it must offer the AI report button", "reportAiAnswer" in text(it) || "ReportAiAnswerButton" in text(it))
        }
    }

    @Test fun theConsentQuestionCanScrollAtLargeFontSizes() {
        val source = text("ui/page/home/read/ReadingAiConsent.kt")
        assertTrue("consent actions must stay reachable", "verticalScroll(rememberScrollState())" in source)
    }

    @Test fun theReportIsAMailThatNeverAttachesTheArticle() {
        val fn = text("ui/ext/ExtContext.kt").substringAfter("fun Context.reportAiAnswer()").substringBefore("fun Context.openURL")
        assertTrue("report must open a mail", "ACTION_SENDTO" in fn)
        assertTrue("report must not attach article text or the AI answer", "EXTRA_STREAM" !in fn && "article" !in fn.lowercase().substringAfter("fun context.reportaianswer()"))
    }

    private fun ReadingAiConsentUsed(source: String) = "ReadingAiConsentContent" in source
}
