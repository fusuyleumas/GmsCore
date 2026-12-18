// SPDX-License-Identifier: Apache-2.0

package org.microg.gms.auth.browser

import android.content.Context
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.google.android.gms.R

internal class SnippetActionsDialog(
    private val context: Context,
    private val store: SnippetStore
) {

    // Display available snippet management actions.
    fun create(
        snippet: SnippetStore.Snippet,
        onEdit: (SnippetStore.Snippet) -> Unit,
        onDeleteRequested: (SnippetStore.Snippet) -> Unit
    ): AlertDialog {

        val actions = arrayOf(
            context.getString(R.string.auth_snippet_edit),
            context.getString(R.string.auth_snippet_delete)
        )

        return AlertDialog.Builder(context)
            .setTitle(snippet.name)
            .setItems(actions) { _, index ->

                when (index) {
                    0 -> onEdit(snippet)
                    1 -> onDeleteRequested(snippet)
                }
            }
            .setNegativeButton(
                R.string.auth_snippet_cancel,
                null
            )
            .create()
    }

    // Require confirmation before deleting a snippet.
    fun createDeleteConfirmation(
        snippet: SnippetStore.Snippet,
        onDeleted: () -> Unit
    ): AlertDialog {

        return AlertDialog.Builder(context)
            .setTitle(snippet.name)
            .setMessage(
                R.string.auth_snippet_delete_confirm
            )
            .setPositiveButton(
                R.string.auth_snippet_delete
            ) { _, _ ->

                store.deleteSnippet(snippet.id)

                Toast.makeText(
                    context,
                    R.string.auth_snippet_deleted,
                    Toast.LENGTH_SHORT
                ).show()

                onDeleted()
            }
            .setNegativeButton(
                R.string.auth_snippet_cancel,
                null
            )
            .create()
    }
}
