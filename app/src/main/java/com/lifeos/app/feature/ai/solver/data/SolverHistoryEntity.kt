package com.lifeos.app.feature.ai.solver.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "solver_history")
data class SolverHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val question: String,
    val answer: String,
    val imageUri: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface SolverHistoryDao {
    @Query("SELECT * FROM solver_history ORDER BY timestamp DESC")
    fun getAll(): Flow<List<SolverHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SolverHistoryEntity)

    @Delete
    suspend fun delete(entity: SolverHistoryEntity)
}
