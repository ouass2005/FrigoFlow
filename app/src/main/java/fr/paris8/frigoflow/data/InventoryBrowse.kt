package fr.paris8.frigoflow.data

import fr.paris8.frigoflow.data.recipes.ingredientName
import java.time.LocalDate

fun browseFoods(
    foods: List<Food>,
    today: LocalDate,
    query: String,
    filter: String,
    category: String?,
    sort: String,
): List<Food> {
    val search = ingredientName(query)
    val shown = foods.filter {
        (search.isBlank() ||
            ingredientName("${it.name} ${it.category} ${it.brand.orEmpty()}").contains(search)) &&
            (category == null || it.category == category) &&
            when (filter) {
                "urgent" -> daysUntilExpiry(it.expiry, today) in 0L..2L
                "expired" -> it.expiry.isBefore(today)
                else -> true
            }
    }
    return when (sort) {
        "name" ->
            shown.sortedWith(
                compareBy<Food> { ingredientName(it.name) }.thenBy { it.expiry }.thenBy { it.id },
            )
        else ->
            shown.sortedWith(
                compareBy<Food> { it.expiry }.thenBy { ingredientName(it.name) }.thenBy { it.id },
            )
    }
}
