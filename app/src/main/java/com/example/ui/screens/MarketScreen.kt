package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MarketCategoryCatalog
import com.example.data.ServiceCategory
import com.example.data.local.AppConfigEntity
import com.example.data.local.CatalogItemEntity
import com.example.data.local.MarketInquiryEntity
import com.example.data.local.MarketListingEntity
import com.example.data.local.ServiceOrderEntity
import com.example.ui.strings.AppLanguage
import com.example.ui.strings.LocalAppStrings
import com.example.ui.theme.FarmButtons
import com.example.ui.theme.SvTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketScreen(
    currentUserId: String,
    isAdmin: Boolean,
    appConfig: AppConfigEntity?,
    defaultName: String,
    defaultCounty: String,
    defaultPhone: String,
    defaultEmail: String,
    listings: List<MarketListingEntity>,
    myInquiries: List<MarketInquiryEntity>,
    myOrders: List<ServiceOrderEntity> = emptyList(),
    activeReceiptText: String? = null,
    onDismissReceipt: () -> Unit = {},
    onCreateListing: (
        title: String,
        category: String,
        priceKsh: Int,
        unit: String,
        county: String,
        description: String,
        localPhotoUri: String,
        listingFeeRef: String,
        privateSellerName: String,
        privateSellerPhone: String,
        privateSellerEmail: String,
    ) -> Unit,
    onRetryUploadListing: (MarketListingEntity) -> Unit = {},
    onRecordView: (MarketListingEntity) -> Unit,
    onSubmitInquiry: (
        listing: MarketListingEntity,
        buyerName: String,
        buyerPhone: String,
        buyerLocation: String,
        quantity: Int,
        notes: String,
    ) -> Unit,
    onToggleSold: (MarketListingEntity) -> Unit,
    onDeleteListing: (String) -> Unit,
    webProducts: List<CatalogItemEntity> = emptyList(),
    isRefreshing: Boolean = false,
    onSyncWebProducts: () -> Unit = {},
    onRefreshMarket: () -> Unit = {},
    onRefreshOrders: () -> Unit = {},
    onPlaceShopOrder: (
        item: CatalogItemEntity,
        quantity: Int,
        phone: String,
        location: String,
        notes: String,
    ) -> Unit = { _, _, _, _, _ -> },
    onFetchReceipt: (ServiceOrderEntity) -> Unit = {},
    onDeleteOrder: (String) -> Unit = {},
    onRetryOrder: (ServiceOrderEntity) -> Unit = {},
) {
    val context = LocalContext.current
    val isSw = LocalAppStrings.current.lang == AppLanguage.SW

    val commissionPct = appConfig?.commissionRatePct ?: 10
    val freeLimit = appConfig?.freeListingLimit ?: 2
    val paidFeeKsh = appConfig?.paidListingFeeKsh ?: 500
    val paybill = appConfig?.mpesaPaybill.orEmpty()
    val instructions = appConfig?.paymentInstructions.orEmpty()
    val supportEmail = appConfig?.supportEmail.orEmpty()
    val terms = appConfig?.brokerTerms.orEmpty()

    // 4 Market tabs:
    // 0: Incubators & Spares (VoltGo Django Shop)
    // 1: Farmers Market (Approved ACTIVE farmer listings)
    // 2: My Postings (Seller queue synced with Django /admin/market/)
    // 3: My Orders (Shop orders + Farmers Market orders)
    var subTab by remember { mutableIntStateOf(0) }
    var shopSearch by remember { mutableStateOf("") }
    var shopCategoryFilter by remember { mutableStateOf("ALL") }
    var marketSearch by remember { mutableStateOf("") }
    var marketCategoryFilter by remember { mutableStateOf("ALL") }

    var showCreateSheet by remember { mutableStateOf(false) }
    var showHowItWorks by remember { mutableStateOf(false) }
    var quickOrderItem by remember { mutableStateOf<CatalogItemEntity?>(null) }
    var viewingListing by remember { mutableStateOf<MarketListingEntity?>(null) }
    var inquiryListing by remember { mutableStateOf<MarketListingEntity?>(null) }

    LaunchedEffect(Unit) {
        onSyncWebProducts()
    }

    val myListings = remember(listings, currentUserId) {
        listings.filter { it.sellerId == currentUserId }
    }
    val freeSlotsUsed = remember(myListings) {
        myListings.count { it.isFreeQuotaSlot && !it.status.equals("REJECTED", ignoreCase = true) }
    }
    val freeSlotsLeft = (freeLimit - freeSlotsUsed).coerceAtLeast(0)

    val activeFarmersListings = remember(listings, marketCategoryFilter, marketSearch) {
        val q = marketSearch.trim().lowercase()
        listings.filter { item ->
            item.status.equals("ACTIVE", ignoreCase = true) &&
                (marketCategoryFilter == "ALL" || item.category.equals(marketCategoryFilter, ignoreCase = true)) &&
                (q.isBlank() ||
                    item.title.lowercase().contains(q) ||
                    item.description.lowercase().contains(q) ||
                    item.county.lowercase().contains(q))
        }
    }

    val shopCategories = remember {
        listOf(
            "ALL" to Pair("All", "Zote"),
            ServiceCategory.INCUBATOR.code to Pair("Incubators", "Mashine"),
            ServiceCategory.SPARE_PART.code to Pair("Spare Parts", "Vipuri"),
            ServiceCategory.DRINKERS_FEEDERS.code to Pair("Drinkers & Feeders", "Maji & Chakula"),
            ServiceCategory.FEEDS.code to Pair("Feeds", "Chakula cha Kuku"),
            ServiceCategory.POULTRY_EQUIPMENT.code to Pair("Poultry Gear", "Vifaa vya Kuku"),
            ServiceCategory.BACKUP_POWER.code to Pair("Power & Solar", "Umeme & Sola"),
            ServiceCategory.EGGS.code to Pair("Eggs", "Mayai"),
        )
    }

    val filteredWebProducts = remember(webProducts, shopCategoryFilter, shopSearch) {
        val q = shopSearch.trim().lowercase()
        webProducts.filter { item ->
            val catCode = ServiceCategory.fromCode(item.category).code
            item.isActive &&
                (shopCategoryFilter == "ALL" || catCode == shopCategoryFilter) &&
                (q.isBlank() ||
                    item.name.lowercase().contains(q) ||
                    item.swName.lowercase().contains(q) ||
                    item.description.lowercase().contains(q))
        }
    }

    val tabTitles = listOf(
        if (isSw) "Mashine & Vipuri" else "Incubators & Spares",
        if (isSw) "Soko la Wakulima" else "Farmers Market",
        if (isSw) "Matangazo Yangu (${myListings.size})" else "My Postings (${myListings.size})",
        if (isSw) "Oda Zangu (${myOrders.size + myInquiries.size})" else "My Orders (${myOrders.size + myInquiries.size})",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Header strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isSw) "Soko la VoltGo" else "VoltGo Market",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = if (isSw) "Duka Rasmi & Soko la Wakulima" else "Official Shop & Verified Farmers Market",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(
                onClick = { showHowItWorks = true },
                modifier = Modifier.height(48.dp).testTag("market_how_it_works_button"),
            ) {
                Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isSw) "Mwongozo" else "Guide")
            }
        }

        // Scrollable 4-tab bar
        PrimaryScrollableTabRow(
            selectedTabIndex = subTab,
            edgePadding = 12.dp,
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            tabTitles.forEachIndexed { index, title ->
                Tab(
                    selected = subTab == index,
                    onClick = {
                        subTab = index
                        when (index) {
                            0 -> onSyncWebProducts()
                            1, 2 -> onRefreshMarket()
                            3 -> onRefreshOrders()
                        }
                    },
                    text = {
                        Text(
                            text = title,
                            maxLines = 1,
                            fontWeight = if (subTab == index) FontWeight.Bold else FontWeight.Medium,
                        )
                    },
                    modifier = Modifier.testTag("market_tab_$index"),
                )
            }
        }

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                when (subTab) {
                    0 -> onSyncWebProducts()
                    1, 2 -> onRefreshMarket()
                    3 -> onRefreshOrders()
                }
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (subTab) {
                    // ─── TAB 1: INCUBATORS & SPARES (VoltGo Django Shop) ───
                    0 -> {
                        item {
                            OutlinedTextField(
                                value = shopSearch,
                                onValueChange = { shopSearch = it },
                                placeholder = {
                                    Text(
                                        if (isSw) "Tafuta mashine, vipuri, chakula..." else "Search incubators, spares, feeds, drinkers...",
                                    )
                                },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("market_shop_search"),
                            )
                        }
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                shopCategories.forEach { (code, labels) ->
                                    FilterChip(
                                        selected = shopCategoryFilter == code,
                                        onClick = { shopCategoryFilter = code },
                                        label = { Text(if (isSw) labels.second else labels.first) },
                                        colors = FarmButtons.filterChipColors(),
                                        modifier = Modifier.testTag("market_shop_cat_${code.lowercase()}"),
                                    )
                                }
                            }
                        }

                        if (filteredWebProducts.isEmpty()) {
                            item {
                                MarketEmptyCard(
                                    title = if (isSw) "Hakuna bidhaa zilizopatikana" else "No shop items available",
                                    body = if (isSw) {
                                        "Bidhaa zote (mashine, vipuri, chakula na vyombo vya maji) hupakiwa kutoka seva ya VoltGo. Vuta chini kusasisha."
                                    } else {
                                        "Products (incubators, spare parts, feeds, drinkers & solar backups) sync live from the VoltGo Django shop. Pull down or tap Sync."
                                    },
                                    actionLabel = if (isSw) "Sasisha Duka" else "Sync Shop",
                                    onAction = onSyncWebProducts,
                                    testTag = "market_shop_sync_empty",
                                )
                            }
                        } else {
                            items(filteredWebProducts, key = { "shop_${it.id}" }) { item ->
                                WebProductMarketCard(
                                    item = item,
                                    isSw = isSw,
                                    onBuy = { quickOrderItem = item },
                                )
                            }
                        }
                    }

                    // ─── TAB 2: FARMERS MARKET (Only Django-approved ACTIVE listings) ───
                    1 -> {
                        item {
                            OutlinedTextField(
                                value = marketSearch,
                                onValueChange = { marketSearch = it },
                                placeholder = {
                                    Text(if (isSw) "Tafuta vifaranga, mayai, chakula, kaunti..." else "Search chicks, eggs, feeds, county...")
                                },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("market_farmers_search"),
                            )
                        }
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterChip(
                                    selected = marketCategoryFilter == "ALL",
                                    onClick = { marketCategoryFilter = "ALL" },
                                    label = { Text(if (isSw) "Zote" else "All") },
                                    colors = FarmButtons.filterChipColors(),
                                    modifier = Modifier.testTag("market_cat_all"),
                                )
                                MarketCategoryCatalog.ALL.forEach { cat ->
                                    FilterChip(
                                        selected = marketCategoryFilter == cat.code,
                                        onClick = { marketCategoryFilter = cat.code },
                                        label = { Text(if (isSw) cat.labelSw else cat.labelEn) },
                                        colors = FarmButtons.filterChipColors(),
                                        modifier = Modifier.testTag("market_cat_${cat.code.lowercase()}"),
                                    )
                                }
                            }
                        }

                        if (activeFarmersListings.isEmpty()) {
                            item {
                                MarketEmptyCard(
                                    title = if (isSw) "Hakuna bidhaa zilizoidhinishwa bado" else "No verified farmer listings yet",
                                    body = if (isSw) {
                                        "Bidhaa za wakulima huonekana hapa baada ya kuidhinishwa kwenye Django /admin/market/. Unaweza pia kuweka bidhaa yako sasa."
                                    } else {
                                        "Farmer items appear here once approved in Django /admin/market/. Have chicks, incubators, feeds, or drinkers to sell? Post yours now."
                                    },
                                    actionLabel = if (isSw) "Weka Bidhaa" else "Post an Item",
                                    onAction = {
                                        subTab = 2
                                        showCreateSheet = true
                                    },
                                    testTag = "market_farmers_post_cta",
                                )
                            }
                        } else {
                            items(activeFarmersListings, key = { "mkt_${it.id}" }) { listing ->
                                MarketListingCard(
                                    listing = listing,
                                    isMine = listing.sellerId == currentUserId,
                                    isSw = isSw,
                                    onView = {
                                        onRecordView(listing)
                                        viewingListing = listing
                                    },
                                    onBuy = { inquiryListing = listing },
                                    onToggleSold = { onToggleSold(listing) },
                                    onRetryUpload = { onRetryUploadListing(listing) },
                                    onDelete = { onDeleteListing(listing.id) },
                                    onShare = {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                "VoltGo Verified Market\n${listing.title} — KSh ${listing.priceKsh}/${listing.unit}\nLocation: ${listing.county}\nOrder safely through Linda Mayai Incubator App.",
                                            )
                                        }
                                        context.startActivity(Intent.createChooser(share, "Share listing"))
                                    },
                                )
                            }
                        }
                    }

                    // ─── TAB 3: MY POSTINGS (Submitted to Django /admin/market/) ───
                    2 -> {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = if (isSw) "Uza Kupitia VoltGo" else "Sell Through VoltGo",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = if (isSw) {
                                            "Matangazo yote hutumwa kwenye Django /admin/market/ (Waiting for approval) kabla ya kuonekana Sokoni. Nafasi za bure zilizobaki: $freeSlotsLeft/$freeLimit • Kamisheni: $commissionPct%."
                                        } else {
                                            "Submissions go directly to Django /admin/market/ (Waiting for approval) before appearing in Farmers Market. Free slots left: $freeSlotsLeft/$freeLimit • Commission: $commissionPct%."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { showCreateSheet = true },
                                            colors = FarmButtons.primary(),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("market_new_posting_button"),
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(if (isSw) "Weka Bidhaa Mpya" else "Post New Item", fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = onRefreshMarket,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("market_sync_postings_button"),
                                        ) {
                                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (isSw) "Sasisha" else "Sync")
                                        }
                                    }
                                }
                            }
                        }

                        if (myListings.isEmpty()) {
                            item {
                                MarketEmptyCard(
                                    title = if (isSw) "Hujatuma tangazo bado" else "You have no postings yet",
                                    body = if (isSw) {
                                        "Bonyeza 'Weka Bidhaa Mpya' kutuma vifaranga, mashine, chakula, vyombo vya maji, au mazao kwa ukaguzi wa Django."
                                    } else {
                                        "Tap 'Post New Item' to submit chicks, incubators, feeds, drinkers, or produce for Django verification."
                                    },
                                    actionLabel = if (isSw) "Weka Bidhaa" else "Post New Item",
                                    onAction = { showCreateSheet = true },
                                    testTag = "market_empty_post_button",
                                )
                            }
                        } else {
                            items(myListings, key = { "mine_${it.id}" }) { listing ->
                                MarketListingCard(
                                    listing = listing,
                                    isMine = true,
                                    isSw = isSw,
                                    onView = { viewingListing = listing },
                                    onBuy = {},
                                    onToggleSold = { onToggleSold(listing) },
                                    onRetryUpload = { onRetryUploadListing(listing) },
                                    onDelete = { onDeleteListing(listing.id) },
                                    onShare = {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                "VoltGo Market\n${listing.title} — KSh ${listing.priceKsh}/${listing.unit}\nLocation: ${listing.county}",
                                            )
                                        }
                                        context.startActivity(Intent.createChooser(share, "Share listing"))
                                    },
                                )
                            }
                        }
                    }

                    // ─── TAB 4: MY ORDERS (Shop Orders + Farmers Market Orders) ───
                    3 -> {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (isSw) "Oda za Duka (${myOrders.size})" else "Shop Orders (${myOrders.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                TextButton(
                                    onClick = onRefreshOrders,
                                    modifier = Modifier.height(48.dp).testTag("market_refresh_orders_button"),
                                ) {
                                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isSw) "Sasisha" else "Refresh")
                                }
                            }
                        }

                        if (myOrders.isEmpty()) {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = if (isSw) {
                                            "Hakuna oda za mashine au vipuri bado. Nenda kwenye kichupo cha 'Mashine & Vipuri' kuagiza."
                                        } else {
                                            "No shop orders yet. Browse Tab 1 (Incubators & Spares) to order directly from VoltGo."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp),
                                    )
                                }
                            }
                        } else {
                            items(myOrders, key = { "ord_${it.id}" }) { order ->
                                ShopOrderMarketCard(
                                    order = order,
                                    isSw = isSw,
                                    onFetchReceipt = { onFetchReceipt(order) },
                                    onRetryUpload = { onRetryOrder(order) },
                                    onDelete = { onDeleteOrder(order.id) },
                                )
                            }
                        }

                        item {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (isSw) "Oda za Soko la Wakulima (${myInquiries.size})" else "Farmers Market Orders (${myInquiries.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        if (myInquiries.isEmpty()) {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = if (isSw) {
                                            "Hakuna maombi ya Soko la Wakulima bado. Nenda 'Soko la Wakulima' kuagiza bidhaa zilizoidhinishwa."
                                        } else {
                                            "No Farmers Market orders yet. Browse Tab 2 (Farmers Market) to buy verified farmer listings."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp),
                                    )
                                }
                            }
                        } else {
                            items(myInquiries, key = { "inq_${it.id}" }) { inq ->
                                FarmerInquiryOrderCard(inq = inq)
                            }
                        }
                    }
                }
            }
        }
    }

    // ─── Bottom Sheets & Dialogs ───
    quickOrderItem?.let { item ->
        MarketQuickOrderSheet(
            item = item,
            defaultPhone = defaultPhone,
            defaultLocation = defaultCounty,
            isSw = isSw,
            onDismiss = { quickOrderItem = null },
            onPlaceOrder = { qty, phone, location, notes ->
                onPlaceShopOrder(item, qty, phone, location, notes)
                quickOrderItem = null
                subTab = 3 // Jump straight to My Orders
            },
        )
    }

    viewingListing?.let { listing ->
        ListingDetailSheet(
            listing = listing,
            isMine = listing.sellerId == currentUserId,
            commissionPct = commissionPct,
            isSw = isSw,
            onDismiss = { viewingListing = null },
            onInterested = {
                viewingListing = null
                inquiryListing = listing
            },
        )
    }

    inquiryListing?.let { listing ->
        BuyerInquirySheet(
            listing = listing,
            defaultName = defaultName,
            defaultPhone = defaultPhone,
            defaultLocation = defaultCounty,
            commissionPct = commissionPct,
            supportEmail = supportEmail,
            isSw = isSw,
            onDismiss = { inquiryListing = null },
            onSubmit = { name, phone, loc, qty, notes ->
                onSubmitInquiry(listing, name, phone, loc, qty, notes)
                inquiryListing = null
                subTab = 3 // Jump straight to My Orders
            },
        )
    }

    if (showHowItWorks) {
        HowItWorksSheet(
            commissionPct = commissionPct,
            freeLimit = freeLimit,
            paidFeeKsh = paidFeeKsh,
            paybill = paybill,
            instructions = instructions,
            terms = terms,
            isSw = isSw,
            onDismiss = { showHowItWorks = false },
        )
    }

    if (showCreateSheet) {
        val requiresFeeRef = !isAdmin && freeSlotsLeft <= 0
        CreateListingSheet(
            requiresFeeRef = requiresFeeRef,
            paidFeeKsh = paidFeeKsh,
            paybill = paybill,
            defaultName = defaultName,
            defaultCounty = defaultCounty,
            defaultPhone = defaultPhone,
            defaultEmail = defaultEmail,
            commissionPct = commissionPct,
            isSw = isSw,
            onDismiss = { showCreateSheet = false },
            onSave = { title, cat, price, unit, county, desc, photoUri, feeRef, privName, privPhone, privEmail ->
                onCreateListing(title, cat, price, unit, county, desc, photoUri, feeRef, privName, privPhone, privEmail)
                showCreateSheet = false
                subTab = 2 // Jump to My Postings so farmer sees Pending / Offline status
            },
        )
    }

    if (!activeReceiptText.isNullOrBlank()) {
        AlertDialog(
            onDismissRequest = onDismissReceipt,
            title = { Text(if (isSw) "Risiti ya VoltGo" else "VoltGo Official Receipt") },
            text = {
                Text(
                    text = activeReceiptText,
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = onDismissReceipt,
                    modifier = Modifier.height(48.dp),
                ) {
                    Text(if (isSw) "Funga" else "Close")
                }
            },
        )
    }
}

