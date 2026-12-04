package com.bookintok.app.ui

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.bookintok.app.R
import com.bookintok.app.ui.common.UiText
import com.bookintok.app.ui.common.uiText
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TranslationsTest {
    private val spanish = strings("values")
    private val english = strings("values-en")

    @Test
    fun `every Spanish text has an English translation and the other way round`() {
        val translatable = spanish.keys - "app_name"
        assertEquals(emptySet<String>(), translatable - english.keys)
        assertEquals(emptySet<String>(), english.keys - translatable)
    }

    @Test
    fun `translations keep the same placeholders`() {
        english.forEach { (name, text) ->
            assertEquals("placeholders of $name", placeholders(spanish.getValue(name)), placeholders(text))
        }
    }

    @Test
    fun `messages are resolved in the app's language`() {
        val offline = uiText(R.string.error_offline)
        assertEquals("Sin conexión. Comprueba tu red e inténtalo de nuevo", offline.asString(context(Locale.forLanguageTag("es"))))
        assertEquals("No connection. Check your network and try again", offline.asString(context(Locale.ENGLISH)))
        // Any other language falls back to Spanish, the app's default
        assertEquals("Sin conexión. Comprueba tu red e inténtalo de nuevo", offline.asString(context(Locale.FRENCH)))
    }

    @Test
    fun `arguments and plurals are formatted`() {
        val english = context(Locale.ENGLISH)
        assertEquals("Check the details: some fields are not valid", uiText(R.string.error_bad_request, uiText(R.string.error_bad_request_fields)).asString(english))
        assertEquals("You have blocked @ana_lee.", uiText(R.string.block_done, "ana_lee").asString(english))
        assertEquals("1 selected", UiText.Plural(R.plurals.filters_selected, 1, listOf(1)).asString(english))
        assertEquals("3 estrellas", UiText.Plural(R.plurals.chat_stars, 3, listOf(3)).asString(context(Locale.forLanguageTag("es"))))
    }

    private fun context(locale: Locale): Context {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val configuration = Configuration(base.resources.configuration).apply { setLocale(locale) }
        return base.createConfigurationContext(configuration)
    }

    /** Name → text of the strings and plural items of a values folder (plurals as "name/quantity"). */
    private fun strings(folder: String): Map<String, String> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File("src/main/res/$folder/strings.xml"))
        val result = mutableMapOf<String, String>()
        val strings = document.getElementsByTagName("string")
        for (i in 0 until strings.length) {
            val node = strings.item(i)
            result[node.attributes.getNamedItem("name").nodeValue] = node.textContent
        }
        val items = document.getElementsByTagName("item")
        for (i in 0 until items.length) {
            val node = items.item(i)
            val plural = node.parentNode.attributes.getNamedItem("name").nodeValue
            result["$plural/${node.attributes.getNamedItem("quantity").nodeValue}"] = node.textContent
        }
        return result
    }

    private fun placeholders(text: String) = Regex("%\\d\\$(\\.\\d+)?[sdf]").findAll(text).map { it.value }.sorted().toList()
}
