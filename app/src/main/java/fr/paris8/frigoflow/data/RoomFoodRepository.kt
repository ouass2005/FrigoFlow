package fr.paris8.frigoflow.data

import fr.paris8.frigoflow.data.local.FoodDao
import fr.paris8.frigoflow.data.local.FoodEntity
import java.time.LocalDate
import kotlinx.coroutines.flow.map

class RoomFoodRepository(private val dao: FoodDao, private val onChanged: () -> Unit = {}) :
    FoodRepository {
    override val foods =
        dao.observeAll().map { rows ->
            rows.map { row ->
                Food(
                    row.id,
                    row.name,
                    row.category,
                    row.quantity,
                    LocalDate.ofEpochDay(row.expiryEpochDay),
                    row.ingredientId,
                    row.stockAmount,
                    row.stockUnit,
                    row.brand,
                )
            }
        }

    override suspend fun add(food: Food) {
        dao.insert(food.entity())
        onChanged()
    }

    override suspend fun importBackup(foods: List<Food>): Int {
        FoodBackupCodec.validate(foods)
        val count = dao.insertBackup(foods.map { it.entity() }).count { it != -1L }
        if (count > 0) onChanged()
        return count
    }

    override suspend fun update(food: Food): Boolean {
        val changed = dao.update(food.entity()) == 1
        if (changed) onChanged()
        return changed
    }

    override suspend fun delete(id: String): Boolean {
        val changed = dao.deleteById(id) == 1
        if (changed) onChanged()
        return changed
    }
}

private fun Food.entity() =
    FoodEntity(
        id,
        name,
        category,
        quantity,
        expiry.toEpochDay(),
        ingredientId,
        stockAmount,
        stockUnit,
        brand,
    )
