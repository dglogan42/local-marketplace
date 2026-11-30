package com.stoop.app.ui.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.stoop.app.data.HiddenRepository
import com.stoop.app.data.ListingRepository
import com.stoop.app.domain.Category
import com.stoop.app.domain.Listing
import com.stoop.app.domain.Neighborhood
import com.stoop.app.domain.formatNzd
import com.stoop.app.ui.components.EmptyState
import com.stoop.app.ui.components.ListingTile
import com.stoop.app.ui.theme.Clay
import com.stoop.app.ui.theme.Ink
import com.stoop.app.ui.theme.Paper
import com.stoop.app.ui.theme.Stone
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class BrowseState(
    val listings: List<Listing> = emptyList(),
    val hidden: Set<String> = emptySet(),
)

@HiltViewModel
class BrowseViewModel @Inject constructor(
    listings: ListingRepository,
    hidden: HiddenRepository,
    auth: com.stoop.app.data.AuthRepository,
) : ViewModel() {
    @OptIn(ExperimentalCoroutinesApi::class)
    val state = auth.currentUserId.flatMapLatest { userId ->
        if (userId == null) flowOf(BrowseState())
        else combine(listings.observeListings(), hidden.observeHiddenIds(userId)) { items, hid ->
            BrowseState(items, hid)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BrowseState())
}

@Composable
fun BrowseScreen(
    userId: String,
    onListing: (String) -> Unit,
    onCreate: () -> Unit,
    viewModel: BrowseViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<Category?>(null) }
    var neighborhood by remember { mutableStateOf<Neighborhood?>(null) }
    var maxPrice by remember { mutableFloatStateOf(500f) }

    val visible = state.listings.filter { listing ->
        listing.id !in state.hidden &&
            !listing.sold &&
            !listing.expired() &&
            (category == null || listing.category == category) &&
            (neighborhood == null || listing.neighborhood == neighborhood) &&
            listing.priceCents <= (maxPrice * 100).toInt() &&
            (query.isBlank() || listing.title.contains(query, ignoreCase = true) ||
                listing.description.contains(query, ignoreCase = true))
    }

    Scaffold(
        containerColor = Paper,
        floatingActionButton = {
            FloatingActionButton(onClick = onCreate, containerColor = Clay, contentColor = Paper) {
                Icon(Icons.Outlined.Add, contentDescription = "Sell something")
            }
        },
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(span = { GridItemSpan(2) }) {
                Column {
                    Text("Stoop", style = MaterialTheme.typography.displaySmall)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Private sellers only. Nothing is boosted. Listings die in two weeks.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Search the block") },
                        singleLine = true,
                    )
                    Spacer(Modifier.height(12.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = category == null,
                                onClick = { category = null },
                                label = { Text("All") },
                                colors = chipColors(category == null),
                            )
                        }
                        items(Category.entries, key = { it.name }) { item ->
                            FilterChip(
                                selected = category == item,
                                onClick = { category = if (category == item) null else item },
                                label = { Text(item.label) },
                                colors = chipColors(category == item),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = neighborhood == null,
                                onClick = { neighborhood = null },
                                label = { Text("Anywhere") },
                                colors = chipColors(neighborhood == null),
                            )
                        }
                        items(
                            Neighborhood.entries.filter { it != Neighborhood.Other },
                            key = { it.name },
                        ) { item ->
                            FilterChip(
                                selected = neighborhood == item,
                                onClick = { neighborhood = if (neighborhood == item) null else item },
                                label = { Text(item.label) },
                                colors = chipColors(neighborhood == item),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Up to ${formatNzd(maxPrice.toInt())}", style = MaterialTheme.typography.bodyMedium)
                        Text("${visible.size} listings", style = MaterialTheme.typography.bodyMedium)
                    }
                    Slider(
                        value = maxPrice,
                        onValueChange = { maxPrice = it },
                        valueRange = 0f..500f,
                    )
                }
            }
            if (visible.isEmpty()) {
                item(span = { GridItemSpan(2) }) {
                    EmptyState("Nothing on the stoop", "Widen the filters or post something.")
                }
            }
            items(visible, key = { it.id }) { listing ->
                ListingTile(listing) { onListing(listing.id) }
            }
        }
    }
}

@Composable
private fun chipColors(on: Boolean) = FilterChipDefaults.filterChipColors(
    selectedContainerColor = Clay,
    selectedLabelColor = Paper,
    containerColor = Stone.copy(alpha = 0.45f),
    labelColor = Ink,
)
