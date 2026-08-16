package com.stoop.app.ui.welcome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.stoop.app.data.AuthRepository
import com.stoop.app.data.NeighborRepository
import com.stoop.app.domain.Neighbor
import com.stoop.app.ui.components.InitialsAvatar
import com.stoop.app.ui.theme.Clay
import com.stoop.app.ui.theme.Paper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment

@HiltViewModel
class WelcomeViewModel @Inject constructor(
    neighbors: NeighborRepository,
    private val auth: AuthRepository,
) : ViewModel() {
    val neighbors = neighbors.observeNeighbors()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun enterAs(id: String) {
        viewModelScope.launch { auth.enterAs(id) }
    }
}

@Composable
fun WelcomeScreen(
    onSignIn: () -> Unit,
    onCreate: () -> Unit,
    viewModel: WelcomeViewModel = hiltViewModel(),
) {
    val neighbors by viewModel.neighbors.collectAsStateWithLifecycle()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item {
            Text("Stoop", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(8.dp))
            Text(
                "Local listings. No Facebook account, no ads in the feed, no “is this available?” button.",
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onCreate,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Clay, contentColor = Paper),
            ) { Text("Create a profile") }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onSignIn, modifier = Modifier.fillMaxWidth()) {
                Text("Sign in with email")
            }
            Spacer(Modifier.height(28.dp))
            Text("Or continue as a neighbor", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Demo identities. Password is anything if you sign in later.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        items(neighbors, key = { it.id }) { neighbor: Neighbor ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.enterAs(neighbor.id) }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InitialsAvatar(neighbor.initials)
                Spacer(Modifier.width(12.dp))
                androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                    Text(neighbor.displayName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${neighbor.neighborhood.label} · ${neighbor.trades} trades",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}
