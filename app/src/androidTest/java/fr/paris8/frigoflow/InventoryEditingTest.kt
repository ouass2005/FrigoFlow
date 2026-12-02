package fr.paris8.frigoflow

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import fr.paris8.frigoflow.data.Food
import fr.paris8.frigoflow.data.FoodRepository
import fr.paris8.frigoflow.ui.inventory.InventoryRoute
import fr.paris8.frigoflow.ui.theme.FrigoFlowTheme
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class InventoryEditingTest {
    @get:Rule val compose = createComposeRule()

    private class FakeRepository : FoodRepository {
        override val foods = MutableStateFlow(listOf(Food("milk", "Lait", "Frais", 1, LocalDate.of(2026, 12, 1))))
        override suspend fun add(food: Food) { foods.value += food }
        override suspend fun update(food: Food): Boolean {
            if (foods.value.none { it.id == food.id }) return false
            foods.value = foods.value.map { if (it.id == food.id) food else it }
            return true
        }
        override suspend fun delete(id: String): Boolean {
            val exists = foods.value.any { it.id == id }
            foods.value = foods.value.filterNot { it.id == id }
            return exists
        }
    }

    @Test
    fun editsProductAndRequiresConfirmationBeforeDeletion() {
        val repository = FakeRepository()
        compose.setContent { FrigoFlowTheme { InventoryRoute(repository) } }
        compose.onNodeWithText("Lait").performClick()
        compose.onNodeWithText("Quantité (1 à 999)").performTextReplacement("3")
        compose.onNodeWithText("Supprimer le produit").performScrollTo().performClick()
        compose.onNodeWithText("Annuler").performClick()
        assertEquals(1, repository.foods.value.single().quantity)
        compose.onNodeWithText("Enregistrer").performClick()
        compose.onNodeWithText("Frais · Quantité : 3").assertIsDisplayed()
        assertEquals("milk", repository.foods.value.single().id)
        compose.onNodeWithText("Lait").performClick()
        compose.onNodeWithText("Supprimer le produit").performScrollTo().performClick()
        compose.onNodeWithText("Supprimer").performClick()
        compose.onNodeWithText("Ajoutez vos premiers aliments pour retrouver leur date et des idées de repas au même endroit.").assertIsDisplayed()
        compose.onNodeWithText("Lait").assertDoesNotExist()
    }
}
