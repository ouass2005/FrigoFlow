package fr.paris8.frigoflow

import fr.paris8.frigoflow.data.*
import fr.paris8.frigoflow.data.recipes.*
import fr.paris8.frigoflow.notifications.reminderFoods
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class CookingTest {
    private val today = LocalDate.of(2026, 11, 22)
    private val milk = RecipeIngredient("milk", "Lait", "250 ml", listOf("lait"), 250.0, "ml")
    private fun food(name: String = "lait", amount: Double? = null, unit: String? = null, id: String? = null, day: Long = 1) =
        Food(name = name, category = "Frais", quantity = 1, expiry = today.plusDays(day), ingredientId = id, stockAmount = amount, stockUnit = unit)
    private fun recipe(id: String = "crepes") = Recipe(id, id, 20, 2, listOf(milk), listOf("Préparer"), true)

    @Test fun explicitMappingSupportsBrandsAndOverridesAutomaticNames() {
        assertTrue(matchesIngredient(food("Marque inconnue", id = "milk"), milk))
        assertFalse(matchesIngredient(food("lait", id = "none"), milk))
        assertFalse(matchesIngredient(food("lait", id = "cream"), milk))
        assertFalse(matchesIngredient(food("chocolat au lait"), milk))
    }
    @Test fun convertsCompatibleUnitsAndComputesShortage() {
        val match = IngredientMatch(milk, listOf(food(amount = 0.1, unit = "l"), food(amount = 50.0, unit = "ml")))
        val balance = stockBalance(match, 500.0)
        assertEquals(150.0, balance.known, 0.0)
        assertEquals(350.0, balance.missing, 0.0)
        assertTrue(balance.canQuantifyMissing)
        assertEquals(Measured(500.0, "g"), canonical(0.5, "kg"))
    }
    @Test fun unknownAndIncompatibleStocksAreNeverAssumedSufficient() {
        val unknown = stockBalance(IngredientMatch(milk, listOf(food())), 250.0)
        assertTrue(unknown.uncertain); assertFalse(unknown.canQuantifyMissing); assertFalse(unknown.sufficient)
        assertTrue(stockBalance(IngredientMatch(milk, listOf(food(amount = 500.0, unit = "g"))), 250.0).uncertain)
        val enough = stockBalance(IngredientMatch(milk, listOf(food(), food(amount = 500.0, unit = "ml"))), 250.0)
        assertTrue(enough.sufficient)
    }
    @Test fun combinesRecipesBeforeDeductingStockOnce() {
        val recipes = listOf(recipe("a"), recipe("b"))
        val plans = recipes.map { makeShoppingPlan(it, 2, emptyMap()) }
        val needs = shoppingNeeds(plans, recipes, listOf(food(amount = 100.0, unit = "ml")), today)
        assertEquals(1, needs.size)
        assertEquals(400.0, needs.single().amount, 0.0)
        assertFalse(needs.single().verifyStock)
    }
    @Test fun excludesExpiredStockAndFlagsUnmeasuredProducts() {
        val recipes = listOf(recipe())
        val plan = listOf(makeShoppingPlan(recipes.single(), 4, emptyMap()))
        assertEquals(500.0, shoppingNeeds(plan, recipes, listOf(food(amount = 1000.0, unit = "ml", day = -1)), today).single().amount, 0.0)
        assertTrue(shoppingNeeds(plan, recipes, listOf(food()), today).single().verifyStock)
        assertTrue(shoppingNeeds(plan, recipes, listOf(food(amount = 1.0, unit = "l")), today).isEmpty())
    }
    @Test fun manualAmountsAreUsedAndChangedNeedsInvalidateOldChecks() {
        val recipes = listOf(recipe())
        val plan = makeShoppingPlan(recipes.single(), 4, mapOf("milk" to 600.0))
        assertEquals(600.0, plan.items.single().quantity, 0.0)
        val before = shoppingNeeds(listOf(plan), recipes, emptyList(), today).single()
        val after = shoppingNeeds(listOf(plan), recipes, listOf(food(amount = 100.0, unit = "ml")), today).single()
        assertNotEquals(before.key, after.key)
    }
    @Test fun exhaustedProductsDoNotImproveSuggestionsOrTriggerReminders() {
        val empty = food(amount = 0.0, unit = "ml")
        assertFalse(suggestRecipes(listOf(recipe()), listOf(empty), today).single().matches.single().available)
        assertTrue(reminderFoods(listOf(empty), today, 2).isEmpty())
    }
}
