package com.stoop.app.domain

import java.text.DecimalFormat
import java.text.NumberFormat
import java.time.Duration
import java.time.Instant
import java.util.Currency
import java.util.Locale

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
    MtEden("Mt Eden"),
    Balmoral("Balmoral"),
    Ponsonby("Ponsonby"),
    GreyLynn("Grey Lynn"),
    Kingsland("Kingsland"),
    Newmarket("Newmarket"),
    Onehunga("Onehunga"),
    Devonport("Devonport"),
    Henderson("Henderson"),
    Manukau("Manukau"),
    Papatoetoe("Papatoetoe"),
    Otahuhu("Ōtāhuhu"),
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
        get() = if (priceCents == 0) "Free" else formatNzd(priceCents / 100)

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

private val nzLocale: Locale = Locale.forLanguageTag("en-NZ")

/** Whole dollars, en-NZ grouping, with an explicit NZ$ symbol (the locale's own symbol is "$"). */
fun formatNzd(dollars: Int): String {
    val format = NumberFormat.getCurrencyInstance(nzLocale)
    format.currency = Currency.getInstance("NZD")
    format.maximumFractionDigits = 0
    format.minimumFractionDigits = 0
    if (format is DecimalFormat) {
        val symbols = format.decimalFormatSymbols
        symbols.currencySymbol = "NZ$"
        format.decimalFormatSymbols = symbols
    }
    return format.format(dollars)
}

const val CITY = "auckland"
const val DEMO_EMAIL = "aroha@stoop.demo"
const val LISTING_LIFE_DAYS = 14L
