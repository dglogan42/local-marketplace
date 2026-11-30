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
        val texts = SeedData.threadTexts
        fun sentAt(index: Int) = now - (texts.size - index) * 1_800_000L

        suspend fun insertThread(id: String, listingId: String, memberA: String, memberB: String) {
            val lastIndex = texts.indexOfLast { it.first == id }
            val last = texts[lastIndex]
            conversations.insert(
                ConversationEntity(
                    id = id,
                    listingId = listingId,
                    memberA = memberA,
                    memberB = memberB,
                    lastText = last.third,
                    lastAt = sentAt(lastIndex),
                    lastSenderId = last.second,
                ),
            )
        }

        insertThread(SeedData.VINYL_THREAD, "vinyl", "ananya", "aroha")
        insertThread(SeedData.BIKE_THREAD, "bike", "aroha", "sione")
        texts.forEachIndexed { index, (convo, sender, text) ->
            messages.insert(
                MessageEntity(
                    id = "seed-$index",
                    conversationId = convo,
                    senderId = sender,
                    text = text,
                    createdAt = sentAt(index),
                ),
            )
        }
    }
}
