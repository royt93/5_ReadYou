package com.mckimquyen.reader.infrastructure.pref

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * AccountSettingsProvider used to call accountDao.queryAccount() in the composable body. Each recomposition made a new Room flow, which emitted,
 * which recomposed again: ~240 SQL statements a second at rest, a busy main thread, and Back / swipe-back that did not answer (measured on a Pixel 7 Pro).
 * The query must sit inside remember(currentAccountId) so it starts once per account id.
 *
 * A source test on purpose: composing the provider reads the shared "settings" DataStore, and ending such a test with the read in flight corrupts
 * that singleton for the next test in the same JVM (it made SettingsProviderLoggingTest time out).
 */
class AccountSettingsQueryOnceSourceTest {
    private val source: String = listOf(File("src/main/java"), File("app/src/main/java")).first { it.exists() }
        .resolve("com/mckimquyen/reader/infrastructure/pref/AccountSettings.kt").readText()
        .lines().filterNot { it.trimStart().startsWith("//") }.joinToString("\n")

    @Test fun queryAccountIsCalledExactlyOnceInTheSource() {
        assertEquals(1, Regex("""\.queryAccount\(""").findAll(source).count())
    }

    @Test fun theQueryIsWrappedInRememberKeyedByTheAccountId() {
        val call = source.indexOf(".queryAccount(")
        val remember = source.lastIndexOf("remember(currentAccountId)", call)
        assertTrue("queryAccount must be inside remember(currentAccountId) { ... }", remember >= 0 && call - remember < 120)
    }
}
