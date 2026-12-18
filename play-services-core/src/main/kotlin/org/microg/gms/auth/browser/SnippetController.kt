// SPDX-License-Identifier: Apache-2.0

package org.microg.gms.auth.browser

import android.app.Activity
import androidx.appcompat.app.AlertDialog

internal class SnippetController(
    private val activity: Activity
) {

    private val store = SnippetStore(activity)

    private val listDialog = SnippetListDialog(
        activity,
        store
    )

    private val editorDialog = SnippetEditorDialog(
        activity,
        store
    )

    private val actionsDialog = SnippetActionsDialog(
        activity,
        store
    )

    private var activeDialog: AlertDialog? = null

    // Display the saved snippets list.
    fun showSnippets() {
        show {
            listDialog.create(
                onAdd = { showEditor(null) },
                onSelected = ::showActions
            )
        }
    }

    // Create or edit a snippet.
    private fun showEditor(
        snippet: SnippetStore.Snippet?
    ) {
        show {
            editorDialog.create(
                existing = snippet,
                onSaved = ::showSnippets
            )
        }
    }

    // Display available management actions.
    private fun showActions(
        snippet: SnippetStore.Snippet
    ) {
        show {
            actionsDialog.create(
                snippet = snippet,
                onEdit = ::showEditor,
                onDeleteRequested = ::showDeleteConfirmation
            )
        }
    }

    // Ask for confirmation before deletion.
    private fun showDeleteConfirmation(
        snippet: SnippetStore.Snippet
    ) {
        show {
            actionsDialog.createDeleteConfirmation(
                snippet = snippet,
                onDeleted = ::showSnippets
            )
        }
    }

    // Manage the active dialog.
    private fun show(
        createDialog: () -> AlertDialog
    ) {

        if (activity.isFinishing || activity.isDestroyed) {
            return
        }

        dismiss()

        val dialog = createDialog()

        activeDialog = dialog

        dialog.setOnDismissListener {
            if (activeDialog === dialog) {
                activeDialog = null
            }
        }

        dialog.show()
    }

    // Release the active dialog.
    fun dismiss() {
        val dialog = activeDialog ?: return

        activeDialog = null
        dialog.dismiss()
    }
}
