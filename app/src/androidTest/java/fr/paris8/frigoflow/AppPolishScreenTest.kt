package fr.paris8.frigoflow

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import fr.paris8.frigoflow.data.*
import fr.paris8.frigoflow.data.recipes.*
import fr.paris8.frigoflow.navigation.AppNavigation
import fr.paris8.frigoflow.ui.recipes.*
import fr.paris8.frigoflow.ui.theme.FrigoFlowTheme
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class AppPolishScreenTest {
    @get:Rule val compose = createComposeRule()
    private val milk = RecipeIngredient("milk", "Lait", "250 ml", listOf("lait"), 250.0, "ml")
    private fun recipe(id: String, ingredient: RecipeIngredient = milk) = Recipe(id, "Recette $id", 20, 2, listOf(ingredient), listOf("Préparer"), true)
    private class Foods : FoodRepository {
        override val foods = MutableStateFlow<List<Food>>(emptyList())
        override suspend fun add(food: Food) { foods.value += food }
        override suspend fun update(food: Food) = false
        override suspend fun delete(id: String) = false
    }

    @Test fun scannedBrandAndFrenchCalendarReachSavedProduct() {
        val foods = Foods()
        val today = LocalDate.now()
        val products = object : ProductLookupRepository {
            override suspend fun lookup(barcode: String) = LookupResult.Found(ProductInfo(barcode, "Produit de test", "Marque locale", listOf("en:milks")), false)
        }
        val recipes = object : RecipeRepository { override suspend fun load() = listOf(recipe("known")) }
        compose.setContent { FrigoFlowTheme { AppNavigation(foods, products, recipes = recipes) } }
        compose.onNodeWithText("Scanner").performClick()
        compose.onNodeWithText("Code-barres").performTextReplacement("3017620422003")
        compose.onNodeWithText("Rechercher le produit").performClick()
        compose.onNodeWithText("Utiliser ce produit").performClick()
        compose.onNodeWithText("Marque locale").assertIsDisplayed()
        compose.onNodeWithTag("form_date").performScrollTo().performClick()
        compose.onNodeWithText("Select date").assertDoesNotExist()
        compose.onNodeWithText("Choisir cette date").assertIsDisplayed().performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Choisir cette date").fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithText("Enregistrer").performClick()
        compose.waitUntil(15_000) { foods.foods.value.isNotEmpty() }
        val saved = foods.foods.value.single()
        assertEquals("Marque locale", saved.brand); assertEquals("Produit de test", saved.name); assertEquals(today, saved.expiry)
        assertNull(saved.stockAmount)
    }

    @Test fun sufficientAndUrgentFiltersRemainUsableWithLargeText() {
        val today = LocalDate.now()
        val egg = RecipeIngredient("egg", "Œufs", "2", listOf("œufs"), 2.0, "")
        val recipes = listOf(recipe("known"), recipe("unknown", egg))
        val foods = listOf(Food(name = "lait", category = "Frais", quantity = 1, expiry = today.plusDays(1), stockAmount = 0.5, stockUnit = "l"))
        val state = RecipeState.Ready(suggestRecipes(recipes, foods, today), false)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.5f)) {
                FrigoFlowTheme { RecipeScreen(state, null, {}, {}, {}) }
            }
        }
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasTestTag("recipe_filters_toggle"))
        compose.onNodeWithTag("recipe_filters_toggle").performClick()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasText("Stock suffisant"))
        compose.onNodeWithText("Stock suffisant").performClick()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasTestTag("recipe_known"))
        compose.onNodeWithText("Recette known").assertIsDisplayed()
        compose.onNodeWithTag("recipe_unknown").assertDoesNotExist()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasText("Réinitialiser les filtres"))
        compose.onNodeWithText("Réinitialiser les filtres").performClick()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasText("À utiliser vite"))
        compose.onNodeWithText("À utiliser vite").performClick()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasTestTag("recipe_known"))
        compose.onNodeWithText("Recette known").assertIsDisplayed()
    }

    @Test fun shoppingProgressSharingAndHideCompletedAreConsistent() {
        val needs = listOf(ShoppingNeed("milk", "Lait", 400.0, "ml", false), ShoppingNeed("flour", "Farine", 250.0, "g", false))
        val saved = CookingState(plans = listOf(ShoppingPlan("r", "Recette", 2, listOf(PlannedIngredient("milk", 400.0, "ml")))), checked = setOf("milk"))
        var shares = 0
        compose.setContent { FrigoFlowTheme { ShoppingScreen(ShoppingState.Ready(saved, needs), CookingAction(), {}, {}, {}, {}, {}, {}, onShare = { shares++ }) } }
        compose.onNodeWithText("Achats cochés : 1 sur 2").assertIsDisplayed()
        compose.onNodeWithContentDescription("Partager les achats restants").performClick()
        compose.runOnIdle { assertEquals(1, shares) }
        compose.onNodeWithText("Masquer les achats cochés").performClick()
        compose.onNodeWithTag("shopping_list").performScrollToNode(hasText("Farine"))
        compose.onNodeWithText("Farine").assertIsDisplayed()
        compose.onNodeWithText("Lait").assertDoesNotExist()
    }
}
