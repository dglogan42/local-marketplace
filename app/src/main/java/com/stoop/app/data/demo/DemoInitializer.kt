package com.stoop.app.data.demo

import com.stoop.app.data.AppInitializer
import com.stoop.app.data.local.ConversationEntity
import com.stoop.app.data.local.ListingDao
import com.stoop.app.data.local.MessageEntity
import com.stoop.app.data.local.NeighborDao
import com.stoop.app.data.local.SeedData
import com.stoop.app.data.local.StoopDatabase
import com.stoop.app.data.local.toEntity
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DemoInitializer @Inject constructor(
    private val neighbors: NeighborDao,
    private val listings: ListingDao,
    private val db: StoopDatabase,
) : AppInitializer {
    override suspend fun onStart() {
        if (neighbors.count() > 0) return
        neighbors.upsertAll(SeedData.neighbors.map { it.toEntity() })
        listings.insertAll(SeedData.listings().map { it.toEntity() })

        val conversations = db.conversations()
        val messages = db.messages()
        val now = Instant.parse("2026-08-16T18:00:00Z").toEpochMilli()

        conversations.insert(
            ConversationEntity(
                id = "jules_priya_vinyl",
                listingId = "vinyl",
                memberA = "jules",
                memberB = "priya",
                lastText = "Make it $75 and it's yours. 18th and Guerrero.",
                lastAt = now - 3_600_000,
                lastSenderId = "priya",
            ),
        )
        conversations.insert(
            ConversationEntity(
                id = "jules_sam_bike",
                listingId = "bike",
                memberA = "jules",
                memberB = "sam",
                lastText = "Yes 56. Stem is 90mm. Come ride it on the Highway lot Saturday 10.",
                lastAt = now - 7_200_000,
                lastSenderId = "sam",
            ),
        )
        SeedData.threadTexts.forEachIndexed { index, (convo, sender, text) ->
            messages.insert(
                MessageEntity(
                    id = "seed-$index",
                    conversationId = convo,
                    senderId = sender,
                    text = text,
                    createdAt = now - (4 - index) * 1_800_000L,
                ),
            )
        }
    }
}
