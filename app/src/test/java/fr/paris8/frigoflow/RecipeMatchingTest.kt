package fr.paris8.frigoflow

import fr.paris8.frigoflow.data.Food
import fr.paris8.frigoflow.data.recipes.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class RecipeMatchingTest {
    private val today = LocalDate.of(2026, 11, 22)
    private val milk = RecipeIngredient("milk", "Lait", "250 ml", listOf("lait", "lait demi-écrémé"))
    private val egg = RecipeIngredient("egg", "Œufs", "2", listOf("œuf", "œufs"))
    private fun recipe(id: String, vararg ingredients: RecipeIngredient) = Recipe(id, id, 15, 2, ingredients.toList(), listOf("Préparer"))
    private fun food(name: String, days: Long = 1, quantity: Int = 1) = Food(name = name, category = "Autres", quantity = quantity, expiry = today.plusDays(days))

    @Test fun normalizesAccentsLigaturesCaseAndSpacing() {
        assertTrue(matchesIngredient("  LAIT demi écrémé ", milk))
        assertTrue(matchesIngredient("OEUFS", egg))
        assertEquals("oeufs bio", ingredientName("ŒUFS BIO"))
    }

    @Test fun avoidsSubstringCategoryAndBrandGuesses() {
        listOf("chocolat au lait", "lait d’avoine", "lait de coco", "Lait Marque inconnue").forEach { assertFalse(matchesIngredient(it, milk)) }
        val result = suggestRecipes(listOf(recipe("milk", milk)), listOf(food("yaourt")), today).single()
        assertEquals(0, result.availableCount)
    }

    @Test fun excludesExpiredProductsButIncludesToday() {
        val result = suggestRecipes(listOf(recipe("both", milk, egg)), listOf(food("lait", -1), food("œufs", 0)), today).single()
        assertEquals(1, result.availableCount)
        assertEquals(1, result.missingCount)
        assertEquals(1, result.urgentCount)
        assertFalse(result.matches.first().available)
    }

    @Test fun duplicateProductsDoNotInflateIngredientCountsAndQuantityIsNotGrams() {
        val inventory = listOf(food("lait", 2, 1), food("lait", 5, 999), food("œufs", 3, 0))
        val result = suggestRecipes(listOf(recipe("both", milk, egg)), inventory, today).single()
        assertEquals(1, result.availableCount)
        assertEquals(1, result.urgentCount)
        assertEquals(2, result.matches.first().foods.size)
        assertEquals(3, inventory.size)
    }

    @Test fun prioritizesUrgentThenCoverageAndStableTieBreaks() {
        val recipes = listOf(recipe("z", milk), recipe("a", milk), recipe("urgent", milk, egg))
        val result = suggestRecipes(recipes, listOf(food("lait", 6), food("œufs", 2)), today)
        assertEquals(listOf("urgent", "a", "z"), result.map { it.recipe.id })
    }

    @Test fun emptyInventoryStillOffersCatalogueAndDateChangesRefreshEligibility() {
        val recipes = listOf(recipe("milk", milk))
        assertEquals(0, suggestRecipes(recipes, emptyList(), today).single().availableCount)
        val inventory = listOf(food("lait", 0))
        assertEquals(1, suggestRecipes(recipes, inventory, today).single().availableCount)
        assertEquals(0, suggestRecipes(recipes, inventory, today.plusDays(1)).single().availableCount)
    }
}
