package fr.paris8.frigoflow.ui.inventory

import androidx.lifecycle.ViewModel
import fr.paris8.frigoflow.data.Food
import fr.paris8.frigoflow.data.FoodRepository
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

sealed interface InventoryState {
    data object Loading : InventoryState
    data class Ready(val foods: List<Food>) : InventoryState
    data object ReadError : InventoryState
}

enum class SaveResult { SAVED, INVALID, STORAGE_ERROR }

class InventoryViewModel(
    private val repository: FoodRepository,
) : ViewModel() {
    val state: Flow<InventoryState> = repository.foods
        .map<List<Food>, InventoryState> { InventoryState.Ready(it) }
        .onStart { emit(InventoryState.Loading) }
        .catch { emit(InventoryState.ReadError) }

    suspend fun add(name: String, category: String, quantity: String, expiry: String): SaveResult {
        val count = quantity.toIntOrNull() ?: return SaveResult.INVALID
        val date = runCatching { LocalDate.parse(expiry) }.getOrNull() ?: return SaveResult.INVALID
        if (name.isBlank() || category.isBlank() || count !in 1..999) return SaveResult.INVALID
        return try {
            repository.add(Food(name = name.trim(), category = category.trim(), quantity = count, expiry = date))
            SaveResult.SAVED
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            SaveResult.STORAGE_ERROR
        }
    }
}
