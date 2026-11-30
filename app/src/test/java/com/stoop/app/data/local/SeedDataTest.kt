package com.stoop.app.data.local

import com.stoop.app.domain.CITY
import com.stoop.app.domain.Category
import com.stoop.app.domain.Condition
import com.stoop.app.domain.DEMO_EMAIL
import com.stoop.app.domain.Neighborhood
import com.stoop.app.domain.formatNzd
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SeedDataTest {
    @Test
    fun aucklandSeedKeepsDemoSignInThreadsAndPrices() {
        assertEquals("auckland", CITY)
        assertEquals(8, SeedData.neighbors.size)
        assertEquals(DEMO_EMAIL, SeedData.neighbors.single { it.id == "aroha" }.email)
        assertTrue(SeedData.neighbors.all { it.email.endsWith("@stoop.demo") })

        val listings = SeedData.listings()
        assertEquals(18, listings.size)
        val neighborIds = SeedData.neighbors.map { it.id }.toSet()
        assertTrue(listings.all { it.sellerId in neighborIds })
        assertTrue(listings.all { it.priceCents in 0..500_00 })
        assertTrue(listings.all { it.priceCents == 0 || it.priceLabel.startsWith("NZ$") })
        assertEquals("Free", listings.single { it.id == "free-lamp" }.priceLabel)
        assertEquals("NZ$420", formatNzd(420))
        assertEquals("NZ$1,000", formatNzd(1000))

        val categories = listings.map { it.category }.toSet()
        assertTrue(categories.containsAll(listOf(
            Category.Furniture, Category.Bikes, Category.Electronics, Category.Home,
            Category.Garden, Category.Apparel, Category.Sports, Category.Media, Category.Kids,
            Category.Other,
        )))
        val conditions = listings.map { it.condition }.toSet()
        assertTrue(conditions.containsAll(Condition.entries.toList()))

        val used = listings.map { it.neighborhood }.toSet()
        Neighborhood.entries.filter { it != Neighborhood.Other }.forEach { suburb ->
            assertTrue("${suburb.label} is missing from the seed", suburb in used)
        }

        val vinyl = listings.single { it.id == "vinyl" }
        val bike = listings.single { it.id == "bike" }
        assertEquals(chatId("aroha", vinyl.sellerId, vinyl.id), SeedData.VINYL_THREAD)
        assertEquals(chatId("aroha", bike.sellerId, bike.id), SeedData.BIKE_THREAD)
        assertEquals("ananya", vinyl.sellerId)
        assertEquals("sione", bike.sellerId)
        assertTrue(SeedData.threadTexts.any { it.first == SeedData.VINYL_THREAD && it.second == "aroha" })
        assertTrue(SeedData.threadTexts.any { it.first == SeedData.VINYL_THREAD && it.second == "ananya" })
        assertTrue(SeedData.threadTexts.any { it.first == SeedData.BIKE_THREAD && it.second == "aroha" })
        assertTrue(SeedData.threadTexts.any { it.first == SeedData.BIKE_THREAD && it.second == "sione" })
        assertTrue(SeedData.threadTexts.all { it.second in neighborIds })
        assertTrue(SeedData.threadTexts.filter { it.first == SeedData.VINYL_THREAD }.all { "NZ$" in it.third })
        assertTrue(SeedData.threadTexts.none { "Guerrero" in it.third || "Highway" in it.third })
        assertTrue(listings.any { it.neighborhood == Neighborhood.Balmoral && "Dominion Road" in it.description })
    }

    private fun chatId(buyerId: String, sellerId: String, listingId: String): String {
        val pair = listOf(buyerId, sellerId).sorted()
        return "${pair[0]}_${pair[1]}_$listingId"
    }
}
