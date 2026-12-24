package com.benkhelifafarouk.vocabsnap

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Guards the LexiPulse rebrand and the three shipped locales (en, de, ar):
 * identical key sets, matching format specifiers, no leftover old brand name, and a
 * stable applicationId so v0.2.0 installs in place over v0.1.0-mvp.
 */
class LocaleParityTest {

    private val locales = listOf("values", "values-de", "values-ar")

    private fun stringsFile(dir: String): File {
        val candidates = listOf(
            File("src/main/res/$dir/strings.xml"),
            File("app/src/main/res/$dir/strings.xml"),
        )
        return candidates.firstOrNull { it.isFile }
            ?: error("strings.xml not found from ${File(".").absolutePath}: $dir")
    }

    private fun moduleFile(relative: String): File {
        val candidates = listOf(File(relative), File("app/$relative"))
        return candidates.firstOrNull { it.isFile }
            ?: error("File not found from ${File(".").absolutePath}: $relative")
    }

    private fun readStrings(dir: String): LinkedHashMap<String, String> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(stringsFile(dir))
        val nodes = document.getElementsByTagName("string")
        val result = LinkedHashMap<String, String>()
        for (index in 0 until nodes.length) {
            val element = nodes.item(index) as Element
            val name = element.getAttribute("name")
            assertFalse("duplicate string key '$name' in $dir", result.containsKey(name))
            result[name] = element.textContent.trim()
        }
        return result
    }

    private val formatSpecifier = Regex("%(?:\\d+\\$)?[sd]")

    @Test
    fun allLocalesDefineTheSameKeys() {
        val english = readStrings("values").keys
        locales.drop(1).forEach { dir ->
            val keys = readStrings(dir).keys
            assertEquals("missing keys in $dir: ${english - keys}", emptySet<String>(), english - keys)
            assertEquals("extra keys in $dir: ${keys - english}", emptySet<String>(), keys - english)
        }
        assertTrue("expected a substantial string table", english.size >= 190)
    }

    @Test
    fun noLocaleLeavesAValueBlank() {
        locales.forEach { dir ->
            readStrings(dir).forEach { (key, value) ->
                assertTrue("blank value for '$key' in $dir", value.isNotBlank())
            }
        }
    }

    @Test
    fun everyLocaleIsRebrandedToLexiPulse() {
        locales.forEach { dir ->
            val strings = readStrings(dir)
            assertEquals("app_name in $dir", "LexiPulse", strings["app_name"])
            strings.forEach { (key, value) ->
                assertFalse(
                    "old brand name still present in $dir/$key: $value",
                    value.contains("VocabSnap", ignoreCase = true),
                )
            }
            assertTrue("$dir should mention LexiPulse in the how-it-works title", strings.getValue("how_it_works_title").contains("LexiPulse"))
            assertTrue("$dir should mention LexiPulse in the about text", strings.getValue("settings_about_body").contains("LexiPulse"))
        }
    }

    @Test
    fun formatSpecifiersMatchAcrossLocales() {
        val english = readStrings("values")
        locales.drop(1).forEach { dir ->
            val strings = readStrings(dir)
            english.forEach { (key, value) ->
                val expected = formatSpecifier.findAll(value).map { it.value }.sorted().toList()
                val actual = formatSpecifier.findAll(strings.getValue(key)).map { it.value }.sorted().toList()
                assertEquals("format specifiers differ for '$key' in $dir", expected, actual)
            }
        }
    }

    @Test
    fun v020StringsExistInEveryLocale() {
        val required = listOf(
            "provider_offline", "provider_context_pack", "provider_mlkit",
            "provider_offline_desc", "provider_context_pack_desc", "provider_mlkit_desc",
            "result_article_label", "result_plural_label", "result_no_plural",
            "result_also_means", "result_synonyms", "result_nuance",
            "result_context_title", "result_no_examples",
            "result_action_copy", "result_action_copied", "result_action_share", "result_action_save", "result_action_saved",
            "practice_from_history", "practice_from_history_hint",
            "swap_languages_cd",
            "settings_sources_title", "settings_sources_offline_desc", "settings_sources_context_desc",
            "settings_sources_mlkit_desc", "settings_sources_remote_off",
            "pos_noun", "pos_verb", "pos_adjective", "pos_adverb", "pos_phrase",
            "pos_pronoun", "pos_preposition", "pos_conjunction", "pos_interjection", "pos_other",
        )
        locales.forEach { dir ->
            val strings = readStrings(dir)
            required.forEach { key ->
                assertTrue("missing v0.2.0 string '$key' in $dir", strings.containsKey(key))
            }
        }
        // Provider badges must be visibly distinct from each other in every locale.
        locales.forEach { dir ->
            val strings = readStrings(dir)
            val labels = listOf("provider_offline", "provider_context_pack", "provider_mlkit").map { strings.getValue(it) }
            assertEquals("provider badge labels should be distinct in $dir", 3, labels.toSet().size)
        }
    }

    @Test
    fun manifestAndThemeUseTheNewBrandAndKeepTheApplicationId() {
        val manifest = moduleFile("src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("@style/Theme.LexiPulse"))
        assertTrue(manifest.contains("@string/app_name"))
        assertTrue(manifest.contains("@mipmap/ic_launcher"))
        assertTrue(manifest.contains("@mipmap/ic_launcher_round"))

        val themes = moduleFile("src/main/res/values/themes.xml").readText()
        assertTrue(themes.contains("Theme.LexiPulse"))

        val icon = moduleFile("src/main/res/mipmap-anydpi-v26/ic_launcher.xml").readText()
        assertTrue("adaptive icon must ship a monochrome layer", icon.contains("monochrome"))
        assertTrue(icon.contains("@drawable/ic_launcher_monochrome"))
    }

    @Test
    fun v030StringsExistInEveryLocale() {
        val required = listOf(
            "language_french", "language_spanish", "language_italian", "language_turkish",
            "source_french", "source_spanish", "source_italian", "source_turkish", "source_arabic",
            "source_select_cd",
            "error_no_offline_dictionary", "tts_language_unavailable",
            "quiz_special_keys", "result_reverse_not_saved",
        )
        locales.forEach { dir ->
            val strings = readStrings(dir)
            required.forEach { key ->
                assertTrue("missing v0.3.0 string '$key' in $dir", strings.containsKey(key))
            }
            // Every source language in the selector must have a native label and a sentence name.
            listOf("german", "english", "french", "spanish", "italian", "turkish", "arabic").forEach { name ->
                assertTrue("missing language_$name in $dir", strings.containsKey("language_$name"))
                assertTrue("missing source_$name in $dir", strings.containsKey("source_$name"))
            }
            // Language names must be distinct within each locale so the picker is unambiguous.
            val nativeNames = listOf(
                "language_german", "language_english", "language_french", "language_spanish",
                "language_italian", "language_turkish", "language_arabic",
            ).map { strings.getValue(it) }
            assertEquals("native language labels should be distinct in $dir", 7, nativeNames.toSet().size)
            val sentenceNames = listOf(
                "source_german", "source_english", "source_french", "source_spanish",
                "source_italian", "source_turkish", "source_arabic",
            ).map { strings.getValue(it) }
            assertEquals("sentence language names should be distinct in $dir", 7, sentenceNames.toSet().size)
        }
    }

    @Test
    fun iconUsesLayeredCardsOpposingArrowsAndPulseMotif() {
        val foreground = moduleFile("src/main/res/drawable/ic_launcher_foreground.xml").readText()
        val background = moduleFile("src/main/res/drawable/ic_launcher_background.xml").readText()
        val monochrome = moduleFile("src/main/res/drawable/ic_launcher_monochrome.xml").readText()

        // Blue gradient background.
        assertTrue(background.contains("#FF0A1836"))
        assertTrue(background.contains("#FF1E52C8"))
        // Layered cards: blue gradient back card + white front card + tinted left pane.
        assertTrue(foreground.contains("#FF82B8FF"))
        assertTrue(foreground.contains("#FFF7FAFF"))
        assertTrue(foreground.contains("#FFD6E6FF"))
        // Opposing curved swap arrows: light blue + coral, both using 27-radius arcs.
        assertTrue(foreground.contains("#FF8FC2FF"))
        assertTrue(foreground.contains("#FFFF7A59"))
        assertEquals("two curved swap arrows expected", 2, Regex("A27,27 0 0 1").findAll(foreground).count())
        // Central pulse bars: blue sides + coral centre.
        assertTrue(foreground.contains("#FF1D4ED8"))
        assertTrue(foreground.contains("#FFFF6B5A"))
        assertTrue(foreground.contains("M50,51.5 V64.5"))
        // Monochrome layer keeps the pulse bars as evenOdd cut-outs plus both arrow arcs.
        assertTrue(monochrome.contains("evenOdd"))
        assertEquals("two curved swap arrows expected in monochrome", 2, Regex("A27,27 0 0 1").findAll(monochrome).count())
    }

    @Test
    fun versionAndPackageStayCompatibleWithV020() {
        // Same applicationId + same debug signing key => v0.3.0 installs in place over v0.2.0.
        assertEquals("com.benkhelifafarouk.vocabsnap", BuildConfig.APPLICATION_ID)
        assertEquals("0.3.0", BuildConfig.VERSION_NAME)
        assertEquals(3, BuildConfig.VERSION_CODE)

        val gradle = moduleFile("build.gradle.kts").readText()
        assertTrue(gradle.contains("versionName = \"0.3.0\""))
        assertTrue(gradle.contains("versionCode = 3"))
        assertTrue(gradle.contains("applicationId = \"com.benkhelifafarouk.vocabsnap\""))
    }
}
