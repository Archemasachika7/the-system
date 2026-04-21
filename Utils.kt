package com.thesystem.core.util

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject

// ─────────────────────────────────────────────────────────────────────────────
// SESSION MANAGER — stores JWT + hunter ID in EncryptedSharedPreferences
// ─────────────────────────────────────────────────────────────────────────────

class SessionManager @Inject constructor(
    private val prefs: SharedPreferences
) {
    companion object {
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_HUNTER_ID = "hunter_id"
        private const val KEY_FIREBASE_UID = "firebase_uid"
        private const val KEY_SUPABASE_UID = "supabase_uid"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
    }

    fun saveSession(
        accessToken: String,
        refreshToken: String,
        hunterId: String,
        supabaseUid: String
    ) {
        prefs.edit()
            .putString(KEY_ACCESS_TOKEN, accessToken)
            .putString(KEY_REFRESH_TOKEN, refreshToken)
            .putString(KEY_HUNTER_ID, hunterId)
            .putString(KEY_SUPABASE_UID, supabaseUid)
            .putBoolean(KEY_IS_LOGGED_IN, true)
            .apply()
    }

    fun getAccessToken(): String? = prefs.getString(KEY_ACCESS_TOKEN, null)
    fun getRefreshToken(): String? = prefs.getString(KEY_REFRESH_TOKEN, null)
    fun getHunterId(): String? = prefs.getString(KEY_HUNTER_ID, null)
    fun getSupabaseUid(): String? = prefs.getString(KEY_SUPABASE_UID, null)
    fun isLoggedIn(): Boolean = prefs.getBoolean(KEY_IS_LOGGED_IN, false)

    fun getBearerToken(): String = "Bearer ${getAccessToken()}"

    fun clearSession() {
        prefs.edit().clear().apply()
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// NETWORK MONITOR — emits connectivity state as Flow
// Workers check this before hitting APIs
// ─────────────────────────────────────────────────────────────────────────────

class NetworkMonitor @Inject constructor(
    private val context: Context
) {
    val isOnline: Flow<Boolean> = callbackFlow {
        val connectivityManager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(true)
            }
            override fun onLost(network: Network) {
                trySend(false)
            }
            override fun onUnavailable() {
                trySend(false)
            }
        }

        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            .build()

        connectivityManager.registerNetworkCallback(request, callback)

        // Emit current state immediately
        val currentNetwork = connectivityManager.activeNetwork
        val capabilities = connectivityManager.getNetworkCapabilities(currentNetwork)
        val isCurrentlyOnline = capabilities?.hasCapability(
            NetworkCapabilities.NET_CAPABILITY_INTERNET
        ) == true && capabilities.hasCapability(
            NetworkCapabilities.NET_CAPABILITY_VALIDATED
        )
        trySend(isCurrentlyOnline)

        awaitClose {
            connectivityManager.unregisterNetworkCallback(callback)
        }
    }.distinctUntilChanged()

    fun isCurrentlyOnline(): Boolean {
        val connectivityManager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
               capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// DATE UTILS — used by workers + stats aggregator
// ─────────────────────────────────────────────────────────────────────────────

object DateUtils {
    fun todayString(): String {
        val cal = java.util.Calendar.getInstance()
        return "%04d-%02d-%02d".format(
            cal.get(java.util.Calendar.YEAR),
            cal.get(java.util.Calendar.MONTH) + 1,
            cal.get(java.util.Calendar.DAY_OF_MONTH)
        )
    }

    fun dayStartMs(date: String): Long {
        val parts = date.split("-")
        return java.util.Calendar.getInstance().apply {
            set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt(), 0, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun yesterdayString(): String {
        val cal = java.util.Calendar.getInstance()
        cal.add(java.util.Calendar.DAY_OF_MONTH, -1)
        return "%04d-%02d-%02d".format(
            cal.get(java.util.Calendar.YEAR),
            cal.get(java.util.Calendar.MONTH) + 1,
            cal.get(java.util.Calendar.DAY_OF_MONTH)
        )
    }

    fun formatDuration(ms: Long): String {
        val totalSecs = ms / 1000
        val hours = totalSecs / 3600
        val mins = (totalSecs % 3600) / 60
        return when {
            hours > 0 -> "${hours}h ${mins}m"
            else -> "${mins}m"
        }
    }

    fun deadlineLabel(deadlineMs: Long): String {
        val now = System.currentTimeMillis()
        val diff = deadlineMs - now
        if (diff <= 0) return "Overdue"
        val hours = diff / 3_600_000
        val mins = (diff % 3_600_000) / 60_000
        return when {
            hours >= 24 -> "${hours / 24}d remaining"
            hours > 0 -> "${hours}h ${mins}m remaining"
            else -> "${mins}m remaining"
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// XP + RANK CALCULATOR
// ─────────────────────────────────────────────────────────────────────────────

object RankCalculator {
    // XP required PER SEASON to rank up (not cumulative)
    private val rankThresholds = mapOf(
        "F_TO_E" to 1_000,
        "E_TO_D" to 2_500,
        "D_TO_C" to 5_000,
        "C_TO_B" to 10_000,
        "B_TO_A" to 20_000,
        "A_TO_S" to 50_000
    )

    fun xpForNextRank(currentRank: com.thesystem.core.data.local.entities.HunterRank): Int? =
        when (currentRank) {
            com.thesystem.core.data.local.entities.HunterRank.F -> rankThresholds["F_TO_E"]
            com.thesystem.core.data.local.entities.HunterRank.E -> rankThresholds["E_TO_D"]
            com.thesystem.core.data.local.entities.HunterRank.D -> rankThresholds["D_TO_C"]
            com.thesystem.core.data.local.entities.HunterRank.C -> rankThresholds["C_TO_B"]
            com.thesystem.core.data.local.entities.HunterRank.B -> rankThresholds["B_TO_A"]
            com.thesystem.core.data.local.entities.HunterRank.A -> rankThresholds["A_TO_S"]
            com.thesystem.core.data.local.entities.HunterRank.S -> null // Max rank
        }

    fun nextRank(
        current: com.thesystem.core.data.local.entities.HunterRank
    ): com.thesystem.core.data.local.entities.HunterRank? =
        when (current) {
            com.thesystem.core.data.local.entities.HunterRank.F -> com.thesystem.core.data.local.entities.HunterRank.E
            com.thesystem.core.data.local.entities.HunterRank.E -> com.thesystem.core.data.local.entities.HunterRank.D
            com.thesystem.core.data.local.entities.HunterRank.D -> com.thesystem.core.data.local.entities.HunterRank.C
            com.thesystem.core.data.local.entities.HunterRank.C -> com.thesystem.core.data.local.entities.HunterRank.B
            com.thesystem.core.data.local.entities.HunterRank.B -> com.thesystem.core.data.local.entities.HunterRank.A
            com.thesystem.core.data.local.entities.HunterRank.A -> com.thesystem.core.data.local.entities.HunterRank.S
            com.thesystem.core.data.local.entities.HunterRank.S -> null
        }

    fun levelFromXp(totalXp: Int): Int = when {
        totalXp < 500   -> 1
        totalXp < 1500  -> 2
        totalXp < 3000  -> 3
        totalXp < 6000  -> 4
        totalXp < 10000 -> 5
        totalXp < 15000 -> 6
        totalXp < 22000 -> 7
        totalXp < 30000 -> 8
        totalXp < 40000 -> 9
        else -> 10
    }
}
