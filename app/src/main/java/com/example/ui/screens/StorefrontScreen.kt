package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BcvRateState
import com.example.data.model.Product
import com.example.data.model.StoreCategory
import com.example.data.model.firstAvailableSize
import com.example.data.model.resolveCategoryLabel
import com.example.data.model.sortedSizeEntries
import com.example.ui.UiState
import com.example.ui.components.BcvPriceReferenceText
import com.example.ui.components.GarmentImage
import com.example.ui.components.SizeDropdownSelector
import com.example.ui.components.formatBcvRate
import com.example.ui.components.formatUsd
import com.example.ui.theme.BcvBannerBorder
import com.example.ui.theme.BcvBannerSurface
import com.example.ui.theme.BlueContainer
import com.example.ui.theme.BlueLight
import com.example.ui.theme.BluePrimary
import com.example.ui.theme.OnWhatsAppGreen
import com.example.ui.theme.OnyxBlack
import com.example.ui.theme.PriceBcvYellow
import com.example.ui.theme.PriceUsdGreen
import com.example.ui.theme.WhatsAppGreen

@Composable
fun StorefrontScreen(
  productsState: UiState<List<Product>>,
  categories: List<StoreCategory>,
  bcvRateState: BcvRateState,
  selectedCategory: String?,
  searchQuery: String,
  isAdmin: Boolean,
  onSelectCategory: (String?) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onOpenProductPhoto: (Product) -> Unit,
  onRequestViaWhatsApp: (Product, String, Int) -> Unit,
  onSeedCatalog: () -> Unit,
  onRefreshBcvRate: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val isWideScreen = maxWidth >= 600.dp
    val columns = when {
      maxWidth >= 1200.dp -> 4
      maxWidth >= 900.dp -> 3
      maxWidth >= 600.dp -> 2
      else -> 1
    }
    val horizontalPad = if (isWideScreen) 20.dp else 12.dp

    LazyVerticalGrid(
      columns = GridCells.Fixed(columns),
      contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier.fillMaxSize(),
    ) {
      item(span = { GridItemSpan(columns) }) {
        BcvDailyRateBanner(
          bcvRateState = bcvRateState,
          onRefresh = onRefreshBcvRate,
        )
      }

      item(span = { GridItemSpan(columns) }) {
        if (maxWidth >= 680.dp) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            StoreSearchField(
              searchQuery = searchQuery,
              onSearchQueryChange = onSearchQueryChange,
              modifier = Modifier.weight(1f),
            )
            CategoryFilterRow(
              categories = categories,
              selectedCategory = selectedCategory,
              onSelectCategory = onSelectCategory,
            )
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StoreSearchField(
              searchQuery = searchQuery,
              onSearchQueryChange = onSearchQueryChange,
              modifier = Modifier.fillMaxWidth(),
            )
            CategoryFilterRow(
              categories = categories,
              selectedCategory = selectedCategory,
              onSelectCategory = onSelectCategory,
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }
      }

      when (productsState) {
        is UiState.Loading -> {
          item(span = { GridItemSpan(columns) }) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 48.dp),
              contentAlignment = Alignment.Center,
            ) {
              CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
          }
        }

        is UiState.Error -> {
          item(span = { GridItemSpan(columns) }) {
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.errorContainer,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = productsState.message,
                color = MaterialTheme.colorScheme.onErrorContainer,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(16.dp),
              )
            }
          }
        }

        is UiState.Success -> {
          val filtered = productsState.data.filter { product ->
            val matchesCat = selectedCategory == null ||
              product.category.equals(selectedCategory, ignoreCase = true)
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
              product.name.contains(q, ignoreCase = true) ||
              product.description.contains(q, ignoreCase = true)
            matchesCat && matchesQuery
          }

          if (filtered.isEmpty()) {
            item(span = { GridItemSpan(columns) }) {
              EmptyCatalogState(
                hasAnyProducts = productsState.data.isNotEmpty(),
                isAdmin = isAdmin,
                onSeedCatalog = onSeedCatalog,
              )
            }
          } else {
            items(filtered, key = { it.id }) { product ->
              GarmentStoreCard(
                product = product,
                categories = categories,
                bcvRateState = bcvRateState,
                horizontalMode = columns == 1,
                onOpenPhoto = { onOpenProductPhoto(product) },
                onRequestViaWhatsApp = { size, qty ->
                  onRequestViaWhatsApp(product, size, qty)
                },
              )
            }
          }
        }
      }

      item(span = { GridItemSpan(columns) }) {
        Spacer(Modifier.height(12.dp))
      }
    }
  }
}

