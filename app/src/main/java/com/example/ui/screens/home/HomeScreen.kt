package com.example.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.Banner
import com.example.domain.model.Category
import com.example.domain.model.Product
import com.example.domain.model.UiState
import com.example.ui.components.EditorialImage
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.ProductCard
import com.example.ui.components.ProductGridSkeleton
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.ElegantBeige
import com.example.ui.theme.PureWhite

@Composable
fun HomeScreen(
    state: UiState<HomeFeedData>,
    isAdmin: Boolean,
    isWideScreen: Boolean,
    onOpenSearch: (categoryId: String?, filterTag: String?) -> Unit,
    onOpenProduct: (String) -> Unit,
    onToggleWishlist: (Product, Boolean) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        // Editorial Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "YAM FASHION",
                    style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 3.sp),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "ATELIER COLLECTION",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isAdmin) {
                    IconButton(
                        onClick = onOpenAdminDashboard,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_admin_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AdminPanelSettings,
                            contentDescription = "Open Admin Atelier",
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
                IconButton(
                    onClick = { onOpenSearch(null, null) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("home_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Search catalog"
                    )
                }
                IconButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("home_notifications_button")
                ) {
                    val unread = (state as? UiState.Success)?.data?.unreadNotificationsCount ?: 0
                    BadgedBox(
                        badge = {
                            if (unread > 0) {
                                Badge { Text(unread.coerceAtMost(9).toString()) }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = "Notifications"
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        when (state) {
            is UiState.Loading -> ProductGridSkeleton(modifier = Modifier.padding(top = 16.dp))
            is UiState.Error -> ErrorStateView(message = state.message)
            is UiState.Success -> {
                val feed = state.data
                if (feed.allProducts.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Outlined.Checkroom,
                        title = "Collection Curating",
                        subtitle = if (isAdmin) {
                            "Your storefront catalog is empty. Open Admin Atelier to publish collections."
                        } else {
                            "New Yam Fashion pieces are being prepared by our atelier. Check back shortly."
                        },
                        actionLabel = if (isAdmin) "Open Admin Atelier" else "Browse Filters",
                        onAction = { if (isAdmin) onOpenAdminDashboard() else onOpenSearch(null, null) }
                    )
                } else {
                    HomeFeedContent(
                        feed = feed,
                        isWideScreen = isWideScreen,
                        onOpenSearch = onOpenSearch,
                        onOpenProduct = onOpenProduct,
                        onToggleWishlist = onToggleWishlist
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeFeedContent(
    feed: HomeFeedData,
    isWideScreen: Boolean,
    onOpenSearch: (categoryId: String?, filterTag: String?) -> Unit,
    onOpenProduct: (String) -> Unit,
    onToggleWishlist: (Product, Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // 1. Promotional Banner Carousel
        if (feed.banners.isNotEmpty()) {
            item {
                PromotionalBannerCarousel(
                    banners = feed.banners,
                    onBannerClick = { banner ->
                        onOpenSearch(banner.targetCategoryId.takeIf { it.isNotBlank() }, null)
                    }
                )
            }
        }

        // 2. Quick Categories & Editorial Pills (Men, Women, Kids, Shoes, Accessories, New Arrivals, Sale)
        item {
            Spacer(modifier = Modifier.height(20.dp))
            SectionHeader(
                title = "Shop by Department",
                actionLabel = "All",
                onAction = { onOpenSearch(null, null) }
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    QuickFilterChip(
                        label = "New Arrivals",
                        highlighted = true,
                        onClick = { onOpenSearch(null, "NEW") }
                    )
                }
                item {
                    QuickFilterChip(
                        label = "Sale",
                        highlighted = true,
                        onClick = { onOpenSearch(null, "SALE") }
                    )
                }
                items(feed.categories, key = { it.id }) { category ->
                    QuickFilterChip(
                        label = category.name,
                        highlighted = false,
                        onClick = { onOpenSearch(category.id, null) }
                    )
                }
            }
        }

        // 3. Featured Collections Lookbook Cards (Women / Men / Accessories)
        item {
            Spacer(modifier = Modifier.height(24.dp))
            SectionHeader(
                title = "Featured Collections",
                actionLabel = "Explore",
                onAction = { onOpenSearch(null, null) }
            )
            Spacer(modifier = Modifier.height(12.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(feed.categories.take(4), key = { "col_${it.id}" }) { cat ->
                    FeaturedCollectionCard(
                        category = cat,
                        onClick = { onOpenSearch(cat.id, null) }
                    )
                }
            }
        }

        // 4. Flash Sale Section
        if (feed.settings.flashSaleActive && feed.flashSaleProducts.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(26.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = MaterialTheme.shapes.small
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Bolt,
                                contentDescription = null,
                                tint = ElegantBeige,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = feed.settings.flashSaleTitle.uppercase(),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = PureWhite
                                )
                                Text(
                                    text = "Limited atelier markdowns up to 35% off",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PureWhite.copy(alpha = 0.78f)
                                )
                            }
                        }
                        TextButton(onClick = { onOpenSearch(null, "SALE") }) {
                            Text("SHOP SALE", style = MaterialTheme.typography.labelMedium, color = ElegantBeige)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                ProductCarouselRow(
                    products = feed.flashSaleProducts,
                    wishlistIds = feed.wishlistProductIds,
                    onOpenProduct = onOpenProduct,
                    onToggleWishlist = onToggleWishlist
                )
            }
        }

        // 5. New Arrivals
        item {
            Spacer(modifier = Modifier.height(26.dp))
            SectionHeader(
                title = "New Arrivals",
                actionLabel = "View All",
                onAction = { onOpenSearch(null, "NEW") }
            )
            Spacer(modifier = Modifier.height(12.dp))
            ProductCarouselRow(
                products = feed.newArrivals,
                wishlistIds = feed.wishlistProductIds,
                onOpenProduct = onOpenProduct,
                onToggleWishlist = onToggleWishlist
            )
        }

        // 6. Trending Products (2-col or 3-col adaptive grid)
        item {
            Spacer(modifier = Modifier.height(26.dp))
            SectionHeader(
                title = "Trending Now",
                actionLabel = "View All",
                onAction = { onOpenSearch(null, null) }
            )
            Spacer(modifier = Modifier.height(12.dp))
            val columns = if (isWideScreen) 3 else 2
            val chunked = feed.trendingProducts.chunked(columns)
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                chunked.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowItems.forEach { product ->
                            val isSaved = product.id in feed.wishlistProductIds
                            ProductCard(
                                product = product,
                                isWishlisted = isSaved,
                                onProductClick = onOpenProduct,
                                onToggleWishlist = { onToggleWishlist(it, isSaved) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(columns - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // 7. Best Sellers
        item {
            Spacer(modifier = Modifier.height(28.dp))
            SectionHeader(
                title = "Best Sellers",
                actionLabel = "Shop All",
                onAction = { onOpenSearch(null, "BEST") }
            )
            Spacer(modifier = Modifier.height(12.dp))
            ProductCarouselRow(
                products = feed.bestSellers,
                wishlistIds = feed.wishlistProductIds,
                onOpenProduct = onOpenProduct,
                onToggleWishlist = onToggleWishlist
            )
        }

        // 8. Personalized Recommendations
        if (feed.recommendedProducts.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(28.dp))
                SectionHeader(
                    title = "Curated For You",
                    actionLabel = "Refine",
                    onAction = { onOpenSearch(null, null) }
                )
                Spacer(modifier = Modifier.height(12.dp))
                ProductCarouselRow(
                    products = feed.recommendedProducts,
                    wishlistIds = feed.wishlistProductIds,
                    onOpenProduct = onOpenProduct,
                    onToggleWishlist = onToggleWishlist
                )
            }
        }

        // 9. Recently Viewed
        if (feed.recentlyViewedProducts.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(28.dp))
                SectionHeader(
                    title = "Recently Viewed",
                    actionLabel = null,
                    onAction = {}
                )
                Spacer(modifier = Modifier.height(12.dp))
                ProductCarouselRow(
                    products = feed.recentlyViewedProducts,
                    wishlistIds = feed.wishlistProductIds,
                    onOpenProduct = onOpenProduct,
                    onToggleWishlist = onToggleWishlist
                )
            }
        }
    }
}

@Composable
private fun PromotionalBannerCarousel(
    banners: List<Banner>,
    onBannerClick: (Banner) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { banners.size })
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { index ->
            val banner = banners[index]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { onBannerClick(banner) }
                    .testTag("hero_banner_${banner.id}")
            ) {
                EditorialImage(
                    imageSource = banner.imageUrl,
                    contentDescription = banner.title,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.78f),
                                    Color.Black.copy(alpha = 0.35f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(20.dp)
                        .fillMaxWidth(0.75f)
                ) {
                    if (banner.badgeText.isNotBlank()) {
                        Surface(
                            color = ElegantBeige,
                            shape = MaterialTheme.shapes.extraSmall
                        ) {
                            Text(
                                text = banner.badgeText.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepBlack,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    Text(
                        text = banner.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = PureWhite
                    )
                    if (banner.subtitle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = banner.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.85f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { onBannerClick(banner) },
                        shape = MaterialTheme.shapes.extraSmall,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PureWhite,
                            contentColor = DeepBlack
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Text("EXPLORE EDIT", style = MaterialTheme.typography.labelMedium)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        if (banners.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(18.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                repeat(banners.size) { i ->
                    Box(
                        modifier = Modifier
                            .size(if (pagerState.currentPage == i) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (pagerState.currentPage == i) ElegantBeige else PureWhite.copy(alpha = 0.45f))
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String?,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (actionLabel != null) {
            TextButton(onClick = onAction) {
                Text(
                    text = actionLabel.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
        }
    }
}

@Composable
private fun QuickFilterChip(
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraSmall,
        color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            1.dp,
            if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .height(40.dp)
            .testTag("category_chip_${label.lowercase().replace(" ", "_")}")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = if (highlighted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun FeaturedCollectionCard(
    category: Category,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(154.dp)
            .aspectRatio(0.75f)
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .testTag("collection_card_${category.id}")
    ) {
        EditorialImage(
            imageSource = category.imageKey,
            contentDescription = category.name,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
        ) {
            Text(
                text = category.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = PureWhite
            )
            Text(
                text = "SHOP EDIT",
                style = MaterialTheme.typography.labelSmall,
                color = ElegantBeige
            )
        }
    }
}

@Composable
private fun ProductCarouselRow(
    products: List<Product>,
    wishlistIds: Set<String>,
    onOpenProduct: (String) -> Unit,
    onToggleWishlist: (Product, Boolean) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(products, key = { it.id }) { product ->
            val isSaved = product.id in wishlistIds
            ProductCard(
                product = product,
                isWishlisted = isSaved,
                onProductClick = onOpenProduct,
                onToggleWishlist = { onToggleWishlist(it, isSaved) },
                modifier = Modifier.width(166.dp)
            )
        }
    }
}
