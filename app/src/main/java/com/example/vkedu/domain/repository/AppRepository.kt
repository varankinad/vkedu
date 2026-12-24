package com.example.vkedu.domain.repository

import com.example.vkedu.domain.model.App
import com.example.vkedu.domain.model.Category
import kotlinx.coroutines.flow.Flow

interface AppRepository {
    suspend fun getApps(): Result<List<App>>
    suspend fun getCategories(): Result<List<Category>>
    suspend fun getAppById(id: String): Result<App>
    fun observeAppDetails(id: String): Flow<App>
    suspend fun toggleWishlist(id: String)
    suspend fun loadRatingsSequentially(ids: List<String>): Map<String, Float>
    suspend fun loadRatingsInParallel(ids: List<String>): Map<String, Float>
}
