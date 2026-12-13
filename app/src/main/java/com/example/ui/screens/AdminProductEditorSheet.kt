package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.BcvRateState
import com.example.data.model.CAP_EMBROIDERY_OPTIONS
import com.example.data.model.DEFAULT_EMBROIDERY_PRICES
import com.example.data.model.DEFAULT_STORE_CATEGORIES
import com.example.data.model.GarmentCategory
import com.example.data.model.Product
import com.example.data.model.StoreCategory
import com.example.data.model.StudioPhotoPreset
import com.example.data.model.isCapCategory
import com.example.data.model.suggestDefaultSizesForCategory
import com.example.ui.components.GarmentImage
import com.example.ui.components.formatVes

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminProductEditorSheet(
  existingProduct: Product?,
  categories: List<StoreCategory>,
  globalEmbroideryPrices: Map<String, Double>,
  bcvRateState: BcvRateState,
  isSaving: Boolean,
  onDismiss: () -> Unit,
  onSave: (
    existingId: String?,
    name: String,
    description: String,
    categoryCode: String,
    price: Double,
    available: Boolean,
    imageKey: String,
    sizeStock: Map<String, Long>,
    embroideryPrices: Map<String, Double>,
  ) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val isEditing = existingProduct != null
  val activeCategories = categories.ifEmpty { DEFAULT_STORE_CATEGORIES }

  var name by remember(existingProduct?.id) { mutableStateOf(existingProduct?.name ?: "") }
  var description by remember(existingProduct?.id) {
    mutableStateOf(existingProduct?.description ?: "")
  }
  var categoryCode by remember(existingProduct?.id) {
    mutableStateOf(
      existingProduct?.category ?: activeCategories.firstOrNull()?.code ?: GarmentCategory.CAMISA.code
    )
  }
  var priceText by remember(existingProduct?.id) {
    mutableStateOf(
      if (existingProduct != null) existingProduct.price.toString() else "85.0"
    )
  }
  var available by remember(existingProduct?.id) {
    mutableStateOf(existingProduct?.available ?: true)
  }
  var imageKey by remember(existingProduct?.id) {
    mutableStateOf(
      existingProduct?.imageKey ?: StudioPhotoPreset.SHIRT_OBSIDIAN.key
    )
  }

  val sizeStockMap = remember(existingProduct?.id) {
    mutableStateMapOf<String, Long>().apply {
      if (existingProduct != null && existingProduct.sizeStock.isNotEmpty()) {
        putAll(existingProduct.sizeStock)
      } else {
        val initialSizes = activeCategories
          .firstOrNull { it.code.equals(categoryCode, ignoreCase = true) }
          ?.defaultSizes
          ?.ifEmpty { suggestDefaultSizesForCategory(categoryCode) }
          ?: GarmentCategory.CAMISA.defaultSizes
        initialSizes.forEach { put(it, 6L) }
      }
    }
  }

  val embroideryPriceTexts = remember(existingProduct?.id, globalEmbroideryPrices) {
    mutableStateMapOf<String, String>().apply {
      CAP_EMBROIDERY_OPTIONS.forEach { opt ->
        val p = existingProduct?.embroideryPrices?.get(opt)
          ?: globalEmbroideryPrices[opt]
          ?: DEFAULT_EMBROIDERY_PRICES[opt]
          ?: 15.0
        put(opt, p.toString())
      }
    }
  }
  val isCap = isCapCategory(categoryCode, activeCategories, name)

  var newSizeInput by remember { mutableStateOf("") }
  var validationError by remember { mutableStateOf<String?>(null) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = if (isEditing) "Editar Producto" else "Agregar Nuevo Producto",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        activeCategories.forEach { cat ->
          FilterChip(
            selected = categoryCode.equals(cat.code, ignoreCase = true),
            onClick = {
              categoryCode = cat.code
              if (!isEditing) {
                sizeStockMap.clear()
                val sizes = cat.defaultSizes.ifEmpty { suggestDefaultSizesForCategory(cat.displayName) }
                val defaultQty = if (cat.code.contains("GORR", ignoreCase = true) || cat.displayName.contains("gorr", ignoreCase = true)) 12L else 6L
                sizes.forEach { sizeStockMap[it] = defaultQty }
                imageKey = if (cat.code.equals(GarmentCategory.PANTALON.code, ignoreCase = true)) {
                  StudioPhotoPreset.PANTS_CHARCOAL.key
                } else {
                  StudioPhotoPreset.SHIRT_OBSIDIAN.key
                }
              }
            },
            label = {
              Text(
                text = cat.singularName.ifBlank { cat.displayName },
                fontWeight = FontWeight.Bold,
              )
            },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.primary,
              selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier.testTag("editor_category_${cat.code}"),
          )
        }
      }

      OutlinedTextField(
        value = name,
        onValueChange = { name = it.take(80) },
        label = { Text("Nombre del producto") },
        placeholder = { Text("Ej. Gorra Apex Azul, Camisa Oxford...") },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("editor_name_input"),
      )

      OutlinedTextField(
        value = description,
        onValueChange = { description = it.take(400) },
        label = { Text("Descripción y corte") },
        placeholder = { Text("Detalles de tela, ajuste y acabados") },
        minLines = 2,
        maxLines = 3,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("editor_description_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val livePrice = priceText.replace(",", ".").toDoubleOrNull()
        OutlinedTextField(
          value = priceText,
          onValueChange = { priceText = it },
          label = { Text("Precio (USD)") },
          prefix = { Text("$") },
          supportingText = {
            val rate = bcvRateState.rate
            if (livePrice != null && livePrice >= 0.0 && rate != null && rate > 0.0) {
              Text("Ref. ${formatVes(livePrice, rate)} (BCV)")
            }
          },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier
            .weight(1f)
            .testTag("editor_price_input"),
        )

        Surface(
          shape = MaterialTheme.shapes.small,
          color = MaterialTheme.colorScheme.surfaceVariant,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = if (available) "Activa" else "Pausada",
              style = MaterialTheme.typography.labelLarge,
            )
            Switch(
              checked = available,
              onCheckedChange = { available = it },
              colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
              ),
              modifier = Modifier.testTag("editor_available_switch"),
            )
          }
        }
      }

      if (isCap) {
        Text(
          text = "Precios por cantidad de bordados (USD)",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        CAP_EMBROIDERY_OPTIONS.chunked(2).forEach { pair ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            pair.forEach { option ->
              OutlinedTextField(
                value = embroideryPriceTexts[option] ?: "",
                onValueChange = { next ->
                  embroideryPriceTexts[option] = next
                  if (option == "1 bordado") {
                    priceText = next
                  }
                },
                label = { Text(option) },
                prefix = { Text("$") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
              )
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
          }
        }
      }

      Text(
        text = "Fotografía de estudio (o URL HTTPS)",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )

      LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(StudioPhotoPreset.entries) { preset ->
          val selected = imageKey == preset.key
          Surface(
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(
              width = if (selected) 2.dp else 1.dp,
              color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
            ),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
              .width(96.dp)
              .clickable { imageKey = preset.key },
          ) {
            Column(
              modifier = Modifier.padding(6.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              GarmentImage(
                imageKey = preset.key,
                contentDescription = preset.label,
                modifier = Modifier
                  .size(72.dp)
                  .clip(MaterialTheme.shapes.extraSmall),
              )
              Text(
                text = preset.label.substringBefore(" ") + " " + preset.label.substringAfter(" ").substringBefore(" "),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
              )
            }
          }
        }
      }

      OutlinedTextField(
        value = imageKey,
        onValueChange = { imageKey = it.take(200000) },
        label = { Text("Clave de foto o URL HTTPS") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Tallas y Stock",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "${sizeStockMap.size}/12 tallas",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      sizeStockMap.entries.toList().forEach { (size, stock) ->
        Surface(
          shape = MaterialTheme.shapes.small,
          color = MaterialTheme.colorScheme.surfaceVariant,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Talla $size",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(
                onClick = { sizeStockMap[size] = (stock - 1L).coerceAtLeast(0L) },
                modifier = Modifier.size(40.dp),
              ) {
                Icon(Icons.Filled.Remove, contentDescription = "Reducir stock")
              }
              Text(
                text = "$stock",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp),
              )
              IconButton(
                onClick = { sizeStockMap[size] = stock + 1L },
                modifier = Modifier.size(40.dp),
              ) {
                Icon(Icons.Filled.Add, contentDescription = "Aumentar stock")
              }
              if (sizeStockMap.size > 1) {
                IconButton(
                  onClick = { sizeStockMap.remove(size) },
                  modifier = Modifier.size(40.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Quitar talla $size",
                    tint = MaterialTheme.colorScheme.error,
                  )
                }
              }
            }
          }
        }
      }

      if (sizeStockMap.size < 12) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = newSizeInput,
            onValueChange = { newSizeInput = it.uppercase().take(8) },
            label = { Text("Nueva talla (ej. XXL, 42, ÚNICA)") },
            singleLine = true,
            modifier = Modifier
              .weight(1f)
              .testTag("editor_new_size_input"),
          )
          OutlinedButton(
            onClick = {
              val trimmed = newSizeInput.trim().uppercase()
              if (trimmed.isNotEmpty() && !sizeStockMap.containsKey(trimmed)) {
                sizeStockMap[trimmed] = 5L
                newSizeInput = ""
              }
            },
            modifier = Modifier
              .height(52.dp)
              .testTag("editor_add_size_button"),
          ) {
            Text("Añadir")
          }
        }
      }

      if (validationError != null) {
        Surface(
          shape = MaterialTheme.shapes.small,
          color = MaterialTheme.colorScheme.errorContainer,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = validationError ?: "",
            color = MaterialTheme.colorScheme.onErrorContainer,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(12.dp),
          )
        }
      }

      Button(
        onClick = {
          val parsedEmbroidery = if (isCap) {
            val map = linkedMapOf<String, Double>()
            var invalid = false
            CAP_EMBROIDERY_OPTIONS.forEach { opt ->
              val v = (embroideryPriceTexts[opt] ?: "").replace(",", ".").toDoubleOrNull()
              if (v == null || v < 0.0 || v > 100000.0) {
                invalid = true
              } else {
                map[opt] = v
              }
            }
            if (invalid) null else map
          } else {
            emptyMap()
          }
          val parsedPrice = if (isCap && parsedEmbroidery != null) {
            parsedEmbroidery["1 bordado"] ?: priceText.replace(",", ".").toDoubleOrNull()
          } else {
            priceText.replace(",", ".").toDoubleOrNull()
          }
          when {
            name.trim().isEmpty() -> validationError = "Ingresa el nombre del producto."
            isCap && parsedEmbroidery == null ->
              validationError = "Ingresa precios válidos para todas las opciones de bordado."
            parsedPrice == null || parsedPrice < 0.0 || parsedPrice > 100000.0 ->
              validationError = "Ingresa un precio válido entre 0 y 100,000."
            sizeStockMap.isEmpty() -> validationError = "Agrega al menos una talla."
            else -> {
              validationError = null
              onSave(
                existingProduct?.id,
                name.trim(),
                description.trim(),
                categoryCode,
                parsedPrice,
                available,
                imageKey.trim(),
                sizeStockMap.toMap(),
                parsedEmbroidery ?: emptyMap(),
              )
            }
          }
        },
        enabled = !isSaving,
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("editor_save_button"),
      ) {
        if (isSaving) {
          CircularProgressIndicator(
            modifier = Modifier.size(22.dp),
            color = MaterialTheme.colorScheme.onPrimary,
            strokeWidth = 2.dp,
          )
        } else {
          Text(
            text = if (isEditing) "Guardar Cambios" else "Publicar Producto",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      Spacer(Modifier.height(12.dp))
    }
  }
}
