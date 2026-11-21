package fr.paris8.frigoflow

import fr.paris8.frigoflow.data.FoodPriority
import fr.paris8.frigoflow.data.foodPriority
import fr.paris8.frigoflow.data.daysUntilExpiry
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class FoodPriorityTest {
    private val today = LocalDate.of(2026, 11, 21)

    @Test
    fun classifiesEveryBoundary() {
        val cases = mapOf(-10L to FoodPriority.OVERDUE, -1L to FoodPriority.OVERDUE,
            0L to FoodPriority.URGENT, 1L to FoodPriority.URGENT, 2L to FoodPriority.URGENT,
            3L to FoodPriority.SOON, 5L to FoodPriority.SOON, 6L to FoodPriority.LATER)
        cases.forEach { (offset, expected) -> assertEquals(expected, foodPriority(today.plusDays(offset), today)) }
    }

    @Test
    fun handlesMonthYearAndLeapDay() {
        assertEquals(1L, daysUntilExpiry(LocalDate.of(2027, 1, 1), LocalDate.of(2026, 12, 31)))
        assertEquals(2L, daysUntilExpiry(LocalDate.of(2028, 3, 1), LocalDate.of(2028, 2, 28)))
        assertEquals(FoodPriority.OVERDUE, foodPriority(today, today.plusDays(1)))
    }
}
