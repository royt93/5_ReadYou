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

    @Test
    fun noCodeBuildsAControlIntentForTheServiceWithoutTheToken() {
        val raw = Regex("""Intent\([^)]*CommuteMediaSessionService::class""").findAll(serviceSource).count()
        assertEquals("only internalIntent may build the service intent", 1, raw)
    }

    @Test
    fun anOutsiderCannotStopPlaybackThatIsRunning() {
        val branch = serviceSource.substringAfter("if (intent != null && !isInternal(this, intent)) {").substringBefore("val action = intent?.action")
        assertFalse("an outside intent must not stop a running service", branch.substringBefore("if (idle").contains("stopServiceGracefully"))
        assertTrue(branch.contains("return START_NOT_STICKY"))
    }
}
