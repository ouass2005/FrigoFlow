package fr.paris8.frigoflow.ui.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.paris8.frigoflow.data.FoodRepository
import fr.paris8.frigoflow.data.recipes.*
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface RecipeState {
    data object Loading : RecipeState

    data object ReadError : RecipeState

    data class Ready(
        val suggestions: List<RecipeSuggestion>,
        val emptyFridge: Boolean,
        val favorites: Set<String> = emptySet(),
    ) : RecipeState
}

data class CookingAction(
    val busy: Boolean = false,
    val saved: Boolean = false,
    val failed: Boolean = false,
)

class RecipeViewModel(
    foods: FoodRepository,
    recipes: RecipeRepository,
    dates: Flow<LocalDate> = recipeDates(),
    private val cooking: CookingRepository? = null,
) : ViewModel() {
    private val refresh = MutableStateFlow(0)
    private val mutableAction = MutableStateFlow(CookingAction())
    val action = mutableAction.asStateFlow()
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val state =
        refresh
            .flatMapLatest {
                combine(
                        foods.foods,
                        flow { emit(recipes.load()) },
                        dates,
                        cooking?.state ?: flowOf(CookingState()),
                    ) { inventory, catalogue, today, saved ->
                        RecipeState.Ready(
                            suggestRecipes(catalogue, inventory, today),
                            inventory.isEmpty(),
                            saved.favorites,
                        ) as RecipeState
                    }
                    .catch { emit(RecipeState.ReadError) }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecipeState.Loading)

    fun retry() {
        refresh.value++
    }

    fun favorite(id: String) =
        perform(false) {
            cooking?.update {
                it.copy(
                    favorites = if (id in it.favorites) it.favorites - id else it.favorites + id,
                )
            }
        }

    fun plan(plan: ShoppingPlan) =
        perform(true) {
            cooking?.update {
                it.copy(
                    plans =
                        it.plans.filterNot { existing -> existing.recipeId == plan.recipeId } +
                            plan,
                    checked = emptySet(),
                )
            }
        }

    private fun perform(saved: Boolean, operation: suspend () -> Unit) {
        if (mutableAction.value.busy) return
        mutableAction.value = CookingAction(busy = true)
        viewModelScope.launch {
            try {
                operation()
                mutableAction.value = CookingAction(saved = saved)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableAction.value = CookingAction(failed = true)
            }
        }
    }
}

internal fun recipeDates(): Flow<LocalDate> = flow {
    while (true) {
        emit(LocalDate.now())
        delay(60_000)
    }
}
    .distinctUntilChanged()
