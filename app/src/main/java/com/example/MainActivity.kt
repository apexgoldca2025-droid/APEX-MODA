package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.ui.theme.BlueContainer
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

private enum class AppTab(
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
) {
  STORE(R.string.tab_store, Icons.Filled.Storefront, Icons.Outlined.Storefront, "nav_store"),
  ADMIN(R.string.tab_admin, Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings, "nav_admin"),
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

  val visibleTabs = remember(isAdmin) {
    if (isAdmin) AppTab.entries else listOf(AppTab.STORE)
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

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .marbleBackground()
  ) {
    val useRail = maxWidth >= 640.dp
    val showNavigation = visibleTabs.size > 1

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
        )
      },
      bottomBar = {
        if (showNavigation && !useRail) {
          NavigationBar(
            containerColor = OnyxBlack,
            windowInsets = WindowInsets.navigationBars,
          ) {
            visibleTabs.forEach { tab ->
              val selected = selectedTab == tab
              NavigationBarItem(
                selected = selected,
                onClick = { selectedTab = tab },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = stringResource(tab.labelRes),
                  )
                },
                label = {
                  Text(
                    text = stringResource(tab.labelRes),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                  )
                },
                colors = NavigationBarItemDefaults.colors(
                  selectedIconColor = Color.White,
                  selectedTextColor = BlueLight,
                  indicatorColor = BluePrimary,
                  unselectedIconColor = BlueContainer.copy(alpha = 0.7f),
                  unselectedTextColor = BlueContainer.copy(alpha = 0.7f),
                ),
                modifier = Modifier.testTag(tab.testTag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (showNavigation && useRail) {
          NavigationRail(
            containerColor = OnyxBlack,
            modifier = Modifier.fillMaxHeight(),
          ) {
            Spacer(Modifier.size(12.dp))
            visibleTabs.forEach { tab ->
              val selected = selectedTab == tab
              NavigationRailItem(
                selected = selected,
                onClick = { selectedTab = tab },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = stringResource(tab.labelRes),
                  )
                },
                label = {
                  Text(
                    text = stringResource(tab.labelRes),
                    fontWeight = FontWeight.Bold,
                  )
                },
                colors = NavigationRailItemDefaults.colors(
                  selectedIconColor = Color.White,
                  selectedTextColor = BlueLight,
                  indicatorColor = BluePrimary,
                  unselectedIconColor = BlueContainer.copy(alpha = 0.7f),
                  unselectedTextColor = BlueContainer.copy(alpha = 0.7f),
                ),
                modifier = Modifier.testTag(tab.testTag),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
          when (selectedTab) {
            AppTab.STORE -> StorefrontScreen(
              productsState = productsState,
              bcvRateState = bcvRateState,
              selectedCategory = selectedCategory,
              searchQuery = searchQuery,
              isAdmin = isAdmin,
              onSelectCategory = viewModel::setCategoryFilter,
              onSearchQueryChange = viewModel::setSearchQuery,
              onOpenProductPhoto = viewModel::openProductDetail,
              onRequestViaWhatsApp = { product, size, qty ->
                viewModel.orderSingleViaWhatsApp(context, product, size, qty)
              },
              onSeedCatalog = viewModel::seedSampleCatalog,
              onRefreshBcvRate = viewModel::refreshBcvRate,
            )

            AppTab.ADMIN -> AdminDashboardScreen(
              productsState = productsState,
              salesStats = salesStats,
              bcvRateState = bcvRateState,
              isSaving = isSavingAdmin,
              onSaveProduct = viewModel::saveProduct,
              onQuickUpdatePrice = viewModel::quickUpdatePrice,
              onToggleAvailability = viewModel::toggleAvailability,
              onDeleteProduct = viewModel::deleteProduct,
              onUpdateOrderStatus = viewModel::updateOrderStatus,
              onSeedCatalog = viewModel::seedSampleCatalog,
              onRefreshBcvRate = viewModel::refreshBcvRate,
            )
          }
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
