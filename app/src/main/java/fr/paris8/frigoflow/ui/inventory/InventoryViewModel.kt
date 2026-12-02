package fr.paris8.frigoflow.ui.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.paris8.frigoflow.data.Food
import fr.paris8.frigoflow.data.FoodRepository
import fr.paris8.frigoflow.data.recipes.*
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

sealed interface InventoryState {
    data object Loading : InventoryState

    data class Ready(val foods: List<Food>, val today: LocalDate = LocalDate.now()) : InventoryState

    data object ReadError : InventoryState
}

enum class SaveResult {
    SAVED,
    INVALID,
    STORAGE_ERROR,
    NOT_FOUND,
}

data class FoodDraft(
    val id: String?,
    val name: String,
    val category: String,
    val quantity: String,
    val expiry: String,
    val ingredientId: String?,
    val stockAmount: String,
    val stockUnit: String,
    val brand: String = "",
)

data class IngredientOptions(
    val values: List<RecipeIngredient> = emptyList(),
    val failed: Boolean = false,
)

class InventoryViewModel(
    private val repository: FoodRepository,
    dates: Flow<LocalDate> = currentDates(),
    recipes: RecipeRepository? = null,
    private val sharingScope: CoroutineScope? = null,
) : ViewModel() {
    private val mutableLastAdded = kotlinx.coroutines.flow.MutableStateFlow<Food?>(null)
    val lastAdded = mutableLastAdded.asStateFlow()
    val ingredientOptions: kotlinx.coroutines.flow.StateFlow<IngredientOptions> =
        if (recipes == null) kotlinx.coroutines.flow.MutableStateFlow(IngredientOptions())
        else
            flow {
                    emit(
                        IngredientOptions(
                            recipes
                                ?.load()
                                .orEmpty()
                                .flatMap { it.ingredients }
                                .distinctBy { it.id }
                                .sortedBy { it.label },
                        ),
                    )
                }
                .catch { emit(IngredientOptions(failed = true)) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(0), IngredientOptions())

    suspend fun saveDetailed(draft: FoodDraft): SaveResult {
        val count = draft.quantity.toIntOrNull() ?: return SaveResult.INVALID
        val date =
            runCatching { LocalDate.parse(draft.expiry) }.getOrNull() ?: return SaveResult.INVALID
        val amount =
            if (draft.stockAmount.isBlank()) null
            else
                draft.stockAmount.trim().replace(',', '.').toDoubleOrNull()
                    ?: return SaveResult.INVALID
        if (
            draft.name.isBlank() ||
                draft.category.isBlank() ||
                draft.brand.trim().length > 200 ||
                count !in 1..999 ||
                amount != null &&
                    (!amount.isFinite() ||
                        amount !in 0.0..1_000_000.0 ||
                        draft.stockUnit !in stockUnits) ||
                draft.ingredientId?.matches(Regex("[a-zA-Z][a-zA-Z0-9-]{0,63}")) == false
        )
            return SaveResult.INVALID
        val food =
            Food(
                name = draft.name.trim(),
                category = draft.category.trim(),
                quantity = count,
                expiry = date,
                ingredientId = draft.ingredientId,
                stockAmount = amount,
                stockUnit = if (amount == null) null else draft.stockUnit,
                brand = draft.brand.trim().ifBlank { null },
            )
        return storageOperation {
            if (draft.id == null) {
                repository.add(food)
                mutableLastAdded.value = food
                true
            } else repository.update(food.copy(id = draft.id))
        }
    }

    private val refresh = MutableStateFlow(0)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val state: StateFlow<InventoryState> by lazy {
        refresh
            .flatMapLatest {
                combine<List<Food>, LocalDate, InventoryState>(repository.foods, dates) {
                        foods,
                        today ->
                        InventoryState.Ready(foods, today)
                    }
                    .catch { emit(InventoryState.ReadError) }
            }
            .stateIn(
                sharingScope ?: viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                InventoryState.Loading,
            )
    }

    fun retry() {
        refresh.value++
    }

    suspend fun add(name: String, category: String, quantity: String, expiry: String): SaveResult =
        save(null, name, category, quantity, expiry)

    suspend fun update(
        id: String,
        name: String,
        category: String,
        quantity: String,
        expiry: String,
    ): SaveResult =
        if (id.isBlank()) SaveResult.INVALID else save(id, name, category, quantity, expiry)

    suspend fun delete(id: String): SaveResult =
        if (id.isBlank()) SaveResult.INVALID else storageOperation { repository.delete(id) }

    suspend fun restore(food: Food): SaveResult = storageOperation {
        repository.add(food)
        true
    }

    private suspend fun save(
        id: String?,
        name: String,
        category: String,
        quantity: String,
        expiry: String,
    ): SaveResult {
        val count = quantity.toIntOrNull() ?: return SaveResult.INVALID
        val date = runCatching { LocalDate.parse(expiry) }.getOrNull() ?: return SaveResult.INVALID
        if (name.isBlank() || category.isBlank() || count !in 1..999) return SaveResult.INVALID
        val food =
            Food(name = name.trim(), category = category.trim(), quantity = count, expiry = date)
        return storageOperation {
            if (id == null) {
                repository.add(food)
                mutableLastAdded.value = food
                true
            } else {
                val previous = repository.foods.first().find { it.id == id }
                if (previous == null) false
                else
                    repository.update(
                        previous.copy(
                            name = food.name,
                            category = food.category,
                            quantity = food.quantity,
                            expiry = food.expiry,
                        ),
                    )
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
}
    .distinctUntilChanged()
