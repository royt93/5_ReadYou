package com.mckimquyen.reader.ui.res

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MachineTranslationReviewFixesTest {
    private val res = listOf(File("src/main/res"), File("app/src/main/res")).first { it.exists() }

    private fun strings(dir: String) = res.resolve("$dir/strings.xml").readText()

    private fun value(dir: String, name: String): String =
        Regex("""<string name="$name"[^>]*>(.*?)</string>""", RegexOption.DOT_MATCHES_ALL).find(strings(dir))?.groupValues?.get(1) ?: error("$dir lacks $name")

    @Test
    fun commaDecimalLanguagesDoNotWriteTheGeminiLimitsWithACommaThousandsSeparator() {
        listOf("values-az", "values-bg", "values-uk").forEach { dir ->
            val texts = listOf(value(dir, "reading_ai_consent_message"), value(dir, "tos_content"))
            texts.forEach { t ->
                assertFalse("$dir still writes 12,000", Regex("""\b(12|2|6),000\b""").containsMatchIn(t))
                assertTrue("$dir must keep the 12 000 limit readable", "12\u00a0000" in t)
            }
        }
    }

    @Test
    fun basqueReportStringsUseAaLikeTheConsentStrings() {
        val keys = listOf("report_ai_answer", "report_ai_subject", "report_ai_body", "report_ai_dialog_message")
        keys.forEach { k -> assertFalse("eu-rES $k still says IA", Regex("""\bIA\b|\bIAren\b""").containsMatchIn(value("values-eu-rES", k))) }
    }

    @Test
    fun malayalamSettingsLabelUsesTheSameSpellingAsThePrivacyMessages() {
        assertEquals("ക്രമീകരണങ്ങൾ", value("values-ml", "settings"))
    }

    @Test
    fun hindiAndPortuguesePrivacyMessagesNameTheSettingsScreenAsItIsLabelled() {
        val hi = value("values-hi-rIN", "settings")
        val pt = value("values-pt", "settings")
        listOf("reading_ai_consent_message", "reading_ai_declined_message").forEach { k ->
            assertTrue("hi $k must say $hi", hi in value("values-hi-rIN", k))
            assertTrue("pt $k must say $pt", pt in value("values-pt", k))
        }
    }
}
