package com.benkhelifafarouk.vocabsnap.data.translation

import android.content.Context

/**
 * Loads the bundled context packs from the `assets/context_packs` folder.
 * Any I/O or parse failure degrades to "no context packs" instead of crashing.
 */
object ContextPackLoader {
    private const val DIR = "context_packs"

    fun loadBundled(context: Context): TextContextPackProvider {
        val packs = try {
            val assets = context.assets
            assets.list(DIR)
                .orEmpty()
                .filter { it.endsWith(".txt") }
                .sorted()
                .mapNotNull { name ->
                    assets.open("$DIR/$name").bufferedReader().use { reader ->
                        ContextPackParser.parse(reader.readText(), fallbackId = name)
                    }
                }
        } catch (_: Throwable) {
            emptyList()
        }
        return TextContextPackProvider(packs)
    }
}
