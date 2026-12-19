package com.astrava.explorer.di

import android.content.Context
import androidx.room.Room
import com.astrava.explorer.BuildConfig
import com.astrava.explorer.core.network.AstravaApi
import com.astrava.explorer.core.network.AuthInterceptor
import com.astrava.explorer.core.storage.AstravaDatabase
import com.astrava.explorer.core.storage.CatalogCacheDao
import com.astrava.explorer.core.storage.ChatDao
import com.astrava.explorer.core.storage.FavoritesDao
import com.astrava.explorer.core.storage.HistoryDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(authInterceptor: AuthInterceptor): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)

        if (BuildConfig.DEBUG) {
            val logger = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
                redactHeader("Authorization")
            }
            builder.addInterceptor(logger)
        }
        return builder.build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient, json: Json): Retrofit =
        Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

    @Provides
    @Singleton
    fun provideAstravaApi(retrofit: Retrofit): AstravaApi =
        retrofit.create(AstravaApi::class.java)

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AstravaDatabase =
        Room.databaseBuilder(context, AstravaDatabase::class.java, "astrava_local.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides fun provideFavoritesDao(db: AstravaDatabase): FavoritesDao = db.favoritesDao()
    @Provides fun provideCatalogCacheDao(db: AstravaDatabase): CatalogCacheDao = db.catalogCacheDao()
    @Provides fun provideHistoryDao(db: AstravaDatabase): HistoryDao = db.historyDao()
    @Provides fun provideChatDao(db: AstravaDatabase): ChatDao = db.chatDao()
}
