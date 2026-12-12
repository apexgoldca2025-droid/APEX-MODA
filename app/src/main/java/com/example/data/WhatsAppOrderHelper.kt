package com.example.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.model.Product
import com.example.data.model.categoryEnum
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
    customerName: String,
    customerEmail: String,
    customerPhone: String = "",
    customerAddress: String = "",
  ): String {
    val totalUsd = product.price * quantity
    val bcvLine = bcvRateState.rate?.takeIf { it > 0.0 }?.let { rate ->
      "\n• Referencia Bs. (BCV): ${formatVes(totalUsd, rate)} (Tasa: ${formatBcvRate(rate)})"
    } ?: ""

    val contactLines = buildString {
      append("• Nombre: ${customerName.trim().ifEmpty { "Cliente Apex Moda" }}")
      if (customerEmail.isNotBlank()) {
        append("\n• Correo: ${customerEmail.trim()}")
      }
      if (customerPhone.isNotBlank()) {
        append("\n• Teléfono: ${customerPhone.trim()}")
      }
      if (customerAddress.isNotBlank()) {
        append("\n• Dirección / Envío: ${customerAddress.trim()}")
      }
    }

    return """
      ¡Hola Apex Moda! Quiero solicitar esta prenda:

      *Prenda:* ${product.name}
      *Categoría:* ${product.categoryEnum().singularName}
      *Talla:* $size
      *Cantidad:* $quantity
      *Precio unitario:* ${formatUsd(product.price)}
      *Monto total:* ${formatUsd(totalUsd)}$bcvLine

      *Datos del cliente:*
      $contactLines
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
