package com.lifeos.app.core.di

import com.lifeos.app.core.data.SecurePreferences
import com.lifeos.app.feature.ai.data.AiApiService
import com.lifeos.app.feature.ai.data.ClaudeApiService
import com.lifeos.app.feature.ai.data.GeminiApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            // Only log in debug builds — no secrets in logs
            level = HttpLoggingInterceptor.Level.NONE
        }
        return OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
        }

    /**
     * Dynamic Retrofit for AI API — base URL comes from user settings (SecurePreferences).
     * A placeholder base URL is used here; actual calls set the full URL via @Url.
     */
    @Provides
    @Singleton
    @Named("ai")
    fun provideAiRetrofit(okHttpClient: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl("https://api.openai.com/") // placeholder — overridden at call time
            // Answers arrive in one piece, so a slow model can stay silent for longer than the shared 60 s.
            .client(okHttpClient.newBuilder().readTimeout(180, TimeUnit.SECONDS).build())
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    @Provides
    @Singleton
    fun provideAiApiService(@Named("ai") retrofit: Retrofit): AiApiService =
        retrofit.create(AiApiService::class.java)

    @Provides
    @Singleton
    fun provideGeminiApiService(@Named("ai") retrofit: Retrofit): GeminiApiService =
        retrofit.create(GeminiApiService::class.java)

    @Provides
    @Singleton
    fun provideClaudeApiService(@Named("ai") retrofit: Retrofit): ClaudeApiService =
        retrofit.create(ClaudeApiService::class.java)
}
