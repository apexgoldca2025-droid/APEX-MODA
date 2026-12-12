package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BcvRateState
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.Product
import com.example.data.model.SalesStats
import com.example.data.model.categoryEnum
import com.example.data.model.sortedSizeEntries
import com.example.data.model.totalStock
import com.example.ui.UiState
import com.example.ui.components.BcvPriceReferenceText
import com.example.ui.components.GarmentImage
import com.example.ui.components.formatBcvRate
import com.example.ui.components.formatOrderDate
import com.example.ui.components.formatUsd
import com.example.ui.components.formatVes
import com.example.ui.theme.BlueContainer
import com.example.ui.theme.BlueLight
import com.example.ui.theme.BluePrimary
import com.example.ui.theme.CoralSoldOut
import com.example.ui.theme.EmeraldAvailable
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.OnyxBlack
import com.example.ui.theme.PriceBcvYellow
import com.example.ui.theme.PriceUsdGreen

@Composable
fun AdminDashboardScreen(
  productsState: UiState<List<Product>>,
  salesStats: SalesStats,
  bcvRateState: BcvRateState,
  isSaving: Boolean,
  onSaveProduct: (
    existingId: String?,
    name: String,
    description: String,
    category: com.example.data.model.GarmentCategory,
    price: Double,
    available: Boolean,
    imageKey: String,
    sizeStock: Map<String, Long>,
    onSuccess: () -> Unit,
  ) -> Unit,
  onQuickUpdatePrice: (Product, Double, () -> Unit) -> Unit,
  onToggleAvailability: (Product) -> Unit,
  onDeleteProduct: (Product) -> Unit,
  onUpdateOrderStatus: (String, OrderStatus) -> Unit,
  onSeedCatalog: () -> Unit,
  onRefreshBcvRate: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var adminTabIndex by remember { mutableIntStateOf(0) } // 0 = Estadísticas en Vivo, 1 = Prendas
  var showEditor by remember { mutableStateOf(false) }
  var editingProduct by remember { mutableStateOf<Product?>(null) }
  var productPendingDelete by remember { mutableStateOf<Product?>(null) }
  var productPendingQuickPrice by remember { mutableStateOf<Product?>(null) }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val isWideScreen = maxWidth >= 720.dp
    val horizontalPad = if (isWideScreen) 20.dp else 12.dp

    LazyColumn(
      contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier.fillMaxSize(),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Panel Administrador",
              style = MaterialTheme.typography.headlineLarge,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = "Estadísticas en tiempo real, precios, tallas y disponibilidad.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          LivePulseBadge()
        }
      }

      item {
        AdminBcvRateRow(
          bcvRateState = bcvRateState,
          onRefresh = onRefreshBcvRate,
        )
      }

      item {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          SegmentedButton(
            selected = adminTabIndex == 0,
            onClick = { adminTabIndex = 0 },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            colors = SegmentedButtonDefaults.colors(
              activeContainerColor = MaterialTheme.colorScheme.primary,
              activeContentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier.testTag("admin_tab_stats"),
          ) {
            Text("Estadísticas en Vivo")
          }
          SegmentedButton(
            selected = adminTabIndex == 1,
            onClick = { adminTabIndex = 1 },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            colors = SegmentedButtonDefaults.colors(
              activeContainerColor = MaterialTheme.colorScheme.primary,
              activeContentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier.testTag("admin_tab_inventory"),
          ) {
            Text("Prendas y Tallas")
          }
        }
      }

      if (adminTabIndex == 0) {
        item {
          LiveStatsOverviewSection(
            stats = salesStats,
            singleRowKpis = isWideScreen,
          )
        }
        item {
          Text(
            text = "Pedidos Recientes en Tiempo Real",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
        }
        if (salesStats.recentOrders.isEmpty()) {
          item {
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = "Aún no hay ventas registradas. Cuando un cliente confirme una compra, las métricas y pedidos aparecerán aquí en vivo.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(18.dp),
              )
            }
          }
        } else {
          items(salesStats.recentOrders, key = { it.id }) { order ->
            AdminOrderCard(
              order = order,
              onUpdateStatus = { nextStatus -> onUpdateOrderStatus(order.id, nextStatus) },
            )
          }
        }
      } else {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = {
                editingProduct = null
                showEditor = true
              },
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
              shape = MaterialTheme.shapes.small,
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("admin_add_product_button"),
            ) {
              Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Agregar Prenda", fontWeight = FontWeight.Bold)
            }
          }
        }

        when (productsState) {
          is UiState.Loading -> {
            item {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center,
              ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
              }
            }
          }

          is UiState.Error -> {
            item {
              Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = productsState.message,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                  modifier = Modifier.padding(16.dp),
                )
              }
            }
          }

          is UiState.Success -> {
            if (productsState.data.isEmpty()) {
              item {
                OutlinedButton(
                  onClick = onSeedCatalog,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text("Cargar Catálogo Inicial de Camisas y Pantalones")
                }
              }
            } else if (isWideScreen) {
              val rows = productsState.data.chunked(2)
              items(rows, key = { pair -> pair.joinToString("_") { it.id } }) { pair ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  pair.forEach { product ->
                    Box(modifier = Modifier.weight(1f)) {
                      AdminProductManageCard(
                        product = product,
                        bcvRateState = bcvRateState,
                        onToggleAvailability = { onToggleAvailability(product) },
                        onQuickEditPrice = { productPendingQuickPrice = product },
                        onEdit = {
                          editingProduct = product
                          showEditor = true
                        },
                        onDelete = { productPendingDelete = product },
                      )
                    }
                  }
                  if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                  }
                }
              }
            } else {
              items(productsState.data, key = { it.id }) { product ->
                AdminProductManageCard(
                  product = product,
                  bcvRateState = bcvRateState,
                  onToggleAvailability = { onToggleAvailability(product) },
                  onQuickEditPrice = { productPendingQuickPrice = product },
                  onEdit = {
                    editingProduct = product
                    showEditor = true
                  },
                  onDelete = { productPendingDelete = product },
                )
              }
            }
          }
        }
      }

      item { Spacer(Modifier.height(18.dp)) }
    }
  }

  if (showEditor) {
    AdminProductEditorSheet(
      existingProduct = editingProduct,
      bcvRateState = bcvRateState,
      isSaving = isSaving,
      onDismiss = { showEditor = false },
      onSave = { id, name, desc, cat, price, avail, img, sizes ->
        onSaveProduct(id, name, desc, cat, price, avail, img, sizes) {
          showEditor = false
        }
      },
    )
  }

  productPendingDelete?.let { target ->
    AlertDialog(
      onDismissRequest = { productPendingDelete = null },
      containerColor = MaterialTheme.colorScheme.surface,
      title = { Text("Eliminar prenda") },
      text = { Text("¿Deseas eliminar \"${target.name}\" del catálogo de Apex Moda? Esta acción no se puede deshacer.") },
      confirmButton = {
        Button(
          onClick = {
            onDeleteProduct(target)
            productPendingDelete = null
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
          ),
        ) {
          Text("Eliminar")
        }
      },
      dismissButton = {
        TextButton(onClick = { productPendingDelete = null }) {
          Text("Cancelar")
        }
      },
    )
  }

  productPendingQuickPrice?.let { target ->
    var quickPriceText by remember(target.id) { mutableStateOf(target.price.toString()) }
    var quickPriceError by remember(target.id) { mutableStateOf<String?>(null) }
    val livePrice = quickPriceText.replace(",", ".").toDoubleOrNull()

    AlertDialog(
      onDismissRequest = { if (!isSaving) productPendingQuickPrice = null },
      containerColor = MaterialTheme.colorScheme.surface,
      title = { Text("Editar precio") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "${target.name} · El cambio se reflejará de inmediato en la tienda principal.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = quickPriceText,
            onValueChange = {
              quickPriceText = it
              quickPriceError = null
            },
            label = { Text("Nuevo precio (USD)") },
            prefix = { Text("$") },
            singleLine = true,
            isError = quickPriceError != null,
            supportingText = {
              val rate = bcvRateState.rate
              when {
                quickPriceError != null -> Text(quickPriceError ?: "")
                livePrice != null && livePrice >= 0.0 && rate != null && rate > 0.0 ->
                  Text("Ref. ${formatVes(livePrice, rate)} (BCV)")
                else -> Text("Se actualizará en USD y su equivalente en Bs. BCV")
              }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("admin_quick_price_input"),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val parsed = quickPriceText.replace(",", ".").toDoubleOrNull()
            if (parsed == null || parsed < 0.0 || parsed > 100000.0) {
              quickPriceError = "Ingresa un precio válido entre 0 y 100,000."
            } else {
              onQuickUpdatePrice(target, parsed) {
                productPendingQuickPrice = null
              }
            }
          },
          enabled = !isSaving,
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
          modifier = Modifier.testTag("admin_quick_price_confirm"),
        ) {
          Text(if (isSaving) "Guardando..." else "Guardar precio")
        }
      },
      dismissButton = {
        TextButton(
          onClick = { productPendingQuickPrice = null },
          enabled = !isSaving,
        ) {
          Text("Cancelar")
        }
      },
    )
  }
}

