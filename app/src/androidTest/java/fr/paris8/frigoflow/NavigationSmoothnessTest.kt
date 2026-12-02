package fr.paris8.frigoflow

import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import fr.paris8.frigoflow.data.*
import fr.paris8.frigoflow.data.recipes.LocalRecipeRepository
import fr.paris8.frigoflow.navigation.AppNavigation
import fr.paris8.frigoflow.ui.recipes.RecipeImageKey
import fr.paris8.frigoflow.ui.recipes.RecipeImageLoader
import fr.paris8.frigoflow.ui.recipes.recipeVisuals
import fr.paris8.frigoflow.ui.theme.FrigoFlowTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class NavigationSmoothnessTest {
    @get:Rule val compose = createComposeRule()
    private val context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun rapidRecipeScrollAndReturnKeepTheListUsableInDarkMode() {
        val foods =
            object : FoodRepository {
                override val foods = MutableStateFlow<List<Food>>(emptyList())

                override suspend fun add(food: Food) = error("read-only")

                override suspend fun update(food: Food): Boolean = error("read-only")

                override suspend fun delete(id: String): Boolean = error("read-only")
            }
        val products =
            object : ProductLookupRepository {
                override suspend fun lookup(barcode: String) = LookupResult.NotFound
            }
        val recipes = LocalRecipeRepository(context)
        compose.setContent {
            FrigoFlowTheme(darkTheme = true) {
                AppNavigation(foods, products, recipes = recipes)
            }
        }
        compose.onNodeWithText("Idées de repas").performClick()
        compose.waitUntil(15_000) {
            compose
                .onAllNodesWithText("30 recettes à découvrir, même hors ligne.")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        val list = compose.onNodeWithTag("recipes_list")
        repeat(5) {
            list.performTouchInput { swipeUp(durationMillis = 90) }
        }
        repeat(5) {
            list.performTouchInput { swipeDown(durationMillis = 90) }
        }
        repeat(3) {
            list.performScrollToNode(hasTestTag("recipe_crepes"))
            compose.onNodeWithTag("recipe_crepes").performClick()
            compose.onNodeWithText("Crêpes maison").assertIsDisplayed()
            compose.waitUntil(15_000) {
                compose
                    .onAllNodesWithTag("recipe_photo_crepes", useUnmergedTree = true)
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            }
            compose.onNodeWithContentDescription("Retour").performClick()
            compose.waitUntil(5_000) {
                runCatching {
                    compose.onNodeWithTag("recipe_crepes").assertIsDisplayed()
                }.isSuccess
            }
            compose.onNodeWithTag("recipe_crepes").assertIsDisplayed()
            val pixel =
                compose.onNodeWithTag("navigation_surface").captureToImage().toPixelMap()[0, 0]
            assertTrue(
                "Dark navigation must not reveal a white window",
                pixel.red < 0.5f && pixel.green < 0.5f && pixel.blue < 0.5f,
            )
        }
    }

    @Test
    fun listPhotosAreSampledAndReuseTheirCachedBitmap() = runBlocking {
        val resource = recipeVisuals.getValue("crepes").image
        val key = RecipeImageKey(resource, compact = true)
        val compact = requireNotNull(RecipeImageLoader.load(context.resources, key))
        val full =
            requireNotNull(
                RecipeImageLoader.load(
                    context.resources,
                    RecipeImageKey(resource, compact = false),
                ),
            )
        assertTrue(compact.width < full.width)
        assertTrue(compact.allocationByteCount < full.allocationByteCount)
        assertSame(compact, RecipeImageLoader.load(context.resources, key))
    }
}
