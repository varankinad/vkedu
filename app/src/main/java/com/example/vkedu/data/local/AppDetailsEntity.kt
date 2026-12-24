package com.example.vkedu.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_details")
data class AppDetailsEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val categoryKey: String,
    val categoryTitle: String,
    val iconUrl: String,
    val developer: String,
    val size: Float,
    val ageRating: Int,
    val screenshotUrlList: List<String>,
    @ColumnInfo(defaultValue = "0") val isInWishlist: Boolean = false,
)
