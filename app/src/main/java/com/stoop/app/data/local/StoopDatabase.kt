package com.stoop.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        NeighborEntity::class,
        ListingEntity::class,
        ConversationEntity::class,
        MessageEntity::class,
        SavedEntity::class,
        HiddenEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class StoopDatabase : RoomDatabase() {
    abstract fun neighbors(): NeighborDao
    abstract fun listings(): ListingDao
    abstract fun conversations(): ConversationDao
    abstract fun messages(): MessageDao
    abstract fun saved(): SavedDao
    abstract fun hidden(): HiddenDao
}
