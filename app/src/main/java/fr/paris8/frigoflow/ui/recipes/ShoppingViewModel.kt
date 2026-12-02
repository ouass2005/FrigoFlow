package fr.paris8.frigoflow.ui.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.paris8.frigoflow.data.FoodRepository
import fr.paris8.frigoflow.data.recipes.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface ShoppingState {
    data object Loading : ShoppingState

    data object Failed : ShoppingState

    data class Ready(val saved: CookingState, val needs: List<ShoppingNeed>) : ShoppingState
}

class ShoppingViewModel(
    foods: FoodRepository,
    recipes: RecipeRepository,
    private val cooking: CookingRepository,
) : ViewModel() {
    private val refresh = MutableStateFlow(0)
    private val mutableAction = MutableStateFlow(CookingAction())
    val action = mutableAction.asStateFlow()
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val state =
        refresh
            .flatMapLatest {
                combine(foods.foods, flow { emit(recipes.load()) }, cooking.state, recipeDates()) {
                        inventory,
                        catalogue,
                        saved,
                        today ->
                        ShoppingState.Ready(
                            saved,
                            shoppingNeeds(saved.plans, catalogue, inventory, today),
                        ) as ShoppingState
                    }
                    .catch { emit(ShoppingState.Failed) }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ShoppingState.Loading)

    fun retry() {
        refresh.value++
    }

    fun check(key: String) = update {
        it.copy(checked = if (key in it.checked) it.checked - key else it.checked + key)
    }

    fun remove(id: String) = update {
        it.copy(plans = it.plans.filterNot { plan -> plan.recipeId == id }, checked = emptySet())
    }

    fun clear() = update { it.copy(plans = emptyList(), checked = emptySet()) }

    private fun update(transform: (CookingState) -> CookingState) {
        if (mutableAction.value.busy) return
        mutableAction.value = CookingAction(busy = true)
        viewModelScope.launch {
            try {
                cooking.update(transform)
                mutableAction.value = CookingAction()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableAction.value = CookingAction(failed = true)
            }
        }
    }
}
