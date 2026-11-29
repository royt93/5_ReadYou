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

    /** Older translations that bold the app name one time fewer than English: cosmetic, nothing else differs. Remove a locale here once it is fixed. */
    private val LACKS_ONE_BOLD_PAIR = setOf("values-de-rDE", "values-sl")

    private val locales = res.listFiles { f -> f.name.startsWith("values-") }.orEmpty().map { it.name }.sorted()

    @Test fun noLocaleShipsTheEnglishPolicyText() {
        val en = tos("values")!!
        val same = locales.filter { tos(it)?.let { t -> t.contains("I take your privacy very seriously") || t.trim() == en.trim() } == true }
        assertEquals("tos_content still English in: $same", emptyList<String>(), same)
    }

    @Test fun everyLocaleKeepsTheSameMarkupAsEnglish() {
        val enTags = tags(tos("values")!!)
        val bad = locales.filter { l -> l !in LACKS_ONE_BOLD_PAIR && tos(l)?.let { tags(it) != enTags } == true }
        assertEquals("tos_content markup differs from English in: $bad", emptyList<String>(), bad)
    }

    @Test fun theKnownBoldGapsAreExactlyOneBoldPairShort() {
        val enTags = tags(tos("values")!!)
        LACKS_ONE_BOLD_PAIR.forEach { l ->
            val t = tags(tos(l)!!)
            assertEquals("$l: only <b> may be missing", enTags.filter { it != "<b>" && it != "</b>" }, t.filter { it != "<b>" && it != "</b>" })
            assertEquals("$l: one <b> pair short", enTags.count { it == "<b>" } - 1, t.count { it == "<b>" })
        }
    }

    @Test fun everyLocaleKeepsBothLinks() {
        val bad = locales.filter { l ->
            tos(l)?.let { !it.contains("https://github.com/Ashinch/ReadYou") || !it.contains("https://www.gnu.org/licenses/gpl-3.0.html") } == true
        }
        assertEquals("tos_content lost a link in: $bad", emptyList<String>(), bad)
    }

    @Test fun theMatcherSeesEnglishMarkup() {
        assertEquals(listOf("<h5>", "</h5>", "<br>"), tags("&lt;h5&gt; x &lt;/h5&gt; <br />"))
    }
}
