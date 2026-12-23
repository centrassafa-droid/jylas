package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.auth.signOutFromGoogle
import com.example.data.MashinaRepository
import com.example.data.UiState
import com.example.ui.MashinaViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CarDetailScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PaymentsScreen
import com.example.ui.screens.PostCarScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.MashinaKGTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_HOME = "home"
const val ROUTE_FAVORITES = "favorites"
const val ROUTE_POST = "post"
const val ROUTE_PAYMENTS = "payments"
const val ROUTE_PROFILE = "profile"
const val ROUTE_CAR_DETAIL = "car_detail/{carId}"

private data class BottomNavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val bottomTabs = listOf(
    BottomNavTab(ROUTE_HOME, R.string.nav_home, Icons.Filled.DirectionsCar, Icons.Outlined.DirectionsCar, "tab_home"),
    BottomNavTab(ROUTE_FAVORITES, R.string.nav_favorites, Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder, "tab_favorites"),
    BottomNavTab(ROUTE_POST, R.string.nav_add, Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline, "tab_post"),
    BottomNavTab(ROUTE_PAYMENTS, R.string.nav_payments, Icons.Filled.Payments, Icons.Outlined.Payments, "tab_payments"),
    BottomNavTab(ROUTE_PROFILE, R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person, "tab_profile"),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MashinaKGTheme {
                MashinaAppRoot()
            }
        }
    }
}

@Composable
fun MashinaAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedMashinaApp(user = user)
        }
    }
}

