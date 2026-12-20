package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.EmojiCatalog
import com.example.data.GifRepository
import com.example.data.KeyboardSettingsRepository
import com.example.model.KeyboardFontStyle
import com.example.model.PresetKeyboardThemes
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name and ime service name exist`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("KeyCraft", context.getString(R.string.app_name))
        assertEquals("KeyCraft Keyboard", context.getString(R.string.ime_service_name))
    }

    @Test
    fun `emoji catalog provides all categories`() {
        assertTrue(EmojiCatalog.categories.size >= 5)
        assertTrue(EmojiCatalog.categories.all { it.emojis.isNotEmpty() })
    }

    @Test
    fun `bundled animated gifs unpack and generate fileprovider uris`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val gifs = GifRepository.loadGifs(context, emptyList())
        assertEquals(GifRepository.bundledSpecs.size, gifs.size)
        val first = gifs.first()
        assertTrue(first.file.exists() && first.file.length() > 0L)
        val uri = GifRepository.getContentUri(context, first)
        assertEquals("${context.packageName}.fileprovider", uri.authority)
    }

    @Test
    fun `settings repository persists preset font and recent emojis`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = KeyboardSettingsRepository.getInstance(context)
        val preset = PresetKeyboardThemes[2]
        repo.applyPreset(preset)
        repo.updateFontStyle(KeyboardFontStyle.JETBRAINS_MONO)
        repo.recordRecentEmoji("🚀")

        val loaded = repo.settingsFlow.first()
        assertEquals(preset.id, loaded.presetId)
        assertEquals(KeyboardFontStyle.JETBRAINS_MONO, loaded.fontStyle)
        assertEquals("🚀", loaded.recentEmojis.first())
    }
}
