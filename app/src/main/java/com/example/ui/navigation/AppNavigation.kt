package com.example.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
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
import com.example.data.firebase.AuthManager
import com.example.di.AppContainer
import com.example.domain.model.Product
import com.example.domain.model.UiState
import com.example.ui.screens.admin.AdminDashboardScreen
import com.example.ui.screens.admin.AdminViewModel
import com.example.ui.screens.auth.AnimatedBrandSplash
import com.example.ui.screens.auth.AuthScreen
import com.example.ui.screens.auth.OnboardingScreen
import com.example.ui.screens.cart.CartCheckoutViewModel
import com.example.ui.screens.cart.CartScreen
import com.example.ui.screens.cart.CheckoutScreen
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.home.HomeViewModel
import com.example.ui.screens.orders.OrderDetailScreen
import com.example.ui.screens.orders.OrdersScreen
import com.example.ui.screens.orders.OrdersViewModel
import com.example.ui.screens.product.ProductDetailScreen
import com.example.ui.screens.product.ProductDetailViewModel
import com.example.ui.screens.profile.AddressesScreen
import com.example.ui.screens.profile.NotificationsScreen
import com.example.ui.screens.profile.ProfileScreen
import com.example.ui.screens.profile.ProfileViewModel
import com.example.ui.screens.search.CatalogSearchScreen
import com.example.ui.screens.search.CatalogSearchViewModel
import com.example.ui.screens.wishlist.WishlistScreen
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

object MaisonRoutes {
    const val HOME = "home"
    const val CATALOG = "catalog?cat={cat}&tag={tag}"
    const val WISHLIST = "wishlist"
    const val CART = "cart"
    const val PROFILE = "profile"
    const val PRODUCT_DETAIL = "product/{productId}"
    const val CHECKOUT = "checkout"
    const val ORDERS = "orders"
    const val ORDER_DETAIL = "order/{orderId}"
    const val ADDRESSES = "addresses"
    const val NOTIFICATIONS = "notifications"
    const val ADMIN = "admin"

    fun catalog(categoryId: String? = null, filterTag: String? = null): String {
        val cat = Uri.encode(categoryId.orEmpty())
        val tag = Uri.encode(filterTag.orEmpty())
        return "catalog?cat=$cat&tag=$tag"
    }

    fun productDetail(productId: String): String = "product/${Uri.encode(productId)}"
    fun orderDetail(orderId: String): String = "order/${Uri.encode(orderId)}"
}

private data class TopLevelTab(
    val route: String,
    val baseRoute: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TopLevelTabs = listOf(
    TopLevelTab(MaisonRoutes.HOME, "home", "Atelier", Icons.Filled.Home, Icons.Outlined.Home),
    TopLevelTab(MaisonRoutes.catalog(), "catalog", "Discover", Icons.Filled.Search, Icons.Outlined.Search),
    TopLevelTab(MaisonRoutes.WISHLIST, "wishlist", "Saved", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
    TopLevelTab(MaisonRoutes.CART, "cart", "Bag", Icons.Filled.ShoppingBag, Icons.Outlined.ShoppingBag),
    TopLevelTab(MaisonRoutes.PROFILE, "profile", "Account", Icons.Filled.Person, Icons.Outlined.Person)
)

@Composable
fun AppNavigation(appContainer: AppContainer) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser by AuthManager.authStateFlow(appContainer.auth)
        .collectAsStateWithLifecycle(initialValue = appContainer.auth.currentUser)
    val onboardingDone by appContainer.preferencesRepository.onboardingDone
        .collectAsStateWithLifecycle(initialValue = true)

    var splashDone by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        AuthManager.attemptAutoSignIn(context)
    }

    if (!splashDone) {
        AnimatedBrandSplash(onFinished = { splashDone = true })
        return
    }

    if (currentUser == null) {
        if (!onboardingDone) {
            OnboardingScreen(
                onFinishOnboarding = {
                    scope.launch { appContainer.preferencesRepository.setOnboardingDone(true) }
                }
            )
        } else {
            AuthScreen(
                onReplayOnboarding = {
                    scope.launch { appContainer.preferencesRepository.setOnboardingDone(false) }
                },
                onAuthSuccess = { /* AuthStateListener triggers recomposition automatically */ }
            )
        }
        return
    }

    val signedInUser = currentUser!!
    key(signedInUser.uid) {
        AuthenticatedMaisonApp(
            user = signedInUser,
            appContainer = appContainer,
            onSignOut = {
                scope.launch { AuthManager.signOut(context) }
            }
        )
    }
}

