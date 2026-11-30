package com.stoop.app.ui.listing

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.stoop.app.data.AuthRepository
import com.stoop.app.data.ChatRepository
import com.stoop.app.data.HiddenRepository
import com.stoop.app.data.ListingRepository
import com.stoop.app.data.NeighborRepository
import com.stoop.app.data.SavedRepository
import com.stoop.app.domain.Category
import com.stoop.app.domain.Condition
import com.stoop.app.domain.LISTING_LIFE_DAYS
import com.stoop.app.domain.Listing
import com.stoop.app.domain.Neighbor
import com.stoop.app.domain.Neighborhood
import com.stoop.app.domain.formatNzd
import com.stoop.app.ui.components.ChipRow
import com.stoop.app.ui.components.EmptyState
import com.stoop.app.ui.components.InitialsAvatar
import com.stoop.app.ui.components.ListingPhoto
import com.stoop.app.ui.components.ListingTile
import com.stoop.app.ui.components.expiresLabel
import com.stoop.app.ui.components.postedLabel
import com.stoop.app.ui.theme.Clay
import com.stoop.app.ui.theme.Danger
import com.stoop.app.ui.theme.Ink
import com.stoop.app.ui.theme.Paper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.util.UUID
import javax.inject.Inject

data class ListingDetailState(
    val listing: Listing? = null,
    val seller: Neighbor? = null,
    val saved: Boolean = false,
    val mine: Boolean = false,
)

