package com.yuzuriha.inori.comics.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockPolicyTest {
    @Test
    fun defaultPreferencesDoNotRequireAuth() {
        assertFalse(AppPreferences().needAuth)
        assertTrue(AppPreferences(needAuth = true).needAuth)
    }

    @Test
    fun disabledAuthNeverLocksEvenOnSecureDevice() {
        assertFalse(AppLockPolicy.lockRequired(needAuthAtLaunch = false, deviceSecure = true))
        assertFalse(AppLockPolicy.isLocked(false, true, authorized = false))
    }

    @Test
    fun devicesWithoutSecureLockAreAllowedThrough() {
        assertFalse(AppLockPolicy.lockRequired(needAuthAtLaunch = true, deviceSecure = false))
        assertFalse(AppLockPolicy.isLocked(true, deviceSecure = false, authorized = false))
    }

    @Test
    fun enabledAuthOnSecureDeviceRequiresUnlock() {
        assertTrue(AppLockPolicy.lockRequired(needAuthAtLaunch = true, deviceSecure = true))
        assertTrue(AppLockPolicy.isLocked(true, deviceSecure = true, authorized = false))
    }

    @Test
    fun successfulAuthenticationUnlocksApp() {
        assertFalse(AppLockPolicy.isLocked(true, deviceSecure = true, authorized = true))
    }

    @Test
    fun failedAuthenticationKeepsLockScreen() {
        // A cancelled/failed prompt never flips authorized, so the overlay stays.
        assertTrue(AppLockPolicy.isLocked(true, deviceSecure = true, authorized = false))
    }
}
