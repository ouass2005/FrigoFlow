package fr.paris8.frigoflow

import fr.paris8.frigoflow.ui.inventory.InventoryViewModel
import fr.paris8.frigoflow.ui.inventory.InventoryState
import fr.paris8.frigoflow.ui.inventory.SaveResult
import fr.paris8.frigoflow.data.Food
import fr.paris8.frigoflow.data.FoodRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class InventoryViewModelTest {
    private class FakeRepository : FoodRepository {
        override val foods = MutableStateFlow<List<Food>>(emptyList())
        override suspend fun add(food: Food) { foods.value += food }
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
        val repo = object : FoodRepository {
            override val foods: Flow<List<Food>> = flow { error("read failed") }
            override suspend fun add(food: Food) { error("write failed") }
        }
        val vm = InventoryViewModel(repo)
        assertEquals(SaveResult.STORAGE_ERROR, vm.add("Lait", "Frais", "1", "2026-12-01"))
        assertEquals(InventoryState.ReadError, vm.state.first { it != InventoryState.Loading })
    }
}
