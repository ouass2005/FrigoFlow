package fr.paris8.frigoflow

import android.app.Application
import fr.paris8.frigoflow.data.FoodRepository
import fr.paris8.frigoflow.data.RoomFoodRepository
import fr.paris8.frigoflow.data.local.FrigoFlowDatabase

class FrigoFlowApplication : Application() {
    private val database by lazy { FrigoFlowDatabase.create(this) }
    val foodRepository: FoodRepository by lazy { RoomFoodRepository(database.foodDao()) }
}
