package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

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
  HERO_BOUTIQUE("hero_banner", "Colección Boutique Oro", GarmentCategory.CAMISA),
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
) {
  val lineTotal: Double get() = product.price * quantity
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
  "XS", "S", "M", "L", "XL", "XXL",
  "26", "28", "30", "32", "34", "36", "38", "40",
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
