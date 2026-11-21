package fr.paris8.frigoflow

import android.app.Application
import fr.paris8.frigoflow.data.FoodRepository
import fr.paris8.frigoflow.data.RoomFoodRepository
import fr.paris8.frigoflow.data.local.FrigoFlowDatabase
import fr.paris8.frigoflow.data.CachedProductLookupRepository
import fr.paris8.frigoflow.data.local.JsonProductCache
import fr.paris8.frigoflow.data.remote.OpenFoodFactsApi
import java.io.File

class FrigoFlowApplication : Application() {
    private val database by lazy { FrigoFlowDatabase.create(this) }
    val foodRepository: FoodRepository by lazy { RoomFoodRepository(database.foodDao()) }
    val productLookupRepository by lazy {
        CachedProductLookupRepository(OpenFoodFactsApi(), JsonProductCache(File(filesDir, "product-cache")))
    }
}
