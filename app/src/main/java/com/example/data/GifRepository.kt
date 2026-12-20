package com.example.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class GifItem(
    val id: String,
    val title: String,
    val category: String,
    val file: File,
    val isCustom: Boolean = false
)

object GifRepository {

    data class BundledGifSpec(
        val id: String,
        val title: String,
        val category: String,
        val assetFileName: String
    )

    val bundledSpecs = listOf(
        BundledGifSpec("heart_pulse", "Love", "Love", "gif_heart_pulse.gif"),
        BundledGifSpec("party_pop", "Party!", "Celebrate", "gif_party_pop.gif"),
        BundledGifSpec("fire_hype", "So Lit", "Reactions", "gif_fire_hype.gif"),
        BundledGifSpec("rocket_launch", "Ship It", "Vibes", "gif_rocket_launch.gif"),
        BundledGifSpec("thumbs_up", "Nice!", "Reactions", "gif_thumbs_up.gif"),
        BundledGifSpec("haha_laugh", "HAHA!", "Reactions", "gif_haha_laugh.gif"),
        BundledGifSpec("mind_blown", "Whoa!", "Reactions", "gif_mind_blown.gif"),
        BundledGifSpec("coffee_steam", "Coffee", "Vibes", "gif_coffee_steam.gif"),
        BundledGifSpec("sleepy_zzz", "Sleepy", "Vibes", "gif_sleepy_zzz.gif"),
        BundledGifSpec("gg_gaming", "GG!", "Celebrate", "gif_gg_gaming.gif"),
        BundledGifSpec("clap_bravo", "Bravo!", "Celebrate", "gif_clap_bravo.gif"),
        BundledGifSpec("wave_hi", "Hey!", "Love", "gif_wave_hi.gif")
    )

    suspend fun loadGifs(context: Context, customFileNames: List<String>): List<GifItem> =
        withContext(Dispatchers.IO) {
            val gifsDir = File(context.filesDir, "gifs").apply { mkdirs() }
            val result = mutableListOf<GifItem>()

            // Custom imported GIFs first
            for (fileName in customFileNames) {
                val f = File(gifsDir, fileName)
                if (f.exists()) {
                    result.add(
                        GifItem(
                            id = fileName,
                            title = "Custom",
                            category = "Custom",
                            file = f,
                            isCustom = true
                        )
                    )
                }
            }

            // Bundled animated GIFs synced from assets/gifs/
            for (spec in bundledSpecs) {
                val targetFile = File(gifsDir, spec.assetFileName)
                if (!targetFile.exists() || targetFile.length() == 0L) {
                    try {
                        context.assets.open("gifs/${spec.assetFileName}").use { input ->
                            targetFile.outputStream().use { output ->
                                input.copyTo(output)
                            }
                        }
                    } catch (_: Exception) {
                        continue
                    }
                }
                result.add(
                    GifItem(
                        id = spec.id,
                        title = spec.title,
                        category = spec.category,
                        file = targetFile,
                        isCustom = false
                    )
                )
            }
            result
        }

    suspend fun importCustomGif(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val gifsDir = File(context.filesDir, "gifs").apply { mkdirs() }
            val name = "custom_${System.currentTimeMillis()}.gif"
            val dest = File(gifsDir, name)
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            name
        } catch (_: Exception) {
            null
        }
    }

    fun getContentUri(context: Context, gifItem: GifItem): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            gifItem.file
        )
    }
}