@Composable
private fun StoreSearchField(
  searchQuery: String,
  onSearchQueryChange: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  OutlinedTextField(
    value = searchQuery,
    onValueChange = onSearchQueryChange,
    singleLine = true,
    placeholder = { Text("Buscar productos, modelo, corte...") },
    leadingIcon = {
      Icon(
        imageVector = Icons.Filled.Search,
        contentDescription = "Buscar",
        tint = MaterialTheme.colorScheme.primary,
      )
    },
    trailingIcon = {
      if (searchQuery.isNotEmpty()) {
        IconButton(onClick = { onSearchQueryChange("") }) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Limpiar búsqueda",
          )
        }
      }
    },
    colors = OutlinedTextFieldDefaults.colors(
      focusedBorderColor = MaterialTheme.colorScheme.primary,
      unfocusedBorderColor = MaterialTheme.colorScheme.outline,
      focusedContainerColor = MaterialTheme.colorScheme.surface,
      unfocusedContainerColor = MaterialTheme.colorScheme.surface,
    ),
    shape = MaterialTheme.shapes.medium,
    modifier = modifier.testTag("store_search_input"),
  )
}

@Composable
private fun CategoryFilterRow(
  categories: List<StoreCategory>,
  selectedCategory: String?,
  onSelectCategory: (String?) -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyRow(
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    modifier = modifier,
  ) {
    item(key = "ALL") {
      CategoryFilterChip(
        label = stringResource(R.string.category_all),
        selected = selectedCategory == null,
        onClick = { onSelectCategory(null) },
        testTag = "filter_all",
      )
    }
    items(categories, key = { it.code }) { category ->
      CategoryFilterChip(
        label = category.displayName,
        selected = selectedCategory.equals(category.code, ignoreCase = true),
        onClick = { onSelectCategory(category.code) },
        testTag = "filter_${category.code.lowercase()}",
      )
    }
  }
}

@Composable
private fun CategoryFilterChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  FilterChip(
    selected = selected,
    onClick = onClick,
    label = {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
      )
    },
    colors = FilterChipDefaults.filterChipColors(
      selectedContainerColor = BluePrimary,
      selectedLabelColor = Color.White,
      containerColor = MaterialTheme.colorScheme.surface,
      labelColor = MaterialTheme.colorScheme.onSurface,
    ),
    border = FilterChipDefaults.filterChipBorder(
      enabled = true,
      selected = selected,
      borderColor = MaterialTheme.colorScheme.outline,
      selectedBorderColor = BluePrimary,
    ),
    modifier = Modifier.testTag(testTag),
  )
}

