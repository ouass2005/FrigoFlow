package fr.paris8.frigoflow

import fr.paris8.frigoflow.data.Food
import fr.paris8.frigoflow.data.FoodRepository
import fr.paris8.frigoflow.ui.inventory.InventoryState
import fr.paris8.frigoflow.ui.inventory.InventoryViewModel
import fr.paris8.frigoflow.ui.inventory.SaveResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class InventoryViewModelTest {
    private val sharingScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

    @After
    fun closeScope() {
        sharingScope.cancel()
    }

    @Test
    fun refreshesDateWithoutChangingRepository() = runBlocking {
        val today = java.time.LocalDate.of(2026, 11, 21)
        val dates = MutableStateFlow(today)
        val vm = InventoryViewModel(FakeRepository(), dates, sharingScope = sharingScope)
        val firstReady = CompletableDeferred<Unit>()
        val collected = async {
            vm.state
                .filterIsInstance<InventoryState.Ready>()
                .onEach { firstReady.complete(Unit) }
                .take(2)
                .toList()
        }
        val states =
            withTimeout(5_000) {
                firstReady.await()
                dates.value = today.plusDays(1)
                collected.await()
            }
        assertEquals(listOf(today, today.plusDays(1)), states.map { it.today })
    }

    private class FakeRepository : FoodRepository {
        override val foods = MutableStateFlow<List<Food>>(emptyList())

        override suspend fun add(food: Food) {
            foods.value += food
        }

        override suspend fun update(food: Food): Boolean {
            if (foods.value.none { it.id == food.id }) return false
            foods.value = foods.value.map { if (it.id == food.id) food else it }
            return true
        }

        override suspend fun delete(id: String): Boolean {
            val exists = foods.value.any { it.id == id }
            foods.value = foods.value.filterNot { it.id == id }
            return exists
        }
    }

    @Test
    fun rejectsInvalidFieldsWithoutAddingFood() = runBlocking {
        val repo = FakeRepository()
        val vm = InventoryViewModel(repo)
        assertEquals(SaveResult.INVALID, vm.add(" ", "Frais", "1", "2026-12-01"))
        assertEquals(SaveResult.INVALID, vm.add("Lait", "", "1", "2026-12-01"))
        assertEquals(SaveResult.INVALID, vm.add("Lait", "Frais", "0", "2026-12-01"))
        assertEquals(SaveResult.INVALID, vm.add("Lait", "Frais", "1000", "2026-12-01"))
        assertEquals(SaveResult.INVALID, vm.add("Lait", "Frais", "abc", "2026-12-01"))
        assertEquals(SaveResult.INVALID, vm.add("Lait", "Frais", "1", "2026-02-30"))
        assertTrue(repo.foods.value.isEmpty())
    }

    @Test
    fun trimsFieldsBeforeSaving() = runBlocking {
        val repo = FakeRepository()
        val vm = InventoryViewModel(repo)
        assertEquals(SaveResult.SAVED, vm.add(" Lait ", " Frais ", "2", "2026-12-01"))
        assertEquals("Lait", repo.foods.value.single().name)
        assertEquals("Frais", repo.foods.value.single().category)
        assertEquals(2, repo.foods.value.single().quantity)
    }

    @Test
    fun reportsStorageErrors() = runBlocking {
        val repo =
            object : FoodRepository {
                override val foods: Flow<List<Food>> = flow { error("read failed") }

                override suspend fun add(food: Food) {
                    error("write failed")
                }

                override suspend fun update(food: Food): Boolean = error("update failed")

                override suspend fun delete(id: String): Boolean = error("delete failed")
            }
        val vm = InventoryViewModel(repo, sharingScope = sharingScope)
        assertEquals(SaveResult.STORAGE_ERROR, vm.add("Lait", "Frais", "1", "2026-12-01"))
        assertEquals(SaveResult.STORAGE_ERROR, vm.update("id", "Lait", "Frais", "2", "2026-12-01"))
        assertEquals(SaveResult.STORAGE_ERROR, vm.delete("id"))
        assertEquals(InventoryState.ReadError, vm.state.first { it != InventoryState.Loading })
    }

    @Test
    fun returningAfterCollectionStopsKeepsInventoryInsteadOfLoading() = runBlocking {
        val stopped = CompletableDeferred<Unit>()
        val reload = CompletableDeferred<Unit>()
        var reads = 0
        val food =
            Food(
                name = "Lait",
                category = "Frais",
                quantity = 1,
                expiry = java.time.LocalDate.of(2026, 12, 8),
            )
        val repo =
            object : FoodRepository {
                override val foods = flow {
                    reads++
                    if (reads > 1) reload.await()
                    emit(listOf(food))
                    try {
                        awaitCancellation()
                    } finally {
                        stopped.complete(Unit)
                    }
                }

                override suspend fun add(food: Food) = error("read-only")

                override suspend fun update(food: Food): Boolean = error("read-only")

                override suspend fun delete(id: String): Boolean = error("read-only")
            }
        val vm = InventoryViewModel(repo, sharingScope = sharingScope)
        val ready = withTimeout(5_000) { vm.state.filterIsInstance<InventoryState.Ready>().first() }
        withTimeout(7_000) { stopped.await() }
        assertEquals(ready, vm.state.first())
        assertEquals(listOf(food), (vm.state.value as InventoryState.Ready).foods)
    }

    @Test
    fun retriesFailedInventoryRead() = runBlocking {
        val repo =
            object : FoodRepository {
                var fail = true
                override val foods = flow {
                    if (fail) error("unavailable")
                    emit(emptyList<Food>())
                }

                override suspend fun add(food: Food) = error("read-only")

                override suspend fun update(food: Food): Boolean = error("read-only")

                override suspend fun delete(id: String): Boolean = error("read-only")
            }
        val vm = InventoryViewModel(repo, sharingScope = sharingScope)
        withTimeout(5_000) { vm.state.first { it == InventoryState.ReadError } }
        repo.fail = false
        vm.retry()
        val ready = withTimeout(5_000) { vm.state.filterIsInstance<InventoryState.Ready>().first() }
        assertTrue(ready.foods.isEmpty())
    }

    @Test
    fun updateKeepsIdAndRejectsInvalidValues() = runBlocking {
        val repo = FakeRepository()
        val vm = InventoryViewModel(repo)
        vm.add("Lait", "Frais", "1", "2026-12-01")
        val id = repo.foods.value.single().id
        assertEquals(SaveResult.INVALID, vm.update(id, "Lait", "Frais", "0", "2026-12-03"))
        assertEquals(1, repo.foods.value.single().quantity)
        assertEquals(SaveResult.SAVED, vm.update(id, " Lait entier ", " Frais ", "3", "2026-12-03"))
        assertEquals(id, repo.foods.value.single().id)
        assertEquals("Lait entier", repo.foods.value.single().name)
        assertEquals(3, repo.foods.value.single().quantity)
        assertEquals(java.time.LocalDate.of(2026, 12, 3), repo.foods.value.single().expiry)
    }

    @Test
    fun missingIdsNeverInsertAndDeleteOnlyTargetsOneProduct() = runBlocking {
        val repo = FakeRepository()
        val vm = InventoryViewModel(repo)
        assertEquals(SaveResult.NOT_FOUND, vm.update("missing", "Lait", "Frais", "1", "2026-12-01"))
        assertTrue(repo.foods.value.isEmpty())
        vm.add("Lait", "Frais", "1", "2026-12-01")
        vm.add("Salade", "Legumes", "1", "2026-12-01")
        val firstId = repo.foods.value.first().id
        assertEquals(SaveResult.SAVED, vm.delete(firstId))
        assertEquals(listOf("Salade"), repo.foods.value.map { it.name })
        assertEquals(SaveResult.NOT_FOUND, vm.delete(firstId))
        assertEquals(SaveResult.INVALID, vm.delete(""))
    }
}
