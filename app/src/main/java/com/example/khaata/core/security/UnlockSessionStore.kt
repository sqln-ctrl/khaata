package com.example.khaata.core.security

import android.content.Context
import android.os.SystemClock

interface SessionStore {
    fun start()
    fun remainingMillis(): Long
    fun clear()
}

class MemorySessionStore : SessionStore {
    private var started: Long? = null
    override fun start() { started = System.nanoTime() }
    override fun remainingMillis(): Long = started?.let {
        (UnlockSessionStore.DURATION - (System.nanoTime() - it) / 1_000_000).coerceIn(0, UnlockSessionStore.DURATION)
    } ?: 0
    override fun clear() { started = null }
}

/** A time-limited local session; no PIN or biometric data is stored. */
class UnlockSessionStore(context: Context) : SessionStore {
    private val preferences = context.getSharedPreferences("unlock_session", Context.MODE_PRIVATE)

    override fun start() {
        check(preferences.edit().putLong("elapsed", SystemClock.elapsedRealtime())
            .putLong("wall", System.currentTimeMillis()).commit())
    }

    override fun remainingMillis(): Long {
        val elapsedStart = preferences.getLong("elapsed", -1)
        val wallStart = preferences.getLong("wall", -1)
        val elapsed = SystemClock.elapsedRealtime() - elapsedStart
        val wall = System.currentTimeMillis() - wallStart
        if (elapsedStart < 0 || wallStart < 0 || elapsed < 0 || wall < 0) return 0
        return (DURATION - maxOf(elapsed, wall)).coerceIn(0, DURATION)
    }

    override fun clear() { check(preferences.edit().clear().commit()) }

    companion object { const val DURATION = 60 * 60 * 1000L }
}
