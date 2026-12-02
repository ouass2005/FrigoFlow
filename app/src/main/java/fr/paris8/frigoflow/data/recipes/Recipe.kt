package fr.paris8.frigoflow.data.recipes

import fr.paris8.frigoflow.data.Food
import java.text.Normalizer
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale

data class RecipeIngredient(
    val id: String,
    val label: String,
    val amount: String,
    val aliases: List<String>,
    val quantity: Double? = null,
    val unit: String = "",
    val note: String = "",
)

data class Recipe(
    val id: String,
    val title: String,
    val minutes: Int,
    val servings: Int,
    val ingredients: List<RecipeIngredient>,
    val steps: List<String>,
    val vegetarian: Boolean = false,
)

data class IngredientMatch(val ingredient: RecipeIngredient, val foods: List<Food>) {
    val available
        get() = foods.any { it.stockAmount == null || it.stockAmount > 0.0 }
}

data class RecipeSuggestion(
    val recipe: Recipe,
    val matches: List<IngredientMatch>,
    val urgentCount: Int,
    val urgentIngredientIds: Set<String> = emptySet(),
) {
    val availableCount
        get() = matches.count { it.available }

    val missingCount
        get() = matches.size - availableCount
}

fun scaledQuantity(ingredient: RecipeIngredient, baseServings: Int, servings: Int): Double {
    require(baseServings > 0 && servings in 1..12)
    val quantity = requireNotNull(ingredient.quantity)
    require(quantity.isFinite() && quantity > 0)
    return quantity * servings / baseServings
}

fun formatRecipeAmount(quantity: Double, unit: String, note: String = ""): String {
    require(quantity.isFinite() && quantity > 0)
    val number =
        NumberFormat.getNumberInstance(Locale.FRANCE)
            .apply {
                maximumFractionDigits = 4
                isGroupingUsed = false
            }
            .format(quantity)
    val label =
        when {
            unit == "tranches" && quantity == 1.0 -> "tranche"
            unit == "gousse" && quantity != 1.0 -> "gousses"
            else -> unit
        }
    return listOf(number, label, note).filter { it.isNotBlank() }.joinToString(" ")
}

fun parseRecipeQuantity(input: String): Double? =
    input.trim().replace(',', '.').toDoubleOrNull()?.takeIf {
        it.isFinite() && it in 0.01..100_000.0
    }

fun recipeAmount(ingredient: RecipeIngredient, baseServings: Int, servings: Int): String =
    if (ingredient.quantity == null) ingredient.amount
    else
        formatRecipeAmount(
            scaledQuantity(ingredient, baseServings, servings),
            ingredient.unit,
            ingredient.note,
        )

// Conservative name matching: categories alone never identify an ingredient.
fun ingredientName(name: String): String =
    Normalizer.normalize(name.lowercase(Locale.ROOT).replace("œ", "oe"), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .replace(Regex("[^a-z0-9]+"), " ")
        .trim()
        .replace(Regex("\\s+"), " ")

fun matchesIngredient(name: String, ingredient: RecipeIngredient): Boolean {
    val normalized = ingredientName(name)
    return ingredient.aliases.any { ingredientName(it) == normalized }
}

fun matchesIngredient(food: Food, ingredient: RecipeIngredient): Boolean =
    food.ingredientId?.let { it == ingredient.id } ?: matchesIngredient(food.name, ingredient)

fun suggestRecipes(
    recipes: List<Recipe>,
    foods: List<Food>,
    today: LocalDate,
): List<RecipeSuggestion> {
    val eligible = foods.filter { !it.expiry.isBefore(today) && it.quantity > 0 }
    return recipes
        .map { recipe ->
            val matches =
                recipe.ingredients.map { ingredient ->
                    IngredientMatch(
                        ingredient,
                        eligible
                            .filter { matchesIngredient(it, ingredient) }
                            .sortedBy { it.expiry },
                    )
                }
            val urgent =
                matches
                    .filter { match ->
                        match.foods.any {
                            (it.stockAmount == null || it.stockAmount > 0.0) &&
                                !it.expiry.isAfter(today.plusDays(2))
                        }
                    }
                    .map { it.ingredient.id }
                    .toSet()
            RecipeSuggestion(recipe, matches, urgent.size, urgent)
        }
        .sortedWith(
            compareByDescending<RecipeSuggestion> { it.urgentCount }
                .thenByDescending {
                    it.availableCount.toDouble() / it.matches.size.coerceAtLeast(1)
                }
                .thenBy { it.missingCount }
                .thenBy { it.recipe.title }
                .thenBy { it.recipe.id },
        )
}
