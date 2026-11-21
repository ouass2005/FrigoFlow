package fr.paris8.frigoflow.ui.inventory

import androidx.lifecycle.ViewModel
import fr.paris8.frigoflow.data.Food
import fr.paris8.frigoflow.data.FoodRepository
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onStart

sealed interface InventoryState {
    data object Loading : InventoryState
    data class Ready(val foods: List<Food>, val today: LocalDate = LocalDate.now()) : InventoryState
    data object ReadError : InventoryState
}

enum class SaveResult { SAVED, INVALID, STORAGE_ERROR, NOT_FOUND }

class InventoryViewModel(
    private val repository: FoodRepository,
    dates: Flow<LocalDate> = currentDates(),
) : ViewModel() {
    val state: Flow<InventoryState> = combine<List<Food>, LocalDate, InventoryState>(repository.foods, dates) { foods, today ->
        InventoryState.Ready(foods, today)
    }
        .onStart { emit(InventoryState.Loading) }
        .catch { emit(InventoryState.ReadError) }

    suspend fun add(name: String, category: String, quantity: String, expiry: String): SaveResult =
        save(null, name, category, quantity, expiry)

    suspend fun update(id: String, name: String, category: String, quantity: String, expiry: String): SaveResult =
        if (id.isBlank()) SaveResult.INVALID else save(id, name, category, quantity, expiry)

    suspend fun delete(id: String): SaveResult =
        if (id.isBlank()) SaveResult.INVALID else storageOperation { repository.delete(id) }

    private suspend fun save(id: String?, name: String, category: String, quantity: String, expiry: String): SaveResult {
        val count = quantity.toIntOrNull() ?: return SaveResult.INVALID
        val date = runCatching { LocalDate.parse(expiry) }.getOrNull() ?: return SaveResult.INVALID
        if (name.isBlank() || category.isBlank() || count !in 1..999) return SaveResult.INVALID
        val food = Food(name = name.trim(), category = category.trim(), quantity = count, expiry = date)
        return storageOperation {
            if (id == null) {
                repository.add(food)
                true
            } else {
                repository.update(food.copy(id = id))
            }
        }
    }

    private suspend fun storageOperation(operation: suspend () -> Boolean): SaveResult =
        try {
            if (operation()) SaveResult.SAVED else SaveResult.NOT_FOUND
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            SaveResult.STORAGE_ERROR
        }
}

// Collection restarts on return to the app; an open screen refreshes within one minute.
private fun currentDates(): Flow<LocalDate> = flow {
    while (true) {
        emit(LocalDate.now())
        delay(60_000)
    }
}.distinctUntilChanged()
