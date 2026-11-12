package com.lifeos.app.core.di

import android.content.Context
import androidx.room.Room
import com.lifeos.app.core.data.LifeOsDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): LifeOsDatabase =
        Room.databaseBuilder(
            context,
            LifeOsDatabase::class.java,
            "lifeos_db"
        )
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideChatDao(db: LifeOsDatabase) = db.chatDao()

    @Provides
    fun provideMessageDao(db: LifeOsDatabase) = db.messageDao()

    @Provides
    fun provideStepDao(db: LifeOsDatabase) = db.stepDao()

    @Provides
    fun provideNewsDao(db: LifeOsDatabase) = db.newsDao()

    @Provides
    fun provideSolverHistoryDao(db: LifeOsDatabase) = db.solverHistoryDao()

    @Provides
    fun provideTeacherProgressDao(db: LifeOsDatabase) = db.teacherProgressDao()
}