@Composable
private fun AdminBcvRateRow(
  bcvRateState: BcvRateState,
  onRefresh: () -> Unit,
) {
  Surface(
    shape = MaterialTheme.shapes.small,
    color = OnyxBlack,
    border = BorderStroke(1.dp, BluePrimary.copy(alpha = 0.55f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("admin_bcv_rate_banner"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = when {
            bcvRateState.rate != null ->
              "Tasa BCV hoy: ${formatBcvRate(bcvRateState.rate)} / USD"
            bcvRateState.isLoading -> "Consultando tasa BCV oficial..."
            else -> bcvRateState.errorMessage ?: "Tasa BCV no disponible"
          },
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = PriceBcvYellow,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (bcvRateState.updatedAtText.isNotBlank()) {
          Text(
            text = "Actualizada ${bcvRateState.updatedAtText} · Reflejo inmediato en tienda",
            style = MaterialTheme.typography.labelSmall,
            color = BlueContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      IconButton(
        onClick = onRefresh,
        enabled = !bcvRateState.isLoading,
        modifier = Modifier
          .size(48.dp)
          .testTag("admin_refresh_bcv_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.Refresh,
          contentDescription = "Actualizar tasa BCV",
          tint = BlueLight,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
private fun LivePulseBadge() {
  val infiniteTransition = rememberInfiniteTransition(label = "livePulse")
  val alpha by infiniteTransition.animateFloat(
    initialValue = 0.35f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(900),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "pulseAlpha",
  )

  Surface(
    shape = RoundedCornerShape(50),
    color = EmeraldContainer,
    border = BorderStroke(1.dp, EmeraldAvailable.copy(alpha = 0.45f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(
        modifier = Modifier
          .size(8.dp)
          .alpha(alpha)
          .background(EmeraldAvailable, CircleShape)
      )
      Text(
        text = "EN VIVO",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = EmeraldAvailable,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiveStatsOverviewSection(
  stats: SalesStats,
  singleRowKpis: Boolean,
) {
  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    if (singleRowKpis) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        StatKpiCard(
          title = "Ingresos Totales",
          value = formatUsd(stats.totalRevenue),
          icon = Icons.Filled.AttachMoney,
          modifier = Modifier.weight(1f),
        )
        StatKpiCard(
          title = "Prendas Vendidas",
          value = "${stats.totalUnitsSold}",
          icon = Icons.Filled.ShoppingBag,
          modifier = Modifier.weight(1f),
        )
        StatKpiCard(
          title = "Pedidos",
          value = "${stats.totalOrders}",
          icon = Icons.Filled.Receipt,
          modifier = Modifier.weight(1f),
        )
        StatKpiCard(
          title = "Stock Disponible",
          value = "${stats.totalInventoryUnits} und.",
          icon = Icons.Filled.Inventory2,
          subtitle = if (stats.outOfStockCount > 0) "${stats.outOfStockCount} agotadas/pausadas" else "Todo activo",
          modifier = Modifier.weight(1f),
        )
      }
    } else {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        StatKpiCard(
          title = "Ingresos Totales",
          value = formatUsd(stats.totalRevenue),
          icon = Icons.Filled.AttachMoney,
          modifier = Modifier.weight(1f),
        )
        StatKpiCard(
          title = "Prendas Vendidas",
          value = "${stats.totalUnitsSold}",
          icon = Icons.Filled.ShoppingBag,
          modifier = Modifier.weight(1f),
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        StatKpiCard(
          title = "Pedidos",
          value = "${stats.totalOrders}",
          icon = Icons.Filled.Receipt,
          modifier = Modifier.weight(1f),
        )
        StatKpiCard(
          title = "Stock Disponible",
          value = "${stats.totalInventoryUnits} und.",
          icon = Icons.Filled.Inventory2,
          subtitle = if (stats.outOfStockCount > 0) "${stats.outOfStockCount} agotadas/pausadas" else "Todo activo",
          modifier = Modifier.weight(1f),
        )
      }
    }

    // Category Breakdown Bar: Camisas vs Pantalones
    Surface(
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Camisas vs. Pantalones",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Ticket prom. ${formatUsd(stats.averageTicket)}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }

        val totalCatUnits = (stats.shirtsSold + stats.pantsSold).coerceAtLeast(1L)
        val shirtsRatio = (stats.shirtsSold.toFloat() / totalCatUnits.toFloat()).coerceIn(0f, 1f)

        val trackColor = MaterialTheme.colorScheme.surfaceVariant
        Canvas(
          modifier = Modifier
            .fillMaxWidth()
            .height(14.dp)
        ) {
          drawRoundRect(
            color = trackColor,
            size = size,
            cornerRadius = CornerRadius(20f, 20f),
          )
          if (stats.shirtsSold + stats.pantsSold > 0L) {
            drawRoundRect(
              color = BluePrimary,
              size = Size(width = size.width * shirtsRatio, height = size.height),
              cornerRadius = CornerRadius(20f, 20f),
            )
            if (stats.pantsSold > 0L) {
              drawRoundRect(
                color = OnyxBlack,
                topLeft = androidx.compose.ui.geometry.Offset(size.width * shirtsRatio, 0f),
                size = Size(width = size.width * (1f - shirtsRatio), height = size.height),
                cornerRadius = CornerRadius(20f, 20f),
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Camisas: ${stats.shirtsSold} und. (${formatUsd(stats.shirtsRevenue)})",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = BluePrimary,
          )
          Text(
            text = "Pantalones: ${stats.pantsSold} und. (${formatUsd(stats.pantsRevenue)})",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = OnyxBlack,
          )
        }

        if (stats.topSizes.isNotEmpty()) {
          Text(
            text = "Tallas más vendidas",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            stats.topSizes.forEach { (size, count) ->
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
              ) {
                Text(
                  text = "Talla $size · $count",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StatKpiCard(
  title: String,
  value: String,
  icon: ImageVector,
  subtitle: String? = null,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
      }
      Text(
        text = value,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (subtitle != null) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminProductManageCard(
  product: Product,
  bcvRateState: BcvRateState,
  onToggleAvailability: () -> Unit,
  onQuickEditPrice: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("admin_product_card_${product.id}"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        GarmentImage(
          imageKey = product.imageKey,
          contentDescription = product.name,
          modifier = Modifier
            .size(72.dp)
            .clip(MaterialTheme.shapes.small),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = product.categoryEnum().singularName,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = BluePrimary,
            )
            Text(
              text = "· ${formatUsd(product.price)}",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = PriceUsdGreen,
            )
          }
          BcvPriceReferenceText(
            usdAmount = product.price,
            bcvRateState = bcvRateState,
          )
          Text(
            text = product.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "Stock: ${product.totalStock()} · Vendidas: ${product.totalSold} (${formatUsd(product.revenueGenerated)})",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = product.available,
          onCheckedChange = { onToggleAvailability() },
          colors = SwitchDefaults.colors(
            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
            checkedTrackColor = MaterialTheme.colorScheme.primary,
          ),
          modifier = Modifier.testTag("admin_toggle_avail_${product.id}"),
        )
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        product.sortedSizeEntries().forEach { (size, stock) ->
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(
              1.dp,
              if (stock > 0) MaterialTheme.colorScheme.outline else CoralSoldOut.copy(alpha = 0.5f),
            ),
          ) {
            Text(
              text = "$size: $stock",
              style = MaterialTheme.typography.labelSmall,
              color = if (stock > 0) MaterialTheme.colorScheme.onSurface else CoralSoldOut,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedButton(
          onClick = onQuickEditPrice,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
          modifier = Modifier
            .height(48.dp)
            .testTag("admin_quick_price_button_${product.id}"),
        ) {
          Icon(Icons.Filled.AttachMoney, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Precio")
        }
        Spacer(Modifier.width(8.dp))
        OutlinedButton(
          onClick = onEdit,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
          modifier = Modifier
            .height(48.dp)
            .testTag("admin_edit_button_${product.id}"),
        ) {
          Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Editar")
        }
        Spacer(Modifier.width(4.dp))
        IconButton(
          onClick = onDelete,
          modifier = Modifier
            .size(48.dp)
            .testTag("admin_delete_button_${product.id}"),
        ) {
          Icon(
            imageVector = Icons.Filled.Delete,
            contentDescription = "Eliminar prenda",
            tint = MaterialTheme.colorScheme.error,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminOrderCard(
  order: Order,
  onUpdateStatus: (OrderStatus) -> Unit,
) {
  val currentStatus = OrderStatus.fromCode(order.status)
  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${order.customerName} · #${order.id.takeLast(5).uppercase()}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = formatOrderDate(order.createdAt?.seconds),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Text(
          text = formatUsd(order.totalAmount),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = PriceUsdGreen,
        )
      }

      Text(
        text = order.itemsSummary,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        OrderStatus.entries.forEach { statusOption ->
          val isSelected = currentStatus == statusOption
          Surface(
            shape = RoundedCornerShape(50),
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(
              1.dp,
              if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
            ),
            modifier = Modifier.clickable {
              if (!isSelected) onUpdateStatus(statusOption)
            },
          ) {
            Text(
              text = statusOption.displayName,
              style = MaterialTheme.typography.labelSmall,
              color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
          }
        }
      }
    }
  }
}
