// SPDX-License-Identifier: Apache-2.0

package org.microg.gms.auth.browser

import android.content.Context
import android.content.DialogInterface
import android.graphics.Typeface
import android.text.InputType
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.google.android.gms.R

internal class SnippetEditorDialog(
    private val context: Context,
    private val store: SnippetStore
) {

    fun create(
        existing: SnippetStore.Snippet? = null,
        onSaved: () -> Unit
    ): AlertDialog {

        val builder = AlertDialog.Builder(context)
        val isEditing = existing != null

        // Snippet name.
        val nameInput = EditText(builder.context).apply {
            setHint(R.string.auth_snippet_name)

            inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS

            setSingleLine(true)
            isSaveEnabled = false

            setText(existing?.name.orEmpty())
        }

        // Multiline code editor.
        val codeInput = EditText(builder.context).apply {
            setHint(R.string.auth_snippet_code)

            inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS

            typeface = Typeface.MONOSPACE
            textSize = 14f

            gravity = Gravity.TOP or Gravity.START

            minLines = 8
            setHorizontallyScrolling(false)

            isSaveEnabled = false

            setText(existing?.code.orEmpty())
        }

        // Native editor layout.
        val container = LinearLayout(builder.context).apply {
            orientation = LinearLayout.VERTICAL

            val padding =
                (20 * resources.displayMetrics.density).toInt()

            setPadding(padding, padding / 2, padding, 0)

            addView(nameInput)
            addView(codeInput)
        }

        // Support smaller screens and longer content.
        val scrollView = ScrollView(builder.context).apply {
            addView(container)
        }

        val title = if (isEditing) {
            R.string.auth_snippet_edit
        } else {
            R.string.auth_snippet_add
        }

        val dialog = builder
            .setTitle(title)
            .setView(scrollView)
            .setPositiveButton(
                R.string.auth_snippet_save,
                null
            )
            .setNegativeButton(
                R.string.auth_snippet_cancel,
                null
            )
            .create()

        // Validate before closing the editor.
        dialog.setOnShowListener {

            val saveButton = dialog.getButton(
                DialogInterface.BUTTON_POSITIVE
            )

            saveButton.setOnClickListener {

                val name = nameInput.text.toString().trim()
                val code = codeInput.text.toString()

                if (name.isEmpty() ||
                    name.length > SnippetStore.MAX_NAME_LENGTH
                ) {
                    nameInput.error = context.getString(
                        R.string.auth_snippet_invalid_name,
                        SnippetStore.MAX_NAME_LENGTH
                    )

                    nameInput.requestFocus()
                    return@setOnClickListener
                }

                if (code.isBlank()) {
                    codeInput.error = context.getString(
                        R.string.auth_snippet_empty_code
                    )

                    codeInput.requestFocus()
                    return@setOnClickListener
                }

                if (!store.saveSnippet(name, code, existing?.id)) {
                    Toast.makeText(
                        context,
                        R.string.auth_snippet_save_failed,
                        Toast.LENGTH_SHORT
                    ).show()

                    return@setOnClickListener
                }

                val message = if (isEditing) {
                    R.string.auth_snippet_updated
                } else {
                    R.string.auth_snippet_saved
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
