package com.thesystem.core.di

import com.thesystem.BuildConfig
import com.thesystem.core.data.remote.CodeforcesApiService
import com.thesystem.core.data.remote.CompanionApiService
import com.thesystem.core.data.remote.GemmaApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.gotrue.GoTrue
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    // ── Moshi JSON parser ─────────────────────────────────────────────────

    @Provides
    @Singleton
    fun provideMoshi(): Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    // ── OkHttp base client ────────────────────────────────────────────────

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG)
                    HttpLoggingInterceptor.Level.BODY
                else
                    HttpLoggingInterceptor.Level.NONE
            }
        )
        .build()

    // ── Supabase client ───────────────────────────────────────────────────
    // Single client shared across auth, postgrest, storage, realtime

    @Provides
    @Singleton
    fun provideSupabaseClient(): SupabaseClient = createSupabaseClient(
        supabaseUrl = BuildConfig.SUPABASE_URL,
        supabaseKey = BuildConfig.SUPABASE_ANON_KEY
    ) {
        install(GoTrue)
        install(Postgrest)
        install(Storage)
        install(Realtime)
    }

    // ── Codeforces API ────────────────────────────────────────────────────

    @Provides
    @Singleton
    @Named("codeforces")
    fun provideCodeforcesRetrofit(okHttpClient: OkHttpClient, moshi: Moshi): Retrofit =
        Retrofit.Builder()
            .baseUrl("https://codeforces.com/api/")
            .client(
                okHttpClient.newBuilder()
                    // CF rate limit: 1 req/sec — add 1.1s delay interceptor
                    .addInterceptor { chain ->
                        Thread.sleep(1100)
                        chain.proceed(chain.request())
                    }
                    .build()
            )
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()

    @Provides
    @Singleton
    fun provideCodeforcesApiService(
        @Named("codeforces") retrofit: Retrofit
    ): CodeforcesApiService = retrofit.create(CodeforcesApiService::class.java)

    // ── Companion web app API ─────────────────────────────────────────────

    @Provides
    @Singleton
    @Named("companion")
    fun provideCompanionRetrofit(okHttpClient: OkHttpClient, moshi: Moshi): Retrofit =
        Retrofit.Builder()
            .baseUrl(BuildConfig.COMPANION_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()

    @Provides
    @Singleton
    fun provideCompanionApiService(
        @Named("companion") retrofit: Retrofit
    ): CompanionApiService = retrofit.create(CompanionApiService::class.java)

    // ── Gemma 4 Cloud API ─────────────────────────────────────────────────

    @Provides
    @Singleton
    @Named("gemma")
    fun provideGemmaRetrofit(okHttpClient: OkHttpClient, moshi: Moshi): Retrofit =
        Retrofit.Builder()
            .baseUrl("https://generativelanguage.googleapis.com/")
            .client(
                okHttpClient.newBuilder()
                    .addInterceptor { chain ->
                        // Inject API key on every request
                        val original = chain.request()
                        val url = original.url.newBuilder()
                            .addQueryParameter("key", BuildConfig.GEMMA_API_KEY)
                            .build()
                        chain.proceed(original.newBuilder().url(url).build())
                    }
                    .readTimeout(60, TimeUnit.SECONDS) // Gemma can be slow
                    .build()
            )
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()

    @Provides
    @Singleton
    fun provideGemmaApiService(
        @Named("gemma") retrofit: Retrofit
    ): GemmaApiService = retrofit.create(GemmaApiService::class.java)
}
