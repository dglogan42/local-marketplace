package com.stoop.app.data

import com.stoop.app.domain.ChatMessage
import com.stoop.app.domain.Conversation
import com.stoop.app.domain.Listing
import com.stoop.app.domain.Neighbor
import kotlinx.coroutines.flow.Flow

interface AppInitializer {
    suspend fun onStart()
}

interface AuthRepository {
    val currentUserId: Flow<String?>
    suspend fun enterAs(userId: String)
    suspend fun signIn(email: String, password: String): Result<Unit>
    suspend fun signUp(email: String, password: String, name: String): Result<String>
    suspend fun signOut()
}

interface NeighborRepository {
    fun observeNeighbors(): Flow<List<Neighbor>>
    fun observeNeighbor(id: String): Flow<Neighbor?>
    suspend fun upsert(neighbor: Neighbor)
}

interface ListingRepository {
    fun observeListings(): Flow<List<Listing>>
    fun observeListing(id: String): Flow<Listing?>
    fun observeBySeller(sellerId: String): Flow<List<Listing>>
    suspend fun create(listing: Listing)
    suspend fun markSold(id: String)
}

interface SavedRepository {
    fun observeSavedIds(userId: String): Flow<Set<String>>
    suspend fun toggle(userId: String, listingId: String)
}

interface HiddenRepository {
    fun observeHiddenIds(userId: String): Flow<Set<String>>
    suspend fun hide(userId: String, listingId: String)
}

interface ChatRepository {
    fun observeInbox(userId: String): Flow<List<Conversation>>
    fun observeConversation(id: String): Flow<Conversation?>
    fun observeMessages(conversationId: String): Flow<List<ChatMessage>>
    suspend fun getOrCreate(listingId: String, buyerId: String, sellerId: String): String
    suspend fun send(conversationId: String, senderId: String, text: String)
}
