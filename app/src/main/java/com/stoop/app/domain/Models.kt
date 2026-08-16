package com.stoop.app.domain

import java.time.Duration
import java.time.Instant

enum class Category(val label: String) {
    Furniture("Furniture"),
    Bikes("Bikes"),
    Electronics("Electronics"),
    Home("Home"),
    Garden("Garden"),
    Apparel("Apparel"),
    Sports("Sports"),
    Media("Media"),
    Kids("Kids"),
    Other("Other"),
}

enum class Condition(val label: String) {
    New("New"),
    LikeNew("Like new"),
    Good("Good"),
    Fair("Fair"),
}

enum class Neighborhood(val label: String) {
    Mission("Mission"),
    SoMa("SoMa"),
    Dogpatch("Dogpatch"),
    Potrero("Potrero"),
    Marina("Marina"),
    HayesValley("Hayes Valley"),
    Castro("Castro"),
    NoeValley("Noe Valley"),
    BernalHeights("Bernal Heights"),
    Richmond("Richmond"),
    Sunset("Sunset"),
    NorthBeach("North Beach"),
    Other("Other"),
}

data class Neighbor(
    val id: String,
    val displayName: String,
    val email: String = "",
    val bio: String = "",
    val neighborhood: Neighborhood = Neighborhood.Other,
    val trades: Int = 0,
    val createdAt: Instant = Instant.now(),
) {
    val onboarded: Boolean
        get() = displayName.isNotBlank() && neighborhood != Neighborhood.Other

    val initials: String
        get() = displayName.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "?" }
}

data class Listing(
    val id: String,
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
    val createdAt: Instant = Instant.now(),
    val expiresAt: Instant = createdAt.plus(Duration.ofDays(14)),
    val sold: Boolean = false,
) {
    val priceLabel: String
        get() = if (priceCents == 0) "Free" else "$${priceCents / 100}"

    fun expired(now: Instant = Instant.now()): Boolean = now.isAfter(expiresAt)
}

data class Conversation(
    val id: String,
    val listingId: String,
    val memberIds: List<String>,
    val lastText: String = "",
    val lastAt: Instant? = null,
    val lastSenderId: String = "",
)

data class ChatMessage(
    val id: String,
    val conversationId: String,
    val senderId: String,
    val text: String,
    val createdAt: Instant = Instant.now(),
)

const val CITY = "san-francisco"
const val LISTING_LIFE_DAYS = 14L
