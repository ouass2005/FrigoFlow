package fr.paris8.frigoflow

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import fr.paris8.frigoflow.data.*
import fr.paris8.frigoflow.data.recipes.*
import fr.paris8.frigoflow.navigation.AppNavigation
import fr.paris8.frigoflow.ui.inventory.InventoryRoute
import fr.paris8.frigoflow.ui.theme.FrigoFlowTheme
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import fr.paris8.frigoflow.ui.recipes.RecipeScreen
import fr.paris8.frigoflow.ui.recipes.RecipeState
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class CookingFeatureTest {
    @get:Rule val compose = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private class Foods : FoodRepository {
        override val foods = MutableStateFlow(listOf(Food("brand", "Marque test", "Produits laitiers", 1, LocalDate.now().plusDays(3))))
        override suspend fun add(food: Food) { foods.value += food }
        override suspend fun update(food: Food): Boolean { foods.value = foods.value.map { if (it.id == food.id) food else it }; return true }
        override suspend fun delete(id: String): Boolean = error("No deletion expected")
    }
    private class Cooking : CookingRepository {
        override val state = MutableStateFlow(CookingState())
        override suspend fun update(transform: (CookingState) -> CookingState) { state.value = transform(state.value) }
    }

    @Test fun vegetarianAndFavoriteFiltersCanBeCombinedWithSearch() {
        val recipes = runBlocking { LocalRecipeRepository(context).load() }
        val state = RecipeState.Ready(suggestRecipes(recipes, emptyList(), LocalDate.now()), true, setOf("crepes"))
        compose.setContent { FrigoFlowTheme { RecipeScreen(state, null, {}, {}, {}, onFavorite = {}) } }
        compose.onNodeWithText("Une recette, un ingrédient…").performTextReplacement("croque")
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasTestTag("recipe_croque-monsieur"))
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasTestTag("recipe_filters_toggle"))
        compose.onNodeWithTag("recipe_filters_toggle").performClick()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasText("Végétarien"))
        compose.onNodeWithText("Végétarien").performClick()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasText("Aucune recette ne correspond. Essayez un autre mot ou retirez un filtre."))
        compose.onNodeWithText("Aucune recette ne correspond. Essayez un autre mot ou retirez un filtre.").assertIsDisplayed()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasText("Végétarien"))
        compose.onNodeWithText("Végétarien").performClick()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasText("Mes favoris"))
        compose.onNodeWithText("Mes favoris").performClick()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasText("Une recette, un ingrédient…"))
        compose.onNodeWithText("Une recette, un ingrédient…").performTextReplacement("crepes")
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasTestTag("recipe_crepes"))
        compose.onNodeWithText("Crêpes maison").assertIsDisplayed()
        compose.onNodeWithTag("recipe_croque-monsieur").assertDoesNotExist()
    }

    @Test fun editsExplicitIngredientAndTotalMeasuredStock() {
        val foods = Foods()
        val recipes = LocalRecipeRepository(context)
        compose.setContent { FrigoFlowTheme { InventoryRoute(foods, recipes = recipes) } }
        compose.onNodeWithTag("inventory_list").performScrollToNode(hasText("Marque test"))
        compose.onNodeWithText("Marque test").performClick()
        compose.onNodeWithText("Stock et recettes · compléter").performScrollTo().performClick()
        compose.onNodeWithText("Ingrédient pour les recettes").performScrollTo().performClick()
        compose.waitUntil(15_000) { compose.onAllNodesWithText("Lait").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Lait").performScrollTo().performClick()
        compose.onNodeWithText("Stock restant total (facultatif)").performScrollTo().performTextReplacement("100")
        compose.onNodeWithText("Unité du stock").performScrollTo().performClick()
        compose.onNodeWithText("ml").performScrollTo().performClick()
        compose.onNodeWithText("Enregistrer").performClick()
        compose.waitUntil(15_000) { foods.foods.value.single().stockAmount == 100.0 }
        val actual = foods.foods.value.single()
        assertEquals("brand", actual.id); assertEquals("milk", actual.ingredientId); assertEquals("ml", actual.stockUnit); assertEquals(1, actual.quantity)
    }

    @Test fun favoritesShortagesAndShoppingFollowPortionsWithoutChangingInventory() {
        val foods = Foods()
        foods.foods.value = listOf(foods.foods.value.single().copy(ingredientId = "milk", stockAmount = 100.0, stockUnit = "ml"))
        val original = foods.foods.value
        val cooking = Cooking()
        val lookup = object : ProductLookupRepository { override suspend fun lookup(barcode: String) = LookupResult.NotFound }
        compose.setContent { FrigoFlowTheme { AppNavigation(foods, lookup, recipes = LocalRecipeRepository(context), cooking = cooking) } }
        compose.onNodeWithText("Idées de repas").performClick()
        compose.waitUntil(15_000) { compose.onAllNodesWithText("Une recette, un ingrédient…").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Une recette, un ingrédient…").performTextReplacement("crêpes")
        compose.onNodeWithText("Une recette, un ingrédient…").performImeAction()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasTestTag("recipe_crepes"))
        compose.onNodeWithContentDescription("Ajouter aux favoris : Crêpes maison").performClick()
        compose.waitUntil(15_000) { "crepes" in cooking.state.value.favorites }
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasTestTag("recipe_crepes"))
        compose.onNodeWithTag("recipe_crepes").performClick()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasText("Il manque 150 ml"))
        compose.onNodeWithText("Il manque 150 ml").assertIsDisplayed()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasTestTag("servings_increase"))
        compose.onNodeWithTag("servings_increase").performClick().performClick()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasText("Ajouter les ingrédients manquants aux courses"))
        compose.onNodeWithText("Ajouter les ingrédients manquants aux courses").performClick()
        compose.waitUntil(15_000) { cooking.state.value.plans.singleOrNull()?.servings == 4 }
        compose.onNodeWithContentDescription("Liste de courses").performClick()
        compose.waitUntil(15_000) { compose.onAllNodesWithTag("shopping_list").fetchSemanticsNodes().isNotEmpty() }
        compose.waitUntil(15_000) { compose.onAllNodesWithText("400 ml").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("shopping_list").performScrollToNode(hasText("400 ml"))
        compose.onNodeWithText("400 ml").assertIsDisplayed()
        compose.onNodeWithContentDescription("Cocher ou décocher : Lait").performClick()
        compose.waitUntil(15_000) { cooking.state.value.checked.isNotEmpty() }
        assertEquals(original, foods.foods.value)
    }
}
