package fr.paris8.frigoflow

import android.graphics.BitmapFactory
import androidx.test.platform.app.InstrumentationRegistry
import fr.paris8.frigoflow.data.recipes.LocalRecipeRepository
import fr.paris8.frigoflow.ui.recipes.recipeVisuals
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class RecipePhotoAssetsTest {
    @Test fun everyRecipeHasAnOfflinePhotoDescriptionAndSource() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val recipes = LocalRecipeRepository(context).load()
        assertEquals(recipes.map { it.id }.toSet(), recipeVisuals.keys)
        recipes.forEach { recipe ->
            val visual = recipeVisuals.getValue(recipe.id)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, visual.image, bounds)
            assertTrue(recipe.id, bounds.outWidth >= 400 && bounds.outHeight >= 200)
            assertTrue(context.getString(visual.description).isNotBlank())
            assertTrue(context.getString(visual.credit).contains("Photo"))
            val source = java.net.URI(visual.source)
            assertEquals("https", source.scheme)
            assertTrue(source.host in setOf("commons.wikimedia.org", "www.pexels.com"))
        }
    }
}