@Composable
private fun AuthenticatedMashinaApp(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MashinaViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MashinaViewModel(
                    repository = MashinaRepository(db),
                    currentUserId = user.uid,
                )
            }
        }
    )

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val filteredCarsState by viewModel.filteredCarsState.collectAsStateWithLifecycle()
    val myCarsState by viewModel.myCarsState.collectAsStateWithLifecycle()
    val favoritesState by viewModel.favoritesState.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val paymentsState by viewModel.paymentsState.collectAsStateWithLifecycle()
    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val editingCar by viewModel.editingCar.collectAsStateWithLifecycle()
    val selectedBoostCarId by viewModel.selectedBoostCarId.collectAsStateWithLifecycle()
    val isUploadingPhotos by viewModel.isUploadingPhotos.collectAsStateWithLifecycle()
    val isSubmittingCar by viewModel.isSubmittingCar.collectAsStateWithLifecycle()
    val isProcessingPayment by viewModel.isProcessingPayment.collectAsStateWithLifecycle()
    val lastCheckoutUrl by viewModel.lastCheckoutUrl.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(lastCheckoutUrl) {
        val url = lastCheckoutUrl
        if (!url.isNullOrBlank()) {
            viewModel.consumeLastCheckoutUrl()
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (_: Exception) {
                snackbarHostState.showSnackbar("Төлөм шилтемесин ачуу мүмкүн болбоду.")
            }
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val showBottomBar = bottomTabs.any { tab ->
        currentDestination?.hierarchy?.any { it.route == tab.route } == true
    }

    fun navigateTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                ) {
                    bottomTabs.forEach { tab ->
                        val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (tab.route == ROUTE_POST && !selected) {
                                    viewModel.startEditingCar(null)
                                }
                                navigateTab(tab.route)
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes),
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(tab.labelRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                            modifier = Modifier.testTag(tab.testTag),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            NavHost(
                navController = navController,
                startDestination = ROUTE_HOME,
            ) {
                composable(ROUTE_HOME) {
                    HomeScreen(
                        carsState = filteredCarsState,
                        filter = filter,
                        favoriteIds = favoriteIds,
                        currentUserId = user.uid,
                        onUpdateFilter = viewModel::updateFilter,
                        onResetFilters = viewModel::resetFilters,
                        onCarClick = { car -> navController.navigate("car_detail/${car.id}") },
                        onToggleFavorite = viewModel::toggleFavorite,
                        onAddCarClick = {
                            viewModel.startEditingCar(null)
                            navigateTab(ROUTE_POST)
                        },
                    )
                }

                composable(ROUTE_FAVORITES) {
                    FavoritesScreen(
                        favoritesState = favoritesState,
                        onOpenCar = { carId -> navController.navigate("car_detail/$carId") },
                        onRemoveFavorite = viewModel::removeFavorite,
                        onExploreClick = { navigateTab(ROUTE_HOME) },
                    )
                }

                composable(ROUTE_POST) {
                    PostCarScreen(
                        editingCar = editingCar,
                        userProfile = (userProfileState as? UiState.Success)?.data,
                        fallbackSellerName = user.displayName ?: "Сатуучу",
                        isCloudinaryConfigured = viewModel.cloudinaryService.isConfigured,
                        isUploadingPhotos = isUploadingPhotos,
                        isSubmitting = isSubmittingCar,
                        onUploadPhotos = { uris, onDone ->
                            viewModel.uploadPhotosToCloudinary(context, uris, onDone)
                        },
                        onSubmit = { car, editId ->
                            viewModel.saveCarListing(car, editId) { savedId ->
                                navController.navigate("car_detail/$savedId") {
                                    popUpTo(ROUTE_HOME)
                                }
                            }
                        },
                        onCancelEdit = {
                            viewModel.startEditingCar(null)
                            navigateTab(ROUTE_HOME)
                        },
                    )
                }

                composable(ROUTE_PAYMENTS) {
                    PaymentsScreen(
                        myCarsState = myCarsState,
                        paymentsState = paymentsState,
                        preselectedCarId = selectedBoostCarId,
                        isFinikConfigured = viewModel.finikPaymentService.isConfigured,
                        isProcessing = isProcessingPayment,
                        onCreatePayment = viewModel::initiateFinikPayment,
                        onConfirmSandbox = viewModel::confirmSandboxPayment,
                        onCancelPayment = viewModel::cancelPayment,
                        onAddCarClick = {
                            viewModel.startEditingCar(null)
                            navigateTab(ROUTE_POST)
                        },
                    )
                }

                composable(ROUTE_PROFILE) {
                    ProfileScreen(
                        userProfile = (userProfileState as? UiState.Success)?.data,
                        authDisplayName = user.displayName ?: "Колдонуучу",
                        authEmail = user.email,
                        authPhotoUrl = user.photoUrl?.toString(),
                        myCarsState = myCarsState,
                        favoriteIds = favoriteIds,
                        isCloudinaryConfigured = viewModel.cloudinaryService.isConfigured,
                        isFinikConfigured = viewModel.finikPaymentService.isConfigured,
                        onSaveProfile = viewModel::updateProfile,
                        onCarClick = { car -> navController.navigate("car_detail/${car.id}") },
                        onToggleFavorite = viewModel::toggleFavorite,
                        onBoostCar = { car ->
                            viewModel.selectCarForBoost(car.id)
                            navigateTab(ROUTE_PAYMENTS)
                        },
                        onAddCarClick = {
                            viewModel.startEditingCar(null)
                            navigateTab(ROUTE_POST)
                        },
                        onSignOut = {
                            signOutFromGoogle(credentialManager, scope)
                        },
                    )
                }

                composable(
                    route = ROUTE_CAR_DETAIL,
                    arguments = listOf(navArgument("carId") { type = NavType.StringType }),
                ) { backStackEntry ->
                    val carId = backStackEntry.arguments?.getString("carId").orEmpty()
                    // Recompose when lists update
                    val activeCars = (filteredCarsState as? UiState.Success)?.data.orEmpty()
                    val mineCars = (myCarsState as? UiState.Success)?.data.orEmpty()
                    val car = activeCars.firstOrNull { it.id == carId }
                        ?: mineCars.firstOrNull { it.id == carId }
                        ?: viewModel.findCarById(carId)

                    CarDetailScreen(
                        car = car,
                        isFavorite = favoriteIds.contains(carId),
                        isOwner = car?.userId == user.uid,
                        onBack = { navController.popBackStack() },
                        onToggleFavorite = viewModel::toggleFavorite,
                        onEdit = { target ->
                            viewModel.startEditingCar(target)
                            navController.navigate(ROUTE_POST)
                        },
                        onToggleStatus = viewModel::toggleCarStatus,
                        onDelete = { id ->
                            viewModel.deleteCar(id) { navController.popBackStack() }
                        },
                        onBoostWithFinik = { target ->
                            viewModel.selectCarForBoost(target.id)
                            navigateTab(ROUTE_PAYMENTS)
                        },
                    )
                }
            }
        }
    }
}
