package com.lifeos.app.feature.ai.teacher.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "teacher_progress")
data class TeacherProgressEntity(
    @PrimaryKey val date: String, // "yyyy-MM-dd"
    val targetLang: String,
    val nativeLang: String,
    val lessonsCompleted: Int = 0,
    val quizScore: Int = 0,
    val streakDays: Int = 0,
    val lastActivity: Long = System.currentTimeMillis()
)

@Dao
interface TeacherProgressDao {
    @Query("SELECT * FROM teacher_progress ORDER BY date DESC LIMIT 30")
    fun getRecentProgress(): Flow<List<TeacherProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TeacherProgressEntity)

    @Query("SELECT * FROM teacher_progress ORDER BY date DESC LIMIT 1")
    suspend fun getLatest(): TeacherProgressEntity?
}