@Composable
private fun MarketEmptyCard(
    title: String,
    body: String,
    actionLabel: String,
    onAction: () -> Unit,
    testTag: String,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Storefront,
                contentDescription = null,
                tint = SvTheme.colors.accentText,
                modifier = Modifier.size(36.dp),
            )
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onAction,
                colors = FarmButtons.primary(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp).testTag(testTag),
            ) {
                Text(actionLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun WebProductMarketCard(
    item: CatalogItemEntity,
    isSw: Boolean,
    onBuy: () -> Unit,
) {
    val categoryDef = ServiceCategory.fromCode(item.category)
    val displayName = if (isSw) item.swName.ifBlank { item.name } else item.name

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().testTag("market_web_product_${item.id}"),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SafeMarketImage(
                    rawUrl = item.imageUrl,
                    contentDescription = displayName,
                    fallbackIcon = categoryFallbackIcon(categoryDef.code),
                    modifier = Modifier
                        .size(78.dp)
                        .clip(RoundedCornerShape(14.dp)),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(99.dp),
                        ) {
                            Text(
                                text = if (isSw) categoryDef.labelSw else categoryDef.labelEn,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                        Surface(
                            color = SvTheme.colors.positiveContainer,
                            shape = RoundedCornerShape(99.dp),
                        ) {
                            Text(
                                text = if (isSw) "Duka la VoltGo" else "VoltGo Official",
                                style = MaterialTheme.typography.labelSmall,
                                color = SvTheme.colors.positive,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                    )
                    Text(
                        text = "KSh ${item.priceKsh} / ${item.unitLabel}" +
                            if (item.stockQty > 0) " • ${item.stockQty} in stock" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = SvTheme.colors.accentText,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (item.description.isNotBlank()) {
                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Button(
                    onClick = onBuy,
                    colors = FarmButtons.primary(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp).testTag("market_order_web_${item.id}"),
                ) {
                    Icon(Icons.Rounded.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isSw) "Nunua / Agiza" else "Buy / Order", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun MarketListingCard(
    listing: MarketListingEntity,
    isMine: Boolean,
    isSw: Boolean,
    onView: () -> Unit,
    onBuy: () -> Unit,
    onToggleSold: () -> Unit,
    onRetryUpload: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit,
) {
    val statusUpper = listing.status.uppercase()
    val statusBadge = when {
        isMine && !listing.synced -> Triple(
            if (isSw) "HAIJATUMWA • DJANGO" else "OFFLINE • NOT ON DJANGO",
            SvTheme.colors.alertContainer,
            SvTheme.colors.alert,
        )
        statusUpper == "PENDING_VERIFICATION" -> Triple(
            if (isSw) "INASUBIRI DJANGO" else "WAITING FOR DJANGO APPROVAL",
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
        )
        statusUpper == "ACTIVE" -> Triple(
            if (isMine) "LIVE ON FARMERS MARKET" else listing.svDisplayLabel,
            SvTheme.colors.positiveContainer,
            SvTheme.colors.positive,
        )
        statusUpper == "REJECTED" -> Triple(
            if (isSw) "IMEKATALIWA NA DJANGO" else "REJECTED BY DJANGO",
            SvTheme.colors.alertContainer,
            SvTheme.colors.alert,
        )
        statusUpper == "SOLD" -> Triple(
            "SOLD",
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
        else -> Triple(statusUpper, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().testTag("market_listing_${listing.id}"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            SafeMarketImage(
                rawUrl = listing.localPhotoUri,
                contentDescription = listing.title,
                fallbackIcon = categoryFallbackIcon(listing.category),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f),
            )
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = statusBadge.second,
                        shape = RoundedCornerShape(99.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            if (statusUpper == "ACTIVE" && listing.synced) {
                                Icon(
                                    Icons.Rounded.Verified,
                                    contentDescription = null,
                                    tint = statusBadge.third,
                                    modifier = Modifier.size(13.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                            }
                            Text(
                                text = statusBadge.first,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusBadge.third,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Text(
                        text = MarketCategoryCatalog.label(listing.category, isSw),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Text(listing.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = "KSh ${listing.priceKsh} / ${listing.unit}",
                    style = MaterialTheme.typography.titleSmall,
                    color = SvTheme.colors.accentText,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${listing.county} • ${listing.viewCount} views",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (listing.description.isNotBlank()) {
                    Text(listing.description, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                }

                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isMine) {
                        if (!listing.synced) {
                            Button(
                                onClick = onRetryUpload,
                                colors = FarmButtons.primary(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("market_retry_upload_${listing.id}"),
                            ) {
                                Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isSw) "Tuma Tena" else "Retry Upload", fontWeight = FontWeight.Bold)
                            }
                        } else if (statusUpper == "ACTIVE" || statusUpper == "SOLD") {
                            OutlinedButton(
                                onClick = onToggleSold,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (statusUpper == "SOLD") "Available" else "Mark Sold")
                            }
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                        IconButton(onClick = onView) {
                            Icon(Icons.Rounded.Visibility, contentDescription = "View details")
                        }
                        IconButton(onClick = onShare) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share listing")
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete listing", tint = SvTheme.colors.alert)
                        }
                    } else {
                        OutlinedButton(
                            onClick = onView,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp).testTag("market_view_${listing.id}"),
                        ) {
                            Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isSw) "Tazama" else "View")
                        }
                        Button(
                            onClick = onBuy,
                            enabled = statusUpper == "ACTIVE",
                            colors = FarmButtons.primary(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("market_interested_${listing.id}"),
                        ) {
                            Icon(Icons.Rounded.ShoppingBag, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isSw) "Agiza" else "Buy / Order", fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = onShare) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share listing")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopOrderMarketCard(
    order: ServiceOrderEntity,
    isSw: Boolean,
    onFetchReceipt: () -> Unit,
    onRetryUpload: () -> Unit,
    onDelete: () -> Unit,
) {
    val displayInvoice = order.shopInvoiceNumber.ifBlank { order.invoiceNumber }
    val displayTotal = if (order.grandTotalKsh > 0) order.grandTotalKsh else order.totalKsh
    val isPaid = order.orderStatus.equals("PAID", true) || order.orderStatus.equals("DELIVERED", true)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().testTag("market_order_card_${order.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(order.itemName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Qty ${order.quantity}" +
                            if (displayTotal > 0) " • Total KSh $displayTotal" else "" +
                                if (order.vatAmountKsh > 0) " (VAT KSh ${order.vatAmountKsh})" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = SvTheme.colors.accentText,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (displayInvoice.isNotBlank()) {
                        Text(
                            text = "Invoice: $displayInvoice",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    color = when {
                        !order.synced -> SvTheme.colors.alertContainer
                        isPaid -> SvTheme.colors.positiveContainer
                        else -> MaterialTheme.colorScheme.secondaryContainer
                    },
                    shape = RoundedCornerShape(99.dp),
                ) {
                    Text(
                        text = if (!order.synced) {
                            if (isSw) "HAIJATUMWA • DJANGO" else "OFFLINE • NOT ON DJANGO"
                        } else {
                            order.orderStatus.replace('_', ' ')
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            !order.synced -> SvTheme.colors.alert
                            isPaid -> SvTheme.colors.positive
                            else -> MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            if (order.paymentRequestMsg.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = order.paymentRequestMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
            if (order.paymentRef.isNotBlank()) {
                Text(
                    text = "Payment Ref: ${order.paymentRef}",
                    style = MaterialTheme.typography.labelMedium,
                    color = SvTheme.colors.positive,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = "Delivery: ${order.location} • ${order.phone}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!order.synced) {
                        Button(
                            onClick = onRetryUpload,
                            colors = FarmButtons.primary(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp).testTag("market_retry_order_btn_${order.id}"),
                        ) {
                            Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isSw) "Tuma Tena" else "Retry Upload", fontWeight = FontWeight.Bold)
                        }
                    } else if (order.shopInvoiceNumber.isNotBlank() || order.receiptSummary.isNotBlank()) {
                        OutlinedButton(
                            onClick = onFetchReceipt,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp).testTag("market_receipt_btn_${order.id}"),
                        ) {
                            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isSw) "Tazama Risiti" else "View Receipt")
                        }
                    } else {
                        Text(
                            text = if (isSw) "Imetumwa Django" else "Sent to VoltGo Django",
                            style = MaterialTheme.typography.labelSmall,
                            color = SvTheme.colors.positive,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete order", tint = SvTheme.colors.alert)
                }
            }
        }
    }
}

@Composable
private fun FarmerInquiryOrderCard(inq: MarketInquiryEntity) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().testTag("market_inquiry_card_${inq.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(inq.listingTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(99.dp),
                ) {
                    Text(
                        text = inq.status.replace('_', ' '),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Text(
                text = "Qty ${inq.quantity} • Total KSh ${inq.grossTotalKsh}",
                style = MaterialTheme.typography.bodySmall,
                color = SvTheme.colors.accentText,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "Delivery: ${inq.buyerLocation} • ${inq.buyerPhone}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (inq.notes.isNotBlank()) {
                Text(inq.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
