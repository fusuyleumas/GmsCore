// SPDX-License-Identifier: Apache-2.0

package org.microg.gms.auth.browser

import android.app.Activity
import androidx.appcompat.app.AlertDialog

internal class BookmarkController(
    private val activity: Activity,
    private val current: AuthDestination,
    private val onOpen: (AuthDestination) -> Unit
) {

    // Shared local storage.
    private val store = BrowserStore(activity)

    // Bookmark dialogs.
    private val listDialog =
        BookmarkListDialog(activity)

    private val editorDialog =
        BookmarkEditorDialog(activity, store)

    private val actionsDialog =
        BookmarkActionsDialog(activity, store)

    // Track the currently displayed dialog.
    private var activeDialog: AlertDialog? = null

    // Display the bookmark manager.
    fun showBookmarks() {

        val dialog = listDialog.create(
            current = current,
            bookmarks = store.bookmarks(),
            onAdd = ::showEditor,
            onSelect = ::showActions
        )

        showDialog(dialog)
    }

    // Add or rename a bookmark.
    private fun showEditor(
        target: AuthDestination
    ) {

        val dialog = editorDialog.create(
            target = target,
            onSaved = ::showBookmarks
        )

        showDialog(dialog)
    }

    // Display bookmark management options.
    private fun showActions(
        bookmark: BrowserStore.Bookmark
    ) {

        val dialog = actionsDialog.create(
            bookmark = bookmark,

            onOpen = { target ->
                dismiss()
                onOpen(target)
            },

            onRename = ::showEditor,

            onDeleteRequested = ::confirmDelete
        )

        showDialog(dialog)
    }

    // Display deletion confirmation.
    private fun confirmDelete(
        bookmark: BrowserStore.Bookmark
    ) {

        val dialog = actionsDialog.confirmDelete(
            bookmark = bookmark,
            onDeleted = ::showBookmarks
        )

        showDialog(dialog)
    }

    // Prevent overlapping dialogs.
    private fun showDialog(dialog: AlertDialog) {

        if (activity.isFinishing || activity.isDestroyed) {
            return
        }

        dismiss()

        activeDialog = dialog

        dialog.setOnDismissListener {
            if (activeDialog === dialog) {
                activeDialog = null
            }
        }

        dialog.show()
    }

    // Close any active bookmark dialog.
    fun dismiss() {
        activeDialog?.dismiss()
        activeDialog = null
    }
}