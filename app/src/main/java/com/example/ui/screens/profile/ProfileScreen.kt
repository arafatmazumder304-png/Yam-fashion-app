package com.example.ui.screens.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.DeliveryAddress
import com.example.domain.model.NotificationItem
import com.example.domain.model.UiState
import com.example.ui.components.AtelierTopBar
import com.example.ui.components.EditorialImage
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.ProductGridSkeleton

@Composable
fun ProfileScreen(
    state: UiState<ProfileData>,
    fallbackEmail: String,
    fallbackName: String,
    feedback: String?,
    onClearFeedback: () -> Unit,
    onUpdateProfile: (String, String) -> Unit,
    onSetThemeMode: (String) -> Unit,
    onOpenOrders: () -> Unit,
    onOpenWishlist: () -> Unit,
    onOpenAddresses: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showEditDialog by remember { mutableStateOf(false) }
    var legalSheetTitle by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(feedback) {
        if (feedback != null) {
            snackbarHostState.showSnackbar(feedback)
            onClearFeedback()
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            AtelierTopBar(title = "Account")
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            when (state) {
                is UiState.Loading -> ProductGridSkeleton(modifier = Modifier.padding(top = 16.dp))
                is UiState.Error -> ErrorStateView(message = state.message)
                is UiState.Success -> {
                    val data = state.data
                    val profile = data.profile
                    val name = profile?.displayName?.ifBlank { fallbackName } ?: fallbackName
                    val email = profile?.email?.ifBlank { fallbackEmail } ?: fallbackEmail

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Profile Card
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    if (!profile?.photoUrl.isNullOrBlank()) {
                                        EditorialImage(
                                            imageSource = profile!!.photoUrl,
                                            contentDescription = name,
                                            modifier = Modifier.size(56.dp).clip(CircleShape)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = name.take(1).uppercase(),
                                                style = MaterialTheme.typography.headlineMedium,
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(name, style = MaterialTheme.typography.titleLarge)
                                        Text(
                                            text = email,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (!profile?.phone.isNullOrBlank()) {
                                            Text(
                                                text = profile!!.phone,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.tertiary
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { showEditDialog = true },
                                        modifier = Modifier.testTag("edit_profile_button")
                                    ) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Edit profile")
                                    }
                                }
                            }
                        }

                        // Admin Portal Entry (Strictly shown to verified admin)
                        if (data.isAdmin) {
                            item {
                                Surface(
                                    onClick = onOpenAdminDashboard,
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("open_admin_dashboard")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Outlined.AdminPanelSettings,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.tertiary
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column {
                                                Text(
                                                    text = "ADMIN ATELIER DASHBOARD",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onPrimary
                                                )
                                                Text(
                                                    text = "Catalog, inventory, orders, coupons & analytics",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                                                )
                                            }
                                        }
                                        Icon(
                                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                            }
                        }

                        // Shopping & Account Menu
                        item {
                            ProfileMenuRow(
                                icon = Icons.Outlined.ReceiptLong,
                                title = "Order History & Tracking",
                                subtitle = "View shipments, invoices, cancel or request returns",
                                onClick = onOpenOrders,
                                testTag = "profile_orders_row"
                            )
                            ProfileMenuRow(
                                icon = Icons.Outlined.FavoriteBorder,
                                title = "Saved Wishlist",
                                subtitle = "Manage your saved atelier pieces",
                                onClick = onOpenWishlist,
                                testTag = "profile_wishlist_row"
                            )
                            ProfileMenuRow(
                                icon = Icons.Outlined.LocationOn,
                                title = "Delivery Addresses",
                                subtitle = "${data.addresses.size} saved shipping destination(s)",
                                onClick = onOpenAddresses,
                                testTag = "profile_addresses_row"
                            )
                            val unread = data.notifications.count { !it.read }
                            ProfileMenuRow(
                                icon = Icons.Outlined.Notifications,
                                title = "Notifications",
                                subtitle = if (unread > 0) "$unread unread update(s)" else "All caught up",
                                onClick = onOpenNotifications,
                                testTag = "profile_notifications_row"
                            )
                        }

                        // Appearance Mode Selector
                        item {
                            Surface(
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.DarkMode, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Appearance", style = MaterialTheme.typography.titleSmall)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("SYSTEM" to "System", "LIGHT" to "Light", "DARK" to "Dark").forEach { (key, label) ->
                                            FilterChip(
                                                selected = data.themeMode == key,
                                                onClick = { onSetThemeMode(key) },
                                                label = { Text(label) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Support & Legal
                        item {
                            ProfileMenuRow(
                                icon = Icons.AutoMirrored.Outlined.HelpOutline,
                                title = "Help & Concierge Support",
                                subtitle = "Sizing guidance, returns & order care",
                                onClick = { legalSheetTitle = "Help & Support" }
                            )
                            ProfileMenuRow(
                                icon = Icons.Outlined.PrivacyTip,
                                title = "Privacy Policy",
                                subtitle = "How Yam Fashion protects your personal data",
                                onClick = { legalSheetTitle = "Privacy Policy" }
                            )
                            ProfileMenuRow(
                                icon = Icons.Outlined.Description,
                                title = "Terms & Conditions",
                                subtitle = "Purchase, payment verification & return policy",
                                onClick = { legalSheetTitle = "Terms & Conditions" }
                            )
                        }

                        item {
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = onSignOut,
                                shape = MaterialTheme.shapes.extraSmall,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("SIGN OUT", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    if (showEditDialog) {
                        var editName by remember { mutableStateOf(name) }
                        var editPhone by remember { mutableStateOf(profile?.phone.orEmpty()) }
                        AlertDialog(
                            onDismissRequest = { showEditDialog = false },
                            title = { Text("Edit Profile") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = editName,
                                        onValueChange = { editName = it },
                                        label = { Text("Display Name") },
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = editPhone,
                                        onValueChange = { editPhone = it },
                                        label = { Text("Phone Number") },
                                        singleLine = true
                                    )
                                }
                            },
                            confirmButton = {
                                Button(onClick = {
                                    onUpdateProfile(editName, editPhone)
                                    showEditDialog = false
                                }) { Text("SAVE") }
                            },
                            dismissButton = {
                                TextButton(onClick = { showEditDialog = false }) { Text("CANCEL") }
                            }
                        )
                    }

                    if (legalSheetTitle != null) {
                        val content = when (legalSheetTitle) {
                            "Help & Support" -> "Atelier Concierge is available daily from 9:00 AM – 10:00 PM.\n\nEmail: concierge@yamfashion.shop\nPhone: +880 1700-000000\n\nEligible orders can be cancelled while Pending or Confirmed, and returns may be requested within 14 days of delivery."
                            "Privacy Policy" -> "Yam Fashion collects only the profile, delivery address, and order details necessary to fulfill your purchases. All customer PII is isolated behind user-scoped Cloud Firestore security rules and Google Sign-In authentication."
                            else -> "All prices are verified server-side prior to order placement. Online mobile wallet and gateway payments (bKash, Nagad, SSLCommerz) enter Awaiting Verification until confirmed by trusted backend callbacks."
                        }
                        AlertDialog(
                            onDismissRequest = { legalSheetTitle = null },
                            title = { Text(legalSheetTitle!!) },
                            text = { Text(content, style = MaterialTheme.typography.bodyMedium) },
                            confirmButton = {
                                TextButton(onClick = { legalSheetTitle = null }) { Text("CLOSE") }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
fun AddressesScreen(
    state: UiState<ProfileData>,
    onSaveAddress: (DeliveryAddress) -> Unit,
    onDeleteAddress: (String) -> Unit,
    onBack: () -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            Column {
                AtelierTopBar(
                    title = "Delivery Addresses",
                    onBack = onBack,
                    actions = {
                        TextButton(
                            onClick = { showAddDialog = true },
                            modifier = Modifier.testTag("add_address_button")
                        ) {
                            Text("ADD NEW", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            }
        }
    ) { innerPadding ->
        when (state) {
            is UiState.Loading -> ProductGridSkeleton(modifier = Modifier.padding(innerPadding).padding(top = 16.dp))
            is UiState.Error -> ErrorStateView(message = state.message, modifier = Modifier.padding(innerPadding))
            is UiState.Success -> {
                val addresses = state.data.addresses
                if (addresses.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Outlined.LocationOn,
                        title = "No Saved Addresses",
                        subtitle = "Save a shipping destination for seamless one-tap checkout.",
                        actionLabel = "Add Address",
                        onAction = { showAddDialog = true },
                        modifier = Modifier.padding(innerPadding)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(innerPadding),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(addresses, key = { it.id }) { addr ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(addr.label.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                                            if (addr.defaultAddress) {
                                                Text("DEFAULT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                        Text("${addr.recipientName} • ${addr.phone}", style = MaterialTheme.typography.titleSmall)
                                        Text("${addr.streetAddress}, ${addr.city}, ${addr.district}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    IconButton(onClick = { onDeleteAddress(addr.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete address")
                                    }
                                }
                            }
                        }
                    }
                }

                if (showAddDialog) {
                    var label by remember { mutableStateOf("Home") }
                    var recipient by remember { mutableStateOf("") }
                    var phone by remember { mutableStateOf("") }
                    var street by remember { mutableStateOf("") }
                    var city by remember { mutableStateOf("") }
                    var district by remember { mutableStateOf("") }
                    var isDefault by remember { mutableStateOf(true) }

                    AlertDialog(
                        onDismissRequest = { showAddDialog = false },
                        title = { Text("New Delivery Address") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label (Home / Office)") }, singleLine = true)
                                OutlinedTextField(value = recipient, onValueChange = { recipient = it }, label = { Text("Recipient Name") }, singleLine = true)
                                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, singleLine = true)
                                OutlinedTextField(value = street, onValueChange = { street = it }, label = { Text("Street Address") })
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, modifier = Modifier.weight(1f), singleLine = true)
                                    OutlinedTextField(value = district, onValueChange = { district = it }, label = { Text("District") }, modifier = Modifier.weight(1f), singleLine = true)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked = isDefault, onCheckedChange = { isDefault = it })
                                    Text("Set as default address", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    onSaveAddress(
                                        DeliveryAddress(
                                            label = label,
                                            recipientName = recipient,
                                            phone = phone,
                                            streetAddress = street,
                                            city = city,
                                            district = district,
                                            defaultAddress = isDefault
                                        )
                                    )
                                    showAddDialog = false
                                },
                                enabled = recipient.isNotBlank() && phone.length >= 5 && street.length >= 3 && city.isNotBlank() && district.isNotBlank()
                            ) { Text("SAVE") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showAddDialog = false }) { Text("CANCEL") }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(
    state: UiState<ProfileData>,
    onMarkRead: (String) -> Unit,
    onOpenOrder: (String) -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            Column {
                AtelierTopBar(title = "Notifications", onBack = onBack)
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            }
        }
    ) { innerPadding ->
        when (state) {
            is UiState.Loading -> ProductGridSkeleton(modifier = Modifier.padding(innerPadding).padding(top = 16.dp))
            is UiState.Error -> ErrorStateView(message = state.message, modifier = Modifier.padding(innerPadding))
            is UiState.Success -> {
                val items = state.data.notifications
                if (items.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Outlined.Notifications,
                        title = "No Updates Yet",
                        subtitle = "Order confirmations, shipping milestones, and private drops appear here.",
                        modifier = Modifier.padding(innerPadding)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(innerPadding),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(items, key = { it.id }) { notif: NotificationItem ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = if (notif.read) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (!notif.read) onMarkRead(notif.id)
                                        if (notif.orderId.isNotBlank()) onOpenOrder(notif.orderId)
                                    }
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = notif.title,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = if (notif.read) FontWeight.Medium else FontWeight.Bold
                                            )
                                        )
                                        if (!notif.read) {
                                            Text("NEW", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                        }
                                    }
                                    Text(notif.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
