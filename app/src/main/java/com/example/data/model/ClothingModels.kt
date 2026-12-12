package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.Normalizer

enum class GarmentCategory(
  val code: String,
  val displayName: String,
  val singularName: String,
  val defaultSizes: List<String>,
) {
  CAMISA("CAMISA", "Camisas", "Camisa", listOf("S", "M", "L", "XL")),
  PANTALON("PANTALON", "Pantalones", "Pantalón", listOf("28", "30", "32", "34", "36"));

  companion object {
    fun fromCode(raw: String?): GarmentCategory =
      entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: CAMISA
  }
}

@Keep
@IgnoreExtraProperties
data class StoreCategory(
  @DocumentId val id: String = "",
  val code: String = "",
  val displayName: String = "",
  val singularName: String = "",
  val defaultSizes: List<String> = emptyList(),
  val sortOrder: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
)

val DEFAULT_STORE_CATEGORIES: List<StoreCategory> = listOf(
  StoreCategory(
    id = "cat_camisa",
    code = "CAMISA",
    displayName = "Camisas",
    singularName = "Camisa",
    defaultSizes = listOf("S", "M", "L", "XL"),
    sortOrder = 1L,
  ),
  StoreCategory(
    id = "cat_pantalon",
    code = "PANTALON",
    displayName = "Pantalones",
    singularName = "Pantalón",
    defaultSizes = listOf("28", "30", "32", "34", "36"),
    sortOrder = 2L,
  ),
)

fun normalizeCategoryCode(rawName: String): String {
  val normalized = Normalizer.normalize(rawName.trim(), Normalizer.Form.NFD)
    .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    .uppercase()
    .replace(Regex("[^A-Z0-9]+"), "_")
    .trim('_')
  return normalized.ifEmpty { "OTROS" }.take(40)
}

fun suggestDefaultSizesForCategory(name: String): List<String> {
  val lower = name.lowercase()
  return when {
    lower.contains("zapato") || lower.contains("calzado") || lower.contains("tenis") || lower.contains("bota") ->
      listOf("38", "39", "40", "41", "42", "43")
    lower.contains("gorra") || lower.contains("sombrero") || lower.contains("accesorio") || lower.contains("bolso") || lower.contains("reloj") || lower.contains("otro") ->
      listOf("Única")
    lower.contains("pantal") || lower.contains("jean") || lower.contains("short") ->
      listOf("28", "30", "32", "34", "36")
    else -> listOf("S", "M", "L", "XL")
  }
}

fun resolveCategoryLabel(
  rawCode: String,
  categories: List<StoreCategory> = DEFAULT_STORE_CATEGORIES,
  singular: Boolean = false,
): String {
  val match = categories.firstOrNull { it.code.equals(rawCode, ignoreCase = true) }
  if (match != null) {
    return if (singular && match.singularName.isNotBlank()) match.singularName else match.displayName
  }
  val legacy = GarmentCategory.entries.firstOrNull { it.code.equals(rawCode, ignoreCase = true) }
  if (legacy != null) {
    return if (singular) legacy.singularName else legacy.displayName
  }
  return rawCode
    .replace('_', ' ')
    .lowercase()
    .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    .ifBlank { "Producto" }
}

fun isCapCategory(
  categoryCode: String,
  categories: List<StoreCategory> = DEFAULT_STORE_CATEGORIES,
  productName: String = "",
): Boolean {
  val label = resolveCategoryLabel(categoryCode, categories, singular = false)
  val hay = "$categoryCode $label $productName".lowercase()
  return hay.contains("gorr") || hay.contains("cachucha") || hay.contains("visera")
}

val CAP_EMBROIDERY_OPTIONS = listOf(
  "1 bordado",
  "2 bordados",
  "3 bordados",
  "4 bordados",
  "5 bordados",
  "Sin bordado",
)

val DEFAULT_EMBROIDERY_PRICES: Map<String, Double> = linkedMapOf(
  "1 bordado" to 15.0,
  "2 bordados" to 18.0,
  "3 bordados" to 21.0,
  "4 bordados" to 24.0,
  "5 bordados" to 27.0,
  "Sin bordado" to 12.0,
)

fun resolveEffectiveUnitPrice(
  product: Product,
  isCap: Boolean,
  embroideryOption: String?,
  globalEmbroideryPrices: Map<String, Double> = DEFAULT_EMBROIDERY_PRICES,
): Double {
  if (!isCap || embroideryOption.isNullOrBlank()) return product.price
  val productSpecific = product.embroideryPrices[embroideryOption]
  if (productSpecific != null && productSpecific >= 0.0) return productSpecific
  val globalSpecific = globalEmbroideryPrices[embroideryOption]
  if (globalSpecific != null && globalSpecific >= 0.0) return globalSpecific
  return product.price
}

