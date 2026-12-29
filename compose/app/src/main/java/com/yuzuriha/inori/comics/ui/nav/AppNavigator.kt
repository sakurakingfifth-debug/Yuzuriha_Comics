package com.yuzuriha.inori.comics.ui.nav

import top.yukonga.miuix.kmp.nav.core.NavBackStack
import top.yukonga.miuix.kmp.nav.core.NavKey

/**
 * Small helper over miuix-nav's [NavBackStack], modeled on the official Miuix
 * sample's `Navigator`: push / replace / pop / reset over the snapshot state list.
 */
class AppNavigator(
    val backStack: NavBackStack,
) {
    /** Push [key]; data-object destinations are idempotent (already-present keys are skipped). */
    fun push(key: NavKey) {
        if (key !in backStack) {
            backStack.add(key)
        }
    }

    /** Replace the top entry (or push when the stack is empty). */
    fun replace(key: NavKey) {
        if (backStack.isNotEmpty()) {
            backStack[backStack.lastIndex] = key
        } else {
            backStack.add(key)
        }
    }

    /** Pop the top entry. Returns false when only the root entry remains. */
    fun pop(): Boolean {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
            return true
        }
        return false
    }

    /** Clear the whole stack and start again at [key]. */
    fun resetTo(key: NavKey) {
        backStack.clear()
        backStack.add(key)
    }

    fun current(): NavKey? = backStack.lastOrNull()

    /** Next unique instance id for a pushed [AppRoute.Detail] entry. */
    fun nextDetailInstanceId(): Long =
        (backStack.filterIsInstance<AppRoute.Detail>().maxOfOrNull { it.instanceId } ?: 0L) + 1L

    /** Push a new detail entry for [comicId], allowing related-comic chains. */
    fun pushDetail(comicId: String) {
        backStack.add(AppRoute.Detail(comicId = comicId, instanceId = nextDetailInstanceId()))
    }
}
