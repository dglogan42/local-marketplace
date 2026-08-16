package com.stoop.app.ui.nav

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stoop.app.data.AuthRepository
import com.stoop.app.data.NeighborRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class SessionState(
    val loading: Boolean = true,
    val userId: String? = null,
    val onboarded: Boolean = false,
)

@HiltViewModel
class SessionViewModel @Inject constructor(
    auth: AuthRepository,
    neighbors: NeighborRepository,
) : ViewModel() {
    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<SessionState> = auth.currentUserId
        .flatMapLatest { id ->
            if (id == null) {
                flowOf(SessionState(loading = false, userId = null, onboarded = false))
            } else {
                neighbors.observeNeighbor(id).map { neighbor ->
                    SessionState(
                        loading = false,
                        userId = id,
                        onboarded = neighbor?.onboarded == true,
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SessionState())
}
