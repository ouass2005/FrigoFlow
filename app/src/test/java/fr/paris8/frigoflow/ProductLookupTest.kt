package fr.paris8.frigoflow

import fr.paris8.frigoflow.data.*
import fr.paris8.frigoflow.data.remote.parseProductResponse
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class ProductLookupTest {
    private val barcode = "3017620422003"
    private class MemoryCache : ProductCache {
        var product: ProductInfo? = null
        override suspend fun get(barcode: String) = product?.takeIf { it.barcode == barcode }
        override suspend fun put(product: ProductInfo) { this.product = product }
    }

    @Test fun rejectsInvalidCodeWithoutNetwork() = runBlocking {
        val repo = CachedProductLookupRepository(ProductApi { error("Must not call network") }, MemoryCache())
        listOf("", "../12345", "1234567", "abcdefgh", "12345678901").forEach {
            assertEquals(LookupResult.InvalidBarcode, repo.lookup(it))
        }
    }

    @Test fun cachesRecognizedProductForOfflineReuse() = runBlocking {
        val cache = MemoryCache()
        val product = ProductInfo(barcode, "Produit", "Marque", categoryTags = emptyList())
        val online = CachedProductLookupRepository(ProductApi { product }, cache)
        assertEquals(LookupResult.Found(product, false), online.lookup(barcode))
        val offline = CachedProductLookupRepository(ProductApi { error("No network") }, cache)
        assertEquals(LookupResult.Found(product, true), offline.lookup(barcode))
    }

    @Test fun distinguishesMissingProductAndNetworkFailure() = runBlocking {
        assertEquals(LookupResult.NotFound, CachedProductLookupRepository(ProductApi { null }, MemoryCache()).lookup(barcode))
        assertEquals(LookupResult.NetworkError, CachedProductLookupRepository(ProductApi { error("offline") }, MemoryCache()).lookup(barcode))
    }

    @Test fun parsesFrenchNameAndIgnoresUnknownFields() {
        val product = parseProductResponse(barcode, """{"status":1,"product":{"product_name_fr":" Lait ","product_name":"Milk","brands":"Marque","extra":42}}""")
        assertEquals(ProductInfo(barcode, "Lait", "Marque", categoryTags = emptyList()), product)
        assertNull(parseProductResponse(barcode, """{"status":0}"""))
        assertNull(parseProductResponse(barcode, """{"status":1,"product":{"product_name":" "}}"""))
    }

    @Test fun enrichesOldCacheOnceAndKeepsItIfOffline() = runBlocking {
        val cache = MemoryCache()
        val old = ProductInfo(barcode, "Nutella", "Ferrero")
        cache.product = old
        assertEquals(LookupResult.Found(old, true), CachedProductLookupRepository(ProductApi { error("Offline") }, cache).lookup(barcode))
        val enriched = old.copy(categoryTags = listOf("en:sweet-spreads"))
        var calls = 0
        val repo = CachedProductLookupRepository(ProductApi { calls++; enriched }, cache)
        assertEquals(LookupResult.Found(enriched, false), repo.lookup(barcode))
        assertEquals(LookupResult.Found(enriched, true), repo.lookup(barcode))
        assertEquals(1, calls)
    }

    @Test fun readsLegacyCacheAndCanonicalCategoryTags() {
        val legacy = kotlinx.serialization.json.Json.decodeFromString<ProductInfo>("""{"barcode":"3017620422003","name":"Nutella","brand":"Ferrero"}""")
        assertEquals("Nutella", legacy.name)
        assertNull(legacy.categoryTags)
        val parsed = parseProductResponse(barcode, """{"status":1,"product":{"product_name":"Nutella","categories_hierarchy":["en:spreads","en:sweet-spreads"],"categories_tags":["en:sweet-spreads","en:chocolate-spreads"]}}""")
        assertEquals(listOf("en:spreads", "en:sweet-spreads", "en:chocolate-spreads"), parsed?.categoryTags)
        assertEquals(FoodCategory.SWEET_GROCERY, suggestFoodCategory(parsed?.categoryTags))
    }
}
