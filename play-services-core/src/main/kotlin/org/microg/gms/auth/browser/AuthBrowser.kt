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
import android.app.Activity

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

    private val bookmarkButton = toolbar.findViewById<View>(
        R.id.auth_browser_bookmarks
    )

    private var bookmarkController: BookmarkController? = null

    fun interface BookmarkNavigator {
        fun open(target: AuthDestination)
    }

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

        // Hidden until the host connects bookmark navigation.
        bookmarkButton.visibility = View.GONE

        // Additional tools will be implemented later.
        toolbar.findViewById<View>(
            R.id.auth_browser_more
        ).visibility = View.GONE
    }
    // Connect bookmark management to the host activity.
    fun setupBookmarks(
        activity: Activity,
        current: AuthDestination,
        navigator: BookmarkNavigator
    ) {

        bookmarkController?.dismiss()

        bookmarkController = BookmarkController(
            activity,
            current
        ) { target ->

            if (bookmarkButton.isShown &&
                webView.isShown &&
                isAccountPage()
            ) {
                navigator.open(target)
            }
        }

        bookmarkButton.setOnClickListener {

            if (webView.isShown && isAccountPage()) {
                bookmarkController?.showBookmarks()
            }
        }

        refresh()
    }

    // Restrict bookmark actions to the expected HTTPS origin.
    private fun isAccountPage(): Boolean {

        val url = webView.url ?: return false

        return try {
            val uri = URI(url)

            uri.scheme.equals("https", true) &&
                uri.rawAuthority.equals(
                    "accounts.google.com",
                    true
                )
        } catch (_: URISyntaxException) {
            false
        }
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
        val bookmarksAvailable =
            bookmarkController != null && isAccountPage()

        bookmarkButton.visibility = if (bookmarksAvailable) {
            View.VISIBLE
        } else {
            bookmarkController?.dismiss()
            View.GONE
        }

        back.isEnabled = webView.canGoBack()
        back.alpha = if (back.isEnabled) 1f else 0.38f

        toolbar.visibility = View.VISIBLE
    }

    // Hide toolbar during loading or authentication completion.
    fun hide() {
        toolbar.visibility = View.GONE
        bookmarkButton.visibility = View.GONE
        domain.text = null
        bookmarkController?.dismiss()
    }

    // Release bookmark resources.
    fun dispose() {
        hide()
        bookmarkButton.setOnClickListener(null)
        bookmarkController = null
    }
}