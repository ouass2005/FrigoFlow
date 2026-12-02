package fr.paris8.frigoflow.data.recipes

import android.content.Context
import fr.paris8.frigoflow.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

interface RecipeRepository {
    suspend fun load(): List<Recipe>
}

class LocalRecipeRepository(context: Context) : RecipeRepository {
    private val resources = context.applicationContext.resources

    override suspend fun load(): List<Recipe> =
        withContext(Dispatchers.IO) {
            val json =
                resources.openRawResource(R.raw.recipes).bufferedReader(Charsets.UTF_8).use {
                    JSONObject(it.readText())
                }
            val definitions = json.getJSONArray("ingredients")
            val ingredients =
                (0 until definitions.length()).associate { index ->
                    val item = definitions.getJSONObject(index)
                    val aliases = item.getJSONArray("aliases")
                    item.getString("id") to
                        RecipeIngredient(
                            item.getString("id"),
                            item.getString("label"),
                            "",
                            (0 until aliases.length()).map { aliases.getString(it) },
                        )
                }
            val items = json.getJSONArray("recipes")
            (0 until items.length())
                .map { index ->
                    val item = items.getJSONObject(index)
                    val needed = item.getJSONArray("ingredients")
                    val steps = item.getJSONArray("steps")
                    Recipe(
                            item.getString("id"),
                            item.getString("title"),
                            item.getInt("minutes"),
                            item.getInt("servings"),
                            (0 until needed.length()).map {
                                val entry = needed.getJSONObject(it)
                                val quantity = entry.getDouble("quantity")
                                val unit = entry.getString("unit")
                                val note = entry.optString("note", "")
                                require(quantity.isFinite() && quantity > 0)
                                ingredients
                                    .getValue(entry.getString("id"))
                                    .copy(
                                        amount = formatRecipeAmount(quantity, unit, note),
                                        quantity = quantity,
                                        unit = unit,
                                        note = note,
                                    )
                            },
                            (0 until steps.length()).map { steps.getString(it) },
                            item.getBoolean("vegetarian"),
                        )
                        .also { recipe ->
                            require(
                                recipe.id.isNotBlank() &&
                                    recipe.title.isNotBlank() &&
                                    recipe.minutes > 0 &&
                                    recipe.servings > 0,
                            )
                            require(recipe.ingredients.isNotEmpty() && recipe.steps.isNotEmpty())
                            require(
                                recipe.ingredients.distinctBy { it.id }.size ==
                                    recipe.ingredients.size,
                            )
                        }
                }
                .also { require(it.distinctBy { recipe -> recipe.id }.size == it.size) }
        }
}
