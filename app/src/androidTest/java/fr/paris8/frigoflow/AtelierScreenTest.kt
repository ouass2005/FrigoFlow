package fr.paris8.frigoflow

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import fr.paris8.frigoflow.data.*
import fr.paris8.frigoflow.ui.inventory.InventoryRoute
import fr.paris8.frigoflow.ui.theme.FrigoFlowTheme
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AtelierScreenTest {
    @get:Rule val compose = createComposeRule()
    private class Foods : FoodRepository {
        override val foods = MutableStateFlow(listOf(Food("keep", "Lait test", "Produits laitiers", 2, LocalDate.now().plusDays(4), "milk", 500.0, "ml", "Marque test")))
        override suspend fun add(food: Food) { foods.value += food }
        override suspend fun update(food: Food): Boolean { foods.value = foods.value.map { if (it.id == food.id) food else it }; return true }
        override suspend fun delete(id: String): Boolean { val found = foods.value.any { it.id == id }; foods.value = foods.value.filterNot { it.id == id }; return found }
    }
    @Test fun consumedCanBeUndoneWithAllOriginalFields() {
        val foods = Foods(); val original = foods.foods.value.single()
        compose.setContent { FrigoFlowTheme { InventoryRoute(foods) } }
        compose.onNodeWithTag("inventory_list").performScrollToNode(hasContentDescription("Marquer comme consommé : Lait test"))
        compose.onNodeWithContentDescription("Marquer comme consommé : Lait test").performClick()
        compose.waitUntil(10_000) { foods.foods.value.isEmpty() }
        compose.onNodeWithText("Annuler").performClick()
        compose.waitUntil(10_000) { foods.foods.value.isNotEmpty() }
        assertEquals(original, foods.foods.value.single())
    }
    @Test fun saveAndContinueClearsDraftAndKeepsFirstProduct() {
        val foods = Foods(); foods.foods.value = emptyList()
        compose.setContent { FrigoFlowTheme { InventoryRoute(foods) } }
        compose.onAllNodesWithText("Ajouter un produit").onFirst().performClick()
        compose.onNodeWithText("Nom du produit").performTextReplacement("Pommes test")
        compose.onNodeWithTag("category_picker").performScrollTo().performClick()
        compose.onNodeWithText("Fruits et légumes").performScrollTo().performClick()
        compose.onNodeWithText("Enregistrer et ajouter un autre").performClick()
        compose.waitUntil(10_000) { foods.foods.value.size == 1 }
        compose.onNodeWithText("Produit enregistré. Vous pouvez ajouter le suivant.").assertIsDisplayed()
        assertEquals("Pommes test", foods.foods.value.single().name)
        compose.onNodeWithText("Nom du produit").performTextReplacement("Poires test")
        compose.onNodeWithTag("category_picker").performScrollTo().performClick()
        compose.onNodeWithText("Fruits et légumes").performScrollTo().performClick()
        compose.onNodeWithText("Enregistrer").performClick()
        compose.waitUntil(10_000) { foods.foods.value.size == 2 }
        assertEquals(listOf("Pommes test", "Poires test"), foods.foods.value.map { it.name })
    }
}
