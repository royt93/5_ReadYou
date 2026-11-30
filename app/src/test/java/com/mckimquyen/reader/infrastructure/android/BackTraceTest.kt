package com.mckimquyen.reader.infrastructure.android

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class BackTraceTest {
    private val lines = mutableListOf<String>()
    private lateinit var original: (String) -> Unit

    @Before fun capture() {
        original = AppLog.sink
        AppLog.sink = { lines += it }
    }

    @After fun restore() { AppLog.sink = original }

    @Test fun lifecycleLineCarriesInstanceAndCallbackState() {
        BackTrace.lifecycle("onResume", taskId = 7, instance = 42, hasBackCallbacks = true)
        assertEquals(listOf("back: lifecycle event=onResume task=7 instance=42 backCallbacks=true"), lines)
    }

    @Test fun keyLineSaysDownOrUp() {
        BackTrace.key(down = true, hasBackCallbacks = false)
        BackTrace.key(down = false, hasBackCallbacks = false)
        assertEquals(listOf("back: key action=down backCallbacks=false", "back: key action=up backCallbacks=false"), lines)
    }

    @Test fun navLineHasRouteAndPrevious() {
        BackTrace.nav("privacy_settings", "settings", true)
        assertEquals(listOf("back: nav route=privacy_settings previous=settings backCallbacks=true"), lines)
    }

    @Test fun navLineCanCarryTheTopEntryState() {
        BackTrace.nav("accounts", "privacy_settings", true, state = "STARTED")
        assertEquals(listOf("back: nav route=accounts previous=privacy_settings backCallbacks=true state=STARTED"), lines)
    }

    @Test fun traceCodeNeverTouchesTheRestrictedBackStackApi() {
        val root = listOf(File("src/main"), File("app/src/main")).first { it.exists() }.resolve("java/com/mckimquyen/reader")
        val bad = root.walkTopDown().filter { it.extension == "kt" && it.readText().contains("navController.currentBackStack.") }.map { it.name }.toList()
        assertTrue("restricted NavController.currentBackStack used in: $bad", bad.isEmpty())
    }

    @Test fun clickLineNamesTheRow() {
        BackTrace.click("VIP")
        assertEquals(listOf("back: click label=VIP"), lines)
    }

    @Test fun unhandledAndFinishLines() {
        BackTrace.unhandled(7)
        BackTrace.finish(7, "SplashActivity.onCreate")
        assertEquals(listOf("back: unhandled-reached-activity task=7", "back: finish task=7 caller=SplashActivity.onCreate"), lines)
    }

    @Test fun theUnhandledBackObserverIsDebugOnlyAndPassesTheBackOn() {
        val src = listOf(File("src/main"), File("app/src/main")).first { it.exists() }
            .resolve("java/com/mckimquyen/reader/infrastructure/android/MainActivity.kt").readText()
        assertTrue(src.contains("if (BuildConfig.DEBUG) onBackPressedDispatcher.addCallback(this, unhandledBackTrace)"))
        // it must hand the back on, or a debug build would swallow every unhandled back
        assertTrue(Regex("""isEnabled = false\s+onBackPressedDispatcher\.onBackPressed\(\)\s+isEnabled = true""").containsMatchIn(src))
    }

    @Test fun lateByMsIsPlainDifference() {
        assertEquals(1500L, BackTrace.lateByMs(expectedAt = 1000L, now = 2500L))
        assertTrue(BackTrace.lateByMs(1000L, 900L) <= 0)
    }

    @Test fun mainActivityTracesEveryLifecycleStepAndTheBackKey() {
        val src = listOf(File("src/main"), File("app/src/main")).first { it.exists() }
            .resolve("java/com/mckimquyen/reader/infrastructure/android/MainActivity.kt").readText()
        listOf("onCreate", "onStart", "onResume", "onPause", "onStop", "onDestroy", "onNewIntent").forEach {
            assertTrue("missing trace for $it", src.contains("traceLifecycle(\"$it\")"))
        }
        assertTrue(src.contains("BackTrace.key("))
        // trace only: the key hook must not swallow the event
        assertFalse(Regex("""BackTrace\.key\([^)]*\)[^\n]*\n\s*return true""").containsMatchIn(src))
    }
}
