// SPDX-License-Identifier: Apache-2.0

package org.microg.gms.auth.browser

import android.webkit.WebViewClient

enum class PageLoadAction {

    NO_CHANGE,
    SHOW_ERROR,
    OFFER_RETRY;

    companion object {

        // Classify connection failures without modifying the WebView.
        @JvmStatic
        fun forError(
            errorCode: Int,
            isMainFrame: Boolean,
            requestMethod: String?
        ): PageLoadAction {

            // Ignore failures affecting individual page resources.
            if (!isMainFrame) {
                return NO_CHANGE
            }

            val networkFailure = when (errorCode) {
                WebViewClient.ERROR_HOST_LOOKUP,
                WebViewClient.ERROR_CONNECT,
                WebViewClient.ERROR_TIMEOUT,
                WebViewClient.ERROR_IO -> true

                else -> false
            }

            if (!networkFailure) {
                return NO_CHANGE
            }

            // Offer manual retry only for confirmed GET requests.
            return if (requestMethod == "GET") {
                OFFER_RETRY
            } else {
                SHOW_ERROR
            }
        }
    }
}
