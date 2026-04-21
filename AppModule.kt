package com.thesystem.core.di

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.thesystem.core.util.NetworkMonitor
import com.thesystem.core.util.SessionManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    /**
     * Encrypted preferences for JWT token + hunter ID.
     * Uses AES256_GCM + AES256_SIV — hardware-backed on Android 11+.
     */
    @Provides
    @Singleton
    @Named("encrypted")
    fun provideEncryptedPrefs(@ApplicationContext context: Context): SharedPreferences {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        return EncryptedSharedPreferences.create(
            context,
            "system_secure_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    /**
     * Plain preferences for non-sensitive UI state (onboarding seen, theme, etc.)
     */
    @Provides
    @Singleton
    @Named("plain")
    fun providePlainPrefs(@ApplicationContext context: Context): SharedPreferences =
        context.getSharedPreferences("system_prefs", Context.MODE_PRIVATE)

    @Provides
    @Singleton
    fun provideSessionManager(
        @Named("encrypted") prefs: SharedPreferences
    ): SessionManager = SessionManager(prefs)

    @Provides
    @Singleton
    fun provideNetworkMonitor(
        @ApplicationContext context: Context
    ): NetworkMonitor = NetworkMonitor(context)
}
