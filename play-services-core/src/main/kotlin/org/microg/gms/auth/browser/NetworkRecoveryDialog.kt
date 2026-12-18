// SPDX-License-Identifier: Apache-2.0

package org.microg.gms.auth.browser

import android.app.Activity
import androidx.appcompat.app.AlertDialog
import com.google.android.gms.R

internal class NetworkRecoveryDialog(
    private val activity: Activity
) {

    private var activeDialog: AlertDialog? = null

    // Display a network recovery dialog.
    fun show(
        action: PageLoadAction,
        onRetry: Runnable
    ) {

        if (action == PageLoadAction.NO_CHANGE) {
            return
        }

        if (activity.isFinishing || activity.isDestroyed) {
            return
        }

        dismiss()

        val allowRetry =
            action == PageLoadAction.OFFER_RETRY

        val message = if (allowRetry) {
            R.string.auth_browser_network_retry_message
        } else {
            R.string.auth_browser_network_error_message
        }

        val builder = AlertDialog.Builder(activity)
            .setTitle(R.string.auth_browser_network_title)
            .setMessage(message)
            .setNegativeButton(
                android.R.string.cancel,
                null
            )

        // Retry requires an explicit user action.
        if (allowRetry) {

            builder.setPositiveButton(
                R.string.auth_browser_retry
            ) { dialog, _ ->

                if (dialog === activeDialog &&
                    !activity.isFinishing &&
                    !activity.isDestroyed
                ) {
                    dismiss()
                    onRetry.run()
                }
            }
        }

        val dialog = builder.create()

        activeDialog = dialog

        dialog.setOnDismissListener {
            if (activeDialog === dialog) {
                activeDialog = null
            }
        }

        dialog.show()
    }

    // Release the current recovery dialog.
    fun dismiss() {
        val dialog = activeDialog ?: return

        activeDialog = null
        dialog.dismiss()
    }
}
