package fr.paris8.frigoflow

import fr.paris8.frigoflow.data.*
import fr.paris8.frigoflow.data.recipes.*
import fr.paris8.frigoflow.ui.inventory.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.*
import org.junit.Test

class AppPolishTest {
    private val day = LocalDate.of(2026, 11, 22)
    private val milk = RecipeIngredient("milk", "Lait", "250 ml", listOf("lait"), 250.0, "ml")
    private fun recipe(id: String) = Recipe(id, id, 20, 2, listOf(milk), listOf("Préparer"), true)
    private class Foods : FoodRepository {
        override val foods = MutableStateFlow<List<Food>>(emptyList())
        override suspend fun add(food: Food) { foods.value += food }
        override suspend fun update(food: Food): Boolean { foods.value = foods.value.map { if (it.id == food.id) food else it }; return true }
        override suspend fun delete(id: String) = false
    }
    @Test fun basicEditPreservesBrandAssociationAndMeasuredStock() = runBlocking {
        val foods = Foods()
        val original = Food("id", "Lait", "Frais", 2, day, "milk", 0.5, "l", "Marque")
        foods.foods.value = listOf(original)
        assertEquals(SaveResult.SAVED, InventoryViewModel(foods).update("id", "Lait entier", "Frais", "3", day.plusDays(1).toString()))
        assertEquals(original.copy(name = "Lait entier", quantity = 3, expiry = day.plusDays(1)), foods.foods.value.single())
    }
    @Test fun brandIsTrimmedOptionalAndBounded() = runBlocking {
        val foods = Foods(); val vm = InventoryViewModel(foods)
        val draft = FoodDraft(null, "Lait", "Frais", "1", day.toString(), null, "", "g", " Marque test ")
        assertEquals(SaveResult.SAVED, vm.saveDetailed(draft))
        assertEquals("Marque test", foods.foods.value.single().brand)
        assertEquals(SaveResult.INVALID, vm.saveDetailed(draft.copy(brand = "x".repeat(201))))
        assertEquals(1, foods.foods.value.size)
    }
    @Test fun datesStayFrenchWithAnEnglishDeviceLocale() {
        val previous = Locale.getDefault()
        try { Locale.setDefault(Locale.US); assertEquals("30 nov. 2026", formatFoodDate(LocalDate.of(2026, 11, 30))) }
        finally { Locale.setDefault(previous) }
    }
    @Test fun sufficientFilterRequiresCompatibleKnownQuantities() {
        val foods = listOf(Food(name = "lait", category = "Frais", quantity = 1, expiry = day.plusDays(1), stockAmount = 100.0, stockUnit = "ml"))
        val suggestion = suggestRecipes(listOf(recipe("milk")), foods, day)
        assertTrue(filterRecipes(suggestion, RecipeFilters(sufficientOnly = true), emptySet()).isEmpty())
        val known = suggestRecipes(listOf(recipe("milk")), listOf(foods.single().copy(stockAmount = 0.5, stockUnit = "l")), day)
        assertEquals(1, filterRecipes(known, RecipeFilters(sufficientOnly = true), emptySet()).size)
        val unknown = suggestRecipes(listOf(recipe("milk")), listOf(foods.single().copy(stockAmount = null, stockUnit = null)), day)
        assertTrue(filterRecipes(unknown, RecipeFilters(sufficientOnly = true), emptySet()).isEmpty())
    }
    @Test fun urgentSearchAndFavoriteFiltersCombineWithoutChangingRanking() {
        val recipes = listOf(recipe("a"), recipe("b"))
        val foods = listOf(Food(name = "lait", category = "Frais", quantity = 1, expiry = day.plusDays(1)))
        val suggestions = suggestRecipes(recipes, foods, day)
        assertEquals(listOf("b"), filterRecipes(suggestions, RecipeFilters(query = "lait", urgentOnly = true, favoritesOnly = true), setOf("b")).map { it.recipe.id })
        assertTrue(filterRecipes(suggestRecipes(recipes, listOf(foods.single().copy(expiry = day.plusDays(3))), day), RecipeFilters(urgentOnly = true), emptySet()).isEmpty())
    }
    @Test fun sharingOmitsCheckedItemsAndPreservesUncertainStockLabel() {
        val needs = listOf(ShoppingNeed("milk", "Lait", 400.0, "ml", true), ShoppingNeed("flour", "Farine", 250.0, "g", false))
        val text = shoppingShareText(needs, setOf("flour"), "Courses", "stock à vérifier")
        assertTrue(text.contains("Lait : 400 ml (stock à vérifier)")); assertFalse(text.contains("Farine"))
        assertEquals("Courses", shoppingShareText(needs, setOf("flour", "milk"), "Courses", "à vérifier"))
    }
}
