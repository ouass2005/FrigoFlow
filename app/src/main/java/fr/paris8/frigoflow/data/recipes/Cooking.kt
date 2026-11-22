package fr.paris8.frigoflow.data.recipes

import fr.paris8.frigoflow.data.Food
import java.time.LocalDate

data class Measured(val amount: Double, val unit: String)
val stockUnits = listOf("g", "kg", "ml", "l", "pièce", "tranche", "gousse", "c. à soupe")

fun canonical(amount: Double, unit: String): Measured {
    require(amount.isFinite() && amount >= 0)
    return when (unit) {
        "kg" -> Measured(amount * 1000, "g")
        "l" -> Measured(amount * 1000, "ml")
        "", "pièce", "pièces" -> Measured(amount, "pièce")
        "tranches", "tranche" -> Measured(amount, "tranche")
        "gousses", "gousse" -> Measured(amount, "gousse")
        else -> Measured(amount, unit)
    }
}

data class StockBalance(val required: Measured, val known: Double, val uncertain: Boolean) {
    val missing get() = (required.amount - known).coerceAtLeast(0.0)
    val sufficient get() = missing < 0.000001
    val canQuantifyMissing get() = !uncertain || sufficient
}

fun stockBalance(match: IngredientMatch, required: Double): StockBalance {
    val needed = canonical(required, match.ingredient.unit)
    var unknown = false
    var known = 0.0
    match.foods.forEach { food ->
        val amount = food.stockAmount
        val unit = food.stockUnit
        if (amount == null || unit == null) unknown = true
        else {
            val available = canonical(amount, unit)
            if (available.unit == needed.unit) known += available.amount
            else if (amount > 0) unknown = true
        }
    }
    return StockBalance(needed, known, unknown)
}

data class PlannedIngredient(val ingredientId: String, val quantity: Double, val unit: String)
data class ShoppingPlan(val recipeId: String, val title: String, val servings: Int, val items: List<PlannedIngredient>)
data class CookingState(val favorites: Set<String> = emptySet(), val plans: List<ShoppingPlan> = emptyList(), val checked: Set<String> = emptySet())
data class ShoppingNeed(val key: String, val label: String, val amount: Double, val unit: String, val verifyStock: Boolean)

fun makeShoppingPlan(recipe: Recipe, servings: Int, overrides: Map<String, Double>): ShoppingPlan {
    require(servings in 1..12)
    return ShoppingPlan(recipe.id, recipe.title, servings, recipe.ingredients.map {
        val value = overrides[it.id] ?: scaledQuantity(it, recipe.servings, servings)
        require(value.isFinite() && value > 0)
        PlannedIngredient(it.id, value, it.unit)
    })
}

fun shoppingNeeds(plans: List<ShoppingPlan>, recipes: List<Recipe>, foods: List<Food>, today: LocalDate): List<ShoppingNeed> {
    val definitions = recipes.flatMap { it.ingredients }.associateBy { it.id }
    val requirements = plans.flatMap { it.items }.groupBy { it.ingredientId to canonical(it.quantity, it.unit).unit }
    return requirements.mapNotNull { (key, items) ->
        val definition = definitions[key.first] ?: error("Unknown ingredient in shopping plan")
        val total = items.sumOf { canonical(it.quantity, it.unit).amount }
        val ingredient = definition.copy(unit = key.second)
        val match = IngredientMatch(ingredient, foods.filter { !it.expiry.isBefore(today) && it.quantity > 0 && matchesIngredient(it, ingredient) })
        val balance = stockBalance(match, total)
        if (balance.sufficient) null
        else ShoppingNeed("${key.first}|${key.second}|${balance.missing}|${balance.uncertain}", definition.label, balance.missing, key.second, balance.uncertain)
    }.sortedBy { it.label }
}
