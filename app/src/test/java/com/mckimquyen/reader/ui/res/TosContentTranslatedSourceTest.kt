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
}
