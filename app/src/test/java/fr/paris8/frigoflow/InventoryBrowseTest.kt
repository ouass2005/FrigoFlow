package fr.paris8.frigoflow

import fr.paris8.frigoflow.data.*
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class InventoryBrowseTest {
    private val today = LocalDate.of(2026, 11, 27)
    private val foods = listOf(
        Food("a", "Yaourt", "Frais", 1, today.plusDays(1), brand = "Éleveurs"),
        Food("b", "Abricot", "Fruits", 1, today.plusDays(4)),
        Food("c", "Lait", "Frais", 1, today.minusDays(1)),
    )
    @Test fun combinesBrandCategoryAndDatesWithoutIncludingOverdue() {
        assertEquals(listOf("a"), browseFoods(foods, today, "eleveurs", "urgent", "Frais", "date").map { it.id })
        assertEquals(emptyList<Food>(), browseFoods(foods, today, "", "urgent", "Fruits", "date"))
        assertEquals(listOf("c"), browseFoods(foods, today, "", "expired", null, "date").map { it.id })
    }
    @Test fun sortsByDateOrNameWithoutMutatingInventory() {
        assertEquals(listOf("c", "a", "b"), browseFoods(foods, today, "", "all", null, "date").map { it.id })
        assertEquals(listOf("b", "c", "a"), browseFoods(foods, today, "", "all", null, "name").map { it.id })
        assertEquals(listOf("a", "b", "c"), foods.map { it.id })
    }
}
