package com.example.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.model.DEFAULT_EMBROIDERY_PRICES
import com.example.data.model.DEFAULT_STORE_CATEGORIES
import com.example.data.model.Product
import com.example.data.model.StoreCategory
import com.example.data.model.calculateOrderPrice
import com.example.data.model.isCapCategory
import com.example.data.model.resolveCategoryLabel
import com.example.data.model.resolveEffectiveUnitPrice
import com.example.ui.components.formatBcvRate
import com.example.ui.components.formatUsd
import com.example.ui.components.formatVes

object WhatsAppOrderHelper {
  // Venezuelan number 04126012186 in E.164 international format for wa.me
  const val STORE_WHATSAPP_NUMBER = "584126012186"
  const val STORE_WHATSAPP_DISPLAY = "0412-6012186"

  fun buildSingleGarmentMessage(
    product: Product,
    size: String,
    quantity: Int,
    bcvRateState: BcvRateState,
    categories: List<StoreCategory> = DEFAULT_STORE_CATEGORIES,
    embroideryOption: String? = null,
    globalEmbroideryPrices: Map<String, Double> = DEFAULT_EMBROIDERY_PRICES,
  ): String {
    val isCap = isCapCategory(product.category, categories, product.name)
    val unitPrice = resolveEffectiveUnitPrice(product, isCap, embroideryOption, globalEmbroideryPrices)
    val calc = calculateOrderPrice(unitPrice, quantity)
    val categoryLabel = resolveCategoryLabel(product.category, categories, singular = true)
    val embroideryLine = embroideryOption?.takeIf { it.isNotBlank() }?.let {
      "\n*Bordado:* $it"
    } ?: ""
    val discountLine = if (calc.hasBulkDiscount) {
      "\n*Subtotal:* ${formatUsd(calc.subtotalUsd)}\n*Descuento (10% por 6+ und.):* -${formatUsd(calc.discountUsd)}"
    } else {
      ""
    }
    val bcvLine = bcvRateState.rate?.takeIf { it > 0.0 }?.let { rate ->
      "\n• Referencia Bs. (BCV): ${formatVes(calc.finalTotalUsd, rate)} (Tasa: ${formatBcvRate(rate)})"
    } ?: ""

    return """
      ¡Hola Apex Moda! Quiero solicitar este producto:

      *Producto:* ${product.name}
      *Categoría:* $categoryLabel
      *Talla:* $size$embroideryLine
      *Cantidad:* $quantity
      *Precio unitario:* ${formatUsd(unitPrice)}$discountLine
      *Monto total:* ${formatUsd(calc.finalTotalUsd)}$bcvLine
    """.trimIndent()
  }

  fun openWhatsApp(context: Context, message: String): Boolean {
    val encoded = Uri.encode(message)
    val uri = Uri.parse("https://wa.me/$STORE_WHATSAPP_NUMBER?text=$encoded")
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
      context.startActivity(intent)
      true
    } catch (_: ActivityNotFoundException) {
      false
    }
  }
}
