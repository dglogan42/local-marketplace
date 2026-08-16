package com.stoop.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface NeighborDao {
    @Query("SELECT * FROM neighbors ORDER BY displayName")
    fun observeAll(): Flow<List<NeighborEntity>>

    @Query("SELECT * FROM neighbors WHERE id = :id")
    fun observe(id: String): Flow<NeighborEntity?>

    @Query("SELECT * FROM neighbors WHERE lower(email) = lower(:email) LIMIT 1")
    suspend fun findByEmail(email: String): NeighborEntity?

    @Query("SELECT COUNT(*) FROM neighbors")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(neighbor: NeighborEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(neighbors: List<NeighborEntity>)
}

@Dao
interface ListingDao {
    @Query("SELECT * FROM listings ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ListingEntity>>

    @Query("SELECT * FROM listings WHERE id = :id")
    fun observe(id: String): Flow<ListingEntity?>

    @Query("SELECT * FROM listings WHERE sellerId = :sellerId ORDER BY createdAt DESC")
    fun observeBySeller(sellerId: String): Flow<List<ListingEntity>>

    @Query("SELECT COUNT(*) FROM listings")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(listing: ListingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(listings: List<ListingEntity>)

    @Query("UPDATE listings SET sold = 1 WHERE id = :id")
    suspend fun markSold(id: String)
}

@Dao
interface ConversationDao {
    @Query("SELECT * FROM conversations WHERE memberA = :userId OR memberB = :userId ORDER BY lastAt DESC")
    fun observeInbox(userId: String): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :id")
    suspend fun get(id: String): ConversationEntity?

    @Query("SELECT * FROM conversations WHERE id = :id")
    fun observe(id: String): Flow<ConversationEntity?>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(conversation: ConversationEntity)

    @Update
    suspend fun update(conversation: ConversationEntity)
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt")
    fun observe(conversationId: String): Flow<List<MessageEntity>>

    @Insert
    suspend fun insert(message: MessageEntity)
}

@Dao
interface SavedDao {
    @Query("SELECT listingId FROM saved WHERE userId = :userId")
    fun observeIds(userId: String): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM saved WHERE userId = :userId AND listingId = :listingId")
    suspend fun exists(userId: String, listingId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(saved: SavedEntity)

    @Query("DELETE FROM saved WHERE userId = :userId AND listingId = :listingId")
    suspend fun delete(userId: String, listingId: String)
}

@Dao
interface HiddenDao {
    @Query("SELECT listingId FROM hidden WHERE userId = :userId")
    fun observeIds(userId: String): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(hidden: HiddenEntity)
}
