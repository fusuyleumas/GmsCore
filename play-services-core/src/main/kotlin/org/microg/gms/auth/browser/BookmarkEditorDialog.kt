// SPDX-License-Identifier: Apache-2.0

package org.microg.gms.auth.browser

import android.content.Context
import android.content.DialogInterface
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.google.android.gms.R

internal class BookmarkEditorDialog(
    private val context: Context,
    private val store: BrowserStore
) {

    fun create(
        target: AuthDestination,
        onSaved: () -> Unit
    ): AlertDialog {

        val existing = store.bookmarks().firstOrNull {
            it.target == target
        }

        val isEditing = existing != null

        val defaultName = when (target) {
            AuthDestination.LOGIN ->
                R.string.auth_bookmark_login

            AuthDestination.SIGNUP ->
                R.string.auth_bookmark_signup
        }

        val builder = AlertDialog.Builder(context)

        // Bookmark name input.
        val input = EditText(builder.context).apply {
            setHint(R.string.auth_bookmark_name)

            inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS

            setSingleLine(true)
            setSelectAllOnFocus(true)
            isSaveEnabled = false

            setText(
                existing?.name ?: context.getString(defaultName)
            )
        }

        // Native dialog spacing.
        val container = LinearLayout(builder.context).apply {
            orientation = LinearLayout.VERTICAL

            val padding =
                (20 * resources.displayMetrics.density).toInt()

            setPadding(padding, padding / 2, padding, 0)

            addView(input)
        }

        val title = if (isEditing) {
            R.string.auth_bookmark_rename
        } else {
            R.string.auth_bookmark_add
        }

        val dialog = builder
            .setTitle(title)
            .setView(container)
            .setPositiveButton(
                R.string.auth_bookmark_save,
                null
            )
            .setNegativeButton(
                R.string.auth_bookmark_cancel,
                null
            )
            .create()

        // Validate before dismissing the dialog.
        dialog.setOnShowListener {

            val saveButton = dialog.getButton(
                DialogInterface.BUTTON_POSITIVE
            )

            saveButton.setOnClickListener {

                val name = input.text.toString().trim()

                if (!store.saveBookmark(target, name)) {
                    input.error = context.getString(
                        R.string.auth_bookmark_invalid
                    )
                    input.requestFocus()

                    return@setOnClickListener
                }

                val message = if (isEditing) {
                    R.string.auth_bookmark_updated
                } else {
                    R.string.auth_bookmark_saved
                }

                Toast.makeText(
                    context,
                    message,
                    Toast.LENGTH_SHORT
                ).show()

                dialog.dismiss()

                onSaved()
            }
        }

        return dialog
    }
}