package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Product
import com.example.ui.components.GarmentImage
import com.example.ui.theme.BlueLight
import com.example.ui.theme.OnyxBlack

@Composable
fun ProductPhotoDialog(
  product: Product,
  onDismiss: () -> Unit,
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onDismiss,
        )
        .padding(16.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        shape = MaterialTheme.shapes.large,
        color = OnyxBlack,
        border = BorderStroke(1.5.dp, BlueLight.copy(alpha = 0.7f)),
        modifier = Modifier
          .fillMaxWidth()
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
          ),
      ) {
        Box(modifier = Modifier.fillMaxWidth()) {
          GarmentImage(
            imageKey = product.imageKey,
            contentDescription = product.name,
            contentScale = ContentScale.Fit,
            modifier = Modifier
              .fillMaxWidth()
              .aspectRatio(3f / 4f)
              .clip(MaterialTheme.shapes.large)
              .testTag("photo_preview_image"),
          )

          IconButton(
            onClick = onDismiss,
            modifier = Modifier
              .align(Alignment.TopEnd)
              .padding(10.dp)
              .size(48.dp)
              .testTag("photo_preview_close"),
          ) {
            Surface(
              shape = CircleShape,
              color = OnyxBlack.copy(alpha = 0.85f),
              border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
            ) {
              Box(
                modifier = Modifier.size(38.dp),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = "Cerrar foto",
                  tint = Color.White,
                )
              }
            }
          }
        }
      }
    }
  }
}
