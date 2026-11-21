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
        val product = ProductInfo(barcode, "Produit", "Marque")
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
        assertEquals(ProductInfo(barcode, "Lait", "Marque"), product)
        assertNull(parseProductResponse(barcode, """{"status":0}"""))
        assertNull(parseProductResponse(barcode, """{"status":1,"product":{"product_name":" "}}"""))
    }
}
