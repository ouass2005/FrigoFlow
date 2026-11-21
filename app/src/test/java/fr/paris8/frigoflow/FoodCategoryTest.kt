package fr.paris8.frigoflow

import fr.paris8.frigoflow.data.FoodCategory
import fr.paris8.frigoflow.data.suggestFoodCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FoodCategoryTest {
    @Test fun mapsCommonFrenchShoppingFamilies() {
        val samples = mapOf("en:sweet-spreads" to FoodCategory.SWEET_GROCERY,
            "en:dairies" to FoodCategory.DAIRY, "en:vegetables" to FoodCategory.PRODUCE,
            "en:meats" to FoodCategory.MEAT, "en:fishes" to FoodCategory.SEAFOOD,
            "en:eggs" to FoodCategory.EGGS, "en:pastas" to FoodCategory.STAPLES,
            "en:condiments" to FoodCategory.SAVOURY_GROCERY, "en:beverages" to FoodCategory.DRINKS)
        samples.forEach { (tag, category) -> assertEquals(category, suggestFoodCategory(listOf(tag))) }
    }

    @Test fun specificFamiliesWinOverBroadAncestors() {
        assertEquals(FoodCategory.CHARCUTERIE, suggestFoodCategory(listOf("en:meats", "en:hams")))
        assertEquals(FoodCategory.READY_MEALS, suggestFoodCategory(listOf("en:vegetables", "en:soups")))
        assertEquals(FoodCategory.PLANT_ALTERNATIVES, suggestFoodCategory(listOf("en:beverages", "en:plant-based-milk-alternatives")))
        assertEquals(FoodCategory.FROZEN, suggestFoodCategory(listOf("en:vegetables", "en:frozen-foods")))
        assertEquals(FoodCategory.BAKERY, suggestFoodCategory(listOf("en:sweet-snacks", "en:viennoiseries")))
    }

    @Test fun missingOrUnknownTagsNeverInventCategory() {
        assertNull(suggestFoodCategory(null))
        assertNull(suggestFoodCategory(emptyList()))
        assertNull(suggestFoodCategory(listOf("en:unknown", "en:plant-based-foods-and-beverages")))
    }
}
