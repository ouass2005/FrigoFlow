package fr.paris8.frigoflow

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import fr.paris8.frigoflow.data.*
import fr.paris8.frigoflow.data.recipes.*
import fr.paris8.frigoflow.navigation.AppNavigation
import fr.paris8.frigoflow.ui.theme.FrigoFlowTheme
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class RecipeNavigationTest {
    @get:Rule val compose = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private class Foods : FoodRepository {
        override val foods = MutableStateFlow<List<Food>>(emptyList())
        override suspend fun add(food: Food) { error("Read-only recipe navigation") }
        override suspend fun update(food: Food): Boolean = error("Read-only recipe navigation")
        override suspend fun delete(id: String): Boolean = error("Read-only recipe navigation")
    }
    private fun start(foods: Foods, recipes: RecipeRepository = LocalRecipeRepository(context)) {
        val products = object : ProductLookupRepository { override suspend fun lookup(barcode: String) = LookupResult.NotFound }
        compose.setContent { FrigoFlowTheme { AppNavigation(foods, products, recipes = recipes) } }
        compose.onNodeWithText("Idées de repas").performClick()
    }

    @Test fun bundledCatalogueHasValidUniqueIngredientsAndSteps() = runBlocking {
        val recipes = LocalRecipeRepository(context).load()
        assertEquals(30, recipes.size)
        recipes.forEach { recipe ->
            assertTrue(recipe.steps.all { it.isNotBlank() })
            recipe.ingredients.forEach { ingredient ->
                assertTrue(ingredient.amount.isNotBlank())
                assertTrue(requireNotNull(ingredient.quantity) > 0)
                assertTrue(ingredient.aliases.isNotEmpty())
                assertTrue(ingredient.aliases.all { it.isNotBlank() })
            }
        }
        val milk = recipes.first { it.id == "crepes" }.ingredients.first { it.id == "milk" }
        assertTrue(matchesIngredient("lait", milk))
        assertFalse(matchesIngredient("chocolat au lait", milk))
    }

    @Test fun listDetailAndInventoryUpdatesWithoutChangingProducts() {
        val foods = Foods()
        val milk = Food(name = "lait", category = "Produits laitiers", quantity = 1, expiry = LocalDate.now().plusDays(1))
        foods.foods.value = listOf(milk)
        start(foods)
        compose.waitUntil(15_000) { compose.onAllNodesWithText("30 recettes à découvrir, même hors ligne.").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasTestTag("recipe_crepes"))
        compose.onNodeWithTag("recipe_crepes").performClick()
        compose.waitUntil(15_000) { compose.onAllNodesWithText("Crêpes maison").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Crêpes maison").assertIsDisplayed()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasText("Reconnu : lait"))
        compose.onNodeWithText("Reconnu : lait").assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf(milk), foods.foods.value); foods.foods.value = emptyList() }
        compose.waitUntil(15_000) { compose.onAllNodesWithText("Reconnu : lait").fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasText("Lait · 250 ml"))
        compose.onNodeWithText("Reconnu : lait").assertDoesNotExist()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasText("Préparation"))
        compose.onNodeWithText("Préparation").assertIsDisplayed()
        compose.onNodeWithContentDescription("Retour").performClick()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasText("Votre frigo est vide. Explorez les recettes, puis ajoutez vos produits pour trouver des idées adaptées."))
        compose.onNodeWithText("Votre frigo est vide. Explorez les recettes, puis ajoutez vos produits pour trouver des idées adaptées.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Retour").performClick()
        compose.onNodeWithText("Ajoutez vos premiers aliments pour retrouver leur date et des idées de repas au même endroit.").assertIsDisplayed()
    }

    @Test fun loadingFailureCanBeRetriedWithoutNetwork() {
        var fail = true
        val repository = object : RecipeRepository {
            override suspend fun load(): List<Recipe> {
                if (fail) error("Read failed")
                return LocalRecipeRepository(context).load()
            }
        }
        start(Foods(), repository)
        compose.waitUntil(15_000) { compose.onAllNodesWithText("Impossible de charger les recettes. Réessayez.").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Impossible de charger les recettes. Réessayez.").assertIsDisplayed()
        fail = false
        compose.onNodeWithText("Réessayer").performClick()
        compose.waitUntil(15_000) { compose.onAllNodesWithText("30 recettes à découvrir, même hors ligne.").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasTestTag("recipe_crepes"))
        compose.onNodeWithTag("recipe_crepes").assertExists()
    }
}
