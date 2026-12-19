package com.astrava.explorer.data.repository

import com.astrava.explorer.core.astronomy.CatalogEntry
import com.astrava.explorer.core.network.AstravaApi
import com.astrava.explorer.core.network.ExplorationLogBody
import com.astrava.explorer.core.network.FavoriteCreateBody
import com.astrava.explorer.core.storage.ExplorationLogEntity
import com.astrava.explorer.core.storage.FavoriteEntity
import com.astrava.explorer.core.storage.FavoritesDao
import com.astrava.explorer.core.storage.HistoryDao
import com.astrava.explorer.core.storage.RecentSearchEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FavoritesRepository @Inject constructor(
    private val api: AstravaApi,
    private val favoritesDao: FavoritesDao,
    private val historyDao: HistoryDao,
    private val authRepository: AuthRepository,
) {
    fun observeFavorites(): Flow<List<FavoriteEntity>> = favoritesDao.observeAll()
    fun observeIsFavorite(objectId: String): Flow<Boolean> = favoritesDao.observeIsFavorite(objectId)
    fun observeFavoriteCount(): Flow<Int> = favoritesDao.observeCount()
    fun observeRecentSearches(): Flow<List<RecentSearchEntity>> = historyDao.observeRecentSearches()
    fun observeExplorationLog(): Flow<List<ExplorationLogEntity>> = historyDao.observeExplorationLog()
    fun observeExploredCount(): Flow<Int> = historyDao.observeExploredCount()

    suspend fun toggleFavorite(entry: CatalogEntry, currentlyFavorite: Boolean) {
        if (currentlyFavorite) {
            favoritesDao.deleteById(entry.id)
            if (authRepository.isLoggedIn()) {
                runCatching { api.removeFavorite(entry.id) }
            }
        } else {
            val local = FavoriteEntity(
                objectId = entry.id,
                name = entry.name,
                category = entry.category,
                subType = entry.subType,
                distanceLabel = entry.distanceLabel,
                syncedToServer = false,
            )
            favoritesDao.upsert(local)
            if (authRepository.isLoggedIn()) {
                runCatching {
                    api.addFavorite(FavoriteCreateBody(entry.id))
                    favoritesDao.upsert(local.copy(syncedToServer = true))
                }
            }
        }
    }

    suspend fun syncFavoritesFromServer() {
        if (!authRepository.isLoggedIn()) return
        runCatching {
            val remote = api.getFavorites()
            favoritesDao.upsertAll(
                remote.map { fav ->
                    FavoriteEntity(
                        objectId = fav.objectId,
                        name = fav.celestialObject.name,
                        category = fav.celestialObject.category,
                        subType = fav.celestialObject.subType ?: fav.celestialObject.category,
                        distanceLabel = fav.celestialObject.distanceLabel ?: "Not Available",
                        note = fav.note,
                        syncedToServer = true,
                    )
                }
            )
        }
    }

    suspend fun recordSearch(query: String) {
        val cleaned = query.trim()
        if (cleaned.length >= 2) {
            historyDao.upsertSearch(RecentSearchEntity(cleaned))
        }
    }

    suspend fun recordExploration(objectId: String, objectName: String, sourceMode: String) {
        historyDao.insertExploration(
            ExplorationLogEntity(
                objectId = objectId,
                objectName = objectName,
                sourceMode = sourceMode,
            )
        )
        if (authRepository.isLoggedIn()) {
            runCatching { api.logExploration(ExplorationLogBody(objectId, sourceMode)) }
        }
    }
}
