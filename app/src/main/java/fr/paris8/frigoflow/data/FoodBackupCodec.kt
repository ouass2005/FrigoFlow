package fr.paris8.frigoflow.data

import fr.paris8.frigoflow.data.recipes.stockUnits
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject

/** Versioned inventory-only backup. Import never replaces an existing primary key. */
object FoodBackupCodec {
    const val MAX_BYTES = 2 * 1024 * 1024
    const val MAX_FOODS = 2000

    fun validate(foods: List<Food>) {
        require(foods.size <= MAX_FOODS && foods.map { it.id }.distinct().size == foods.size)
        foods.forEach { f ->
            require(f.id.isNotBlank() && f.id.length <= 128)
            require(
                f.name.isNotBlank() &&
                    f.name.length <= 5000 &&
                    f.category.isNotBlank() &&
                    f.category.length <= 5000,
            )
            require(
                f.quantity in 1..999 && f.expiry.year in 1..9999 && (f.brand?.length ?: 0) <= 200,
            )
            require(
                f.ingredientId == null ||
                    f.ingredientId.matches(Regex("[a-zA-Z][a-zA-Z0-9-]{0,63}")),
            )
            require(
                if (f.stockAmount == null) f.stockUnit == null
                else
                    f.stockAmount.isFinite() &&
                        f.stockAmount in 0.0..1_000_000.0 &&
                        f.stockUnit in stockUnits,
            )
        }
    }

    fun encode(foods: List<Food>): String {
        validate(foods)
        val rows = JSONArray()
        foods.forEach { f ->
            rows.put(
                JSONObject()
                    .put("id", f.id)
                    .put("name", f.name)
                    .put("category", f.category)
                    .put("quantity", f.quantity)
                    .put("expiry", f.expiry.toString())
                    .put("ingredientId", f.ingredientId ?: JSONObject.NULL)
                    .put("stockAmount", f.stockAmount ?: JSONObject.NULL)
                    .put("stockUnit", f.stockUnit ?: JSONObject.NULL)
                    .put("brand", f.brand ?: JSONObject.NULL),
            )
        }
        return JSONObject()
            .put("application", "FrigoFlow")
            .put("version", 1)
            .put("foods", rows)
            .toString(2)
            .also {
                require(it.toByteArray(Charsets.UTF_8).size <= MAX_BYTES)
            }
    }

    fun decode(text: String): List<Food> {
        require(text.toByteArray(Charsets.UTF_8).size <= MAX_BYTES)
        val root = JSONObject(text)
        require(root.getString("application") == "FrigoFlow" && root.get("version") == 1)
        val rows = root.getJSONArray("foods")
        require(rows.length() <= MAX_FOODS)
        fun JSONObject.nullableString(key: String): String? =
            if (isNull(key)) null else get(key) as String
        return (0 until rows.length())
            .map { index ->
                val row = rows.getJSONObject(index)
                val count = row.get("quantity") as Number
                require(count.toDouble() == count.toInt().toDouble())
                Food(
                    id = row.get("id") as String,
                    name = row.get("name") as String,
                    category = row.get("category") as String,
                    quantity = count.toInt(),
                    expiry = LocalDate.parse(row.get("expiry") as String),
                    ingredientId = row.nullableString("ingredientId"),
                    stockAmount =
                        if (row.isNull("stockAmount")) null
                        else (row.get("stockAmount") as Number).toDouble(),
                    stockUnit = row.nullableString("stockUnit"),
                    brand = row.nullableString("brand"),
                )
            }
            .also(::validate)
    }
}
