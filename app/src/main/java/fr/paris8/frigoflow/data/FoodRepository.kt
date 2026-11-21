package fr.paris8.frigoflow.data

import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class Food(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val category: String,
    val quantity: Int,
    val expiry: LocalDate,
)

interface FoodRepository {
    val foods: StateFlow<List<Food>>
    fun add(food: Food)
}

// Temporary source for the first screen; Room will replace it in the persistence step.
class InMemoryFoodRepository : FoodRepository {
    private val items = MutableStateFlow<List<Food>>(emptyList())
    override val foods = items.asStateFlow()

    override fun add(food: Food) {
        items.value = (items.value + food).sortedBy { it.expiry }
    }
}
