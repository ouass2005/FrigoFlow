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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodPersistenceTest {
    @Test
    fun updateAndDeletePersistWithoutChangingOtherProducts() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val filename = "crud-${UUID.randomUUID()}.db"
        val milk = Food("milk", "Lait", "Frais", 1, LocalDate.of(2026, 12, 1))
        val salad = Food("salad", "Salade", "Legumes", 1, LocalDate.of(2026, 11, 22))
        val updated = milk.copy(name = "Lait entier", quantity = 3, expiry = LocalDate.of(2026, 11, 21))
        try {
            val database = FrigoFlowDatabase.create(context, filename)
            try {
                val repo = RoomFoodRepository(database.foodDao())
                repo.add(milk)
                repo.add(salad)
                assertTrue(repo.update(updated))
                assertEquals(listOf(updated, salad), withTimeout(10_000) { repo.foods.first() })
                assertFalse(repo.update(milk.copy(id = "missing")))
            } finally { database.close() }

            val reopened = FrigoFlowDatabase.create(context, filename)
            try {
                val repo = RoomFoodRepository(reopened.foodDao())
                assertEquals(listOf(updated, salad), withTimeout(10_000) { repo.foods.first() })
                assertTrue(repo.delete(milk.id))
                assertFalse(repo.delete(milk.id))
            } finally { reopened.close() }

            val afterDeletion = FrigoFlowDatabase.create(context, filename)
            try {
                assertEquals(listOf(salad), withTimeout(10_000) { RoomFoodRepository(afterDeletion.foodDao()).foods.first() })
            } finally { afterDeletion.close() }
        } finally { context.deleteDatabase(filename) }
    }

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