@Composable
private fun BcvDailyRateBanner(
  bcvRateState: BcvRateState,
  onRefresh: () -> Unit,
) {
  Surface(
    shape = MaterialTheme.shapes.medium,
    color = BcvBannerSurface,
    border = BorderStroke(1.dp, BcvBannerBorder.copy(alpha = 0.65f)),
    shadowElevation = 2.dp,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("bcv_rate_banner"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "Tasa BCV",
          style = MaterialTheme.typography.labelSmall,
          fontSize = 11.sp,
          color = BlueContainer,
        )
        Text(
          text = when {
            bcvRateState.rate != null -> formatBcvRate(bcvRateState.rate)
            bcvRateState.isLoading -> "..."
            else -> "No disp."
          },
          fontSize = 22.sp,
          fontWeight = FontWeight.Bold,
          color = PriceBcvYellow,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      IconButton(
        onClick = onRefresh,
        enabled = !bcvRateState.isLoading,
        modifier = Modifier
          .size(44.dp)
          .testTag("refresh_bcv_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.Refresh,
          contentDescription = "Actualizar tasa BCV",
          tint = BlueContainer,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
private fun GarmentStoreCard(
  product: Product,
  categories: List<StoreCategory>,
  bcvRateState: BcvRateState,
  horizontalMode: Boolean,
  onOpenPhoto: () -> Unit,
  onRequestViaWhatsApp: (String, Int) -> Unit,
) {
  val sizeEntries = remember(product.sizeStock) { product.sortedSizeEntries() }
  var selectedSize by remember(product.id, product.sizeStock) {
    mutableStateOf(product.firstAvailableSize())
  }
  var quantity by remember(product.id, selectedSize) { mutableIntStateOf(1) }

  val selectedStock = selectedSize?.let { product.sizeStock[it] ?: 0L } ?: 0L
  val maxStock = selectedStock.toInt().coerceAtLeast(1)
  val clampedQty = quantity.coerceIn(1, maxStock)
  val canBuy = product.available && selectedSize != null && selectedStock > 0L
  val totalUsd = product.price * clampedQty
  val categoryLabel = remember(product.category, categories) {
    resolveCategoryLabel(product.category, categories, singular = true).uppercase()
  }

  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("product_card_${product.id}"),
  ) {
    if (horizontalMode) {
      Column(
        modifier = Modifier.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Box(
            modifier = Modifier
              .width(120.dp)
              .height(152.dp)
              .clip(MaterialTheme.shapes.small)
              .clickable(onClick = onOpenPhoto)
              .testTag("product_image_${product.id}"),
          ) {
            GarmentImage(
              imageKey = product.imageKey,
              contentDescription = product.name,
              modifier = Modifier.fillMaxSize(),
            )
            Box(
              modifier = Modifier
                .fillMaxSize()
                .background(
                  Brush.verticalGradient(
                    colors = listOf(Color.Transparent, OnyxBlack.copy(alpha = 0.50f))
                  )
                )
            )
            Surface(
              shape = RoundedCornerShape(50),
              color = BluePrimary.copy(alpha = 0.92f),
              border = BorderStroke(1.dp, BlueLight.copy(alpha = 0.7f)),
              modifier = Modifier
                .align(Alignment.TopStart)
                .padding(6.dp),
            ) {
              Text(
                text = categoryLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
              )
            }
            Row(
              modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.ZoomIn,
                contentDescription = "Ampliar foto",
                tint = Color.White,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = "Foto",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
              )
            }
          }

          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.End,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = formatUsd(totalUsd),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = PriceUsdGreen,
                modifier = Modifier.testTag("product_price_${product.id}"),
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.End,
            ) {
              BcvPriceReferenceText(
                usdAmount = totalUsd,
                bcvRateState = bcvRateState,
                modifier = Modifier.testTag("product_bcv_price_${product.id}"),
              )
            }

            Text(
              text = product.name,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )

            if (product.description.isNotBlank()) {
              Text(
                text = product.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }

            SizeDropdownSelector(
              sizeStock = sizeEntries,
              selectedSize = selectedSize,
              onSizeSelected = {
                selectedSize = it
                quantity = 1
              },
              enabled = product.available,
              compact = true,
              showStockCount = false,
              testTag = "card_size_dropdown_${product.id}",
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          QuantityStepperChip(
            quantity = clampedQty,
            maxStock = maxStock,
            enabled = canBuy,
            onDecrease = { if (clampedQty > 1) quantity = clampedQty - 1 },
            onIncrease = { if (clampedQty < maxStock) quantity = clampedQty + 1 },
          )
          WhatsAppCardButton(
            product = product,
            selectedStock = selectedStock,
            totalUsd = totalUsd,
            canBuy = canBuy,
            onClick = { selectedSize?.let { onRequestViaWhatsApp(it, clampedQty) } },
            modifier = Modifier.weight(1f),
          )
        }
      }
    } else {
      Column {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(4f / 3f)
            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            .clickable(onClick = onOpenPhoto)
            .testTag("product_image_${product.id}"),
        ) {
          GarmentImage(
            imageKey = product.imageKey,
            contentDescription = product.name,
            modifier = Modifier.fillMaxSize(),
          )
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors = listOf(Color.Transparent, OnyxBlack.copy(alpha = 0.45f))
                )
              )
          )
          Surface(
            shape = RoundedCornerShape(50),
            color = BluePrimary.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, BlueLight.copy(alpha = 0.7f)),
            modifier = Modifier
              .align(Alignment.TopStart)
              .padding(10.dp),
          ) {
            Text(
              text = categoryLabel,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
          Surface(
            shape = RoundedCornerShape(50),
            color = BluePrimary.copy(alpha = 0.85f),
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .padding(10.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.ZoomIn,
                contentDescription = "Ver foto",
                tint = Color.White,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = "Ver foto",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
              )
            }
          }
        }

        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = product.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (product.description.isNotBlank()) {
                Text(
                  text = product.description,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            Spacer(Modifier.width(8.dp))
            Column(
              horizontalAlignment = Alignment.End,
              verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Text(
                text = formatUsd(totalUsd),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = PriceUsdGreen,
                modifier = Modifier.testTag("product_price_${product.id}"),
              )
              BcvPriceReferenceText(
                usdAmount = totalUsd,
                bcvRateState = bcvRateState,
                modifier = Modifier.testTag("product_bcv_price_${product.id}"),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            SizeDropdownSelector(
              sizeStock = sizeEntries,
              selectedSize = selectedSize,
              onSizeSelected = {
                selectedSize = it
                quantity = 1
              },
              enabled = product.available,
              compact = true,
              showStockCount = false,
              modifier = Modifier.weight(1f),
              testTag = "card_size_dropdown_${product.id}",
            )
            QuantityStepperChip(
              quantity = clampedQty,
              maxStock = maxStock,
              enabled = canBuy,
              onDecrease = { if (clampedQty > 1) quantity = clampedQty - 1 },
              onIncrease = { if (clampedQty < maxStock) quantity = clampedQty + 1 },
            )
          }

          WhatsAppCardButton(
            product = product,
            selectedStock = selectedStock,
            totalUsd = totalUsd,
            canBuy = canBuy,
            onClick = { selectedSize?.let { onRequestViaWhatsApp(it, clampedQty) } },
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    }
  }
}

@Composable
private fun QuantityStepperChip(
  quantity: Int,
  maxStock: Int,
  enabled: Boolean,
  onDecrease: () -> Unit,
  onIncrease: () -> Unit,
) {
  Surface(
    shape = MaterialTheme.shapes.small,
    color = MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.height(48.dp),
    ) {
      IconButton(
        onClick = onDecrease,
        enabled = enabled && quantity > 1,
        modifier = Modifier.size(36.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Remove,
          contentDescription = "Menos cantidad",
          modifier = Modifier.size(16.dp),
        )
      }
      Text(
        text = "$quantity",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(horizontal = 4.dp),
      )
      IconButton(
        onClick = onIncrease,
        enabled = enabled && quantity < maxStock,
        modifier = Modifier.size(36.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Add,
          contentDescription = "Más cantidad",
          modifier = Modifier.size(16.dp),
        )
      }
    }
  }
}

@Composable
private fun WhatsAppCardButton(
  product: Product,
  selectedStock: Long,
  totalUsd: Double,
  canBuy: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Button(
    onClick = onClick,
    enabled = canBuy,
    colors = ButtonDefaults.buttonColors(
      containerColor = WhatsAppGreen,
      contentColor = OnWhatsAppGreen,
      disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
      disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ),
    shape = MaterialTheme.shapes.small,
    modifier = modifier
      .height(48.dp)
      .testTag("whatsapp_order_button_${product.id}"),
  ) {
    Icon(
      imageVector = Icons.AutoMirrored.Filled.Send,
      contentDescription = null,
      modifier = Modifier.size(17.dp),
    )
    Spacer(Modifier.width(6.dp))
    Text(
      text = when {
        !product.available -> "No disponible"
        selectedStock <= 0L -> "Talla agotada"
        else -> "${stringResource(R.string.order_via_whatsapp)} · ${formatUsd(totalUsd)}"
      },
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Bold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun EmptyCatalogState(
  hasAnyProducts: Boolean,
  isAdmin: Boolean,
  onSeedCatalog: () -> Unit,
) {
  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 24.dp),
  ) {
    Column(
      modifier = Modifier.padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.Checkroom,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(40.dp),
      )
      Text(
        text = if (hasAnyProducts) "Sin coincidencias" else "Catálogo en preparación",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = if (hasAnyProducts) {
          "Prueba otra búsqueda o cambia la pestaña de categoría."
        } else {
          "Aún no hay productos publicados en la tienda."
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (!hasAnyProducts && isAdmin) {
        Button(
          onClick = onSeedCatalog,
          modifier = Modifier.testTag("seed_catalog_button"),
        ) {
          Text("Cargar Colección Inicial")
        }
      }
    }
  }
}
