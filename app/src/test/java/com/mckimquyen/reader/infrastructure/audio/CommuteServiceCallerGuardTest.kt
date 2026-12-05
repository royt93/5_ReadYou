package com.mckimquyen.reader.infrastructure.audio

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class CommuteServiceCallerGuardTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private val serviceSource = listOf(File("src/main/java"), File("app/src/main/java")).first { it.exists() }
        .resolve("com/mckimquyen/reader/infrastructure/audio/CommuteMediaSessionService.kt").readText()

    @Test
    fun anIntentBuiltByTheAppIsAccepted() {
        val intent = CommuteMediaSessionService.internalIntent(context, CommuteMediaSessionService.ACTION_STOP)
        assertTrue(CommuteMediaSessionService.isInternal(context, intent))
        assertEquals(CommuteMediaSessionService.ACTION_STOP, intent.action)
    }

    @Test
    fun anIntentFromAnotherAppWithoutTheTokenIsRejected() {
        val outsider = Intent(context, CommuteMediaSessionService::class.java).setAction(CommuteMediaSessionService.ACTION_PLAY_LATEST)
        assertFalse(CommuteMediaSessionService.isInternal(context, outsider))
    }

    @Test
    fun aGuessedTokenIsRejected() {
        val forged = Intent(context, CommuteMediaSessionService::class.java).putExtra(CommuteMediaSessionService.EXTRA_GUARD_TOKEN, "guess")
        assertFalse(CommuteMediaSessionService.isInternal(context, forged))
        assertFalse(CommuteMediaSessionService.isInternal(context, null))
    }

    @Test
    fun theTokenStaysTheSameSoPendingIntentsKeepWorking() {
        val first = CommuteMediaSessionService.internalIntent(context, CommuteMediaSessionService.ACTION_PAUSE)
        val second = CommuteMediaSessionService.internalIntent(context, CommuteMediaSessionService.ACTION_SKIP_NEXT)
        assertEquals(first.getStringExtra(CommuteMediaSessionService.EXTRA_GUARD_TOKEN), second.getStringExtra(CommuteMediaSessionService.EXTRA_GUARD_TOKEN))
    }

    private val mainRoot = listOf(File("src/main"), File("app/src/main")).first { it.exists() }

    private val rejectedBranch = serviceSource.substringAfter("if (intent != null && !isInternal(this, intent)) {").substringBefore("val action = intent?.action")

    @Test
    fun noMainSourceBuildsAControlIntentForTheServiceWithoutTheToken() {
        val raw = mainRoot.walkTopDown().filter { it.isFile && it.extension == "kt" }
            .sumOf { Regex("""Intent\([^)]*CommuteMediaSessionService::class""").findAll(it.readText()).count() }
        assertEquals("only internalIntent may build the service intent", 1, raw)
    }

    @Test
    fun anOutsideIntentOfAnyActionLeavesNoUnstartedForegroundService() {
        val gate = rejectedBranch.substringBefore("startForeground(")
        assertTrue("the leave-at-once path must not depend on the action", "ACTION_" !in gate)
        assertTrue("it must depend on whether the service is already in the foreground", "inForeground" in gate)
    }

    @Test
    fun anOutsiderCannotStopPlaybackThatIsRunning() {
        assertTrue(rejectedBranch.contains("if (!inForeground)"))
        val beforeGate = rejectedBranch.substringBefore("if (!inForeground)")
        assertFalse("an outside intent must not stop a running service", beforeGate.contains("stopServiceGracefully"))
        assertTrue(rejectedBranch.contains("return START_NOT_STICKY"))
    }

    @Test
    fun onlyTheHelperCallsStartForegroundAndItSetsTheFlag() {
        val code = serviceSource.lines().filterNot { it.trimStart().startsWith("//") || it.trimStart().startsWith("*") }.joinToString("\n")
        val calls = Regex("""(?<![A-Za-z])startForeground\(""").findAll(code).count()
        assertEquals("only startForegroundNow may call startForeground", 1, calls)
        val helper = serviceSource.substringAfter("private fun startForegroundNow(").substringBefore("}")
        assertTrue(helper.contains("startForeground(NOTIFICATION_ID, notification)") && helper.contains("inForeground = true"))
        val stop = serviceSource.substringAfter("private fun stopServiceGracefully()").substringBefore("}")
        assertTrue(stop.contains("inForeground = false"))
    }

    @Test
    fun theTokenFileIsKeptOutOfEveryBackupPath() {
        val xml = mainRoot.resolve("res/xml")
        val backup = xml.resolve("backup_rules.xml").readText()
        val extraction = xml.resolve("data_extraction_rules.xml").readText()
        assertEquals(1, Regex("""commute_service_guard\.xml""").findAll(backup).count())
        assertEquals("cloud-backup and device-transfer both need it", 2, Regex("""commute_service_guard\.xml""").findAll(extraction).count())
    }
}
