package com.lifeos.app.feature.pedometer.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "steps")
data class StepEntity(
    @PrimaryKey val date: String, // "yyyy-MM-dd"
    val steps: Int
)

@Dao
interface StepDao {
    @Query("SELECT * FROM steps ORDER BY date DESC LIMIT 30")
    fun getLast30Days(): Flow<List<StepEntity>>

    @Query("SELECT * FROM steps WHERE date = :date LIMIT 1")
    suspend fun getByDate(date: String): StepEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: StepEntity)
}
