package fr.paris8.frigoflow

import android.graphics.Bitmap
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import fr.paris8.frigoflow.data.Food
import fr.paris8.frigoflow.data.recipes.*
import fr.paris8.frigoflow.ui.inventory.*
import fr.paris8.frigoflow.ui.recipes.*
import fr.paris8.frigoflow.ui.theme.FrigoFlowTheme
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class HomePhotoVisualTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun reviewEmptyStockedAndRecipeScreens() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val foods = listOf(Food("one", "Lait", "Produits laitiers", 1, LocalDate.now().plusDays(4)))
        val recipes = runBlocking { LocalRecipeRepository(context).load() }
        val ready = RecipeState.Ready(suggestRecipes(recipes, foods, LocalDate.now()), false)
        var screen by mutableIntStateOf(0)
        compose.setContent {
            FrigoFlowTheme {
                if (screen < 2)
                    InventoryScreen(
                        InventoryState.Ready(if (screen == 0) emptyList() else foods),
                        { _, _, _, _ -> SaveResult.SAVED },
                        { _, _, _, _, _ -> SaveResult.SAVED },
                        { SaveResult.SAVED },
                        {},
                        onRecipes = {},
                    )
                else RecipeScreen(ready, if (screen == 3) "crepes" else null, {}, {}, {})
            }
        }
        val directory = context.cacheDir.resolve("home-photo-visual-test").apply { mkdirs() }
        fun capture(name: String) {
            compose.onRoot().captureToImage().asAndroidBitmap().let { bitmap ->
                directory.resolve(name).outputStream().use {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
            }
        }
        compose.onAllNodesWithText("Ajouter un produit").assertCountEquals(1)
        capture("empty.png")
        compose.runOnIdle { screen = 1 }
        compose.onNodeWithText("Lait").assertIsDisplayed()
        val heights =
            listOf("Produits", "Dates proches", "Dates dépassées").map { label ->
                compose
                    .onNode(hasClickAction() and hasText(label))
                    .fetchSemanticsNode()
                    .boundsInRoot
                    .height
            }
        assertEquals(heights.first(), heights[1], 1f)
        assertEquals(heights.first(), heights[2], 1f)
        capture("stocked.png")
        compose.runOnIdle { screen = 2 }
        compose.waitUntil(15_000) {
            compose
                .onAllNodesWithTag(
                    "recipe_photo_" + ready.suggestions.first().recipe.id,
                    useUnmergedTree = true,
                )
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        capture("recipes.png")
        compose.runOnIdle { screen = 3 }
        compose.onNodeWithText("Crêpes maison").assertIsDisplayed()
        compose.waitUntil(15_000) {
            compose
                .onAllNodesWithTag("recipe_photo_crepes", useUnmergedTree = true)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        capture("recipe.png")
    }
}
