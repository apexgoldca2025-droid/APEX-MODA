package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BcvRateRepository
import com.example.data.BcvRateState
import com.example.data.StoreRepository
import com.example.data.WhatsAppOrderHelper
import com.example.data.model.CartItem
import com.example.data.model.DEFAULT_EMBROIDERY_PRICES
import com.example.data.model.DEFAULT_STORE_CATEGORIES
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.Product
import com.example.data.model.SalesStats
import com.example.data.model.StoreCategory
import com.example.data.model.isCapCategory
import com.example.data.model.totalStock
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

@OptIn(ExperimentalCoroutinesApi::class)
class StoreViewModel(
  private val repository: StoreRepository,
  private val currentUserId: String,
  private val userEmail: String?,
  private val userDisplayName: String?,
  private val bcvRepository: BcvRateRepository = BcvRateRepository(),
) : ViewModel() {

  private val _isAdmin = MutableStateFlow(
    userEmail.equals(StoreRepository.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
  )
  val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

  private var hasAttemptedAutoSeed = false

  val productsState: StateFlow<UiState<List<Product>>> = repository.observeProducts()
    .toUiStateFlow("Error al cargar el catálogo")
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = UiState.Loading,
    )

  val categories: StateFlow<List<StoreCategory>> = repository.observeCategories()
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = DEFAULT_STORE_CATEGORIES,
    )

  val embroideryPrices: StateFlow<Map<String, Double>> = repository.observeEmbroideryPrices()
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = DEFAULT_EMBROIDERY_PRICES,
    )

  val allOrdersState: StateFlow<UiState<List<Order>>> = isAdmin
    .flatMapLatest { admin ->
      if (admin) {
        repository.observeAllOrders().toUiStateFlow("Error al cargar ventas en vivo")
      } else {
        flowOf(UiState.Success(emptyList()))
      }
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = UiState.Loading,
    )

  val salesStats: StateFlow<SalesStats> = combine(allOrdersState, productsState) { ordersUi, productsUi ->
    val orders = (ordersUi as? UiState.Success)?.data ?: emptyList()
    val products = (productsUi as? UiState.Success)?.data ?: emptyList()
    computeLiveStats(orders, products)
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
    initialValue = SalesStats(),
  )

  private val _selectedCategory = MutableStateFlow<String?>(null)
  val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _selectedProduct = MutableStateFlow<Product?>(null)
  val selectedProduct: StateFlow<Product?> = _selectedProduct.asStateFlow()

  private val _isSavingAdmin = MutableStateFlow(false)
  val isSavingAdmin: StateFlow<Boolean> = _isSavingAdmin.asStateFlow()

  private val _snackbarMessage = MutableStateFlow<String?>(null)
  val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

  private val _bcvRateState = MutableStateFlow(BcvRateState(isLoading = true))
  val bcvRateState: StateFlow<BcvRateState> = _bcvRateState.asStateFlow()

  val accountEmail: String = userEmail.orEmpty()

  init {
    refreshBcvRate()
    viewModelScope.launch {
      val adminStatus = repository.checkAdminAccess(currentUserId, userEmail)
      _isAdmin.value = adminStatus
      if (adminStatus) {
        repository.ensureDefaultCategories()
      }
    }
    viewModelScope.launch {
      combine(isAdmin, productsState) { admin, state -> admin to state }
        .collect { (admin, state) ->
          if (state is UiState.Success) {
            val latestById = state.data.associateBy { it.id }
            _selectedProduct.update { current ->
              current?.let { latestById[it.id] }
            }
            if (admin && !hasAttemptedAutoSeed && state.data.isEmpty()) {
              hasAttemptedAutoSeed = true
              repository.seedInitialCatalog()
            }
          }
        }
    }
  }

  fun refreshBcvRate() {
    viewModelScope.launch {
      _bcvRateState.update { it.copy(isLoading = true, errorMessage = null) }
      _bcvRateState.value = bcvRepository.fetchDailyBcvRate()
    }
  }

  fun setCategoryFilter(categoryCode: String?) {
    _selectedCategory.value = categoryCode
  }

  fun setSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun openProductDetail(product: Product) {
    _selectedProduct.value = product
  }

  fun closeProductDetail() {
    _selectedProduct.value = null
  }

  fun clearSnackbar() {
    _snackbarMessage.value = null
  }

  fun addCategory(displayName: String) {
    if (_isSavingAdmin.value) return
    val clean = displayName.trim()
    if (clean.isEmpty()) {
      _snackbarMessage.value = "Escribe el nombre de la pestaña."
      return
    }
    viewModelScope.launch {
      _isSavingAdmin.value = true
      val result = repository.addCategory(clean)
      _isSavingAdmin.value = false
      result.fold(
        onSuccess = { added ->
          _snackbarMessage.value = "Pestaña \"${added.displayName}\" agregada."
        },
        onFailure = { error ->
          _snackbarMessage.value = error.localizedMessage ?: "No se pudo agregar la pestaña."
        },
      )
    }
  }

  fun deleteCategory(category: StoreCategory) {
    if (_isSavingAdmin.value) return
    viewModelScope.launch {
      _isSavingAdmin.value = true
      val result = repository.deleteCategory(category.id)
      _isSavingAdmin.value = false
      if (result.isSuccess) {
        if (_selectedCategory.value.equals(category.code, ignoreCase = true)) {
          _selectedCategory.value = null
        }
        _snackbarMessage.value = "Pestaña \"${category.displayName}\" eliminada."
      } else {
        _snackbarMessage.value = result.exceptionOrNull()?.localizedMessage ?: "No se pudo eliminar la pestaña."
      }
    }
  }

  fun saveEmbroideryPrices(prices: Map<String, Double>) {
    if (_isSavingAdmin.value) return
    viewModelScope.launch {
      _isSavingAdmin.value = true
      val result = repository.saveEmbroideryPrices(prices)
      _isSavingAdmin.value = false
      _snackbarMessage.value = if (result.isSuccess) {
        "Precios por bordado actualizados."
      } else {
        result.exceptionOrNull()?.localizedMessage ?: "No se pudieron guardar los precios por bordado."
      }
    }
  }

  fun orderSingleViaWhatsApp(
    context: Context,
    product: Product,
    size: String,
    quantity: Int = 1,
    embroideryOption: String? = null,
  ) {
    if (!product.available) {
      _snackbarMessage.value = "Este producto no está disponible en este momento."
      return
    }
    val stockForSize = product.sizeStock[size] ?: 0L
    if (stockForSize <= 0L) {
      _snackbarMessage.value = "La talla $size está agotada para ${product.name}."
      return
    }
    val isCap = isCapCategory(product.category, categories.value, product.name)
    val maxQty = if (isCap) maxOf(10, stockForSize.toInt()) else stockForSize.toInt()
    val safeQty = quantity.coerceIn(1, maxQty)
    val activeName = userDisplayName?.takeIf { it.isNotBlank() } ?: "Cliente Apex Moda"
    val currentEmbroideryPrices = embroideryPrices.value

    val message = WhatsAppOrderHelper.buildSingleGarmentMessage(
      product = product,
      size = size,
      quantity = safeQty,
      bcvRateState = _bcvRateState.value,
      categories = categories.value,
      embroideryOption = embroideryOption,
      globalEmbroideryPrices = currentEmbroideryPrices,
    )

    val launched = WhatsAppOrderHelper.openWhatsApp(context, message)
    if (!launched) {
      _snackbarMessage.value = "No se encontró WhatsApp o navegador para abrir el pedido al ${WhatsAppOrderHelper.STORE_WHATSAPP_DISPLAY}."
      return
    }

    _selectedProduct.value = null
    viewModelScope.launch {
      repository.placeOrder(
        cartItems = listOf(
          CartItem(
            product = product,
            size = size,
            quantity = safeQty,
            embroideryOption = embroideryOption,
          )
        ),
        customerName = activeName,
        customerEmail = accountEmail,
        globalEmbroideryPrices = currentEmbroideryPrices,
      )
    }
  }

  fun seedSampleCatalog() {
    if (_isSavingAdmin.value) return
    viewModelScope.launch {
      _isSavingAdmin.value = true
      val result = repository.seedInitialCatalog()
      _isSavingAdmin.value = false
      _snackbarMessage.value = if (result.isSuccess) {
        "Catálogo inicial de Apex Moda cargado."
      } else {
        result.exceptionOrNull()?.localizedMessage ?: "No se pudo cargar el catálogo."
      }
    }
  }

  fun saveProduct(
    existingProductId: String?,
    name: String,
    description: String,
    categoryCode: String,
    price: Double,
    available: Boolean,
    imageKey: String,
    sizeStock: Map<String, Long>,
    embroideryPrices: Map<String, Double> = emptyMap(),
    onSuccess: () -> Unit = {},
  ) {
    if (_isSavingAdmin.value) return
    viewModelScope.launch {
      _isSavingAdmin.value = true
      val result = repository.saveProduct(
        existingProductId = existingProductId,
        name = name,
        description = description,
        categoryCode = categoryCode,
        price = price,
        available = available,
        imageKey = imageKey,
        sizeStock = sizeStock,
        embroideryPrices = embroideryPrices,
      )
      _isSavingAdmin.value = false
      result.fold(
        onSuccess = {
          _snackbarMessage.value = if (existingProductId == null) {
            "Producto agregado al catálogo."
          } else {
            "Producto actualizado correctamente."
          }
          onSuccess()
        },
        onFailure = { error ->
          _snackbarMessage.value = error.localizedMessage ?: "Error al guardar el producto."
        },
      )
    }
  }

  fun toggleAvailability(product: Product) {
    viewModelScope.launch {
      val result = repository.quickToggleAvailability(product.id, !product.available)
      if (result.isFailure) {
        _snackbarMessage.value = result.exceptionOrNull()?.localizedMessage
          ?: "No se pudo cambiar la disponibilidad."
      }
    }
  }

  fun quickUpdatePrice(product: Product, newPrice: Double, onSuccess: () -> Unit = {}) {
    if (_isSavingAdmin.value) return
    viewModelScope.launch {
      _isSavingAdmin.value = true
      val result = repository.quickUpdatePrice(product.id, newPrice)
      _isSavingAdmin.value = false
      result.fold(
        onSuccess = {
          _snackbarMessage.value = "Precio actualizado para ${product.name}."
          onSuccess()
        },
        onFailure = { error ->
          _snackbarMessage.value = error.localizedMessage ?: "No se pudo actualizar el precio."
        },
      )
    }
  }

  fun deleteProduct(product: Product) {
    viewModelScope.launch {
      val result = repository.deleteProduct(product.id)
      _snackbarMessage.value = if (result.isSuccess) {
        "Producto eliminado: ${product.name}"
      } else {
        result.exceptionOrNull()?.localizedMessage ?: "Error al eliminar el producto."
      }
    }
  }

  fun updateOrderStatus(orderId: String, status: OrderStatus) {
    viewModelScope.launch {
      val result = repository.updateOrderStatus(orderId, status)
      _snackbarMessage.value = if (result.isSuccess) {
        "Pedido actualizado a ${status.displayName}."
      } else {
        result.exceptionOrNull()?.localizedMessage ?: "Error al actualizar pedido."
      }
    }
  }

  fun deleteOrder(orderId: String) {
    if (_isSavingAdmin.value) return
    viewModelScope.launch {
      _isSavingAdmin.value = true
      val result = repository.deleteOrder(orderId)
      _isSavingAdmin.value = false
      _snackbarMessage.value = if (result.isSuccess) {
        "Solicitud eliminada."
      } else {
        result.exceptionOrNull()?.localizedMessage ?: "No se pudo eliminar la solicitud."
      }
    }
  }

  fun resetAllSalesData() {
    if (_isSavingAdmin.value) return
    viewModelScope.launch {
      _isSavingAdmin.value = true
      val result = repository.resetAllSalesData()
      _isSavingAdmin.value = false
      _snackbarMessage.value = if (result.isSuccess) {
        "Ingresos, solicitudes y estadísticas restablecidos en cero."
      } else {
        result.exceptionOrNull()?.localizedMessage ?: "No se pudieron restablecer los datos."
      }
    }
  }

  private fun computeLiveStats(orders: List<Order>, products: List<Product>): SalesStats {
    val activeOrders = orders.filter { it.status != OrderStatus.CANCELADO.code }
    val totalRevenue = activeOrders.sumOf { it.totalAmount }
    val totalUnitsSold = activeOrders.sumOf { it.totalUnits }
    val avgTicket = if (activeOrders.isNotEmpty()) totalRevenue / activeOrders.size else 0.0
    val shirtsSold = activeOrders.sumOf { it.shirtsCount }
    val pantsSold = activeOrders.sumOf { it.pantsCount }
    val shirtsRev = activeOrders.sumOf { it.shirtsRevenue }
    val pantsRev = activeOrders.sumOf { it.pantsRevenue }

    val sizeCounts = mutableMapOf<String, Int>()
    activeOrders.forEach { order ->
      order.sizeTags.forEach { tag ->
        sizeCounts[tag] = (sizeCounts[tag] ?: 0) + 1
      }
    }
    val topSizes = sizeCounts.entries
      .sortedByDescending { it.value }
      .take(6)
      .map { it.key to it.value }

    val totalInventory = products.sumOf { it.totalStock() }
    val outOfStock = products.count { !it.available || it.totalStock() <= 0L }

    return SalesStats(
      totalRevenue = totalRevenue,
      totalOrders = orders.size,
      totalUnitsSold = totalUnitsSold,
      averageTicket = avgTicket,
      shirtsSold = shirtsSold,
      pantsSold = pantsSold,
      shirtsRevenue = shirtsRev,
      pantsRevenue = pantsRev,
      totalInventoryUnits = totalInventory,
      outOfStockCount = outOfStock,
      topSizes = topSizes,
      recentOrders = orders.take(15),
    )
  }

  private fun <T> Flow<T>.toUiStateFlow(fallbackMessage: String): Flow<UiState<T>> =
    map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, fallbackMessage, rootError)
        emit(UiState.Error(rootError.localizedMessage ?: fallbackMessage))
      }

  private companion object {
    const val TAG = "StoreViewModel"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
