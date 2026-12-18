// SPDX-License-Identifier: Apache-2.0

package org.microg.gms.auth.browser

import android.content.Context
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.google.android.gms.R

internal class BookmarkActionsDialog(
    private val context: Context,
    private val store: BrowserStore
) {

    // Create bookmark management menu.
    fun create(
        bookmark: BrowserStore.Bookmark,
        onOpen: (AuthDestination) -> Unit,
        onRename: (AuthDestination) -> Unit,
        onDeleteRequested: (BrowserStore.Bookmark) -> Unit
    ): AlertDialog {

        val actions = arrayOf(
            context.getString(R.string.auth_bookmark_open),
            context.getString(R.string.auth_bookmark_rename),
            context.getString(R.string.auth_bookmark_delete)
        )

        return AlertDialog.Builder(context)
            .setTitle(bookmark.name)
            .setItems(actions) { _, index ->

                when (index) {

                    0 -> {
                        onOpen(bookmark.target)
                    }

                    1 -> {
                        onRename(bookmark.target)
                    }

                    2 -> {
                        onDeleteRequested(bookmark)
                    }
                }
            }
            .setNegativeButton(
                R.string.auth_bookmark_cancel,
                null
            )
            .create()
    }

    // Confirm before deleting a bookmark.
    fun confirmDelete(
        bookmark: BrowserStore.Bookmark,
        onDeleted: () -> Unit
    ): AlertDialog {

        return AlertDialog.Builder(context)
            .setTitle(bookmark.name)
            .setMessage(
                R.string.auth_bookmark_delete_confirm
            )
            .setPositiveButton(
                R.string.auth_bookmark_delete
            ) { _, _ ->

                store.deleteBookmark(bookmark.target)

                Toast.makeText(
                    context,
                    R.string.auth_bookmark_deleted,
                    Toast.LENGTH_SHORT
                ).show()

                onDeleted()
            }
            .setNegativeButton(
                R.string.auth_bookmark_cancel,
                null
            )
            .create()
    }
}