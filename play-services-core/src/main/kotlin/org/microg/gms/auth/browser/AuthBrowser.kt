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
import androidx.appcompat.widget.PopupMenu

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

    private val moreButton = toolbar.findViewById<View>(
        R.id.auth_browser_more
    )

    private val textSelectionController =
        TextSelectionController(webView)

    private val toolsMenu = PopupMenu(
        moreButton.context,
        moreButton
    )

    private var recoveryDialog: NetworkRecoveryDialog? = null
    private var recoveryOffered = false

    private fun canUseTools(): Boolean {
        return bookmarkController != null &&
            moreButton.isShown &&
            webView.isShown &&
            isAccountPage()
    }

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

        // Hidden until browser tools are connected.
        moreButton.visibility = View.GONE

        // Add the built-in text selection toggle.
        val textSelectionItem = toolsMenu.menu.add(
            R.string.auth_browser_allow_text_selection
        ).apply {
            isCheckable = true
            isChecked = textSelectionController.enabled

            setOnMenuItemClickListener { item ->
                if (canUseTools()) {
                    val allowSelection =
                        !textSelectionController.enabled

                    textSelectionController.enabled = allowSelection
                    item.isChecked = allowSelection
                    textSelectionController.applyToPage()
                }

                true
            }
        }

        // Display the browser tools menu.
        moreButton.setOnClickListener {

            if (canUseTools()) {
                textSelectionItem.isChecked = textSelectionController.enabled
                toolsMenu.show()
            }
        }

    }
    // Connect bookmark management to the host activity.
    fun setupBookmarks(
        activity: Activity,
        current: AuthDestination,
        navigator: BookmarkNavigator
    ) {

        bookmarkController?.dismiss()
        hideBrowserTools()

        // Initialise shared network recovery.
        dismissNetworkRecovery()
        recoveryDialog = NetworkRecoveryDialog(activity)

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

        val accountPage = isAccountPage()

        val bookmarksAvailable =
            bookmarkController != null && accountPage

        // Display browser tools and apply text selection.
        if (bookmarkController != null && accountPage) {
            moreButton.visibility = View.VISIBLE
            textSelectionController.applyToPage()
        } else {
            hideBrowserTools()
        }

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

    // Handle eligible network failures for the current page.
    fun handlePageLoadError(
        errorCode: Int,
        isMainFrame: Boolean,
        requestMethod: String?,
        failedUrl: String?
    ) {
        val recovery = recoveryDialog ?: return

        if (recoveryOffered) return

        val action = PageLoadAction.forError(
            errorCode,
            isMainFrame,
            requestMethod
        )

        if (action == PageLoadAction.NO_CHANGE) {
            return
        }

        val failedPage = failedUrl
            ?.substringBefore('#')
            ?: return

        // Check that the failed document is still current.
        fun isCurrentPage(): Boolean {
            return isAccountPage() &&
                webView.url?.substringBefore('#') == failedPage
        }

        if (!isCurrentPage()) return

        recoveryOffered = true

        recovery.show(action, Runnable {

            if (action == PageLoadAction.OFFER_RETRY &&
                recoveryOffered &&
                recoveryDialog === recovery &&
                isCurrentPage()
            ) {
                webView.reload()
            }
        })
    }

    // Reset recovery state during navigation or cleanup.
    private fun dismissNetworkRecovery() {
        recoveryOffered = false
        recoveryDialog?.dismiss()
    }

    // Hide browser tools and dismiss the popup menu.
    private fun hideBrowserTools() {
        moreButton.visibility = View.GONE
        toolsMenu.dismiss()
    }

    // Hide toolbar during loading or authentication completion.
    fun hide() {
        toolbar.visibility = View.GONE
        bookmarkButton.visibility = View.GONE
        domain.text = null

        bookmarkController?.dismiss()
        hideBrowserTools()
        dismissNetworkRecovery()
    }

    // Release browser management resources.
    fun dispose() {
        hide()

        bookmarkButton.setOnClickListener(null)
        moreButton.setOnClickListener(null)

        toolsMenu.menu.clear()

        bookmarkController = null
        recoveryDialog = null
    }
}
