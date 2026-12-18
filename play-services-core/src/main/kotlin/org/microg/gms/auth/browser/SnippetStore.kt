// SPDX-License-Identifier: Apache-2.0

package org.microg.gms.auth.browser

import android.content.Context
import java.util.UUID

internal class SnippetStore(context: Context) {

    companion object {
        private const val PREFS_NAME = "auth_snippets"
        const val MAX_NAME_LENGTH = 80
    }

    private val prefs = context.applicationContext
        .getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

    class Snippet(
        val id: String,
        val name: String,
        val code: String
    )

    // Retrieve saved snippets alphabetically.
    fun snippets(): List<Snippet> {
        val values = prefs.all

        return values.mapNotNull { (key, value) ->

            if (!key.startsWith("name.") || value !is String) {
                return@mapNotNull null
            }

            val id = key.removePrefix("name.")

            val code = values["code.$id"] as? String
                ?: return@mapNotNull null

            Snippet(id, value, code)

        }.sortedBy { it.name.lowercase() }
    }

    // Create or update a snippet.
    fun saveSnippet(
        name: String,
        code: String,
        id: String? = null
    ): Boolean {

        val cleanName = name.trim()

        if (cleanName.isEmpty() ||
            cleanName.length > MAX_NAME_LENGTH ||
            code.isBlank()
        ) {
            return false
        }

        if (id != null && !prefs.contains("name.$id")) {
            return false
        }

        val snippetId = id ?: UUID.randomUUID().toString()

        prefs.edit()
            .putString("name.$snippetId", cleanName)
            .putString("code.$snippetId", code)
            .apply()

        return true
    }

    // Delete a saved snippet.
    fun deleteSnippet(id: String) {
        prefs.edit()
            .remove("name.$id")
            .remove("code.$id")
            .apply()
    }
}
