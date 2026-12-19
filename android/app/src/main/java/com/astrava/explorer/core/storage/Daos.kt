package com.astrava.explorer.core.storage

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoritesDao {
    @Query("SELECT * FROM favorites ORDER BY savedAtEpochMs DESC")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE objectId = :objectId)")
    fun observeIsFavorite(objectId: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: FavoriteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<FavoriteEntity>)

    @Query("DELETE FROM favorites WHERE objectId = :objectId")
    suspend fun deleteById(objectId: String)

    @Query("SELECT COUNT(*) FROM favorites")
    fun observeCount(): Flow<Int>
}

@Dao
interface CatalogCacheDao {
    @Query("SELECT * FROM cached_objects ORDER BY name ASC")
    fun observeAll(): Flow<List<CachedObjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<CachedObjectEntity>)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM recent_searches ORDER BY searchedAtEpochMs DESC LIMIT 10")
    fun observeRecentSearches(): Flow<List<RecentSearchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSearch(entry: RecentSearchEntity)

    @Query("DELETE FROM recent_searches")
    suspend fun clearSearches()

    @Query("SELECT * FROM exploration_log ORDER BY viewedAtEpochMs DESC LIMIT 25")
    fun observeExplorationLog(): Flow<List<ExplorationLogEntity>>

    @Insert
    suspend fun insertExploration(entry: ExplorationLogEntity)

    @Query("SELECT COUNT(DISTINCT objectId) FROM exploration_log")
    fun observeExploredCount(): Flow<Int>
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_messages ORDER BY createdAtEpochMs ASC")
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    @Insert
    suspend fun insert(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages")
    suspend fun clear()
}
