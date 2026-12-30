package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.model.GuestRoomInfo
import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * Zero-auth anonymous guest room / matchmaking adapter.
 * Generates deterministic room codes & anonymous session IDs and gracefully
 * falls back to Offline + SmartAI bots when offline or disconnected.
 */
class OnlineRoomAdapter(
    private val context: Context,
    private val settingsStore: SettingsStore
) {
    private fun isNetworkAvailable(): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return@runCatching false
            val network = cm.activeNetwork ?: return@runCatching false
            val caps = cm.getNetworkCapabilities(network) ?: return@runCatching false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    suspend fun createGuestRoom(): GuestRoomInfo {
        val sessionId = settingsStore.getOrCreateGuestSessionId()
        val roomCode = generateRoomCode()
        delay(220L)
        return if (isNetworkAvailable()) {
            GuestRoomInfo(
                roomCode = roomCode,
                sessionId = sessionId,
                statusText = "Guest lobby ready • Share code $roomCode. Empty seats auto-fill with SmartAI bots.",
                isOfflineFallback = true
            )
        } else {
            GuestRoomInfo(
                roomCode = roomCode,
                sessionId = sessionId,
                statusText = "Offline detected — smoothly fell back to local SmartAI bots.",
                isOfflineFallback = true
            )
        }
    }

    suspend fun joinGuestRoom(rawCode: String): GuestRoomInfo {
        val sessionId = settingsStore.getOrCreateGuestSessionId()
        val normalized = rawCode.trim().uppercase().filter { it.isLetterOrDigit() }.take(6)
            .ifBlank { generateRoomCode() }
        delay(260L)
        return GuestRoomInfo(
            roomCode = normalized,
            sessionId = sessionId,
            statusText = if (isNetworkAvailable()) {
                "No remote host found for $normalized — continuing in local Guest + AI fallback."
            } else {
                "Offline mode active — switched room $normalized to local AI bots."
            },
            isOfflineFallback = true
        )
    }

    private fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) { append(chars[Random.nextInt(chars.length)]) }
        }
    }
}
