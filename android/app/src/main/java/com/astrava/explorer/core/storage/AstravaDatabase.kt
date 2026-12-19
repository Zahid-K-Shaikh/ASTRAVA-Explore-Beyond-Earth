package com.astrava.explorer.core.storage

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        FavoriteEntity::class,
        CachedObjectEntity::class,
        RecentSearchEntity::class,
        ExplorationLogEntity::class,
        ChatMessageEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AstravaDatabase : RoomDatabase() {
    abstract fun favoritesDao(): FavoritesDao
    abstract fun catalogCacheDao(): CatalogCacheDao
    abstract fun historyDao(): HistoryDao
    abstract fun chatDao(): ChatDao
}