@Composable
private fun AuthenticatedMaisonApp(
    user: FirebaseUser,
    appContainer: AppContainer,
    onSignOut: () -> Unit
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val snackbarHostState = remember { SnackbarHostState() }

    val homeViewModel: HomeViewModel = viewModel(
        key = "home_${user.uid}",
        factory = viewModelFactory {
            initializer {
                HomeViewModel(
                    db = appContainer.firestore,
                    currentUser = user,
                    catalogRepository = appContainer.catalogRepository,
                    cartWishlistRepository = appContainer.cartWishlistRepository,
                    userRepository = appContainer.userRepository,
                    preferencesRepository = appContainer.preferencesRepository
                )
            }
        }
    )

    val catalogViewModel: CatalogSearchViewModel = viewModel(
        key = "catalog_${user.uid}",
        factory = viewModelFactory {
            initializer {
                CatalogSearchViewModel(
                    currentUser = user,
                    catalogRepository = appContainer.catalogRepository,
                    cartWishlistRepository = appContainer.cartWishlistRepository,
                    preferencesRepository = appContainer.preferencesRepository
                )
            }
        }
    )

    val cartCheckoutViewModel: CartCheckoutViewModel = viewModel(
        key = "cart_${user.uid}",
        factory = viewModelFactory {
            initializer {
                CartCheckoutViewModel(
                    currentUser = user,
                    cartWishlistRepository = appContainer.cartWishlistRepository,
                    catalogRepository = appContainer.catalogRepository,
                    orderRepository = appContainer.orderRepository,
                    userRepository = appContainer.userRepository
                )
            }
        }
    )

    val ordersViewModel: OrdersViewModel = viewModel(
        key = "orders_${user.uid}",
        factory = viewModelFactory {
            initializer {
                OrdersViewModel(
                    currentUser = user,
                    orderRepository = appContainer.orderRepository
                )
            }
        }
    )

    val profileViewModel: ProfileViewModel = viewModel(
        key = "profile_${user.uid}",
        factory = viewModelFactory {
            initializer {
                ProfileViewModel(
                    currentUser = user,
                    userRepository = appContainer.userRepository,
                    cartWishlistRepository = appContainer.cartWishlistRepository,
                    preferencesRepository = appContainer.preferencesRepository
                )
            }
        }
    )

    val homeState by homeViewModel.homeState.collectAsStateWithLifecycle()
    val isAdmin by homeViewModel.isAdmin.collectAsStateWithLifecycle()
    val homeMessage by homeViewModel.actionMessage.collectAsStateWithLifecycle()
    val cartState by cartCheckoutViewModel.cartState.collectAsStateWithLifecycle()
    val profileState by profileViewModel.profileState.collectAsStateWithLifecycle()
    val wishlistState by profileViewModel.wishlistState.collectAsStateWithLifecycle()

    LaunchedEffect(homeMessage) {
        if (homeMessage != null) {
            snackbarHostState.showSnackbar(homeMessage!!)
            homeViewModel.clearMessage()
        }
    }

    val cartBadgeCount = (cartState as? UiState.Success)?.data?.items?.sumOf { it.quantity } ?: 0
    val showTopLevelChrome = currentRoute == MaisonRoutes.HOME ||
        currentRoute?.startsWith("catalog") == true ||
        currentRoute == MaisonRoutes.WISHLIST ||
        currentRoute == MaisonRoutes.CART ||
        currentRoute == MaisonRoutes.PROFILE

    val navigateToTab: (TopLevelTab) -> Unit = { tab ->
        if (tab.baseRoute == "catalog") {
            catalogViewModel.applyRoutePreset(null, null)
        }
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openCatalogPreset: (String?, String?) -> Unit = { catId, tag ->
        catalogViewModel.applyRoutePreset(catId, tag)
        navController.navigate(MaisonRoutes.catalog(catId, tag)) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = if (showTopLevelChrome && !isWideScreen) {
                WindowInsets.navigationBars
            } else {
                WindowInsets(0, 0, 0, 0)
            },
            bottomBar = {
                if (showTopLevelChrome && !isWideScreen) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        TopLevelTabs.forEach { tab ->
                            val selected = navBackStackEntry?.destination?.hierarchy?.any {
                                it.route == tab.route || it.route?.startsWith(tab.baseRoute) == true
                            } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab) },
                                icon = {
                                    if (tab.baseRoute == "cart" && cartBadgeCount > 0) {
                                        BadgedBox(badge = { Badge { Text(cartBadgeCount.coerceAtMost(99).toString()) } }) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("nav_tab_${tab.baseRoute}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopLevelChrome && isWideScreen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.statusBarsPadding()
                    ) {
                        Spacer(modifier = Modifier.weight(0.1f))
                        TopLevelTabs.forEach { tab ->
                            val selected = navBackStackEntry?.destination?.hierarchy?.any {
                                it.route == tab.route || it.route?.startsWith(tab.baseRoute) == true
                            } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab) },
                                icon = {
                                    if (tab.baseRoute == "cart" && cartBadgeCount > 0) {
                                        BadgedBox(badge = { Badge { Text(cartBadgeCount.coerceAtMost(99).toString()) } }) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("rail_tab_${tab.baseRoute}")
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = MaisonRoutes.HOME,
                    modifier = Modifier.weight(1f).fillMaxSize()
                ) {
                    composable(MaisonRoutes.HOME) {
                        HomeScreen(
                            state = homeState,
                            isAdmin = isAdmin,
                            isWideScreen = isWideScreen,
                            onOpenSearch = { cat, tag -> openCatalogPreset(cat, tag) },
                            onOpenProduct = { productId ->
                                navController.navigate(MaisonRoutes.productDetail(productId))
                            },
                            onToggleWishlist = { product, saved ->
                                homeViewModel.toggleWishlist(product, saved)
                            },
                            onOpenNotifications = {
                                navController.navigate(MaisonRoutes.NOTIFICATIONS)
                            },
                            onOpenAdminDashboard = {
                                navController.navigate(MaisonRoutes.ADMIN)
                            },
                            modifier = Modifier.statusBarsPadding()
                        )
                    }

                    composable(
                        route = MaisonRoutes.CATALOG,
                        arguments = listOf(
                            navArgument("cat") { type = NavType.StringType; defaultValue = "" },
                            navArgument("tag") { type = NavType.StringType; defaultValue = "" }
                        )
                    ) { backStack ->
                        val catArg = backStack.arguments?.getString("cat")?.takeIf { it.isNotBlank() }
                        val tagArg = backStack.arguments?.getString("tag")?.takeIf { it.isNotBlank() }
                        LaunchedEffect(catArg, tagArg) {
                            if (catArg != null || tagArg != null) {
                                catalogViewModel.applyRoutePreset(catArg, tagArg)
                            }
                        }
                        val catalogState by catalogViewModel.uiState.collectAsStateWithLifecycle()
                        CatalogSearchScreen(
                            state = catalogState,
                            isWideScreen = isWideScreen,
                            onQueryChange = catalogViewModel::updateQuery,
                            onSubmitSearch = catalogViewModel::submitSearch,
                            onClearHistory = catalogViewModel::clearHistory,
                            onUpdateFilter = catalogViewModel::updateFilter,
                            onResetFilters = catalogViewModel::resetFilters,
                            onOpenProduct = { productId ->
                                navController.navigate(MaisonRoutes.productDetail(productId))
                            },
                            onToggleWishlist = catalogViewModel::toggleWishlist,
                            onLoadMore = catalogViewModel::loadMore,
                            modifier = Modifier.statusBarsPadding()
                        )
                    }

                    composable(MaisonRoutes.WISHLIST) {
                        WishlistScreen(
                            state = wishlistState,
                            onOpenProduct = { productId ->
                                navController.navigate(MaisonRoutes.productDetail(productId))
                            },
                            onRemoveWishlist = { product: Product ->
                                homeViewModel.toggleWishlist(product, currentlySaved = true)
                            },
                            onExploreCatalog = { openCatalogPreset(null, null) },
                            modifier = Modifier.statusBarsPadding()
                        )
                    }

                    composable(MaisonRoutes.CART) {
                        val couponFeedback by cartCheckoutViewModel.couponFeedback.collectAsStateWithLifecycle()
                        CartScreen(
                            state = cartState,
                            couponFeedback = couponFeedback,
                            onUpdateQuantity = cartCheckoutViewModel::updateQuantity,
                            onRemoveItem = cartCheckoutViewModel::removeItem,
                            onApplyCoupon = cartCheckoutViewModel::applyCoupon,
                            onRemoveCoupon = cartCheckoutViewModel::removeCoupon,
                            onOpenProduct = { productId ->
                                navController.navigate(MaisonRoutes.productDetail(productId))
                            },
                            onExploreCatalog = { openCatalogPreset(null, null) },
                            onProceedToCheckout = {
                                cartCheckoutViewModel.clearCheckoutError()
                                navController.navigate(MaisonRoutes.CHECKOUT)
                            },
                            modifier = Modifier.statusBarsPadding()
                        )
                    }

                    composable(MaisonRoutes.PROFILE) {
                        val feedback by profileViewModel.feedback.collectAsStateWithLifecycle()
                        ProfileScreen(
                            state = profileState,
                            fallbackEmail = user.email.orEmpty(),
                            fallbackName = user.displayName ?: "Yam Fashion Client",
                            feedback = feedback,
                            onClearFeedback = profileViewModel::clearFeedback,
                            onUpdateProfile = profileViewModel::updateProfile,
                            onSetThemeMode = profileViewModel::setThemeMode,
                            onOpenOrders = { navController.navigate(MaisonRoutes.ORDERS) },
                            onOpenWishlist = {
                                navController.navigate(MaisonRoutes.WISHLIST) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                }
                            },
                            onOpenAddresses = { navController.navigate(MaisonRoutes.ADDRESSES) },
                            onOpenNotifications = { navController.navigate(MaisonRoutes.NOTIFICATIONS) },
                            onOpenAdminDashboard = { navController.navigate(MaisonRoutes.ADMIN) },
                            onSignOut = onSignOut,
                            modifier = Modifier.statusBarsPadding()
                        )
                    }

                    composable(
                        route = MaisonRoutes.PRODUCT_DETAIL,
                        arguments = listOf(navArgument("productId") { type = NavType.StringType })
                    ) { backStack ->
                        val productId = backStack.arguments?.getString("productId").orEmpty()
                        val detailVm: ProductDetailViewModel = viewModel(
                            key = "product_${user.uid}_$productId",
                            factory = viewModelFactory {
                                initializer {
                                    ProductDetailViewModel(
                                        productId = productId,
                                        currentUser = user,
                                        catalogRepository = appContainer.catalogRepository,
                                        cartWishlistRepository = appContainer.cartWishlistRepository,
                                        preferencesRepository = appContainer.preferencesRepository
                                    )
                                }
                            }
                        )
                        val detailState by detailVm.uiState.collectAsStateWithLifecycle()
                        val selectedSize by detailVm.selectedSize.collectAsStateWithLifecycle()
                        val selectedColor by detailVm.selectedColor.collectAsStateWithLifecycle()
                        val isSubmitting by detailVm.isSubmitting.collectAsStateWithLifecycle()
                        val feedback by detailVm.feedback.collectAsStateWithLifecycle()

                        ProductDetailScreen(
                            state = detailState,
                            selectedSize = selectedSize,
                            selectedColor = selectedColor,
                            isSubmitting = isSubmitting,
                            feedback = feedback,
                            onClearFeedback = detailVm::clearFeedback,
                            onSelectSize = detailVm::selectSize,
                            onSelectColor = detailVm::selectColor,
                            onBack = { navController.popBackStack() },
                            onAddToCart = { prod -> detailVm.addToCart(prod) },
                            onBuyNow = { prod ->
                                detailVm.addToCart(prod) {
                                    cartCheckoutViewModel.clearCheckoutError()
                                    navController.navigate(MaisonRoutes.CHECKOUT)
                                }
                            },
                            onToggleWishlist = detailVm::toggleWishlist,
                            onSubmitReview = detailVm::submitReview,
                            onOpenProduct = { nextId ->
                                navController.navigate(MaisonRoutes.productDetail(nextId))
                            }
                        )
                    }

                    composable(MaisonRoutes.CHECKOUT) {
                        val couponFeedback by cartCheckoutViewModel.couponFeedback.collectAsStateWithLifecycle()
                        val isPlacingOrder by cartCheckoutViewModel.isPlacingOrder.collectAsStateWithLifecycle()
                        val checkoutError by cartCheckoutViewModel.checkoutError.collectAsStateWithLifecycle()
                        val confirmedOrder by cartCheckoutViewModel.confirmedOrder.collectAsStateWithLifecycle()
                        val cartItems = (cartState as? UiState.Success)?.data?.items.orEmpty()

                        CheckoutScreen(
                            cartState = cartState,
                            defaultUserName = user.displayName ?: "",
                            couponFeedback = couponFeedback,
                            isPlacingOrder = isPlacingOrder,
                            checkoutError = checkoutError,
                            confirmedOrder = confirmedOrder,
                            onApplyCoupon = cartCheckoutViewModel::applyCoupon,
                            onPlaceOrder = { name, phone, street, city, district, instr, method, ref ->
                                cartCheckoutViewModel.placeOrder(
                                    customerName = name,
                                    phone = phone,
                                    streetAddress = street,
                                    city = city,
                                    district = district,
                                    deliveryInstructions = instr,
                                    cartItems = cartItems,
                                    paymentMethod = method,
                                    paymentReference = ref
                                )
                            },
                            onBack = {
                                cartCheckoutViewModel.clearConfirmedOrder()
                                navController.popBackStack()
                            },
                            onTrackConfirmedOrder = { orderId ->
                                cartCheckoutViewModel.clearConfirmedOrder()
                                navController.navigate(MaisonRoutes.orderDetail(orderId)) {
                                    popUpTo(MaisonRoutes.HOME)
                                }
                            },
                            onContinueShopping = {
                                cartCheckoutViewModel.clearConfirmedOrder()
                                navController.navigate(MaisonRoutes.HOME) {
                                    popUpTo(MaisonRoutes.HOME) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(MaisonRoutes.ORDERS) {
                        val ordersState by ordersViewModel.ordersState.collectAsStateWithLifecycle()
                        OrdersScreen(
                            state = ordersState,
                            onBack = { navController.popBackStack() },
                            onOpenOrder = { orderId ->
                                navController.navigate(MaisonRoutes.orderDetail(orderId))
                            }
                        )
                    }

                    composable(
                        route = MaisonRoutes.ORDER_DETAIL,
                        arguments = listOf(navArgument("orderId") { type = NavType.StringType })
                    ) { backStack ->
                        val orderId = backStack.arguments?.getString("orderId").orEmpty()
                        val orderState by remember(orderId) {
                            ordersViewModel.observeOrder(orderId)
                        }.collectAsStateWithLifecycle()
                        val actionMsg by ordersViewModel.actionMessage.collectAsStateWithLifecycle()

                        OrderDetailScreen(
                            state = orderState,
                            actionMessage = actionMsg,
                            onClearMessage = ordersViewModel::clearMessage,
                            onCancelOrder = ordersViewModel::cancelOrder,
                            onRequestReturn = ordersViewModel::requestReturn,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(MaisonRoutes.ADDRESSES) {
                        AddressesScreen(
                            state = profileState,
                            onSaveAddress = profileViewModel::saveAddress,
                            onDeleteAddress = profileViewModel::deleteAddress,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(MaisonRoutes.NOTIFICATIONS) {
                        NotificationsScreen(
                            state = profileState,
                            onMarkRead = profileViewModel::markNotificationRead,
                            onOpenOrder = { orderId ->
                                navController.navigate(MaisonRoutes.orderDetail(orderId))
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(MaisonRoutes.ADMIN) {
                        val adminVm: AdminViewModel = viewModel(
                            key = "admin_${user.uid}",
                            factory = viewModelFactory {
                                initializer {
                                    AdminViewModel(
                                        adminRepository = appContainer.adminRepository,
                                        catalogRepository = appContainer.catalogRepository
                                    )
                                }
                            }
                        )
                        val adminState by adminVm.dashboardState.collectAsStateWithLifecycle()
                        val feedback by adminVm.feedback.collectAsStateWithLifecycle()

                        AdminDashboardScreen(
                            state = adminState,
                            feedback = feedback,
                            onClearFeedback = adminVm::clearFeedback,
                            onInitializeCatalog = adminVm::initializeCatalog,
                            onSaveProduct = adminVm::saveProduct,
                            onDeleteProduct = adminVm::deleteProduct,
                            onSaveCategory = adminVm::saveCategory,
                            onDeleteCategory = adminVm::deleteCategory,
                            onUpdateOrderStatus = adminVm::updateOrderStatus,
                            onSaveCoupon = adminVm::saveCoupon,
                            onDeleteCoupon = adminVm::deleteCoupon,
                            onSaveBanner = adminVm::saveBanner,
                            onDeleteBanner = adminVm::deleteBanner,
                            onSaveSettings = adminVm::saveAppSettings,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
