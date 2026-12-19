package com.astrava.explorer.core.storage

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val objectId: String,
    val name: String,
    val category: String,
    val subType: String,
    val distanceLabel: String,
    val note: String? = null,
    val savedAtEpochMs: Long = System.currentTimeMillis(),
    val syncedToServer: Boolean = false,
)

@Entity(tableName = "cached_objects")
data class CachedObjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val designation: String,
    val category: String,
    val subType: String,
    val constellation: String?,
    val distanceLabel: String,
    val description: String,
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "recent_searches")
data class RecentSearchEntity(
    @PrimaryKey val query: String,
    val searchedAtEpochMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "exploration_log")
data class ExplorationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val objectId: String,
    val objectName: String,
    val sourceMode: String,
    val viewedAtEpochMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val role: String, // "user" or "assistant"
    val content: String,
    val telemetryBadge: String? = null,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
)
