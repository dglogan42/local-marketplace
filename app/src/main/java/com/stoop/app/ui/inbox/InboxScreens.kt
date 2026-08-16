package com.stoop.app.ui.inbox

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.stoop.app.data.AuthRepository
import com.stoop.app.data.ChatRepository
import com.stoop.app.data.ListingRepository
import com.stoop.app.data.NeighborRepository
import com.stoop.app.domain.ChatMessage
import com.stoop.app.domain.Conversation
import com.stoop.app.domain.Listing
import com.stoop.app.ui.components.EmptyState
import com.stoop.app.ui.components.InitialsAvatar
import com.stoop.app.ui.theme.Clay
import com.stoop.app.ui.theme.Paper
import com.stoop.app.ui.theme.Stone
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class InboxRow(
    val conversation: Conversation,
    val otherName: String,
    val otherInitials: String,
    val listingTitle: String,
)

@HiltViewModel
class InboxViewModel @Inject constructor(
    chat: ChatRepository,
    neighbors: NeighborRepository,
    listings: ListingRepository,
    auth: AuthRepository,
) : ViewModel() {
    @OptIn(ExperimentalCoroutinesApi::class)
    val inbox = auth.currentUserId.flatMapLatest { userId ->
        if (userId == null) flowOf(emptyList())
        else combine(
            chat.observeInbox(userId),
            neighbors.observeNeighbors(),
            listings.observeListings(),
        ) { convos, people, items ->
            convos.map { convo ->
                val other = people.firstOrNull { it.id in convo.memberIds && it.id != userId }
                val listing = items.firstOrNull { it.id == convo.listingId }
                InboxRow(
                    conversation = convo,
                    otherName = other?.displayName ?: "Neighbor",
                    otherInitials = other?.initials ?: "?",
                    listingTitle = listing?.title ?: "Listing",
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}

@Composable
fun InboxScreen(
    @Suppress("UNUSED_PARAMETER") userId: String,
    onThread: (String) -> Unit,
    viewModel: InboxViewModel = hiltViewModel(),
) {
    val rows by viewModel.inbox.collectAsStateWithLifecycle()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
    ) {
        item {
            Text("Inbox", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(6.dp))
            Text(
                "Tied to a listing. Type the first message yourself.",
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.height(12.dp))
        }
        if (rows.isEmpty()) {
            item { EmptyState("No threads", "Open a listing and write the seller.") }
        }
        items(rows, key = { it.conversation.id }) { row ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onThread(row.conversation.id) }
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InitialsAvatar(row.otherInitials)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(row.otherName, style = MaterialTheme.typography.titleMedium)
                    Text(row.listingTitle, style = MaterialTheme.typography.labelLarge)
                    Text(
                        row.conversation.lastText.ifBlank { "No messages yet" },
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                    )
                }
            }
        }
    }
}

data class ThreadState(
    val title: String = "Chat",
    val listing: Listing? = null,
    val messages: List<ChatMessage> = emptyList(),
)

@HiltViewModel
class ThreadViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val chat: ChatRepository,
    neighbors: NeighborRepository,
    listings: ListingRepository,
) : ViewModel() {
    private val conversationId: String = checkNotNull(savedStateHandle["conversationId"])

    val state = combine(
        chat.observeMessages(conversationId),
        chat.observeConversation(conversationId),
        neighbors.observeNeighbors(),
        listings.observeListings(),
    ) { messages, convo, people, items ->
        val listing = items.firstOrNull { it.id == convo?.listingId }
        val other = people.firstOrNull { it.id in (convo?.memberIds ?: emptyList()) }
        ThreadState(
            title = other?.displayName ?: "Neighbor",
            listing = listing,
            messages = messages,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThreadState())

    fun send(selfId: String, text: String) {
        viewModelScope.launch { chat.send(conversationId, selfId, text) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThreadScreen(
    selfId: String,
    onBack: () -> Unit,
    viewModel: ThreadViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var draft by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text(state.title)
                    state.listing?.let {
                        Text(it.title, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Paper),
        )
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
        ) {
            items(state.messages, key = { it.id }) { message: ChatMessage ->
                val mine = message.senderId == selfId
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
                ) {
                    Box(
                        Modifier
                            .widthIn(max = 280.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (mine) Clay else Stone.copy(alpha = 0.55f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(
                            message.text,
                            color = if (mine) Paper else MaterialTheme.colorScheme.onBackground,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        }
        Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
            Text(
                "No canned “is this available?” — ask about pickup, wear, or size.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Write a real question") },
                singleLine = true,
            )
            IconButton(
                onClick = {
                    viewModel.send(selfId, draft)
                    draft = ""
                },
                enabled = draft.isNotBlank(),
            ) {
                Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Send", tint = Clay)
            }
        }
    }
}
