package com.example.vkedu.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDetailsDao {
    @Query("SELECT * FROM app_details WHERE id = :id")
    fun getAppDetails(id: String): Flow<AppDetailsEntity?>

    @Query("SELECT * FROM app_details WHERE id = :id")
    suspend fun findAppDetails(id: String): AppDetailsEntity?

    @Query("UPDATE app_details SET isInWishlist = :isInWishlist WHERE id = :id")
    suspend fun updateWishlistStatus(id: String, isInWishlist: Boolean)

    @Upsert
    suspend fun upsertAppDetails(entity: AppDetailsEntity)

    @Transaction
    suspend fun cacheAppDetails(entity: AppDetailsEntity): AppDetailsEntity {
        val cachedWishlistStatus = findAppDetails(entity.id)?.isInWishlist
        val updated = entity.copy(isInWishlist = cachedWishlistStatus ?: entity.isInWishlist)
        upsertAppDetails(updated)
        return updated
    }

    @Transaction
    suspend fun toggleWishlist(id: String) {
        val current = findAppDetails(id) ?: return
        updateWishlistStatus(id, !current.isInWishlist)
    }
}
