package fr.paris8.frigoflow.data

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable

@Serializable
data class ProductInfo(
    val barcode: String,
    val name: String,
    val brand: String = "",
    val categoryTags: List<String>? = null,
)

sealed interface LookupResult {
    data class Found(val product: ProductInfo, val cached: Boolean) : LookupResult

    data object NotFound : LookupResult

    data object NetworkError : LookupResult

    data object InvalidBarcode : LookupResult
}

fun validProductBarcode(value: String): Boolean =
    value.length in listOf(8, 12, 13, 14) && value.all { it in '0'..'9' }

fun interface ProductApi {
    suspend fun find(barcode: String): ProductInfo?
}

interface ProductCache {
    suspend fun get(barcode: String): ProductInfo?

    suspend fun put(product: ProductInfo)
}

interface ProductLookupRepository {
    suspend fun lookup(barcode: String): LookupResult
}

class CachedProductLookupRepository(private val api: ProductApi, private val cache: ProductCache) :
    ProductLookupRepository {
    override suspend fun lookup(barcode: String): LookupResult {
        if (!validProductBarcode(barcode)) return LookupResult.InvalidBarcode
        val local =
            try {
                cache.get(barcode)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
        val usableLocal = local?.takeIf { it.barcode == barcode && it.name.isNotBlank() }
        if (usableLocal?.categoryTags != null) return LookupResult.Found(usableLocal, cached = true)
        return try {
            val product =
                api.find(barcode)
                    ?: return usableLocal?.let { LookupResult.Found(it, cached = true) }
                        ?: LookupResult.NotFound
            try {
                cache.put(product)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                /* A full disk must not hide a successful lookup. */
            }
            LookupResult.Found(product, cached = false)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            usableLocal?.let { LookupResult.Found(it, cached = true) } ?: LookupResult.NetworkError
        }
    }
}
