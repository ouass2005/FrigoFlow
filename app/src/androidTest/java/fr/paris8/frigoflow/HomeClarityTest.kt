package fr.paris8.frigoflow

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import fr.paris8.frigoflow.data.Food
import fr.paris8.frigoflow.ui.inventory.*
import fr.paris8.frigoflow.ui.theme.FrigoFlowTheme
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test

class HomeClarityTest {
    @get:Rule val compose = createComposeRule()
    @Test fun emptyHomeOffersOnlyOneAddAction() {
        compose.setContent { FrigoFlowTheme { InventoryScreen(InventoryState.Ready(emptyList()), { _, _, _, _ -> SaveResult.SAVED }, { _, _, _, _, _ -> SaveResult.SAVED }, { SaveResult.SAVED }, {}) } }
        compose.onAllNodesWithText("Ajouter un produit").assertCountEquals(1)
        compose.onNodeWithText("Rechercher un produit").assertDoesNotExist()
    }
    @Test fun stockedHomeShowsToolsOnlyWhenRequested() {
        val food = Food(name = "Lait", category = "Frais", quantity = 1, expiry = LocalDate.now().plusDays(4))
        compose.setContent { FrigoFlowTheme { InventoryScreen(InventoryState.Ready(listOf(food)), { _, _, _, _ -> SaveResult.SAVED }, { _, _, _, _, _ -> SaveResult.SAVED }, { SaveResult.SAVED }, {}) } }
        compose.onNodeWithText("Votre frigo, bien pensé.").assertDoesNotExist()
        compose.onNodeWithText("Rechercher un produit").assertDoesNotExist()
        compose.onNodeWithContentDescription("Rechercher et filtrer mon frigo").performClick()
        compose.onNodeWithTag("inventory_list").performScrollToNode(hasText("Rechercher un produit"))
        compose.onNodeWithText("Rechercher un produit").assertIsDisplayed()
        compose.onNodeWithContentDescription("Rechercher et filtrer mon frigo").performClick()
        compose.onNodeWithText("Rechercher un produit").assertDoesNotExist()
    }
}
