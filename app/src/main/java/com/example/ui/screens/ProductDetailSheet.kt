package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BcvRateState
import com.example.data.WhatsAppOrderHelper
import com.example.data.model.Product
import com.example.data.model.categoryEnum
import com.example.data.model.firstAvailableSize
import com.example.data.model.sortedSizeEntries
import com.example.data.model.totalStock
import com.example.ui.components.AvailabilityBadge
import com.example.ui.components.BcvPriceReferenceText
import com.example.ui.components.GarmentImage
import com.example.ui.components.SizeDropdownSelector
import com.example.ui.components.formatUsd
import com.example.ui.theme.OnWhatsAppGreen
import com.example.ui.theme.WhatsAppGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailSheet(
  product: Product,
  bcvRateState: BcvRateState,
  customerName: String,
  customerPhone: String,
  customerAddress: String,
  onCustomerNameChange: (String) -> Unit,
  onCustomerPhoneChange: (String) -> Unit,
  onCustomerAddressChange: (String) -> Unit,
  onDismiss: () -> Unit,
  onOrderViaWhatsApp: (String, Int) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val sizeEntries = remember(product.sizeStock) { product.sortedSizeEntries() }
  var selectedSize by remember(product.id) { mutableStateOf(product.firstAvailableSize()) }
  var quantity by remember(product.id) { mutableIntStateOf(1) }

  val maxStock = selectedSize?.let { (product.sizeStock[it] ?: 0L).toInt() } ?: 0
  val canBuy = product.available && selectedSize != null && maxStock > 0
  val totalUsd = product.price * quantity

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
      GarmentImage(
        imageKey = product.imageKey,
        contentDescription = product.name,
        modifier = Modifier
          .fillMaxWidth()
          .aspectRatio(4f / 3f)
          .clip(MaterialTheme.shapes.medium),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = product.categoryEnum().displayName.uppercase(),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
        AvailabilityBadge(
          available = product.available,
          totalStock = product.totalStock(),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Text(
          text = product.name,
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = formatUsd(product.price),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
          BcvPriceReferenceText(
            usdAmount = product.price,
            bcvRateState = bcvRateState,
          )
        }
      }

      if (product.description.isNotBlank()) {
        Text(
          text = product.description,
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      SizeDropdownSelector(
        sizeStock = sizeEntries,
        selectedSize = selectedSize,
        onSizeSelected = {
          selectedSize = it
          val newMax = (product.sizeStock[it] ?: 0L).toInt().coerceAtLeast(1)
          if (quantity > newMax) quantity = newMax
        },
        enabled = product.available,
        compact = false,
        testTag = "detail_size_dropdown",
      )

      Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Cantidad",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = { if (quantity > 1) quantity-- },
              enabled = quantity > 1,
              modifier = Modifier.size(48.dp),
            ) {
              Icon(Icons.Filled.Remove, contentDescription = "Disminuir cantidad")
            }
            Text(
              text = "$quantity",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp),
            )
            IconButton(
              onClick = { if (quantity < maxStock) quantity++ },
              enabled = quantity < maxStock,
              modifier = Modifier.size(48.dp),
            ) {
              Icon(Icons.Filled.Add, contentDescription = "Aumentar cantidad")
            }
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      Text(
        text = "Datos para tu pedido",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )

      OutlinedTextField(
        value = customerName,
        onValueChange = onCustomerNameChange,
        label = { Text("Nombre y apellido") },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("detail_customer_name_input"),
      )

      OutlinedTextField(
        value = customerPhone,
        onValueChange = onCustomerPhoneChange,
        label = { Text("Teléfono de contacto (opcional)") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("detail_customer_phone_input"),
      )

      OutlinedTextField(
        value = customerAddress,
        onValueChange = onCustomerAddressChange,
        label = { Text("Ciudad o dirección de entrega (opcional)") },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("detail_customer_address_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Monto total",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = formatUsd(totalUsd),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
          BcvPriceReferenceText(
            usdAmount = totalUsd,
            bcvRateState = bcvRateState,
          )
        }
      }

      Button(
        onClick = {
          selectedSize?.let { onOrderViaWhatsApp(it, quantity) }
        },
        enabled = canBuy,
        colors = ButtonDefaults.buttonColors(
          containerColor = WhatsAppGreen,
          contentColor = OnWhatsAppGreen,
          disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
          disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("detail_whatsapp_order_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.Send,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = if (canBuy) {
            "${stringResource(R.string.order_via_whatsapp)} · ${formatUsd(totalUsd)}"
          } else if (!product.available) {
            "Prenda pausada"
          } else {
            "Talla agotada"
          },
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
        )
      }

      Text(
        text = "Te dirigirá al WhatsApp ${WhatsAppOrderHelper.STORE_WHATSAPP_DISPLAY} con tu prenda, datos y monto.",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
      )

      Spacer(Modifier.height(10.dp))
    }
  }
}
