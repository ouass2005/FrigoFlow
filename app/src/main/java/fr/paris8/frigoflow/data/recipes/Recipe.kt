package fr.paris8.frigoflow.data.recipes

import fr.paris8.frigoflow.data.Food
import java.text.Normalizer
import java.time.LocalDate
import java.util.Locale

data class RecipeIngredient(val id: String, val label: String, val amount: String, val aliases: List<String>)
data class Recipe(val id: String, val title: String, val minutes: Int, val servings: Int, val ingredients: List<RecipeIngredient>, val steps: List<String>)
data class IngredientMatch(val ingredient: RecipeIngredient, val foods: List<Food>) {
    val available get() = foods.isNotEmpty()
}
data class RecipeSuggestion(val recipe: Recipe, val matches: List<IngredientMatch>, val urgentCount: Int) {
    val availableCount get() = matches.count { it.available }
    val missingCount get() = matches.size - availableCount
}

// Conservative name matching: categories alone never identify an ingredient.
fun ingredientName(name: String): String = Normalizer.normalize(name.lowercase(Locale.ROOT).replace("œ", "oe"), Normalizer.Form.NFD)
    .replace(Regex("\\p{M}+"), "").replace(Regex("[^a-z0-9]+"), " ").trim().replace(Regex("\\s+"), " ")

fun matchesIngredient(name: String, ingredient: RecipeIngredient): Boolean {
    val normalized = ingredientName(name)
    return ingredient.aliases.any { ingredientName(it) == normalized }
}

fun suggestRecipes(recipes: List<Recipe>, foods: List<Food>, today: LocalDate): List<RecipeSuggestion> {
    val eligible = foods.filter { !it.expiry.isBefore(today) && it.quantity > 0 }
    return recipes.map { recipe ->
        val matches = recipe.ingredients.map { ingredient ->
            IngredientMatch(ingredient, eligible.filter { matchesIngredient(it.name, ingredient) }.sortedBy { it.expiry })
        }
        val urgent = matches.count { match -> match.foods.any { !it.expiry.isAfter(today.plusDays(2)) } }
        RecipeSuggestion(recipe, matches, urgent)
    }.sortedWith(compareByDescending<RecipeSuggestion> { it.urgentCount }
        .thenByDescending { it.availableCount.toDouble() / it.matches.size.coerceAtLeast(1) }
        .thenBy { it.missingCount }.thenBy { it.recipe.title }.thenBy { it.recipe.id })
}
