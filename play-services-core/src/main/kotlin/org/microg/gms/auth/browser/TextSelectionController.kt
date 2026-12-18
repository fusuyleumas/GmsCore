// SPDX-License-Identifier: Apache-2.0

package org.microg.gms.auth.browser

import android.content.Context
import android.net.Uri
import android.webkit.WebView

internal class TextSelectionController(
    private val webView: WebView
) {

    private val preferences =
        webView.context.applicationContext.getSharedPreferences(
            "auth_browser_preferences",
            Context.MODE_PRIVATE
        )

    var enabled: Boolean
        get() = preferences.getBoolean(
            "allow_text_selection",
            false
        )
        set(value) {
            preferences.edit()
                .putBoolean("allow_text_selection", value)
                .apply()
        }

    fun applyToPage() {
        val url = webView.url ?: return
        val uri = Uri.parse(url)

        if (!uri.scheme.equals("https", true) ||
            !uri.encodedAuthority.equals("accounts.google.com", true)
        ) {
            return
        }

        val selection = if (enabled) "text" else "none"

        val script = """
            (function() {
                if (location.protocol !== 'https:' ||
                    location.host !== 'accounts.google.com' ||
                    !document.head) {
                    return;
                }

                var style = document.getElementById(
                    'microg-auth-text-selection'
                );

                if (style && style.tagName !== 'STYLE') {
                    return;
                }

                if (!style) {
                    style = document.createElement('style');
                    style.id = 'microg-auth-text-selection';
                    document.head.appendChild(style);
                }

                style.textContent =
                    'body {' +
                    '-webkit-user-select: $selection !important;' +
                    'user-select: $selection !important;' +
                    '}';
            })();
        """.trimIndent()

        webView.evaluateJavascript(script, null)
    }
}
