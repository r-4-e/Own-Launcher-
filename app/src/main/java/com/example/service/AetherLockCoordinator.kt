package com.example.service

import android.os.SystemClock

/**
 * Single source of truth coordinating screen-off/screen-on lock state across
 * [AetherLockScreenService], [com.example.LockScreenActivity], and [com.example.MainActivity].
 */
object AetherLockCoordinator {

    private const val DUPLICATE_LAUNCH_GUARD_MS = 250L

    @Volatile
    var isLockEnabled: Boolean = true

    @Volatile
    var isLockPending: Boolean = false

    @Volatile
    var isLockActivityResumed: Boolean = false

    @Volatile
    var lastScreenOffMs: Long = 0L

    @Volatile
    var lastUnlockedAtMs: Long = 0L

    @Volatile
    var lastLaunchRequestedMs: Long = 0L

    fun onScreenOff(nowMs: Long = SystemClock.elapsedRealtime()) {
        if (!isLockEnabled) return
        isLockPending = true
        lastScreenOffMs = nowMs
        lastLaunchRequestedMs = 0L
    }

    fun armManualLock() {
        isLockPending = true
        lastLaunchRequestedMs = 0L
    }

    fun markUnlocked(nowMs: Long = SystemClock.elapsedRealtime()) {
        isLockPending = false
        isLockActivityResumed = false
        lastUnlockedAtMs = nowMs
        lastLaunchRequestedMs = 0L
    }

    fun onLockActivityResumed() {
        isLockActivityResumed = true
    }

    fun onLockActivityPaused() {
        isLockActivityResumed = false
    }

    fun canAttemptActivityLaunch(nowMs: Long = SystemClock.elapsedRealtime()): Boolean {
        if (!isLockEnabled || !isLockPending) return false
        if (isLockActivityResumed) return false
        if (nowMs - lastLaunchRequestedMs < DUPLICATE_LAUNCH_GUARD_MS) return false
        return true
    }

    fun markActivityLaunchRequested(nowMs: Long = SystemClock.elapsedRealtime()) {
        lastLaunchRequestedMs = nowMs
    }

    fun shouldShowOverlayInMainActivity(): Boolean {
        return isLockEnabled && isLockPending && !isLockActivityResumed
    }

    fun resetForTest() {
        isLockEnabled = true
        isLockPending = false
        isLockActivityResumed = false
        lastScreenOffMs = 0L
        lastUnlockedAtMs = 0L
        lastLaunchRequestedMs = 0L
    }
}
