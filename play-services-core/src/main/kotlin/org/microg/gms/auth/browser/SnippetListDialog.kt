// SPDX-License-Identifier: Apache-2.0

package org.microg.gms.auth.browser

import android.content.Context
import androidx.appcompat.app.AlertDialog
import com.google.android.gms.R

internal class SnippetListDialog(
    private val context: Context,
    private val store: SnippetStore
) {

    fun create(
        onAdd: () -> Unit,
        onSelected: (SnippetStore.Snippet) -> Unit
    ): AlertDialog {

        // Retrieve saved snippets.
        val snippets = store.snippets()

        val builder = AlertDialog.Builder(context)
            .setTitle(R.string.auth_snippet_title)

        // Display an empty state or saved snippets.
        if (snippets.isEmpty()) {

            builder.setMessage(
                R.string.auth_snippet_empty
            )

        } else {

            val names = snippets.map {
                it.name
            }.toTypedArray()

            builder.setItems(names) { _, index ->

                val selected = snippets.getOrNull(index)
                    ?: return@setItems

                onSelected(selected)
            }
        }

        // Create a new snippet.
        builder.setPositiveButton(
            R.string.auth_snippet_add
        ) { _, _ ->
            onAdd()
        }

        // Close the manager.
        builder.setNegativeButton(
            R.string.auth_snippet_close,
            null
        )

        return builder.create()
    }
}
