package com.lifeos.app.core.data

import androidx.room.Database
import androidx.room.RoomDatabase
import com.lifeos.app.feature.ai.chat.data.ChatDao
import com.lifeos.app.feature.ai.chat.data.ChatEntity
import com.lifeos.app.feature.ai.chat.data.MessageDao
import com.lifeos.app.feature.ai.chat.data.MessageEntity
import com.lifeos.app.feature.ai.solver.data.SolverHistoryDao
import com.lifeos.app.feature.ai.solver.data.SolverHistoryEntity
import com.lifeos.app.feature.ai.teacher.data.TeacherProgressDao
import com.lifeos.app.feature.ai.teacher.data.TeacherProgressEntity
import com.lifeos.app.feature.news.data.NewsDao
import com.lifeos.app.feature.news.data.NewsEntity
import com.lifeos.app.feature.pedometer.data.StepDao
import com.lifeos.app.feature.pedometer.data.StepEntity

@Database(
    entities = [
        ChatEntity::class,
        MessageEntity::class,
        StepEntity::class,
        NewsEntity::class,
        SolverHistoryEntity::class,
        TeacherProgressEntity::class,
    ],
    version = 1,
    exportSchema = false
)
abstract class LifeOsDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao
    abstract fun messageDao(): MessageDao
    abstract fun stepDao(): StepDao
    abstract fun newsDao(): NewsDao
    abstract fun solverHistoryDao(): SolverHistoryDao
    abstract fun teacherProgressDao(): TeacherProgressDao
}
