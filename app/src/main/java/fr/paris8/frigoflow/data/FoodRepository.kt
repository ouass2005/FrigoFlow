package fr.paris8.frigoflow.data

import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.Flow

data class Food(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val category: String,
    val quantity: Int,
    val expiry: LocalDate,
    val ingredientId: String? = null,
    val stockAmount: Double? = null,
    val stockUnit: String? = null,
    val brand: String? = null,
)

interface FoodRepository {
    val foods: Flow<List<Food>>

    suspend fun add(food: Food)

    suspend fun update(food: Food): Boolean

    suspend fun delete(id: String): Boolean

    suspend fun importBackup(foods: List<Food>): Int =
        throw UnsupportedOperationException("Backup import unavailable")
}
