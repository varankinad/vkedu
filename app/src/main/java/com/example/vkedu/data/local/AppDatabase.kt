package com.example.vkedu.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.google.gson.Gson

@Database(entities = [AppDetailsEntity::class], version = 1)
@TypeConverters(ScreenshotUrlListConverter::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDetailsDao(): AppDetailsDao
}

class ScreenshotUrlListConverter {
    private val gson = Gson()

    @TypeConverter
    fun encode(urls: List<String>): String = gson.toJson(urls)

    @TypeConverter
    fun decode(urls: String): List<String> = gson.fromJson(urls, Array<String>::class.java).toList()
}
