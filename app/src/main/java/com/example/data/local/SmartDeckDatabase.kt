package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.local.dao.CalendarEventDao
import com.example.data.local.dao.FavoriteCityDao
import com.example.data.local.dao.NewsArticleDao
import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.entity.FavoriteCityEntity
import com.example.data.local.entity.NewsArticleEntity

@Database(
    entities = [
        FavoriteCityEntity::class,
        CalendarEventEntity::class,
        NewsArticleEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class SmartDeckDatabase : RoomDatabase() {
    abstract fun favoriteCityDao(): FavoriteCityDao
    abstract fun calendarEventDao(): CalendarEventDao
    abstract fun newsArticleDao(): NewsArticleDao

    companion object {
        @Volatile
        private var INSTANCE: SmartDeckDatabase? = null

        fun getInstance(context: Context): SmartDeckDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SmartDeckDatabase::class.java,
                    "smart_deck.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
