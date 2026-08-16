package com.stoop.app.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.stoop.app.data.AuthRepository
import com.stoop.app.data.ListingRepository
import com.stoop.app.data.NeighborRepository
import com.stoop.app.domain.Neighbor
import com.stoop.app.domain.Neighborhood
import com.stoop.app.ui.components.ChipRow
import com.stoop.app.ui.components.EmptyState
import com.stoop.app.ui.components.InitialsAvatar
import com.stoop.app.ui.components.ListingTile
import com.stoop.app.ui.theme.Clay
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
import javax.inject.Inject

data class ProfileState(
    val me: Neighbor? = null,
    val listings: List<com.stoop.app.domain.Listing> = emptyList(),
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    auth: AuthRepository,
    neighbors: NeighborRepository,
    listings: ListingRepository,
    private val authRepo: AuthRepository,
) : ViewModel() {
    @OptIn(ExperimentalCoroutinesApi::class)
    val state = auth.currentUserId.flatMapLatest { userId ->
        if (userId == null) flowOf(ProfileState())
        else combine(neighbors.observeNeighbor(userId), listings.observeBySeller(userId)) { me, mine ->
            ProfileState(me, mine)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileState())

    fun signOut() {
        viewModelScope.launch { authRepo.signOut() }
    }
}

@Composable
fun ProfileScreen(
    onEdit: () -> Unit,
    onListing: (String) -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val me = state.me
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(span = { GridItemSpan(2) }) {
            Column {
                Text("You", style = MaterialTheme.typography.displaySmall)
                Spacer(Modifier.height(12.dp))
                if (me != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        InitialsAvatar(me.initials)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(me.displayName, style = MaterialTheme.typography.titleLarge)
                            Text(
                                "${me.neighborhood.label} · ${me.trades} trades",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(me.bio.ifBlank { "No bio yet." }, style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onEdit,
                        colors = ButtonDefaults.buttonColors(containerColor = Clay, contentColor = Paper),
                    ) { Text("Edit profile") }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { viewModel.signOut() }) { Text("Sign out") }
                    Spacer(Modifier.height(20.dp))
                    Text("Your listings", style = MaterialTheme.typography.titleLarge)
                }
            }
        }
        if (state.listings.isEmpty()) {
            item(span = { GridItemSpan(2) }) {
                EmptyState("Nothing listed", "Post from Browse with the plus button.")
            }
        }
        items(state.listings, key = { it.id }) { listing ->
            ListingTile(listing) { onListing(listing.id) }
        }
    }
}

@HiltViewModel
class EditProfileViewModel @Inject constructor(
    auth: AuthRepository,
    private val neighbors: NeighborRepository,
    private val authRepo: AuthRepository,
) : ViewModel() {
    @OptIn(ExperimentalCoroutinesApi::class)
    val me = auth.currentUserId.flatMapLatest { id ->
        if (id == null) flowOf(null) else neighbors.observeNeighbor(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun save(name: String, bio: String, neighborhood: Neighborhood, onDone: () -> Unit) {
        val current = me.value ?: return
        viewModelScope.launch {
            neighbors.upsert(
                current.copy(
                    displayName = name.trim(),
                    bio = bio.trim(),
                    neighborhood = neighborhood,
                ),
            )
            onDone()
        }
    }

    fun signOut() {
        viewModelScope.launch { authRepo.signOut() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(
    onBack: () -> Unit,
    viewModel: EditProfileViewModel = hiltViewModel(),
) {
    val me by viewModel.me.collectAsStateWithLifecycle()
    var name by remember(me?.id) { mutableStateOf(me?.displayName.orEmpty()) }
    var bio by remember(me?.id) { mutableStateOf(me?.bio.orEmpty()) }
    var neighborhood by remember(me?.id) { mutableStateOf(me?.neighborhood ?: Neighborhood.Mission) }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Edit profile") },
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
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it },
                label = { Text("Bio") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
            )
            Spacer(Modifier.height(16.dp))
            Text("Neighborhood", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            ChipRow(
                Neighborhood.entries.filter { it != Neighborhood.Other },
                { it == neighborhood },
                { it.label },
            ) { neighborhood = it }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { viewModel.save(name, bio, neighborhood, onBack) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Clay, contentColor = Paper),
            ) { Text("Save") }
        }
    }
}

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    auth: AuthRepository,
    private val neighbors: NeighborRepository,
) : ViewModel() {
    @OptIn(ExperimentalCoroutinesApi::class)
    val me = auth.currentUserId.flatMapLatest { id ->
        if (id == null) flowOf(null) else neighbors.observeNeighbor(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun finish(name: String, neighborhood: Neighborhood) {
        val current = me.value ?: return
        viewModelScope.launch {
            neighbors.upsert(
                current.copy(
                    displayName = name.trim().ifBlank { current.displayName },
                    neighborhood = neighborhood,
                ),
            )
        }
    }
}

@Composable
fun OnboardingScreen(viewModel: OnboardingViewModel = hiltViewModel()) {
    val me by viewModel.me.collectAsStateWithLifecycle()
    var name by remember(me?.id) { mutableStateOf(me?.displayName.orEmpty()) }
    var neighborhood by remember { mutableStateOf(Neighborhood.Mission) }

    Column(
        Modifier
            .fillMaxSize()
            .padding(24.dp),
    ) {
        Text("Where’s your stoop?", style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(8.dp))
        Text(
            "Listings are local. Pick a neighborhood. You can change it later.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Name") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Spacer(Modifier.height(16.dp))
        ChipRow(
            Neighborhood.entries.filter { it != Neighborhood.Other },
            { it == neighborhood },
            { it.label },
        ) { neighborhood = it }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { viewModel.finish(name, neighborhood) },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Clay, contentColor = Paper),
            enabled = name.isNotBlank(),
        ) { Text("Enter the block") }
    }
}
