package com.lifeos.app.feature.news.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "news")
data class NewsEntity(
    @PrimaryKey val link: String,
    val title: String,
    val description: String?,
    val pubDate: String?,
    val language: String, // "tr" or "fa"
    val cachedAt: Long = System.currentTimeMillis()
)

@Dao
interface NewsDao {
    @Query("SELECT * FROM news WHERE language = :lang ORDER BY cachedAt DESC LIMIT 50")
    fun getByLanguage(lang: String): Flow<List<NewsEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<NewsEntity>)

    @Query("DELETE FROM news WHERE language = :lang AND cachedAt < :before")
    suspend fun deleteOld(lang: String, before: Long)
}
