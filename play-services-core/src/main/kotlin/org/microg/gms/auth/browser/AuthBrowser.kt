// SPDX-License-Identifier: Apache-2.0

package org.microg.gms.auth.browser

import android.view.LayoutInflater
import android.view.View
import android.webkit.WebView
import android.widget.RelativeLayout
import android.widget.TextView
import com.google.android.gms.R
import java.net.URI
import java.net.URISyntaxException

class AuthBrowser @JvmOverloads constructor(
    private val webView: WebView,
    parent: RelativeLayout,
    belowId: Int = View.NO_ID
) {

    private val toolbar = LayoutInflater.from(parent.context)
        .inflate(R.layout.auth_browser_bar, parent, false)

    private val domain = toolbar.findViewById<TextView>(
        R.id.auth_browser_domain
    )

    private val back = toolbar.findViewById<View>(
        R.id.auth_browser_back
    )

    private val reload = toolbar.findViewById<View>(
        R.id.auth_browser_reload
    )

    init {
        // Position the toolbar.
        val toolbarParams =
            toolbar.layoutParams as RelativeLayout.LayoutParams

        if (belowId != View.NO_ID) {
            toolbarParams.addRule(RelativeLayout.BELOW, belowId)
        }

        parent.addView(toolbar, toolbarParams)

        // Position the existing WebView below the toolbar.
        val webParams =
            webView.layoutParams as RelativeLayout.LayoutParams

        webParams.addRule(RelativeLayout.BELOW, toolbar.id)
        webView.layoutParams = webParams

        // Back navigation.
        back.setOnClickListener {
            if (webView.isShown && webView.canGoBack()) {
                webView.goBack()
            }
        }

        // Reload current webpage.
        reload.setOnClickListener {
            if (webView.isShown) {
                webView.reload()
            }
        }

        // Hide unfinished features for now.
        toolbar.findViewById<View>(
            R.id.auth_browser_bookmarks
        ).visibility = View.GONE

        toolbar.findViewById<View>(
            R.id.auth_browser_more
        ).visibility = View.GONE
    }

    // Extract the current HTTPS domain.
    private fun currentDomain(): String? {
        val url = webView.url ?: return null

        return try {
            val uri = URI(url)

            if (!uri.scheme.equals("https", true) ||
                uri.rawUserInfo != null
            ) {
                null
            } else {
                uri.host
            }
        } catch (_: URISyntaxException) {
            null
        }
    }

    // Update the toolbar after navigation.
    fun refresh() {
        val host = currentDomain()

        if (webView.visibility != View.VISIBLE ||
            host.isNullOrEmpty()
        ) {
            hide()
            return
        }

        domain.text = host

        back.isEnabled = webView.canGoBack()
        back.alpha = if (back.isEnabled) 1f else 0.38f

        toolbar.visibility = View.VISIBLE
    }

    // Hide toolbar during loading or authentication completion.
    fun hide() {
        toolbar.visibility = View.GONE
        domain.text = null
    }
}