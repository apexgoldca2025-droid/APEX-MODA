package com.example.data

import android.content.Context
import com.example.R
import com.example.data.model.CartItem
import com.example.data.model.DEFAULT_EMBROIDERY_PRICES
import com.example.data.model.DEFAULT_STORE_CATEGORIES
import com.example.data.model.GarmentCategory
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.Product
import com.example.data.model.StoreCategory
import com.example.data.model.StudioPhotoPreset
import com.example.data.model.calculateOrderPrice
import com.example.data.model.isCapCategory
import com.example.data.model.normalizeCategoryCode
import com.example.data.model.resolveEffectiveUnitPrice
import com.example.data.model.suggestDefaultSizesForCategory
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StoreRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("Debes iniciar sesión con Google antes de continuar.")
  }

  fun observeProducts(): Flow<List<Product>> = flow {
    val uid = requireUserId()
    val path = "products"
    emitAll(
      db.collection(path)
        .whereEqualTo("catalogScope", "PUBLIC")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            Product::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          ).sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeCategories(): Flow<List<StoreCategory>> = flow {
    val uid = requireUserId()
    val path = "categories"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snapshot ->
          val docs = snapshot.toObjects(
            StoreCategory::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          ).sortedWith(compareBy<StoreCategory> { it.sortOrder }.thenBy { it.displayName })
          docs.ifEmpty { DEFAULT_STORE_CATEGORIES }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          emit(DEFAULT_STORE_CATEGORIES)
        }
    )
  }

  fun observeEmbroideryPrices(): Flow<Map<String, Double>> = flow {
    val uid = requireUserId()
    val path = "settings/$EMBROIDERY_SETTINGS_DOC"
    emitAll(
      db.collection("settings").document(EMBROIDERY_SETTINGS_DOC)
        .snapshots()
        .map { snapshot ->
          val rawMap = snapshot.get("prices") as? Map<*, *>
          if (rawMap == null) {
            DEFAULT_EMBROIDERY_PRICES
          } else {
            val merged = DEFAULT_EMBROIDERY_PRICES.toMutableMap()
            rawMap.forEach { (k, v) ->
              val key = k as? String
              val value = (v as? Number)?.toDouble()
              if (!key.isNullOrBlank() && value != null && value >= 0.0) {
                merged[key] = value
              }
            }
            merged.toMap()
          }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          emit(DEFAULT_EMBROIDERY_PRICES)
        }
    )
  }

  suspend fun saveEmbroideryPrices(prices: Map<String, Double>): Result<Unit> {
    val path = "settings/$EMBROIDERY_SETTINGS_DOC"
    return try {
      requireUserId()
      val cleanPrices = prices
        .mapKeys { it.key.trim() }
        .filterKeys { it.isNotEmpty() }
        .mapValues { it.value.coerceIn(0.0, 100000.0) }
      require(cleanPrices.size in 1..10) { "Configura entre 1 y 10 opciones de bordado." }

      val categoriesSnap = db.collection("categories").get().await()
        .toObjects(StoreCategory::class.java)
      val productsSnap = db.collection("products").get().await()

      val ops = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()
      ops += { batch ->
        batch.set(
          db.collection("settings").document(EMBROIDERY_SETTINGS_DOC),
          mapOf(
            "prices" to cleanPrices,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
      }

      val baseCapPrice = cleanPrices["1 bordado"]
      productsSnap.documents.forEach { doc ->
        val prod = doc.toObject(Product::class.java) ?: return@forEach
        if (isCapCategory(prod.category, categoriesSnap, prod.name)) {
          ops += { batch ->
            batch.update(
              doc.reference,
              mapOf(
                "embroideryPrices" to cleanPrices,
                "price" to (baseCapPrice ?: prod.price),
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            )
          }
        }
      }

      ops.chunked(450).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { applyOp -> applyOp(batch) }
        batch.commit().await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun ensureDefaultCategories(): Result<Unit> {
    return try {
      requireUserId()
      val existing = db.collection("categories").limit(1).get().await()
      if (!existing.isEmpty) return Result.success(Unit)
      val batch = db.batch()
      DEFAULT_STORE_CATEGORIES.forEach { cat ->
        val ref = db.collection("categories").document(cat.id)
        batch.set(
          ref,
          mapOf(
            "code" to cat.code,
            "displayName" to cat.displayName,
            "singularName" to cat.singularName,
            "defaultSizes" to cat.defaultSizes,
            "sortOrder" to cat.sortOrder,
            "createdAt" to FieldValue.serverTimestamp(),
          )
        )
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "categories")
      Result.failure(e)
    }
  }

  suspend fun addCategory(displayName: String): Result<StoreCategory> {
    val cleanDisplay = displayName.trim()
    val code = normalizeCategoryCode(cleanDisplay)
    val docId = "cat_${code.lowercase()}".take(64)
    val path = "categories/$docId"
    return try {
      requireUserId()
      require(cleanDisplay.length in 1..40) { "El nombre de la pestaña debe tener entre 1 y 40 caracteres." }
      require(code.length in 1..40) { "Código de categoría inválido." }

      val defaultSizes = suggestDefaultSizesForCategory(cleanDisplay)
      val existingSnap = db.collection("categories").get().await()
      val nextOrder = (existingSnap.size() + 1).toLong()

      val payload = mapOf(
        "code" to code,
        "displayName" to cleanDisplay,
        "singularName" to cleanDisplay,
        "defaultSizes" to defaultSizes,
        "sortOrder" to nextOrder,
        "createdAt" to FieldValue.serverTimestamp(),
      )
      db.collection("categories").document(docId).set(payload).await()
      Result.success(
        StoreCategory(
          id = docId,
          code = code,
          displayName = cleanDisplay,
          singularName = cleanDisplay,
          defaultSizes = defaultSizes,
          sortOrder = nextOrder,
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteCategory(categoryId: String): Result<Unit> {
    val path = "categories/$categoryId"
    return try {
      requireUserId()
      require(categoryId.isNotBlank()) { "ID de pestaña inválido." }
      db.collection("categories").document(categoryId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  fun observeUserOrders(userId: String): Flow<List<Order>> = flow {
    val uid = requireUserId()
    check(uid == userId) { "La sesión activa no coincide con el usuario consultado." }
    val path = "orders"
    emitAll(
      db.collection(path)
        .whereEqualTo("userId", userId)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            Order::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          ).sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeAllOrders(): Flow<List<Order>> = flow {
    val uid = requireUserId()
    val path = "orders"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            Order::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          ).sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun checkAdminAccess(uid: String, email: String?): Boolean {
    if (email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) && auth.currentUser?.isEmailVerified == true) {
      return true
    }
    return try {
      val doc = db.collection("admins").document(uid).get().await()
      doc.exists()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, "admins/$uid")
      false
    }
  }

  suspend fun seedInitialCatalog(): Result<Unit> {
    return try {
      requireUserId()
      ensureDefaultCategories()
      val batch = db.batch()
      val initialGarments = listOf(
        mapOf(
          "name" to "Camisa Obsidian Sastrería",
          "description" to "Camisa de corte slim en algodón egipcio negro mate con puños franceses y botones en tono oro cepillado.",
          "category" to GarmentCategory.CAMISA.code,
          "catalogScope" to "PUBLIC",
          "price" to 89.0,
          "available" to true,
          "imageKey" to StudioPhotoPreset.SHIRT_OBSIDIAN.key,
          "sizeStock" to mapOf("S" to 5L, "M" to 9L, "L" to 7L, "XL" to 4L),
          "totalSold" to 0L,
          "revenueGenerated" to 0.0,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
        mapOf(
          "name" to "Camisa Lino Marfil Imperial",
          "description" to "Tejido fresco de lino y seda en tono marfil con cuello italiano y caída estructurada para uso casual o formal.",
          "category" to GarmentCategory.CAMISA.code,
          "catalogScope" to "PUBLIC",
          "price" to 78.0,
          "available" to true,
          "imageKey" to StudioPhotoPreset.SHIRT_IVORY.key,
          "sizeStock" to mapOf("S" to 6L, "M" to 10L, "L" to 6L, "XL" to 3L),
          "totalSold" to 0L,
          "revenueGenerated" to 0.0,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
        mapOf(
          "name" to "Pantalón Sastre Carbón",
          "description" to "Pantalón de vestir con pinzas frontales en lana fría gris carbón, tiro medio y ajuste impecable.",
          "category" to GarmentCategory.PANTALON.code,
          "catalogScope" to "PUBLIC",
          "price" to 115.0,
          "available" to true,
          "imageKey" to StudioPhotoPreset.PANTS_CHARCOAL.key,
          "sizeStock" to mapOf("28" to 4L, "30" to 7L, "32" to 8L, "34" to 5L, "36" to 3L),
          "totalSold" to 0L,
          "revenueGenerated" to 0.0,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
        mapOf(
          "name" to "Pantalón Chino Arena",
          "description" to "Chino entallado en gabardina elástica color arena cálido con botón dorado en pretina y acabados premium.",
          "category" to GarmentCategory.PANTALON.code,
          "catalogScope" to "PUBLIC",
          "price" to 96.0,
          "available" to true,
          "imageKey" to StudioPhotoPreset.PANTS_SAND.key,
          "sizeStock" to mapOf("28" to 5L, "30" to 8L, "32" to 6L, "34" to 4L, "36" to 2L),
          "totalSold" to 0L,
          "revenueGenerated" to 0.0,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )

      initialGarments.forEachIndexed { index, payload ->
        val ref = db.collection("products").document("apex_inicial_${index + 1}")
        batch.set(ref, payload)
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "products")
      Result.failure(e)
    }
  }

  suspend fun saveProduct(
    existingProductId: String?,
    name: String,
    description: String,
    categoryCode: String,
    price: Double,
    available: Boolean,
    imageKey: String,
    sizeStock: Map<String, Long>,
    embroideryPrices: Map<String, Double> = emptyMap(),
  ): Result<Unit> {
    val cleanName = name.trim()
    val cleanDesc = description.trim()
    val cleanCat = normalizeCategoryCode(categoryCode)
    val cleanImageKey = imageKey.trim().ifEmpty {
      if (cleanCat == GarmentCategory.PANTALON.code) StudioPhotoPreset.PANTS_CHARCOAL.key
      else StudioPhotoPreset.SHIRT_OBSIDIAN.key
    }
    val cleanSizes = sizeStock
      .mapKeys { it.key.trim().uppercase() }
      .filterKeys { it.isNotEmpty() }
      .mapValues { it.value.coerceAtLeast(0L) }
    val cleanEmbroidery = embroideryPrices
      .mapKeys { it.key.trim() }
      .filterKeys { it.isNotEmpty() }
      .mapValues { it.value.coerceIn(0.0, 100000.0) }

    val targetId = existingProductId?.takeIf { it.isNotBlank() }
    val docPath = if (targetId != null) "products/$targetId" else "products"

    return try {
      requireUserId()
      require(cleanName.length in 1..80) { "El nombre debe tener entre 1 y 80 caracteres." }
      require(cleanDesc.length <= 400) { "La descripción no puede superar 400 caracteres." }
      require(cleanCat.length in 1..40) { "La categoría es inválida." }
      require(price in 0.0..100000.0) { "El precio debe estar entre $0 y $100,000." }
      require(cleanSizes.size in 1..12) { "Debes configurar entre 1 y 12 tallas." }
      require(cleanEmbroidery.size <= 10) { "Máximo 10 opciones de bordado." }
      require(cleanImageKey.length in 1..200000) { "La referencia de imagen es inválida." }

      if (targetId == null) {
        val ref = db.collection("products").document()
        val payload = buildMap<String, Any> {
          put("name", cleanName)
          put("description", cleanDesc)
          put("category", cleanCat)
          put("catalogScope", "PUBLIC")
          put("price", price)
          put("available", available)
          put("imageKey", cleanImageKey)
          put("sizeStock", cleanSizes)
          if (cleanEmbroidery.isNotEmpty()) put("embroideryPrices", cleanEmbroidery)
          put("totalSold", 0L)
          put("revenueGenerated", 0.0)
          put("createdAt", FieldValue.serverTimestamp())
          put("updatedAt", FieldValue.serverTimestamp())
        }
        ref.set(payload).await()
      } else {
        val updates = buildMap<String, Any> {
          put("name", cleanName)
          put("description", cleanDesc)
          put("category", cleanCat)
          put("price", price)
          put("available", available)
          put("imageKey", cleanImageKey)
          put("sizeStock", cleanSizes)
          if (cleanEmbroidery.isNotEmpty()) put("embroideryPrices", cleanEmbroidery)
          put("updatedAt", FieldValue.serverTimestamp())
        }
        db.collection("products").document(targetId).update(updates).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(
        e,
        if (targetId == null) OperationType.CREATE else OperationType.UPDATE,
        docPath
      )
      Result.failure(e)
    }
  }

  suspend fun quickToggleAvailability(productId: String, available: Boolean): Result<Unit> {
    val path = "products/$productId"
    return try {
      requireUserId()
      require(productId.isNotBlank()) { "ID de prenda inválido." }
      db.collection("products").document(productId).update(
        mapOf(
          "available" to available,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun quickUpdatePrice(productId: String, newPrice: Double): Result<Unit> {
    val path = "products/$productId"
    return try {
      requireUserId()
      require(productId.isNotBlank()) { "ID de prenda inválido." }
      require(newPrice in 0.0..100000.0) { "El precio debe estar entre $0 y $100,000." }
      db.collection("products").document(productId).update(
        mapOf(
          "price" to newPrice,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteProduct(productId: String): Result<Unit> {
    val path = "products/$productId"
    return try {
      requireUserId()
      require(productId.isNotBlank()) { "ID de prenda inválido." }
      db.collection("products").document(productId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun updateOrderStatus(orderId: String, status: OrderStatus): Result<Unit> {
    val path = "orders/$orderId"
    return try {
      requireUserId()
      require(orderId.isNotBlank()) { "ID de pedido inválido." }
      db.collection("orders").document(orderId).update(
        mapOf(
          "status" to status.code,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteOrder(orderId: String): Result<Unit> {
    val path = "orders/$orderId"
    return try {
      requireUserId()
      require(orderId.isNotBlank()) { "ID de solicitud inválido." }
      db.collection("orders").document(orderId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun resetAllSalesData(): Result<Unit> {
    return try {
      requireUserId()
      val ordersSnap = db.collection("orders").get().await()
      val productsSnap = db.collection("products").get().await()

      val ops = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()
      ordersSnap.documents.forEach { doc ->
        ops += { batch -> batch.delete(doc.reference) }
      }
      productsSnap.documents.forEach { doc ->
        ops += { batch ->
          batch.update(
            doc.reference,
            mapOf(
              "totalSold" to 0L,
              "revenueGenerated" to 0.0,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
        }
      }

      ops.chunked(450).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { applyOp -> applyOp(batch) }
        batch.commit().await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "orders")
      Result.failure(e)
    }
  }

  suspend fun placeOrder(
    cartItems: List<CartItem>,
    customerName: String,
    customerEmail: String,
    globalEmbroideryPrices: Map<String, Double> = DEFAULT_EMBROIDERY_PRICES,
  ): Result<String> {
    return try {
      val uid = requireUserId()
      require(cartItems.isNotEmpty()) { "Tu bolsa de compras está vacía." }
      val totalUnits = cartItems.sumOf { it.quantity.toLong() }
      require(totalUnits in 1L..100L) { "El pedido debe incluir entre 1 y 100 prendas." }

      val groupedByProduct = cartItems.groupBy { it.product.id }
      val orderRef = db.collection("orders").document()

      db.runTransaction { transaction ->
        val snapshots = groupedByProduct.keys.associateWith { productId ->
          val ref = db.collection("products").document(productId)
          ref to transaction.get(ref)
        }

        var computedTotalAmount = 0.0
        var shirtsCount = 0L
        var pantsCount = 0L
        var shirtsRevenue = 0.0
        var pantsRevenue = 0.0
        val distinctCategories = mutableSetOf<String>()
        val summaryParts = mutableListOf<String>()
        val sizeTags = mutableListOf<String>()

        groupedByProduct.forEach { (productId, itemsForProduct) ->
          val (productRef, snap) = snapshots.getValue(productId)
          val freshProduct = snap.toObject(Product::class.java)
            ?: throw IllegalStateException("Una de las prendas ya no existe en el catálogo.")
          if (!freshProduct.available) {
            throw IllegalStateException("${freshProduct.name} no está disponible actualmente.")
          }

          val mutableSizes = freshProduct.sizeStock.toMutableMap()
          var unitsForProduct = 0L
          var revenueForProduct = 0.0
          val catUpper = freshProduct.category.trim().uppercase().ifEmpty { GarmentCategory.CAMISA.code }
          distinctCategories += catUpper

          itemsForProduct.forEach { cartItem ->
            val currentStock = mutableSizes[cartItem.size] ?: 0L
            val isCap = isCapCategory(freshProduct.category, productName = freshProduct.name) ||
              !cartItem.embroideryOption.isNullOrBlank()
            val maxAllowed = if (isCap && currentStock > 0L) maxOf(10L, currentStock) else currentStock
            if (currentStock <= 0L || maxAllowed < cartItem.quantity) {
              throw IllegalStateException(
                "Stock insuficiente para ${freshProduct.name} talla ${cartItem.size}."
              )
            }
            mutableSizes[cartItem.size] = (currentStock - cartItem.quantity).coerceAtLeast(0L)
            unitsForProduct += cartItem.quantity
            val effectiveUnitPrice = resolveEffectiveUnitPrice(
              product = freshProduct,
              isCap = isCap,
              embroideryOption = cartItem.embroideryOption,
              globalEmbroideryPrices = globalEmbroideryPrices,
            )
            val linePrice = calculateOrderPrice(effectiveUnitPrice, cartItem.quantity).finalTotalUsd
            computedTotalAmount += linePrice
            revenueForProduct += linePrice

            if (catUpper == GarmentCategory.CAMISA.code) {
              shirtsCount += cartItem.quantity
              shirtsRevenue += linePrice
            } else if (catUpper == GarmentCategory.PANTALON.code) {
              pantsCount += cartItem.quantity
              pantsRevenue += linePrice
            }

            val extra = cartItem.embroideryOption?.takeIf { it.isNotBlank() }?.let { ", $it" } ?: ""
            summaryParts += "${freshProduct.name} (${cartItem.size}$extra) x${cartItem.quantity}"
            if (sizeTags.size < 20) {
              sizeTags += cartItem.size
            }
          }

          transaction.update(
            productRef,
            mapOf(
              "sizeStock" to mutableSizes,
              "totalSold" to (freshProduct.totalSold + unitsForProduct),
              "revenueGenerated" to (freshProduct.revenueGenerated + revenueForProduct),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
        }

        val primaryCategory = if (distinctCategories.size == 1) {
          distinctCategories.first().take(40)
        } else {
          "MIXTO"
        }

        val safeSummary = summaryParts.joinToString(", ").take(400)
        val safeName = customerName.trim().ifEmpty { "Cliente Apex" }.take(80)
        val safeEmail = customerEmail.trim().take(120)

        val orderPayload = mapOf(
          "userId" to uid,
          "customerName" to safeName,
          "customerEmail" to safeEmail,
          "itemsSummary" to safeSummary,
          "sizeTags" to sizeTags.take(20),
          "primaryCategory" to primaryCategory,
          "totalUnits" to totalUnits,
          "totalAmount" to computedTotalAmount,
          "shirtsCount" to shirtsCount,
          "pantsCount" to pantsCount,
          "shirtsRevenue" to shirtsRevenue,
          "pantsRevenue" to pantsRevenue,
          "status" to OrderStatus.COMPLETADO.code,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        transaction.set(orderRef, orderPayload)
        orderRef.id
      }.await()

      Result.success(orderRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "orders")
      Result.failure(e)
    }
  }

  companion object {
    const val BOOTSTRAPPED_ADMIN_EMAIL = "belandrialfredo@gmail.com"
    const val EMBROIDERY_SETTINGS_DOC = "embroidery_pricing"
  }
}
