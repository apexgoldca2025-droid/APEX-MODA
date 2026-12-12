package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.signOut
import com.example.data.StoreRepository
import com.example.ui.StoreViewModel
import com.example.ui.components.marbleBackground
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.ProductPhotoDialog
import com.example.ui.screens.StorefrontScreen
import com.example.ui.theme.ApexModaTheme
import com.example.ui.theme.BlueLight
import com.example.ui.theme.BluePrimary
import com.example.ui.theme.OnyxBlack
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
  val listener = FirebaseAuth.AuthStateListener { auth ->
    trySend(auth.currentUser)
  }
  addAuthStateListener(listener)
  awaitClose { removeAuthStateListener(listener) }
}

private enum class AppTab {
  STORE,
  ADMIN,
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      ApexModaTheme {
        AppContent()
      }
    }
  }
}

@Composable
fun AppContent(auth: FirebaseAuth = Firebase.auth) {
  val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
  val user = currentUser

  if (user == null) {
    AuthScreen(onAuthSuccess = {})
  } else {
    key(user.uid) {
      AuthenticatedStoreShell(
        currentUserId = user.uid,
        userEmail = user.email,
        userDisplayName = user.displayName,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedStoreShell(
  currentUserId: String,
  userEmail: String?,
  userDisplayName: String?,
) {
  val viewModel: StoreViewModel = viewModel(
    key = currentUserId,
    factory = viewModelFactory {
      initializer {
        val app = checkNotNull(this[APPLICATION_KEY]) {
          "APPLICATION_KEY missing from CreationExtras"
        }
        val databaseId = app.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(databaseId)
        StoreViewModel(
          repository = StoreRepository(db),
          currentUserId = currentUserId,
          userEmail = userEmail,
          userDisplayName = userDisplayName,
        )
      }
    },
  )

  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
  val productsState by viewModel.productsState.collectAsStateWithLifecycle()
  val categories by viewModel.categories.collectAsStateWithLifecycle()
  val embroideryPrices by viewModel.embroideryPrices.collectAsStateWithLifecycle()
  val bcvRateState by viewModel.bcvRateState.collectAsStateWithLifecycle()
  val salesStats by viewModel.salesStats.collectAsStateWithLifecycle()
  val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val selectedProduct by viewModel.selectedProduct.collectAsStateWithLifecycle()
  val isSavingAdmin by viewModel.isSavingAdmin.collectAsStateWithLifecycle()
  val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

  var selectedTab by rememberSaveable { mutableStateOf(AppTab.STORE) }
  var showAccountDialog by remember { mutableStateOf(false) }

  if (!isAdmin && selectedTab == AppTab.ADMIN) {
    selectedTab = AppTab.STORE
  }

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(snackbarMessage) {
    snackbarMessage?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      viewModel.clearSnackbar()
    }
  }

  BackHandler(enabled = selectedTab != AppTab.STORE) {
    selectedTab = AppTab.STORE
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .marbleBackground()
  ) {
    Scaffold(
      containerColor = Color.Transparent,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      topBar = {
        CenterAlignedTopAppBar(
          colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = OnyxBlack,
            titleContentColor = Color.White,
          ),
          navigationIcon = {
            IconButton(
              onClick = { showAccountDialog = true },
              modifier = Modifier
                .size(48.dp)
                .testTag("account_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.AccountCircle,
                contentDescription = "Cuenta",
                tint = BlueLight,
              )
            }
          },
          title = {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.clickable { selectedTab = AppTab.STORE },
            ) {
              Icon(
                imageVector = Icons.Filled.Checkroom,
                contentDescription = null,
                tint = BlueLight,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = stringResource(R.string.app_name).uppercase(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
              )
            }
          },
          actions = {
            if (isAdmin) {
              val inAdmin = selectedTab == AppTab.ADMIN
              IconButton(
                onClick = {
                  selectedTab = if (inAdmin) AppTab.STORE else AppTab.ADMIN
                },
                modifier = Modifier
                  .size(48.dp)
                  .testTag("nav_admin"),
              ) {
                Surface(
                  shape = CircleShape,
                  color = if (inAdmin) BluePrimary else Color.Transparent,
                ) {
                  Box(
                    modifier = Modifier.size(34.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Key,
                      contentDescription = stringResource(R.string.admin_panel_title),
                      tint = if (inAdmin) Color.White else BlueLight,
                      modifier = Modifier.size(22.dp),
                    )
                  }
                }
              }
            }
          },
        )
      },
    ) { innerPadding ->
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        when (selectedTab) {
          AppTab.STORE -> StorefrontScreen(
            productsState = productsState,
            categories = categories,
            embroideryPrices = embroideryPrices,
            bcvRateState = bcvRateState,
            selectedCategory = selectedCategory,
            searchQuery = searchQuery,
            isAdmin = isAdmin,
            onSelectCategory = viewModel::setCategoryFilter,
            onSearchQueryChange = viewModel::setSearchQuery,
            onOpenProductPhoto = viewModel::openProductDetail,
            onRequestViaWhatsApp = { product, size, qty, embroidery ->
              viewModel.orderSingleViaWhatsApp(context, product, size, qty, embroidery)
            },
            onSeedCatalog = viewModel::seedSampleCatalog,
            onRefreshBcvRate = viewModel::refreshBcvRate,
          )

          AppTab.ADMIN -> AdminDashboardScreen(
            productsState = productsState,
            categories = categories,
            embroideryPrices = embroideryPrices,
            salesStats = salesStats,
            bcvRateState = bcvRateState,
            isSaving = isSavingAdmin,
            onSaveProduct = viewModel::saveProduct,
            onAddCategory = viewModel::addCategory,
            onDeleteCategory = viewModel::deleteCategory,
            onSaveEmbroideryPrices = viewModel::saveEmbroideryPrices,
            onQuickUpdatePrice = viewModel::quickUpdatePrice,
            onToggleAvailability = viewModel::toggleAvailability,
            onDeleteProduct = viewModel::deleteProduct,
            onUpdateOrderStatus = viewModel::updateOrderStatus,
            onDeleteOrder = viewModel::deleteOrder,
            onResetSalesData = viewModel::resetAllSalesData,
            onSeedCatalog = viewModel::seedSampleCatalog,
            onRefreshBcvRate = viewModel::refreshBcvRate,
          )
        }
      }
    }
  }

  selectedProduct?.let { product ->
    ProductPhotoDialog(
      product = product,
      onDismiss = viewModel::closeProductDetail,
    )
  }

  if (showAccountDialog) {
    AlertDialog(
      onDismissRequest = { showAccountDialog = false },
      containerColor = MaterialTheme.colorScheme.surface,
      title = { Text("Cuenta Apex Moda", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = userDisplayName?.takeIf { it.isNotBlank() } ?: "Usuario Google",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          if (!userEmail.isNullOrBlank()) {
            Text(
              text = userEmail,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
          ) {
            Text(
              text = if (isAdmin) "Rol: Administrador" else "Rol: Cliente",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            showAccountDialog = false
            signOut(credentialManager = credentialManager, scope = scope)
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
          ),
          modifier = Modifier.testTag("sign_out_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Logout,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text("Cerrar sesión")
        }
      },
      dismissButton = {
        TextButton(onClick = { showAccountDialog = false }) {
          Text("Cerrar")
        }
      },
    )
  }
}
