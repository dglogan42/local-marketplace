package com.stoop.app.data.demo

import com.stoop.app.data.AuthRepository
import com.stoop.app.data.ChatRepository
import com.stoop.app.data.HiddenRepository
import com.stoop.app.data.ListingRepository
import com.stoop.app.data.NeighborRepository
import com.stoop.app.data.SavedRepository
import com.stoop.app.data.SessionStore
import com.stoop.app.data.local.ConversationEntity
import com.stoop.app.data.local.HiddenDao
import com.stoop.app.data.local.HiddenEntity
import com.stoop.app.data.local.ListingDao
import com.stoop.app.data.local.MessageEntity
import com.stoop.app.data.local.NeighborDao
import com.stoop.app.data.local.SavedDao
import com.stoop.app.data.local.SavedEntity
import com.stoop.app.data.local.StoopDatabase
import com.stoop.app.data.local.toDomain
import com.stoop.app.data.local.toEntity
import com.stoop.app.domain.ChatMessage
import com.stoop.app.domain.Conversation
import com.stoop.app.domain.Listing
import com.stoop.app.domain.Neighbor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DemoAuthRepository @Inject constructor(
    private val session: SessionStore,
    private val neighbors: NeighborDao,
) : AuthRepository {
    override val currentUserId: Flow<String?> = session.currentUserId

    override suspend fun enterAs(userId: String) {
        session.setUserId(userId)
    }

    override suspend fun signIn(email: String, password: String): Result<Unit> {
        if (password.isBlank()) return Result.failure(IllegalArgumentException("Password required"))
        val neighbor = neighbors.findByEmail(email.trim())
            ?: return Result.failure(IllegalArgumentException("No neighbor with that email"))
        session.setUserId(neighbor.id)
        return Result.success(Unit)
    }

    override suspend fun signUp(email: String, password: String, name: String): Result<String> {
        if (email.isBlank() || password.isBlank() || name.isBlank()) {
            return Result.failure(IllegalArgumentException("Name, email, and password are required"))
        }
        if (neighbors.findByEmail(email.trim()) != null) {
            return Result.failure(IllegalArgumentException("That email is already in use"))
        }
        val id = "user-${UUID.randomUUID().toString().take(8)}"
        neighbors.upsert(
            Neighbor(
                id = id,
                displayName = name.trim(),
                email = email.trim(),
            ).toEntity(),
        )
        session.setUserId(id)
        return Result.success(id)
    }

    override suspend fun signOut() {
        session.setUserId(null)
    }
}

@Singleton
class DemoNeighborRepository @Inject constructor(
    private val dao: NeighborDao,
) : NeighborRepository {
    override fun observeNeighbors(): Flow<List<Neighbor>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeNeighbor(id: String): Flow<Neighbor?> =
        dao.observe(id).map { it?.toDomain() }

    override suspend fun upsert(neighbor: Neighbor) {
        dao.upsert(neighbor.toEntity())
    }
}

@Singleton
class DemoListingRepository @Inject constructor(
    private val dao: ListingDao,
) : ListingRepository {
    override fun observeListings(): Flow<List<Listing>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeListing(id: String): Flow<Listing?> =
        dao.observe(id).map { it?.toDomain() }

    override fun observeBySeller(sellerId: String): Flow<List<Listing>> =
        dao.observeBySeller(sellerId).map { list -> list.map { it.toDomain() } }

    override suspend fun create(listing: Listing) {
        dao.insert(listing.toEntity())
    }

    override suspend fun markSold(id: String) {
        dao.markSold(id)
    }
}

@Singleton
class DemoSavedRepository @Inject constructor(
    private val dao: SavedDao,
) : SavedRepository {
    override fun observeSavedIds(userId: String): Flow<Set<String>> =
        dao.observeIds(userId).map { it.toSet() }

    override suspend fun toggle(userId: String, listingId: String) {
        if (dao.exists(userId, listingId) > 0) {
            dao.delete(userId, listingId)
        } else {
            dao.insert(SavedEntity(userId, listingId))
        }
    }
}

@Singleton
class DemoHiddenRepository @Inject constructor(
    private val dao: HiddenDao,
) : HiddenRepository {
    override fun observeHiddenIds(userId: String): Flow<Set<String>> =
        dao.observeIds(userId).map { it.toSet() }

    override suspend fun hide(userId: String, listingId: String) {
        dao.insert(HiddenEntity(userId, listingId))
    }
}

@Singleton
class DemoChatRepository @Inject constructor(
    db: StoopDatabase,
) : ChatRepository {
    private val conversations = db.conversations()
    private val messages = db.messages()

    override fun observeInbox(userId: String): Flow<List<Conversation>> =
        conversations.observeInbox(userId).map { list -> list.map { it.toDomain() } }

    override fun observeConversation(id: String): Flow<Conversation?> =
        conversations.observe(id).map { it?.toDomain() }

    override fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        messages.observe(conversationId).map { list -> list.map { it.toDomain() } }

    override suspend fun getOrCreate(listingId: String, buyerId: String, sellerId: String): String {
        val pair = listOf(buyerId, sellerId).sorted()
        val id = "${pair[0]}_${pair[1]}_$listingId"
        conversations.insert(
            ConversationEntity(
                id = id,
                listingId = listingId,
                memberA = pair[0],
                memberB = pair[1],
                lastText = "",
                lastAt = null,
                lastSenderId = "",
            ),
        )
        return id
    }

    override suspend fun send(conversationId: String, senderId: String, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        messages.insert(
            MessageEntity(
                id = UUID.randomUUID().toString(),
                conversationId = conversationId,
                senderId = senderId,
                text = trimmed,
                createdAt = System.currentTimeMillis(),
            ),
        )
        val existing = conversations.get(conversationId) ?: return
        conversations.update(
            existing.copy(
                lastText = trimmed,
                lastAt = System.currentTimeMillis(),
                lastSenderId = senderId,
            ),
        )
    }
}
