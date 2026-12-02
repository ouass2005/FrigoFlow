package fr.paris8.frigoflow.data.recipes

import android.util.AtomicFile
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

interface CookingRepository {
    val state: Flow<CookingState>

    suspend fun update(transform: (CookingState) -> CookingState)
}

class LocalCookingRepository(file: File) : CookingRepository {
    private val atomic = AtomicFile(file)
    private val mutex = Mutex()
    private val current = MutableStateFlow(CookingState())
    private var loaded = false
    override val state = flow {
        withContext(Dispatchers.IO) { mutex.withLock { load() } }
        emitAll(current)
    }

    private fun load() {
        if (loaded) return
        if (atomic.baseFile.exists() || File(atomic.baseFile.path + ".bak").exists()) {
            val root =
                atomic.openRead().bufferedReader(Charsets.UTF_8).use { JSONObject(it.readText()) }
            require(root.getInt("version") == 1)
            fun strings(name: String): Set<String> =
                root.getJSONArray(name).let { array ->
                    (0 until array.length()).map { array.getString(it) }.toSet()
                }
            val array = root.getJSONArray("plans")
            val plans =
                (0 until array.length()).map { index ->
                    val plan = array.getJSONObject(index)
                    val items = plan.getJSONArray("items")
                    ShoppingPlan(
                        plan.getString("recipeId"),
                        plan.getString("title"),
                        plan.getInt("servings"),
                        (0 until items.length()).map {
                            val item = items.getJSONObject(it)
                            PlannedIngredient(
                                item.getString("ingredientId"),
                                item.getDouble("quantity"),
                                item.getString("unit"),
                            )
                        },
                    )
                }
            current.value =
                CookingState(strings("favorites"), plans, strings("checked")).also(::validate)
        }
        loaded = true
    }

    override suspend fun update(transform: (CookingState) -> CookingState) =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                load()
                val next = transform(current.value).also(::validate)
                val root =
                    JSONObject()
                        .put("version", 1)
                        .put("favorites", JSONArray(next.favorites.sorted()))
                        .put("checked", JSONArray(next.checked.sorted()))
                root.put(
                    "plans",
                    JSONArray().apply {
                        next.plans.forEach { plan ->
                            put(
                                JSONObject()
                                    .put("recipeId", plan.recipeId)
                                    .put("title", plan.title)
                                    .put("servings", plan.servings)
                                    .put(
                                        "items",
                                        JSONArray().apply {
                                            plan.items.forEach {
                                                put(
                                                    JSONObject()
                                                        .put("ingredientId", it.ingredientId)
                                                        .put("quantity", it.quantity)
                                                        .put("unit", it.unit),
                                                )
                                            }
                                        },
                                    ),
                            )
                        }
                    },
                )
                val output = atomic.startWrite()
                try {
                    output.write(root.toString().toByteArray(Charsets.UTF_8))
                    atomic.finishWrite(output)
                } catch (error: Exception) {
                    atomic.failWrite(output)
                    throw error
                }
                current.value = next
            }
        }

    private fun validate(state: CookingState) {
        require(state.plans.map { it.recipeId }.distinct().size == state.plans.size)
        state.plans.forEach { plan ->
            require(plan.recipeId.isNotBlank() && plan.servings in 1..12 && plan.items.isNotEmpty())
            require(plan.items.map { it.ingredientId }.distinct().size == plan.items.size)
            plan.items.forEach {
                require(it.ingredientId.isNotBlank() && it.quantity.isFinite() && it.quantity > 0)
            }
        }
    }
}
