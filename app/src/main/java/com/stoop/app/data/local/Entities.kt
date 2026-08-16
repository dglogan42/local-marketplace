package com.stoop.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.stoop.app.domain.Category
import com.stoop.app.domain.ChatMessage
import com.stoop.app.domain.Condition
import com.stoop.app.domain.Conversation
import com.stoop.app.domain.Listing
import com.stoop.app.domain.Neighbor
import com.stoop.app.domain.Neighborhood
import java.time.Instant

@Entity(tableName = "neighbors")
data class NeighborEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val email: String,
    val bio: String,
    val neighborhood: Neighborhood,
    val trades: Int,
    val createdAt: Long,
)

@Entity(tableName = "listings")
data class ListingEntity(
    @PrimaryKey val id: String,
    val sellerId: String,
    val title: String,
    val priceCents: Int,
    val category: Category,
    val condition: Condition,
    val description: String,
    val neighborhood: Neighborhood,
    val photoColor: Int,
    val photoAccent: Int,
    val photoMark: String,
    val createdAt: Long,
    val expiresAt: Long,
    val sold: Boolean,
)

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val listingId: String,
    val memberA: String,
    val memberB: String,
    val lastText: String,
    val lastAt: Long?,
    val lastSenderId: String,
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val senderId: String,
    val text: String,
    val createdAt: Long,
)

@Entity(tableName = "saved", primaryKeys = ["userId", "listingId"])
data class SavedEntity(
    val userId: String,
    val listingId: String,
)

@Entity(tableName = "hidden", primaryKeys = ["userId", "listingId"])
data class HiddenEntity(
    val userId: String,
    val listingId: String,
)

fun NeighborEntity.toDomain() = Neighbor(
    id = id,
    displayName = displayName,
    email = email,
    bio = bio,
    neighborhood = neighborhood,
    trades = trades,
    createdAt = Instant.ofEpochMilli(createdAt),
)

fun Neighbor.toEntity() = NeighborEntity(
    id = id,
    displayName = displayName,
    email = email,
    bio = bio,
    neighborhood = neighborhood,
    trades = trades,
    createdAt = createdAt.toEpochMilli(),
)

fun ListingEntity.toDomain() = Listing(
    id = id,
    sellerId = sellerId,
    title = title,
    priceCents = priceCents,
    category = category,
    condition = condition,
    description = description,
    neighborhood = neighborhood,
    photoColor = photoColor,
    photoAccent = photoAccent,
    photoMark = photoMark,
    createdAt = Instant.ofEpochMilli(createdAt),
    expiresAt = Instant.ofEpochMilli(expiresAt),
    sold = sold,
)

fun Listing.toEntity() = ListingEntity(
    id = id,
    sellerId = sellerId,
    title = title,
    priceCents = priceCents,
    category = category,
    condition = condition,
    description = description,
    neighborhood = neighborhood,
    photoColor = photoColor,
    photoAccent = photoAccent,
    photoMark = photoMark,
    createdAt = createdAt.toEpochMilli(),
    expiresAt = expiresAt.toEpochMilli(),
    sold = sold,
)

fun ConversationEntity.toDomain() = Conversation(
    id = id,
    listingId = listingId,
    memberIds = listOf(memberA, memberB),
    lastText = lastText,
    lastAt = lastAt?.let(Instant::ofEpochMilli),
    lastSenderId = lastSenderId,
)

fun MessageEntity.toDomain() = ChatMessage(
    id = id,
    conversationId = conversationId,
    senderId = senderId,
    text = text,
    createdAt = Instant.ofEpochMilli(createdAt),
)
