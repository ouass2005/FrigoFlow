package fr.paris8.frigoflow

import fr.paris8.frigoflow.data.recipes.*
import org.junit.Assert.*
import org.junit.Test

class RecipePortionsTest {
    private val milk = RecipeIngredient("milk", "Lait", "250 ml", listOf("lait"), 250.0, "ml")
    @Test fun scalesBothUpAndDownWithoutRoundingIngredientUnits() {
        assertEquals(500.0, scaledQuantity(milk, 2, 4), 0.0)
        assertEquals(125.0, scaledQuantity(milk, 2, 1), 0.0)
        val egg = milk.copy(quantity = 1.0, unit = "")
        assertEquals(0.5, scaledQuantity(egg, 2, 1), 0.0)
        assertEquals("0,5", recipeAmount(egg, 2, 1))
    }
    @Test fun formatsFrenchDecimalsAndPreservesUnitsAndNotes() {
        assertEquals("1,5 c. à soupe", formatRecipeAmount(1.5, "c. à soupe"))
        assertEquals("250 g égouttés", formatRecipeAmount(250.0, "g", "égouttés"))
        assertEquals("500 ml", recipeAmount(milk, 2, 4))
    }
    @Test fun rejectsInvalidPortionsOrQuantities() {
        listOf(0, 13).forEach { servings -> assertThrows(IllegalArgumentException::class.java) { scaledQuantity(milk, 2, servings) } }
        assertThrows(IllegalArgumentException::class.java) { scaledQuantity(milk, 0, 2) }
        listOf(0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY).forEach { value ->
            assertThrows(IllegalArgumentException::class.java) { formatRecipeAmount(value, "g") }
        }
    }
    @Test fun parsesManualQuantitiesWithoutNaNInfinityOrZero() {
        assertEquals(1.5, requireNotNull(parseRecipeQuantity("1,5")), 0.0)
        listOf("", "NaN", "Infinity", "0", "-2", "0.00001", "100001").forEach { assertNull(parseRecipeQuantity(it)) }
    }
}
