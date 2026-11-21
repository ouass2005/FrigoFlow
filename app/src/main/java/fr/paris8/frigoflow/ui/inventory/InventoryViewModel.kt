package fr.paris8.frigoflow.ui.inventory

import androidx.lifecycle.ViewModel
import fr.paris8.frigoflow.data.Food
import fr.paris8.frigoflow.data.FoodRepository
import fr.paris8.frigoflow.data.InMemoryFoodRepository
import java.time.LocalDate

class InventoryViewModel(
    private val repository: FoodRepository = InMemoryFoodRepository(),
) : ViewModel() {
    val foods = repository.foods

    fun add(name: String, category: String, quantity: String, expiry: String): Boolean {
        val count = quantity.toIntOrNull() ?: return false
        val date = runCatching { LocalDate.parse(expiry) }.getOrNull() ?: return false
        if (name.isBlank() || category.isBlank() || count !in 1..999) return false
        repository.add(Food(name = name.trim(), category = category.trim(), quantity = count, expiry = date))
        return true
    }
}
