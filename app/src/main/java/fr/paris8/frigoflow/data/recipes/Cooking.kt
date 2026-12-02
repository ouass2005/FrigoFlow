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
        "",
        "pièce",
        "pièces" -> Measured(amount, "pièce")
        "tranches",
        "tranche" -> Measured(amount, "tranche")
        "gousses",
        "gousse" -> Measured(amount, "gousse")
        else -> Measured(amount, unit)
    }
}

data class StockBalance(val required: Measured, val known: Double, val uncertain: Boolean) {
    val missing
        get() = (required.amount - known).coerceAtLeast(0.0)

    val sufficient
        get() = missing < 0.000001

    val canQuantifyMissing
        get() = !uncertain || sufficient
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

fun RecipeSuggestion.hasSufficientStock(): Boolean =
    matches.isNotEmpty() &&
        matches.all { match ->
            match.ingredient.quantity?.let { stockBalance(match, it).sufficient } == true
        }

data class RecipeFilters(
    val query: String = "",
    val quick: Boolean = false,
    val matched: Boolean = false,
    val vegetarian: Boolean = false,
    val favoritesOnly: Boolean = false,
    val urgentOnly: Boolean = false,
    val sufficientOnly: Boolean = false,
)

fun filterRecipes(
    suggestions: List<RecipeSuggestion>,
    filters: RecipeFilters,
    favorites: Set<String>,
): List<RecipeSuggestion> {
    val query = ingredientName(filters.query)
    return suggestions.filter { suggestion ->
        (!filters.quick || suggestion.recipe.minutes <= 30) &&
            (!filters.matched || suggestion.availableCount > 0) &&
            (!filters.vegetarian || suggestion.recipe.vegetarian) &&
            (!filters.favoritesOnly || suggestion.recipe.id in favorites) &&
            (!filters.urgentOnly || suggestion.urgentCount > 0) &&
            (!filters.sufficientOnly || suggestion.hasSufficientStock()) &&
            (query.isBlank() ||
                ingredientName(
                        suggestion.recipe.title +
                            " " +
                            suggestion.recipe.ingredients.joinToString(" ") { it.label },
                    )
                    .contains(query))
    }
}

data class PlannedIngredient(val ingredientId: String, val quantity: Double, val unit: String)

data class ShoppingPlan(
    val recipeId: String,
    val title: String,
    val servings: Int,
    val items: List<PlannedIngredient>,
)

data class CookingState(
    val favorites: Set<String> = emptySet(),
    val plans: List<ShoppingPlan> = emptyList(),
    val checked: Set<String> = emptySet(),
)

data class ShoppingNeed(
    val key: String,
    val label: String,
    val amount: Double,
    val unit: String,
    val verifyStock: Boolean,
)

fun shoppingShareText(
    needs: List<ShoppingNeed>,
    checked: Set<String>,
    title: String,
    verifyLabel: String,
): String =
    (listOf(title) +
            needs
                .filterNot { it.key in checked }
                .map { need ->
                    "• ${need.label} : ${formatRecipeAmount(need.amount, need.unit)}" +
                        if (need.verifyStock) " ($verifyLabel)" else ""
                })
        .joinToString("\n")

fun makeShoppingPlan(recipe: Recipe, servings: Int, overrides: Map<String, Double>): ShoppingPlan {
    require(servings in 1..12)
    return ShoppingPlan(
        recipe.id,
        recipe.title,
        servings,
        recipe.ingredients.map {
            val value = overrides[it.id] ?: scaledQuantity(it, recipe.servings, servings)
            require(value.isFinite() && value > 0)
            PlannedIngredient(it.id, value, it.unit)
        },
    )
}

fun shoppingNeeds(
    plans: List<ShoppingPlan>,
    recipes: List<Recipe>,
    foods: List<Food>,
    today: LocalDate,
): List<ShoppingNeed> {
    val definitions = recipes.flatMap { it.ingredients }.associateBy { it.id }
    val requirements =
        plans
            .flatMap { it.items }
            .groupBy { it.ingredientId to canonical(it.quantity, it.unit).unit }
    return requirements
        .mapNotNull { (key, items) ->
            val definition = definitions[key.first] ?: error("Unknown ingredient in shopping plan")
            val total = items.sumOf { canonical(it.quantity, it.unit).amount }
            val ingredient = definition.copy(unit = key.second)
            val match =
                IngredientMatch(
                    ingredient,
                    foods.filter {
                        !it.expiry.isBefore(today) &&
                            it.quantity > 0 &&
                            matchesIngredient(it, ingredient)
                    },
                )
            val balance = stockBalance(match, total)
            if (balance.sufficient) null
            else
                ShoppingNeed(
                    "${key.first}|${key.second}|${balance.missing}|${balance.uncertain}",
                    definition.label,
                    balance.missing,
                    key.second,
                    balance.uncertain,
                )
        }
        .sortedBy { it.label }
}
