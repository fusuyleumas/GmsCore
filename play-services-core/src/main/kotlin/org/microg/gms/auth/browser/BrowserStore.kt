// SPDX-License-Identifier: Apache-2.0

package org.microg.gms.auth.browser

import android.content.Context

enum class AuthDestination(val key: String) {
    LOGIN("bookmark.login"),
    SIGNUP("bookmark.signup")
}

internal class BrowserStore(context: Context) {

    companion object {
        private const val PREFS_NAME = "auth_browser"
        const val MAX_NAME_LENGTH = 80
    }

    private val prefs = context.applicationContext
        .getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

    data class Bookmark(
        val target: AuthDestination,
        val name: String
    )

    // Retrieve saved bookmarks.
    fun bookmarks(): List<Bookmark> {
        val values = prefs.all

        return AuthDestination.values().mapNotNull { target ->
            val name = values[target.key] as? String
                ?: return@mapNotNull null

            if (name.isBlank()) {
                return@mapNotNull null
            }

            Bookmark(target, name)
        }
    }

    // Save or rename a bookmark.
    fun saveBookmark(
        target: AuthDestination,
        name: String
    ): Boolean {

        val cleanName = name.trim()

        if (cleanName.isEmpty() ||
            cleanName.length > MAX_NAME_LENGTH
        ) {
            return false
        }

        prefs.edit()
            .putString(target.key, cleanName)
            .apply()

        return true
    }

    // Check whether a bookmark exists.
    fun hasBookmark(target: AuthDestination): Boolean {
        return prefs.contains(target.key)
    }

    // Delete a bookmark.
    fun deleteBookmark(target: AuthDestination) {
        prefs.edit()
            .remove(target.key)
            .apply()
    }
}