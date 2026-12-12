package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.entity.FavoriteCityEntity
import com.example.data.local.entity.NewsArticleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteCityDao {
    @Query("SELECT * FROM favorite_cities ORDER BY isSelected DESC, name ASC")
    fun observeCities(): Flow<List<FavoriteCityEntity>>

    @Query("SELECT * FROM favorite_cities WHERE isSelected = 1 LIMIT 1")
    fun observeSelectedCity(): Flow<FavoriteCityEntity?>

    @Query("SELECT * FROM favorite_cities WHERE isSelected = 1 LIMIT 1")
    suspend fun getSelectedCityOnce(): FavoriteCityEntity?

    @Query("SELECT COUNT(*) FROM favorite_cities")
    suspend fun countCities(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCity(city: FavoriteCityEntity): Long

    @Query("UPDATE favorite_cities SET isSelected = 0")
    suspend fun clearSelection()

    @Query("UPDATE favorite_cities SET isSelected = 1 WHERE id = :cityId")
    suspend fun selectCity(cityId: Long)

    @Delete
    suspend fun deleteCity(city: FavoriteCityEntity)
}

@Dao
interface CalendarEventDao {
    @Query("SELECT * FROM calendar_events ORDER BY dateMillis ASC, startTime ASC")
    fun observeAllEvents(): Flow<List<CalendarEventEntity>>

    @Query("SELECT * FROM calendar_events WHERE dateMillis >= :fromMillis ORDER BY dateMillis ASC, startTime ASC")
    fun observeUpcomingEvents(fromMillis: Long): Flow<List<CalendarEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: CalendarEventEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(events: List<CalendarEventEntity>)

    @Update
    suspend fun updateEvent(event: CalendarEventEntity)

    @Delete
    suspend fun deleteEvent(event: CalendarEventEntity)

    @Query("DELETE FROM calendar_events WHERE source = :source")
    suspend fun deleteBySource(source: String)
}

@Dao
interface NewsArticleDao {
    @Query("SELECT * FROM news_articles ORDER BY id ASC LIMIT 5")
    fun observeTop5(): Flow<List<NewsArticleEntity>>

    @Query("SELECT * FROM news_articles ORDER BY id ASC LIMIT 5")
    suspend fun getTop5Once(): List<NewsArticleEntity>

    @Query("SELECT MAX(fetchedAtMillis) FROM news_articles")
    suspend fun getLastFetchedAt(): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(articles: List<NewsArticleEntity>)

    @Query("DELETE FROM news_articles")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceAll5(articles: List<NewsArticleEntity>) {
        clearAll()
        if (articles.isNotEmpty()) {
            insertAll(articles.take(5))
        }
    }
}
