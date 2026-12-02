package fr.paris8.frigoflow

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performClick
import fr.paris8.frigoflow.data.Food
import fr.paris8.frigoflow.data.FoodCategory
import fr.paris8.frigoflow.ui.inventory.InventoryScreen
import fr.paris8.frigoflow.ui.inventory.InventoryState
import fr.paris8.frigoflow.ui.inventory.SaveResult
import fr.paris8.frigoflow.ui.theme.FrigoFlowTheme
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class InventoryCategoryTest {
    @get:Rule val compose = createComposeRule()

    @Test fun suggestedCategoryCanBeOverriddenBeforeSave() {
        var stored = ""
        compose.setContent {
            FrigoFlowTheme {
                InventoryScreen(InventoryState.Ready(emptyList()),
                    onAdd = { _, category, _, _ -> stored = category; SaveResult.SAVED },
                    onUpdate = { _, _, _, _, _ -> SaveResult.SAVED }, onDelete = { SaveResult.SAVED }, onRetry = {},
                    prefillName = "Produit", prefillCategory = FoodCategory.SWEET_GROCERY.name)
            }
        }
        compose.onNodeWithText("Épicerie sucrée").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("category_picker").performClick()
        compose.onNodeWithText("Produits laitiers").performScrollTo().performClick()
        compose.onNodeWithText("Enregistrer").performClick()
        compose.runOnIdle { assertEquals("Produits laitiers", stored) }
    }

    @Test fun legacyCategoryIsKeptWhenEditing() {
        val food = Food("old", "Produit ancien", "Ma catégorie", 1, LocalDate.of(2026, 12, 1))
        var stored = ""
        compose.setContent {
            FrigoFlowTheme {
                InventoryScreen(InventoryState.Ready(listOf(food)), onAdd = { _, _, _, _ -> SaveResult.SAVED },
                    onUpdate = { _, _, category, _, _ -> stored = category; SaveResult.SAVED },
                    onDelete = { SaveResult.SAVED }, onRetry = {})
            }
        }
        compose.onNodeWithText("Produit ancien").performClick()
        compose.onNodeWithText("Ma catégorie").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Enregistrer").performClick()
        compose.runOnIdle { assertEquals("Ma catégorie", stored) }
    }
}
