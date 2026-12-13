package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BcvRateState
import com.example.data.model.CAP_EMBROIDERY_OPTIONS
import com.example.data.model.PriceCalculation
import com.example.data.model.StudioPhotoPreset
import com.example.ui.theme.CoralSoldOut
import com.example.ui.theme.EmeraldAvailable
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.MarbleBackground
import com.example.ui.theme.MarbleBorder
import com.example.ui.theme.MarbleVeinLight
import com.example.ui.theme.MarbleVeinSlate
import com.example.ui.theme.PriceBcvYellowOnWhite
import com.example.ui.theme.PriceSolidBoxBg
import com.example.ui.theme.PriceUsdGreen
import com.example.ui.theme.SlateMuted
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun Modifier.marbleBackground(): Modifier = this.drawBehind {
  drawRect(
    brush = Brush.linearGradient(
      colors = listOf(
        Color(0xFFECEFF3),
        MarbleBackground,
        Color(0xFFDDE2E8),
        Color(0xFFE9ECF0),
      ),
      start = Offset.Zero,
      end = Offset(size.width, size.height),
    )
  )

  // Soft cloudy marble blooms
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(MarbleVeinLight.copy(alpha = 0.55f), Color.Transparent),
      center = Offset(size.width * 0.22f, size.height * 0.18f),
      radius = size.maxDimension * 0.45f,
    ),
    center = Offset(size.width * 0.22f, size.height * 0.18f),
    radius = size.maxDimension * 0.45f,
  )
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(MarbleVeinSlate.copy(alpha = 0.18f), Color.Transparent),
      center = Offset(size.width * 0.78f, size.height * 0.65f),
      radius = size.maxDimension * 0.50f,
    ),
    center = Offset(size.width * 0.78f, size.height * 0.65f),
    radius = size.maxDimension * 0.50f,
  )

  // Delicate diagonal marble veins
  val vein1 = Path().apply {
    moveTo(0f, size.height * 0.22f)
    cubicTo(
      size.width * 0.30f, size.height * 0.15f,
      size.width * 0.62f, size.height * 0.34f,
      size.width, size.height * 0.25f,
    )
  }
  drawPath(
    path = vein1,
    color = MarbleVeinSlate.copy(alpha = 0.24f),
    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
  )

  val vein2 = Path().apply {
    moveTo(0f, size.height * 0.58f)
    cubicTo(
      size.width * 0.28f, size.height * 0.66f,
      size.width * 0.55f, size.height * 0.46f,
      size.width, size.height * 0.60f,
    )
  }
  drawPath(
    path = vein2,
    color = MarbleVeinLight.copy(alpha = 0.65f),
    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
  )

  val vein3 = Path().apply {
    moveTo(size.width * 0.12f, 0f)
    cubicTo(
      size.width * 0.36f, size.height * 0.35f,
      size.width * 0.22f, size.height * 0.72f,
      size.width * 0.48f, size.height,
    )
  }
  drawPath(
    path = vein3,
    color = MarbleVeinSlate.copy(alpha = 0.16f),
    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
  )

  val vein4 = Path().apply {
    moveTo(size.width * 0.75f, 0f)
    cubicTo(
      size.width * 0.62f, size.height * 0.28f,
      size.width * 0.85f, size.height * 0.62f,
      size.width * 0.68f, size.height,
    )
  }
  drawPath(
    path = vein4,
    color = MarbleVeinSlate.copy(alpha = 0.20f),
    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
  )
}

fun formatOrderDate(seconds: Long?): String {
  if (seconds == null || seconds <= 0L) return "Reciente"
  val sdf = SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.forLanguageTag("es"))
  return sdf.format(Date(seconds * 1000L))
}

fun formatUsd(amount: Double): String {
  val formatter = NumberFormat.getCurrencyInstance(Locale.US)
  return formatter.format(amount)
}

fun formatVes(usdAmount: Double, bcvRate: Double): String {
  val symbols = DecimalFormatSymbols(Locale.forLanguageTag("es-VE")).apply {
    groupingSeparator = '.'
    decimalSeparator = ','
  }
  val df = DecimalFormat("#,##0.00", symbols)
  return "Bs. ${df.format(usdAmount * bcvRate)}"
}

