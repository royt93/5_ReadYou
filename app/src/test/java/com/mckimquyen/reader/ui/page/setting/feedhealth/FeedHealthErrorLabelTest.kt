package com.mckimquyen.reader.ui.page.setting.feedhealth

import com.mckimquyen.reader.domain.model.feed.FeedErrorType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The Feed Health badge showed `errorType.name` ("TIMEOUT", "CERTIFICATE"...) in every language; only "Healthy" was translated.
 * Each failing type now has a string resource, and every shipped locale must carry all of them.
 */
class FeedHealthErrorLabelTest {
    private val main: File = listOf(File("src/main"), File("app/src/main")).first { it.exists() }

    private val keyByType = mapOf(
        FeedErrorType.HTTP to "feed_health_error_http",
        FeedErrorType.PARSER to "feed_health_error_parser",
        FeedErrorType.TIMEOUT to "feed_health_error_timeout",
        FeedErrorType.NETWORK to "feed_health_error_network",
        FeedErrorType.CERTIFICATE to "feed_health_error_certificate",
    )

    private val localeFiles: List<File> = main.resolve("res").listFiles { f -> f.name.startsWith("values") }.orEmpty()
        .map { it.resolve("strings.xml") }.filter { it.exists() }.sortedBy { it.parentFile.name }

    private fun value(xml: String, key: String): String? =
        Regex("""<string name="$key"[^>]*>([^<]*)</string>""").find(xml)?.groupValues?.get(1)?.trim()

    @Test fun everyFailingTypeHasAKey_andNoneIsLeftOut() {
        val failing = FeedErrorType.values().filter { it != FeedErrorType.NONE }
        assertEquals("a new FeedErrorType needs a badge label", failing.toSet(), keyByType.keys)
    }

    @Test fun theBadgeNoLongerPrintsTheEnumName() {
        val source = main.resolve("java/com/mckimquyen/reader/ui/page/setting/feedhealth/FeedHealthPage.kt").readText()
        assertFalse("badge must not show errorType.name", Regex("""errorType\??\.name""").containsMatchIn(source))
    }

    @Test fun everyLocaleHasEveryLabel_nonBlank() {
        assertTrue("expected the 38 locale files, found ${localeFiles.size}", localeFiles.size >= 38)
        val missing = localeFiles.flatMap { file ->
            val xml = file.readText()
            keyByType.values.filter { value(xml, it).isNullOrBlank() }.map { "${file.parentFile.name}:$it" }
        }
        assertTrue("missing or blank labels: $missing", missing.isEmpty())
    }

    @Test fun englishLabelsAreNotTheRawEnumNames() {
        val english = localeFiles.first { it.parentFile.name == "values" }.readText()
        // Exact, case-sensitive: the old badge printed the ALL-CAPS enum name, a sentence-case label such as "Certificate" is the fix, not a regression.
        keyByType.forEach { (type, key) -> assertNotEquals(type.name, value(english, key)) }
    }

    @Test fun nonEnglishLocalesAreTranslatedNotCopiedFromEnglish() {
        val english = localeFiles.first { it.parentFile.name == "values" }.readText()
        // A few languages legitimately share a word with English (for example "Network" in some Latin-script locales), so only
        // require that the large majority differ from the English text, key by key.
        keyByType.values.forEach { key ->
            val en = value(english, key)
            val same = localeFiles.filter { it.parentFile.name != "values" }.count { value(it.readText(), key) == en }
            assertTrue("$key is identical to English in $same locales", same <= 8)
        }
    }

    @Test fun theLabelFunctionMapsEveryTypeToItsOwnKey() {
        val rClass = Class.forName("com.mckimquyen.reader.R\$string")
        keyByType.forEach { (type, key) ->
            assertEquals(key, rClass.getField(key).getInt(null).let { id -> keyByType.values.first { rClass.getField(it).getInt(null) == id } })
            assertEquals(rClass.getField(key).getInt(null), feedErrorLabelRes(type))
        }
        assertEquals(rClass.getField("feed_health_error_unknown").getInt(null), feedErrorLabelRes(FeedErrorType.NONE))
        assertEquals(rClass.getField("feed_health_error_unknown").getInt(null), feedErrorLabelRes(null))
    }
}
