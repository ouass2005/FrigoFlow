package fr.paris8.frigoflow.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodDao {
    @Query("SELECT * FROM foods ORDER BY expiryEpochDay ASC, name ASC, id ASC")
    fun observeAll(): Flow<List<FoodEntity>>

    @Insert
    suspend fun insert(food: FoodEntity)
}
