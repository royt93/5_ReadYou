package com.mckimquyen.reader.ui.res

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The Terms of Service dialog is the first thing a new user must accept. Eight locales shipped it in English; it must be translated and keep the same markup
 * and links as the English text, or HtmlText shows broken headings or a dead link.
 */
class TosContentTranslatedSourceTest {
    private val res = listOf(File("src/main/res"), File("app/src/main/res")).first { it.exists() }
    private val tosRegex = Regex("""<string name="tos_content"[^>]*>(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
    // Android turns `&lt;h5&gt;` into a real tag when it builds the string, so both ways of writing a tag reach HtmlText the same. Compare what it receives.
    private val tagRegex = Regex("""(?:&lt;|<)\s*(/?)\s*([a-z0-9]+)\s*/?\s*(?:&gt;|>)""")
    private fun tags(t: String) = tagRegex.findAll(t).map { (if (it.groupValues[1].isEmpty()) "<" else "</") + it.groupValues[2] + ">" }.toList()

    private fun tos(dir: String): String? = res.resolve("$dir/strings.xml").takeIf { it.exists() }?.let { tosRegex.find(it.readText())?.groupValues?.get(1) }

    private val locales = res.listFiles { f -> f.name.startsWith("values-") }.orEmpty().map { it.name }.sorted()

    @Test fun noLocaleShipsTheEnglishPolicyText() {
        val en = tos("values")!!
        val same = locales.filter { tos(it)?.let { t -> t.contains("I take your privacy seriously") || t.trim() == en.trim() } == true }
        assertEquals("tos_content still English in: $same", emptyList<String>(), same)
    }

    @Test fun everyLocaleKeepsTheSameMarkupAsEnglish() {
        val enTags = tags(tos("values")!!)
        val bad = locales.filter { l -> tos(l)?.let { tags(it) != enTags } == true }
        assertEquals("tos_content markup differs from English in: $bad", emptyList<String>(), bad)
    }

    @Test fun everyLocaleKeepsBothLinks() {
        val bad = locales.filter { l ->
            tos(l)?.let { !it.contains("https://github.com/Ashinch/ReadYou") || !it.contains("https://www.gnu.org/licenses/gpl-3.0.html") } == true
        }
        assertEquals("tos_content lost a link in: $bad", emptyList<String>(), bad)
    }

    @Test fun theOldBrandAndTheNoDataClaimAreGoneEverywhere() {
        val all = (listOf("values") + locales).mapNotNull { dir -> res.resolve("$dir/strings.xml").takeIf { it.exists() }?.readText()?.let { dir to it } }
        val oldBrand = all.filter { (_, x) -> x.contains("Bear Hub") }.map { it.first }
        assertEquals("the old name 'RSS Bear Hub' is still in: $oldBrand", emptyList<String>(), oldBrand)
        val englishClaim = all.filter { (_, x) -> x.contains("does not collect any user data") }.map { it.first }
        assertEquals("the 'does not collect any user data' claim is still in: $englishClaim", emptyList<String>(), englishClaim)
    }

    @Test fun everyLocaleNamesTheRealAppAndKeepsTheAdAndGeminiNames() {
        val bad = (listOf("values") + locales).filter { dir ->
            tos(dir)?.let { t -> !(t.contains("RSS Cat Hub") && t.contains("AdMob") && t.contains("Gemini") && t.contains("Advertising ID")) } == true
        }
        assertEquals("tos_content must name RSS Cat Hub, AdMob, Advertising ID and Gemini; missing in: $bad", emptyList<String>(), bad)
    }

    @Test fun tosTipsUsesTheSameAppNameAsTheTerms() {
        val bad = (listOf("values") + locales).filter { dir ->
            res.resolve("$dir/strings.xml").takeIf { it.exists() }?.readText()?.let { x ->
                Regex("""<string name="tos_tips"[^>]*>(.*?)</string>""", RegexOption.DOT_MATCHES_ALL).find(x)?.groupValues?.get(1)?.contains("RSS Cat Hub") != true
            } == true
        }
        assertEquals("tos_tips must say RSS Cat Hub; not in: $bad", emptyList<String>(), bad)
    }

    @Test fun theMatcherSeesEnglishMarkup() {
        assertEquals(listOf("<h5>", "</h5>", "<br>"), tags("&lt;h5&gt; x &lt;/h5&gt; <br />"))
    }

    @Test fun noLocaleKeepsTheOldGeminiPromiseOrTheWrongLimit() {
        val en = tos("values")!!
        assertTrue("English must name the real 12,000 character limit", en.contains("12,000"))
        assertTrue("English must not promise a 6,000 character limit for every report", !en.contains("some reports send up to 6,000"))
        assertTrue("English must not claim the developer collects nothing while data goes to Google", !en.contains("does not collect your reading data"))
        assertTrue("English must tell the user about the shared-key fallback", en.contains("shared key"))
        assertTrue("English must give a contact address", en.contains("roy.mobile.dev@gmail.com"))
    }

    @Test fun everyLocaleListsTheLibraryPermissionsRightAfterTheWifiLine() {
        val paragraph = Regex("""(?:&lt;|<)p(?:&gt;|>)(.*?)(?:&lt;|<)/p(?:&gt;|>)""", RegexOption.DOT_MATCHES_ALL)
        val bad = (listOf("values") + locales).filter { dir ->
            val text = tos(dir) ?: return@filter false
            val bullets = paragraph.findAll(text).map { it.groupValues[1].trim() }.filter { it.startsWith("- ") && "http" !in it }.toList()
            bullets.size < 2 || bullets.last() == bullets[bullets.size - 2] || bullets.count { it.startsWith("- ") } != bullets.size
        }.filter { it !in setOf("values-night", "values-night-v31", "values-v31") }
        assertEquals("a locale lacks the extra permissions bullet: $bad", emptyList<String>(), bad)
        val counts = (listOf("values") + locales).mapNotNull { tos(it)?.let { t -> paragraph.findAll(t).count { m -> m.groupValues[1].trim().startsWith("- ") && "http" !in m.groupValues[1] } } }
        assertEquals("every locale must have the same number of permission and data bullets", 1, counts.toSet().size)
    }

    @Test fun everyLocaleHasAContactAddressAndTheNewConsentStrings() {
        val names = listOf("reading_ai_consent_title", "reading_ai_consent_message", "reading_ai_consent_agree", "reading_ai_consent_later", "reading_ai_declined_message", "report_ai_answer", "report_ai_subject", "report_ai_body", "report_ai_dialog_message", "report_ai_reason_wrong", "report_ai_reason_harmful", "report_ai_reason_other", "report_ai_send")
        val bad = (listOf("values") + locales).filter { dir ->
            val x = res.resolve("$dir/strings.xml").takeIf { it.exists() }?.readText() ?: return@filter false
            (tos(dir)?.contains("roy.mobile.dev@gmail.com") == false) || names.any { n -> !x.contains("name=\"$n\"") }
        }.filter { it !in setOf("values-night", "values-night-v31", "values-v31") }
        assertEquals("missing the contact address or a consent string in: $bad", emptyList<String>(), bad)
    }

    @Test fun noApostropheInTheTermsIsLeftUnescaped() {
        val bad = (listOf("values") + locales).filter { dir -> tos(dir)?.let { Regex("""(?<!\\)'""").containsMatchIn(it) } == true }
        assertEquals("an unescaped apostrophe breaks aapt2 in: $bad", emptyList<String>(), bad)
    }
}
