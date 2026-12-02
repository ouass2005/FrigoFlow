package fr.paris8.frigoflow.ui.recipes

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class RecipeImageKey(val resource: Int, val compact: Boolean)

internal object RecipeImageLoader {
    private val cache =
        object : LruCache<RecipeImageKey, Bitmap>(12 * 1024 * 1024) {
            override fun sizeOf(key: RecipeImageKey, value: Bitmap): Int = value.allocationByteCount
        }

    fun cached(key: RecipeImageKey): Bitmap? = cache.get(key)

    suspend fun load(resources: Resources, key: RecipeImageKey): Bitmap? =
        withContext(Dispatchers.IO) {
            cached(key)
                ?: run {
                    // Keep at least 600 source pixels across a card; small originals stay sharp.
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeResource(resources, key.resource, bounds)
                    val options =
                        BitmapFactory.Options().apply {
                            inSampleSize = if (key.compact && bounds.outWidth >= 1_200) 2 else 1
                        }
                    BitmapFactory.decodeResource(resources, key.resource, options)?.also {
                        cache.put(key, it)
                    }
                }
        }
}
