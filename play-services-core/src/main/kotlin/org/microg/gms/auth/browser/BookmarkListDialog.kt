// SPDX-License-Identifier: Apache-2.0

package org.microg.gms.auth.browser

import android.content.Context
import androidx.appcompat.app.AlertDialog
import com.google.android.gms.R

internal class BookmarkListDialog(
    private val context: Context
) {

    fun create(
        current: AuthDestination,
        bookmarks: List<BrowserStore.Bookmark>,
        onAdd: (AuthDestination) -> Unit,
        onSelect: (BrowserStore.Bookmark) -> Unit
    ): AlertDialog {

        val builder = AlertDialog.Builder(context)
            .setTitle(R.string.auth_browser_bookmarks)
            .setNegativeButton(
                R.string.auth_bookmark_close,
                null
            )

        if (bookmarks.isEmpty()) {

            builder.setMessage(
                R.string.auth_bookmark_empty
            )

        } else {

            val items = bookmarks.map { bookmark ->

                val destination = when (bookmark.target) {
                    AuthDestination.LOGIN ->
                        R.string.auth_bookmark_login

                    AuthDestination.SIGNUP ->
                        R.string.auth_bookmark_signup
                }

                context.getString(
                    R.string.auth_bookmark_row,
                    context.getString(destination),
                    bookmark.name
                )

            }.toTypedArray()

            builder.setItems(items) { _, index ->
                onSelect(bookmarks[index])
            }
        }

        // Prevent duplicate destination bookmarks.
        if (bookmarks.none { it.target == current }) {

            builder.setPositiveButton(
                R.string.auth_bookmark_add
            ) { _, _ ->
                onAdd(current)
            }
        }

        return builder.create()
    }
}