package fr.paris8.frigoflow

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import fr.paris8.frigoflow.data.*
import fr.paris8.frigoflow.navigation.AppNavigation
import fr.paris8.frigoflow.ui.theme.FrigoFlowTheme
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test

class ScanNavigationTest {
    @get:Rule val compose = createComposeRule()
    private class FakeFoods : FoodRepository {
        override val foods = MutableStateFlow<List<Food>>(emptyList())
        override suspend fun add(food: Food) { foods.value += food }
        override suspend fun update(food: Food) = false
        override suspend fun delete(id: String) = false
    }

    private fun start() {
        val lookup = object : ProductLookupRepository {
            override suspend fun lookup(barcode: String): LookupResult = when (barcode) {
                "0000000000000" -> LookupResult.NotFound
                "1111111111111" -> LookupResult.NetworkError
                else -> LookupResult.Found(ProductInfo(barcode, "Produit test", "Marque", listOf("en:sweet-spreads")), false)
            }
        }
        val foods = FakeFoods()
        compose.setContent { FrigoFlowTheme { AppNavigation(foods, lookup) } }
    }

    @Test fun lookupPrefillsFormWithoutSavingAutomatically() {
        start()
        compose.onNodeWithText("Scanner").performClick()
        compose.onNodeWithText("Code-barres").performTextReplacement("3017620422003")
        compose.onNodeWithText("Rechercher le produit").performClick()
        compose.onNodeWithText("Produit test").assertIsDisplayed()
        compose.onNodeWithText("Catégorie suggérée : Épicerie sucrée").assertIsDisplayed()
        compose.onNodeWithText("Utiliser ce produit").performClick()
        compose.onNodeWithText("Nom du produit").assertIsDisplayed()
        compose.onNodeWithText("Épicerie sucrée").assertIsDisplayed()
        compose.onNodeWithText("Produit test").assertIsDisplayed()
        compose.onNodeWithContentDescription("Annuler").performClick()
        compose.onNodeWithText("Ajoutez vos premiers aliments pour retrouver leur date et des idées de repas au même endroit.").assertIsDisplayed()
    }

    @Test fun unknownProductAndNetworkFailureAllowManualEntry() {
        start()
        compose.onNodeWithText("Scanner").performClick()
        compose.onNodeWithText("Code-barres").performTextReplacement("0000000000000")
        compose.onNodeWithText("Rechercher le produit").performClick()
        compose.onNodeWithText("Produit introuvable. Vous pouvez l’ajouter manuellement.").assertIsDisplayed()
        compose.onNodeWithText("Code-barres").performTextReplacement("1111111111111")
        compose.onNodeWithText("Rechercher le produit").performClick()
        compose.onNodeWithText("Recherche indisponible. Réessayez ou ajoutez le produit manuellement.").assertIsDisplayed()
        compose.onNodeWithText("Saisie manuelle").performClick()
        compose.onNodeWithText("Nom du produit").assertIsDisplayed()
    }
}
