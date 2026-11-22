package fr.paris8.frigoflow

import fr.paris8.frigoflow.data.*
import fr.paris8.frigoflow.ui.inventory.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class MeasuredFoodValidationTest {
    private class Foods : FoodRepository {
        override val foods = MutableStateFlow<List<Food>>(emptyList())
        override suspend fun add(food: Food) { foods.value += food }
        override suspend fun update(food: Food): Boolean { foods.value = foods.value.map { if (it.id == food.id) food else it }; return true }
        override suspend fun delete(id: String) = false
    }
    private fun draft(amount: String, unit: String = "ml") = FoodDraft(null, "Marque", "Produits laitiers", "2", "2026-12-01", "milk", amount, unit)

    @Test fun keepsPackagingCountSeparateAndAllowsUnknownOrZeroStock() = runBlocking {
        val foods = Foods(); val vm = InventoryViewModel(foods)
        assertEquals(SaveResult.SAVED, vm.saveDetailed(draft("0,5", "l")))
        val saved = foods.foods.value.single()
        assertEquals(2, saved.quantity); assertEquals(0.5, saved.stockAmount!!, 0.0); assertEquals("milk", saved.ingredientId)
        assertEquals(SaveResult.SAVED, vm.saveDetailed(draft("0").copy(id = saved.id)))
        assertEquals(0.0, foods.foods.value.single().stockAmount!!, 0.0)
        assertEquals(SaveResult.SAVED, vm.saveDetailed(draft("").copy(id = saved.id)))
        assertNull(foods.foods.value.single().stockAmount); assertNull(foods.foods.value.single().stockUnit)
        assertEquals(saved.id, foods.foods.value.single().id)
    }
    @Test fun invalidMeasuredStockDoesNotWriteAnything() = runBlocking {
        val foods = Foods(); val vm = InventoryViewModel(foods)
        listOf("NaN", "Infinity", "-1", "1000001", "abc").forEach { assertEquals(SaveResult.INVALID, vm.saveDetailed(draft(it))) }
        assertEquals(SaveResult.INVALID, vm.saveDetailed(draft("100", "unit-inconnue")))
        assertTrue(foods.foods.value.isEmpty())
    }
}
