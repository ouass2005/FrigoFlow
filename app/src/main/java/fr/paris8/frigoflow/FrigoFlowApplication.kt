package fr.paris8.frigoflow

import android.app.Application
import fr.paris8.frigoflow.data.CachedProductLookupRepository
import fr.paris8.frigoflow.data.FoodRepository
import fr.paris8.frigoflow.data.RoomFoodRepository
import fr.paris8.frigoflow.data.local.FrigoFlowDatabase
import fr.paris8.frigoflow.data.local.JsonProductCache
import fr.paris8.frigoflow.data.remote.OpenFoodFactsApi
import fr.paris8.frigoflow.notifications.*
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FrigoFlowApplication : Application() {
    val cookingRepository by lazy {
        fr.paris8.frigoflow.data.recipes.LocalCookingRepository(File(filesDir, "cooking.json"))
    }
    val recipeRepository by lazy { fr.paris8.frigoflow.data.recipes.LocalRecipeRepository(this) }
    private val database by lazy { FrigoFlowDatabase.create(this) }
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val reminderStore by lazy { PreferencesReminderStore(this) }
    private val reminderNotifier by lazy { AndroidReminderNotifier(this) }
    private val reminderScheduler by lazy { ReminderScheduler(this) }
    val foodRepository: FoodRepository by lazy {
        RoomFoodRepository(
            database.foodDao(),
            onChanged = {
                runCatching { reminderScheduler.checkSoon() }
                    .onFailure {
                        android.util.Log.w("FrigoFlow", "Reminder check could not be scheduled", it)
                    }
            },
        )
    }
    val reminderEngine by lazy { ReminderEngine(reminderStore, foodRepository, reminderNotifier) }
    val reminderController: ReminderController by lazy {
        DefaultReminderController(
            reminderStore,
            reminderEngine,
            reminderScheduler,
            reminderNotifier,
        )
    }
    val productLookupRepository by lazy {
        CachedProductLookupRepository(
            OpenFoodFactsApi(),
            JsonProductCache(File(filesDir, "product-cache")),
        )
    }

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            runCatching { reminderScheduler.reconcile(reminderStore.read().enabled) }
                .onFailure {
                    android.util.Log.w("FrigoFlow", "Reminder schedule could not be restored", it)
                }
        }
    }
}
