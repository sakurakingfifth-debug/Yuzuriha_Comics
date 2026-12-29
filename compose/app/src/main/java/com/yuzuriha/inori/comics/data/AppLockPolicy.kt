package com.yuzuriha.inori.comics.data

/**
 * Mirrors Flutter's `needAuth` guard: the lock is required only when the user
 * opted in at launch and the device actually has a secure lock screen
 * (biometric or PIN/pattern/password). Devices without any secure lock are
 * allowed through so the user can never be locked out.
 */
object AppLockPolicy {
    fun lockRequired(needAuthAtLaunch: Boolean, deviceSecure: Boolean): Boolean =
        needAuthAtLaunch && deviceSecure

    fun isLocked(
        needAuthAtLaunch: Boolean,
        deviceSecure: Boolean,
        authorized: Boolean,
    ): Boolean = lockRequired(needAuthAtLaunch, deviceSecure) && !authorized
}