@HiltViewModel
class ListingDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    listings: ListingRepository,
    neighbors: NeighborRepository,
    private val savedRepo: SavedRepository,
    private val hidden: HiddenRepository,
    private val chat: ChatRepository,
    private val listingRepo: ListingRepository,
    auth: AuthRepository,
) : ViewModel() {
    private val listingId: String = checkNotNull(savedStateHandle["listingId"])

    @OptIn(ExperimentalCoroutinesApi::class)
    val state = auth.currentUserId.flatMapLatest { userId ->
        if (userId == null) flowOf(ListingDetailState())
        else combine(
            listings.observeListing(listingId),
            neighbors.observeNeighbors(),
            savedRepo.observeSavedIds(userId),
        ) { listing, people, saved ->
            ListingDetailState(
                listing = listing,
                seller = people.firstOrNull { it.id == listing?.sellerId },
                saved = listingId in saved,
                mine = listing?.sellerId == userId,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ListingDetailState())

    fun toggleSave(userId: String) {
        viewModelScope.launch { savedRepo.toggle(userId, listingId) }
    }

    fun hide(userId: String) {
        viewModelScope.launch { hidden.hide(userId, listingId) }
    }

    fun markSold() {
        viewModelScope.launch { listingRepo.markSold(listingId) }
    }

    suspend fun openThread(userId: String, sellerId: String): String =
        chat.getOrCreate(listingId, userId, sellerId)

    suspend fun sendOffer(userId: String, sellerId: String, dollars: Int): String {
        val id = chat.getOrCreate(listingId, userId, sellerId)
        chat.send(id, userId, "Offer: ${formatNzd(dollars)}, pickup this week.")
        return id
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListingDetailScreen(
    userId: String,
    onBack: () -> Unit,
    onSeller: (String) -> Unit,
    onThread: (String) -> Unit,
    viewModel: ListingDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val listing = state.listing
    var offer by remember { mutableStateOf("") }
    var offerError by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(listing?.title ?: "Listing") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                if (!state.mine) {
                    IconButton(onClick = { viewModel.toggleSave(userId) }) {
                        Icon(
                            if (state.saved) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Save",
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Paper),
        )
        if (listing == null) {
            EmptyState("Gone", "This listing was removed or expired.")
            return
        }
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            ListingPhoto(
                listing,
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.1f),
            )
            Spacer(Modifier.height(16.dp))
            Text(listing.priceLabel, style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(4.dp))
            Text(listing.title, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Text(
                "${listing.condition.label} · ${listing.category.label} · ${listing.neighborhood.label}",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                "${listing.createdAt.postedLabel()} · ${listing.expiresAt.expiresLabel()}",
                style = MaterialTheme.typography.bodyMedium,
            )
            if (listing.sold) {
                Spacer(Modifier.height(8.dp))
                Text("Sold", color = Danger, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(16.dp))
            Text(listing.description, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(20.dp))
            val seller = state.seller
            if (seller != null) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onSeller(seller.id) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    InitialsAvatar(seller.initials)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(seller.displayName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${seller.neighborhood.label} · ${seller.trades} completed trades",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            if (state.mine) {
                if (!listing.sold) {
                    Button(
                        onClick = { viewModel.markSold() },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Paper),
                    ) { Text("Mark sold") }
                }
            } else {
                Text(
                    "Write a real first message. There is no “is this available?” button.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        viewModel.viewModelScopeLaunch {
                            onThread(viewModel.openThread(userId, listing.sellerId))
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Clay, contentColor = Paper),
                    enabled = !listing.sold,
                ) { Text("Message about this") }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = offer,
                    onValueChange = { offer = it.filter { ch -> ch.isDigit() } },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Your offer, NZ$") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                )
                if (offerError != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(offerError!!, color = Danger, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        val dollars = offer.toIntOrNull()
                        if (dollars == null) {
                            offerError = "Type a number."
                        } else {
                            offerError = null
                            viewModel.viewModelScopeLaunch {
                                onThread(viewModel.sendOffer(userId, listing.sellerId, dollars))
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !listing.sold,
                ) { Text("Send offer") }
                TextButton(onClick = {
                    viewModel.hide(userId)
                    onBack()
                }) { Text("Hide this listing") }
            }
        }
    }
}

private fun ViewModel.viewModelScopeLaunch(block: suspend () -> Unit) {
    viewModelScope.launch { block() }
}

@HiltViewModel
class CreateListingViewModel @Inject constructor(
    private val listings: ListingRepository,
    neighbors: NeighborRepository,
    auth: AuthRepository,
) : ViewModel() {
    @OptIn(ExperimentalCoroutinesApi::class)
    val me = auth.currentUserId.flatMapLatest { id ->
        if (id == null) flowOf(null) else neighbors.observeNeighbor(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun create(
        sellerId: String,
        title: String,
        price: Int,
        category: Category,
        condition: Condition,
        neighborhood: Neighborhood,
        description: String,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val now = Instant.now()
            listings.create(
                Listing(
                    id = "listing-${UUID.randomUUID().toString().take(8)}",
                    sellerId = sellerId,
                    title = title.trim(),
                    priceCents = price * 100,
                    category = category,
                    condition = condition,
                    description = description.trim(),
                    neighborhood = neighborhood,
                    photoColor = 0xFFC46A3A.toInt(),
                    photoAccent = 0xFF2B2A26.toInt(),
                    photoMark = title.trim().take(8).lowercase(),
                    createdAt = now,
                    expiresAt = now.plus(Duration.ofDays(LISTING_LIFE_DAYS)),
                ),
            )
            onDone()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateListingScreen(
    sellerId: String,
    onDone: () -> Unit,
    onBack: () -> Unit,
    viewModel: CreateListingViewModel = hiltViewModel(),
) {
    val me by viewModel.me.collectAsStateWithLifecycle()
    var title by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(Category.Home) }
    var condition by remember { mutableStateOf(Condition.Good) }
    var neighborhood by remember { mutableStateOf(me?.neighborhood ?: Neighborhood.MtEden) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Sell on the stoop") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Paper),
        )
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            Text(
                "Expires in $LISTING_LIFE_DAYS days. No shops, no boosts.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = price,
                onValueChange = { price = it.filter { ch -> ch.isDigit() } },
                label = { Text("Price in NZ$ (0 = free)") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
            )
            Spacer(Modifier.height(16.dp))
            Text("Category", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            ChipRow(Category.entries, { it == category }, { it.label }) { category = it }
            Spacer(Modifier.height(16.dp))
            Text("Condition", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            ChipRow(Condition.entries, { it == condition }, { it.label }) { condition = it }
            Spacer(Modifier.height(16.dp))
            Text("Neighborhood", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            ChipRow(
                Neighborhood.entries.filter { it != Neighborhood.Other },
                { it == neighborhood },
                { it.label },
            ) { neighborhood = it }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("What’s actually wrong with it") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
            )
            if (error != null) {
                Spacer(Modifier.height(8.dp))
                Text(error!!, color = Danger)
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    val dollars = price.toIntOrNull()
                    when {
                        title.isBlank() -> error = "Needs a title."
                        dollars == null -> error = "Needs a price, even 0."
                        description.length < 12 -> error = "Write a real description."
                        else -> viewModel.create(
                            sellerId, title, dollars, category, condition, neighborhood, description, onDone,
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Clay, contentColor = Paper),
            ) { Text("Post for $LISTING_LIFE_DAYS days") }
        }
    }
}

@HiltViewModel
class SavedViewModel @Inject constructor(
    listings: ListingRepository,
    saved: SavedRepository,
    auth: AuthRepository,
) : ViewModel() {
    @OptIn(ExperimentalCoroutinesApi::class)
    val items = auth.currentUserId.flatMapLatest { userId ->
        if (userId == null) flowOf(emptyList())
        else combine(listings.observeListings(), saved.observeSavedIds(userId)) { all, ids ->
            all.filter { it.id in ids }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}

@Composable
fun SavedScreen(
    @Suppress("UNUSED_PARAMETER") userId: String,
    onListing: (String) -> Unit,
    viewModel: SavedViewModel = hiltViewModel(),
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(span = { GridItemSpan(2) }) {
            Column {
                Text("Saved", style = MaterialTheme.typography.displaySmall)
                Spacer(Modifier.height(4.dp))
                Text("Only you can see this list.", style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (items.isEmpty()) {
            item(span = { GridItemSpan(2) }) {
                EmptyState("Nothing saved", "Bookmark a listing from its page.")
            }
        }
        items(items, key = { it.id }) { listing ->
            ListingTile(listing) { onListing(listing.id) }
        }
    }
}

@HiltViewModel
class SellerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    neighbors: NeighborRepository,
    listings: ListingRepository,
) : ViewModel() {
    private val sellerId: String = checkNotNull(savedStateHandle["sellerId"])
    val seller = neighbors.observeNeighbor(sellerId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val listings = listings.observeBySeller(sellerId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellerScreen(
    onBack: () -> Unit,
    onListing: (String) -> Unit,
    viewModel: SellerViewModel = hiltViewModel(),
) {
    val seller by viewModel.seller.collectAsStateWithLifecycle()
    val listings by viewModel.listings.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(seller?.displayName ?: "Seller") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Paper),
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(span = { GridItemSpan(2) }) {
                Column {
                    seller?.let {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            InitialsAvatar(it.initials)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(it.displayName, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "${it.neighborhood.label} · ${it.trades} completed trades",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(it.bio, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            items(listings.filter { !it.sold }, key = { it.id }) { listing ->
                ListingTile(listing) { onListing(listing.id) }
            }
        }
    }
}
