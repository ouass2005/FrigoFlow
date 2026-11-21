package fr.paris8.frigoflow

import fr.paris8.frigoflow.ui.inventory.InventoryViewModel
import org.junit.Assert.*
import org.junit.Test

class InventoryViewModelTest {
    @Test
    fun rejectsInvalidFieldsWithoutAddingFood() {
        val vm = InventoryViewModel()
        assertFalse(vm.add(" ", "Frais", "1", "2026-12-01"))
        assertFalse(vm.add("Lait", "", "1", "2026-12-01"))
        assertFalse(vm.add("Lait", "Frais", "0", "2026-12-01"))
        assertFalse(vm.add("Lait", "Frais", "1000", "2026-12-01"))
        assertFalse(vm.add("Lait", "Frais", "abc", "2026-12-01"))
        assertFalse(vm.add("Lait", "Frais", "1", "2026-02-30"))
        assertTrue(vm.foods.value.isEmpty())
    }

    @Test
    fun trimsFieldsAndOrdersByExpiry() {
        val vm = InventoryViewModel()
        assertTrue(vm.add(" Lait ", " Frais ", "2", "2026-12-01"))
        assertTrue(vm.add("Salade", "Legumes", "1", "2026-11-22"))
        assertEquals(listOf("Salade", "Lait"), vm.foods.value.map { it.name })
        assertEquals("Frais", vm.foods.value.last().category)
        assertEquals(2, vm.foods.value.last().quantity)
    }
}
