package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_cities")
data class FavoriteCityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val region: String = "",
    val country: String = "",
    val latitude: Double,
    val longitude: Double,
    val isSelected: Boolean = false
)

@Entity(tableName = "calendar_events")
data class CalendarEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val dateMillis: Long,
    val startTime: String = "09:00",
    val endTime: String = "10:00",
    val reminderMinutesBefore: Int = 15,
    val colorHex: Long = 0xFF38BDF8L,
    val source: String = "LOCAL"
)

@Entity(tableName = "news_articles")
data class NewsArticleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val imageUrl: String = "",
    val source: String = "Notícias",
    val link: String = "",
    val pubDate: String = "",
    val queryTag: String = "",
    val fetchedAtMillis: Long = System.currentTimeMillis()
)
