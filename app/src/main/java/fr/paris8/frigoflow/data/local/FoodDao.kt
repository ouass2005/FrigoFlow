package fr.paris8.frigoflow.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodDao {
    @Query("SELECT * FROM foods ORDER BY expiryEpochDay ASC, name ASC, id ASC")
    fun observeAll(): Flow<List<FoodEntity>>

    @Insert suspend fun insert(food: FoodEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBackup(foods: List<FoodEntity>): List<Long>

    @Update suspend fun update(food: FoodEntity): Int

    @Query("DELETE FROM foods WHERE id = :id") suspend fun deleteById(id: String): Int
}
