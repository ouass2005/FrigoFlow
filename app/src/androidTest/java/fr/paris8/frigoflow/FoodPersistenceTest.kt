package fr.paris8.frigoflow

import androidx.test.platform.app.InstrumentationRegistry
import fr.paris8.frigoflow.data.Food
import fr.paris8.frigoflow.data.RoomFoodRepository
import fr.paris8.frigoflow.data.local.FrigoFlowDatabase
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test

class FoodPersistenceTest {
    @Test
    fun foodsSurviveClosingDatabaseAndKeepExpiryOrder() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val filename = "persistence-${UUID.randomUUID()}.db"
        val later = Food("later", "Lait", "Frais", 2, LocalDate.of(2026, 12, 1))
        val earlier = Food("earlier", "Salade", "Legumes", 1, LocalDate.of(2026, 11, 22))
        try {
            val firstDb = FrigoFlowDatabase.create(context, filename)
            try {
                val repository = RoomFoodRepository(firstDb.foodDao())
                repository.add(later)
                repository.add(earlier)
            } finally { firstDb.close() }
            val reopened = FrigoFlowDatabase.create(context, filename)
            try {
                val actual = withTimeout(10_000) { RoomFoodRepository(reopened.foodDao()).foods.first() }
                assertEquals(listOf(earlier, later), actual)
            } finally { reopened.close() }
        } finally { context.deleteDatabase(filename) }
    }
}