@Keep
@IgnoreExtraProperties
data class EmbroiderySettings(
  val prices: Map<String, Double> = emptyMap(),
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

const val BULK_DISCOUNT_MIN_QTY = 6
const val BULK_DISCOUNT_RATE = 0.10

data class PriceCalculation(
  val subtotalUsd: Double,
  val discountUsd: Double,
  val finalTotalUsd: Double,
  val hasBulkDiscount: Boolean,
)

fun calculateOrderPrice(unitPrice: Double, quantity: Int): PriceCalculation {
  val safeQty = quantity.coerceAtLeast(1)
  val subtotal = unitPrice * safeQty
  val hasDiscount = safeQty >= BULK_DISCOUNT_MIN_QTY
  val discount = if (hasDiscount) subtotal * BULK_DISCOUNT_RATE else 0.0
  val finalTotal = (subtotal - discount).coerceAtLeast(0.0)
  return PriceCalculation(
    subtotalUsd = subtotal,
    discountUsd = discount,
    finalTotalUsd = finalTotal,
    hasBulkDiscount = hasDiscount,
  )
}

enum class OrderStatus(val code: String, val displayName: String) {
  COMPLETADO("COMPLETADO", "Completado"),
  EN_CAMINO("EN_CAMINO", "En camino"),
  ENTREGADO("ENTREGADO", "Entregado"),
  CANCELADO("CANCELADO", "Cancelado");

  companion object {
    fun fromCode(raw: String?): OrderStatus =
      entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: COMPLETADO
  }
}

enum class StudioPhotoPreset(val key: String, val label: String, val categoryHint: GarmentCategory) {
  SHIRT_OBSIDIAN("shirt_obsidian", "Camisa Obsidian Negra", GarmentCategory.CAMISA),
  SHIRT_IVORY("shirt_ivory", "Camisa Lino Marfil", GarmentCategory.CAMISA),
  PANTS_CHARCOAL("pants_charcoal", "Pantalón Sastre Carbón", GarmentCategory.PANTALON),
  PANTS_SAND("pants_sand", "Pantalón Chino Arena", GarmentCategory.PANTALON),
  HERO_BOUTIQUE("hero_banner", "Colección Boutique", GarmentCategory.CAMISA),
}

@Keep
@IgnoreExtraProperties
data class Product(
  @DocumentId val id: String = "",
  val name: String = "",
  val description: String = "",
  val category: String = GarmentCategory.CAMISA.code,
  val catalogScope: String = "PUBLIC",
  val price: Double = 0.0,
  val available: Boolean = true,
  val imageKey: String = StudioPhotoPreset.SHIRT_OBSIDIAN.key,
  val sizeStock: Map<String, Long> = emptyMap(),
  val embroideryPrices: Map<String, Double> = emptyMap(),
  val totalSold: Long = 0L,
  val revenueGenerated: Double = 0.0,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Order(
  @DocumentId val id: String = "",
  val userId: String = "",
  val customerName: String = "",
  val customerEmail: String = "",
  val itemsSummary: String = "",
  val sizeTags: List<String> = emptyList(),
  val primaryCategory: String = GarmentCategory.CAMISA.code,
  val totalUnits: Long = 0L,
  val totalAmount: Double = 0.0,
  val shirtsCount: Long = 0L,
  val pantsCount: Long = 0L,
  val shirtsRevenue: Double = 0.0,
  val pantsRevenue: Double = 0.0,
  val status: String = OrderStatus.COMPLETADO.code,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class CartItem(
  val product: Product,
  val size: String,
  val quantity: Int,
  val embroideryOption: String? = null,
) {
  val lineTotal: Double get() = calculateOrderPrice(product.price, quantity).finalTotalUsd
}

data class SalesStats(
  val totalRevenue: Double = 0.0,
  val totalOrders: Int = 0,
  val totalUnitsSold: Long = 0L,
  val averageTicket: Double = 0.0,
  val shirtsSold: Long = 0L,
  val pantsSold: Long = 0L,
  val shirtsRevenue: Double = 0.0,
  val pantsRevenue: Double = 0.0,
  val totalInventoryUnits: Long = 0L,
  val outOfStockCount: Int = 0,
  val topSizes: List<Pair<String, Int>> = emptyList(),
  val recentOrders: List<Order> = emptyList(),
)

private val STANDARD_SIZE_ORDER = listOf(
  "ÚNICA", "UNICA", "XS", "S", "M", "L", "XL", "XXL",
  "26", "28", "30", "32", "34", "36", "38", "39", "40", "41", "42", "43", "44",
)

fun Product.categoryEnum(): GarmentCategory = GarmentCategory.fromCode(category)

fun Product.totalStock(): Long = sizeStock.values.sum().coerceAtLeast(0L)

fun Product.hasAnyAvailableStock(): Boolean = available && totalStock() > 0L

fun Product.sortedSizeEntries(): List<Map.Entry<String, Long>> =
  sizeStock.entries.sortedWith(
    compareBy<Map.Entry<String, Long>> { entry ->
      val idx = STANDARD_SIZE_ORDER.indexOf(entry.key.uppercase())
      if (idx >= 0) idx else Int.MAX_VALUE
    }.thenBy { it.key }
  )

fun Product.firstAvailableSize(): String? =
  sortedSizeEntries().firstOrNull { it.value > 0L }?.key
    ?: sortedSizeEntries().firstOrNull()?.key
