package fr.paris8.frigoflow.ui.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.paris8.frigoflow.data.FoodRepository
import fr.paris8.frigoflow.data.recipes.*
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*

sealed interface RecipeState {
    data object Loading : RecipeState
    data object ReadError : RecipeState
    data class Ready(val suggestions: List<RecipeSuggestion>, val emptyFridge: Boolean) : RecipeState
}

class RecipeViewModel(foods: FoodRepository, recipes: RecipeRepository, dates: Flow<LocalDate> = recipeDates()) : ViewModel() {
    private val refresh = MutableStateFlow(0)
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val state = refresh.flatMapLatest {
        combine(foods.foods, flow { emit(recipes.load()) }, dates) { inventory, catalogue, today ->
            RecipeState.Ready(suggestRecipes(catalogue, inventory, today), inventory.isEmpty()) as RecipeState
        }.onStart { emit(RecipeState.Loading) }.catch { emit(RecipeState.ReadError) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(0), RecipeState.Loading)

    fun retry() { refresh.value++ }
}

private fun recipeDates(): Flow<LocalDate> = flow {
    while (true) { emit(LocalDate.now()); delay(60_000) }
}.distinctUntilChanged()