fun formatBcvRate(rate: Double): String {
  val symbols = DecimalFormatSymbols(Locale.forLanguageTag("es-VE")).apply {
    groupingSeparator = '.'
    decimalSeparator = ','
  }
  val df = DecimalFormat("#,##0.00", symbols)
  return "Bs. ${df.format(rate)}"
}

@Composable
fun BcvPriceReferenceText(
  usdAmount: Double,
  bcvRateState: BcvRateState,
  modifier: Modifier = Modifier,
) {
  val rate = bcvRateState.rate
  val text = when {
    rate != null && rate > 0.0 -> "Ref. ${formatVes(usdAmount, rate)} (BCV)"
    bcvRateState.isLoading -> "Calculando Bs. BCV..."
    else -> "Ref. BCV no disponible"
  }
  Surface(
    shape = RoundedCornerShape(6.dp),
    color = PriceSolidBoxBg,
    border = BorderStroke(1.dp, MarbleBorder),
    modifier = modifier,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      color = PriceBcvYellowOnWhite,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
    )
  }
}

@Composable
fun UnifiedPriceBox(
  priceCalculation: PriceCalculation,
  bcvRateState: BcvRateState,
  modifier: Modifier = Modifier,
  horizontalAlignment: Alignment.Horizontal = Alignment.End,
) {
  val rate = bcvRateState.rate
  val bcvText = when {
    rate != null && rate > 0.0 -> "Ref. ${formatVes(priceCalculation.finalTotalUsd, rate)} (BCV)"
    bcvRateState.isLoading -> "Calculando Bs. BCV..."
    else -> "Ref. BCV no disponible"
  }

  Surface(
    shape = RoundedCornerShape(10.dp),
    color = PriceSolidBoxBg,
    border = BorderStroke(1.dp, MarbleBorder),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      horizontalAlignment = horizontalAlignment,
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        if (priceCalculation.hasBulkDiscount) {
          Surface(
            shape = RoundedCornerShape(4.dp),
            color = EmeraldContainer,
          ) {
            Text(
              text = "-10%",
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
              color = PriceUsdGreen,
              modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
            )
          }
          Text(
            text = formatUsd(priceCalculation.subtotalUsd),
            fontSize = 12.sp,
            textDecoration = TextDecoration.LineThrough,
            color = SlateMuted,
            maxLines = 1,
          )
        }
        Text(
          text = formatUsd(priceCalculation.finalTotalUsd),
          fontSize = 23.sp,
          fontWeight = FontWeight.Bold,
          color = PriceUsdGreen,
          maxLines = 1,
        )
      }
      Text(
        text = bcvText,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = PriceBcvYellowOnWhite,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun CompactEmbroiderySelector(
  selectedOption: String,
  embroideryPrices: Map<String, Double>,
  onOptionSelected: (String) -> Unit,
  enabled: Boolean = true,
  modifier: Modifier = Modifier,
  testTag: String = "embroidery_selector",
) {
  var expanded by remember { mutableStateOf(false) }
  val selectedPrice = embroideryPrices[selectedOption]
  val selectedLabel = if (selectedPrice != null) {
    "Bordados: $selectedOption (${formatUsd(selectedPrice)})"
  } else {
    "Bordados: $selectedOption"
  }

  Box(modifier = modifier) {
    Surface(
      shape = RoundedCornerShape(8.dp),
      color = MaterialTheme.colorScheme.surfaceVariant,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
      modifier = Modifier
        .heightIn(min = 38.dp)
        .clickable(enabled = enabled) { expanded = true }
        .testTag(testTag),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = selectedLabel,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Icon(
          imageVector = Icons.Filled.ArrowDropDown,
          contentDescription = "Elegir cantidad de bordados",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
      }
    }

    DropdownMenu(
      expanded = expanded,
      onDismissRequest = { expanded = false },
      containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
      CAP_EMBROIDERY_OPTIONS.forEach { option ->
        val optPrice = embroideryPrices[option]
        DropdownMenuItem(
          text = {
            Text(
              text = if (optPrice != null) "$option · ${formatUsd(optPrice)}" else option,
              fontSize = 13.sp,
              fontWeight = if (option == selectedOption) FontWeight.Bold else FontWeight.Normal,
              color = if (option == selectedOption) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.onSurface
              },
            )
          },
          onClick = {
            onOptionSelected(option)
            expanded = false
          },
        )
      }
    }
  }
}

fun resolvePresetDrawable(imageKey: String): Int? = when (imageKey) {
  StudioPhotoPreset.SHIRT_OBSIDIAN.key -> R.drawable.img_shirt_obsidian_1797088985683
  StudioPhotoPreset.SHIRT_IVORY.key -> R.drawable.img_shirt_ivory_1797088989736
  StudioPhotoPreset.PANTS_CHARCOAL.key -> R.drawable.img_pants_charcoal_1797088986225
  StudioPhotoPreset.PANTS_SAND.key -> R.drawable.img_pants_sand_1797088986623
  StudioPhotoPreset.HERO_BOUTIQUE.key -> R.drawable.img_hero_banner_1797088985173
  else -> null
}

@Composable
fun GarmentImage(
  imageKey: String,
  contentDescription: String,
  modifier: Modifier = Modifier,
  contentScale: ContentScale = ContentScale.Crop,
) {
  val presetRes = resolvePresetDrawable(imageKey)
  if (presetRes != null) {
    Image(
      painter = painterResource(id = presetRes),
      contentDescription = contentDescription,
      contentScale = contentScale,
      modifier = modifier,
    )
  } else if (imageKey.startsWith("http://") || imageKey.startsWith("https://") || imageKey.startsWith("data:image/")) {
    AsyncImage(
      model = imageKey,
      contentDescription = contentDescription,
      contentScale = contentScale,
      placeholder = painterResource(id = R.drawable.img_shirt_obsidian_1797088985683),
      error = painterResource(id = R.drawable.img_shirt_obsidian_1797088985683),
      modifier = modifier,
    )
  } else {
    Image(
      painter = painterResource(id = R.drawable.img_shirt_obsidian_1797088985683),
      contentDescription = contentDescription,
      contentScale = contentScale,
      modifier = modifier,
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SizeDropdownSelector(
  sizeStock: List<Map.Entry<String, Long>>,
  selectedSize: String?,
  onSizeSelected: (String) -> Unit,
  enabled: Boolean = true,
  compact: Boolean = false,
  showStockCount: Boolean = false,
  modifier: Modifier = Modifier,
  testTag: String = "size_dropdown",
) {
  var expanded by remember { mutableStateOf(false) }
  val selectedStock = sizeStock.firstOrNull { it.key == selectedSize }?.value ?: 0L
  val displayText = if (selectedSize != null) {
    when {
      selectedStock <= 0L -> "Talla $selectedSize · Agotada"
      showStockCount -> "Talla $selectedSize · $selectedStock disp."
      else -> "Talla $selectedSize"
    }
  } else {
    "Elegir talla"
  }

  ExposedDropdownMenuBox(
    expanded = expanded,
    onExpandedChange = { if (enabled && sizeStock.isNotEmpty()) expanded = !expanded },
    modifier = modifier,
  ) {
    OutlinedTextField(
      value = displayText,
      onValueChange = {},
      readOnly = true,
      enabled = enabled && sizeStock.isNotEmpty(),
      singleLine = true,
      label = if (!compact) {
        { Text("Talla") }
      } else null,
      leadingIcon = {
        Icon(
          imageVector = Icons.Filled.Straighten,
          contentDescription = "Talla",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(if (compact) 18.dp else 20.dp),
        )
      },
      trailingIcon = {
        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
      },
      textStyle = if (compact) {
        MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
      } else {
        MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
      },
      colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
      ),
      shape = MaterialTheme.shapes.small,
      modifier = Modifier
        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .testTag(testTag),
    )

    ExposedDropdownMenu(
      expanded = expanded,
      onDismissRequest = { expanded = false },
      containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
      sizeStock.forEach { (size, stock) ->
        val hasStock = stock > 0L
        DropdownMenuItem(
          text = {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Talla $size",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = if (hasStock) {
                  MaterialTheme.colorScheme.onSurface
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                },
              )
              if (showStockCount) {
                Text(
                  text = if (hasStock) "$stock en stock" else "Agotada",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = if (hasStock) EmeraldAvailable else CoralSoldOut,
                )
              } else if (!hasStock) {
                Text(
                  text = "Agotada",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = CoralSoldOut,
                )
              }
            }
          },
          onClick = {
            onSizeSelected(size)
            expanded = false
          },
          modifier = Modifier.testTag("${testTag}_option_$size"),
        )
      }
    }
  }
}
