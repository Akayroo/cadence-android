package com.cadence.app.data.nutrition

import com.cadence.app.core.model.FoodSource
import com.cadence.app.core.model.NutritionReferenceUnit
import com.cadence.app.domain.model.Food
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class OffResponse(
    val status: Int = 0,
    val product: OffProduct? = null,
)

@Serializable
private data class OffProduct(
    @SerialName("product_name")
    val productName: String? = null,
    @SerialName("product_name_fr")
    val productNameFr: String? = null,
    val brands: String? = null,
    val nutriments: OffNutriments? = null,
)

@Serializable
private data class OffNutriments(
    @SerialName("energy-kcal_100g")
    val energyKcal100g: Double? = null,
    @SerialName("proteins_100g")
    val proteins100g: Double? = null,
    @SerialName("carbohydrates_100g")
    val carbohydrates100g: Double? = null,
    @SerialName("fat_100g")
    val fat100g: Double? = null,
    @SerialName("fiber_100g")
    val fiber100g: Double? = null,
    @SerialName("sugars_100g")
    val sugars100g: Double? = null,
)

/**
 * Opt-in Open Food Facts lookup triggered strictly by explicit user action.
 */
@Singleton
class OpenFoodFactsClient @Inject constructor() {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun fetchByBarcode(barcode: String): Result<Food> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanCode = barcode.trim().filter { it.isDigit() }
            require(cleanCode.isNotEmpty()) { "Code-barres invalide." }

            val url = URL("https://world.openfoodfacts.org/api/v2/product/$cleanCode.json")
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("User-Agent", "Cadence-Android/1.0 (offline-first-tracker)")
            }
            try {
                val code = connection.responseCode
                if (code !in 200..299) {
                    error("HTTP $code lors de la requête Open Food Facts.")
                }
                val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                parseProductJson(cleanCode, body).getOrThrow()
            } finally {
                connection.disconnect()
            }
        }
    }

    internal fun parseProductJson(barcode: String, rawJson: String): Result<Food> = runCatching {
        val response = json.decodeFromString<OffResponse>(rawJson)
        if (response.status != 1 || response.product == null) {
            error("Produit introuvable sur Open Food Facts ($barcode).")
        }
        val product = response.product
        val name = (product.productNameFr?.takeIf { it.isNotBlank() }
            ?: product.productName?.takeIf { it.isNotBlank() }
            ?: "Produit $barcode")
        val nutriments = product.nutriments
        Food(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            brand = product.brands?.split(",")?.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() },
            barcode = barcode,
            source = FoodSource.OPEN_FOOD_FACTS,
            referenceAmount = 100.0,
            referenceUnit = NutritionReferenceUnit.GRAM,
            kcalPer100 = (nutriments?.energyKcal100g ?: 0.0).coerceAtLeast(0.0),
            proteinPer100 = (nutriments?.proteins100g ?: 0.0).coerceAtLeast(0.0),
            carbsPer100 = (nutriments?.carbohydrates100g ?: 0.0).coerceAtLeast(0.0),
            fatPer100 = (nutriments?.fat100g ?: 0.0).coerceAtLeast(0.0),
            fiberPer100 = nutriments?.fiber100g?.coerceAtLeast(0.0),
            sugarsPer100 = nutriments?.sugars100g?.coerceAtLeast(0.0),
            isVerifiedByUser = false,
            updatedAt = Instant.now(),
        )
    }
}
