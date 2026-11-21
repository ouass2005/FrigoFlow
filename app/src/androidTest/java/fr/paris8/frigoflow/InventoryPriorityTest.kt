package fr.paris8.frigoflow

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import fr.paris8.frigoflow.data.Food
import fr.paris8.frigoflow.ui.inventory.InventoryScreen
import fr.paris8.frigoflow.ui.inventory.InventoryState
import fr.paris8.frigoflow.ui.inventory.SaveResult
import fr.paris8.frigoflow.ui.theme.FrigoFlowTheme
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test

class InventoryPriorityTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun showsFourPrioritiesWithRelativeDates() {
        val today = LocalDate.of(2026, 11, 21)
        val foods = listOf(-1L, 0L, 3L, 6L).map { days ->
            Food("food-$days", "Produit $days", "Frais", 1, today.plusDays(days))
        }
        compose.setContent {
            FrigoFlowTheme {
                InventoryScreen(InventoryState.Ready(foods, today),
                    onAdd = { _, _, _, _ -> SaveResult.SAVED },
                    onUpdate = { _, _, _, _, _ -> SaveResult.SAVED },
                    onDelete = { SaveResult.SAVED }, onRetry = {})
            }
        }
        listOf("Date dépassée · depuis 1 jour", "Urgent · aujourd’hui", "Bientôt · dans 3 jours", "Plus tard · dans 6 jours").forEach { text ->
            compose.onNodeWithTag("inventory_list").performScrollToNode(hasText(text))
            compose.onNodeWithText(text).assertIsDisplayed()
        }
    }
}
