/*
 * SPDX-FileCopyrightText: 2023 microG Project Team
 * SPDX-License-Identifier: Apache-2.0
 */

package org.microg.gms.accountsettings.ui

import androidx.webkit.WebViewFeature
import android.content.Intent
import android.content.Intent.URI_INTENT_SCHEME
import android.net.Uri
import android.os.Build.VERSION.SDK_INT
import android.provider.Settings
import android.util.Log
import android.view.View
import android.webkit.CookieManager
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.lifecycle.lifecycleScope
import androidx.webkit.WebResourceErrorCompat
import androidx.webkit.WebViewClientCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.microg.gms.auth.AuthConstants
import org.microg.gms.auth.AuthManager
import org.microg.gms.auth.login.LoginActivity
import org.microg.gms.common.Constants.GMS_PACKAGE_NAME
import org.microg.gms.common.PackageUtils
import java.net.URLEncoder
import java.util.Locale
import androidx.core.net.toUri
import android.graphics.Bitmap
import org.microg.gms.auth.browser.AuthBrowser

private const val TAG = "AccountSettingsWebView"

class WebViewHelper(private val activity: MainActivity, private val webView: WebView, private val allowedPrefixes: Set<String> = emptySet<String>()) {
    private var saveUserAvatar = false
    fun openWebView(
        url: String?,
        accountName: String?,
        callingPackage: String? = null,
        signupBrowser: AuthBrowser? = null
    ) {
        prepareWebViewSettings(webView.settings, callingPackage)
        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                view: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>,
                fileChooserParams: FileChooserParams
            ): Boolean {
                return activity.showFileChooser(fileChooserParams, filePathCallback)
            }
        }
        webView.webViewClient = object : WebViewClientCompat() {
            private var pageLoading = signupBrowser != null

            override fun onPageStarted(
                view: WebView?,
                url: String?,
                favicon: Bitmap?
            ) {
                super.onPageStarted(view, url, favicon)

                pageLoading = true
                signupBrowser?.hide()
            }

            override fun doUpdateVisitedHistory(
                view: WebView?,
                url: String?,
                isReload: Boolean
            ) {
                super.doUpdateVisitedHistory(
                    view,
                    url,
                    isReload
                )

                if (!pageLoading) {
                    updateSignupToolbar(signupBrowser)
                }
            }

            // Forward eligible signup network failures.
            private fun reportSignupError(
                view: WebView?,
                errorCode: Int,
                requestMethod: String?,
                failedUrl: String?
            ) {
                val browser = signupBrowser ?: return

                if (view !== webView ||
                    !pageLoading ||
                    activity.isFinishing ||
                    activity.isDestroyed
                ) {
                    return
                }

                if (!isSignupPage(failedUrl)) {
                    return
                }

                browser.handlePageLoadError(
                    errorCode = errorCode,
                    isMainFrame = true,
                    requestMethod = requestMethod,
                    failedUrl = failedUrl
                )
            }

            // Modern AndroidX WebView error handling.
            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: WebResourceErrorCompat
            ) {
                Log.w(TAG, "Error loading: $error")

                if (signupBrowser == null ||
                    android.os.Build.VERSION.SDK_INT < 21 ||
                    !request.isForMainFrame
                ) {
                    return
                }

                if (!WebViewFeature.isFeatureSupported(
                        WebViewFeature.WEB_RESOURCE_ERROR_GET_CODE
                    )
                ) {
                    return
                }

                reportSignupError(
                    view,
                    error.errorCode,
                    request.method,
                    request.url.toString()
                )
            }

            // Legacy WebView error handling, including API 19.
            @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
            override fun onReceivedError(
                view: WebView?,
                errorCode: Int,
                description: String?,
                failingUrl: String?
            ) {
                super.onReceivedError(
                    view,
                    errorCode,
                    description,
                    failingUrl
                )

                reportSignupError(
                    view,
                    errorCode,
                    null,
                    failingUrl
                )
            }

            override fun onPageFinished(
                view: WebView?,
                url: String?
            ) {
                super.onPageFinished(view, url)

                // Preserve original WebView visibility behaviour.
                webView.visibility = View.VISIBLE

                // Apply additional checks only to signup tools.
                if (signupBrowser == null || view !== webView) {
                    return
                }

                // Ignore outdated document completion callbacks.
                val finished = url?.substringBefore('#')
                    ?: return

                val current = webView.url?.substringBefore('#')
                    ?: return

                if (finished != current) {
                    return
                }

                pageLoading = false

                updateSignupToolbar(signupBrowser)
            }

            override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                if (SDK_INT >= 21) {
                    val requestUrl = request?.url?.toString() ?: return super.shouldInterceptRequest(view, request)
                    try {
                        if (saveUserAvatar && isGoogleAvatarUrl(requestUrl)) {
                            activity.updateLocalAccountAvatar(requestUrl, accountName)
                            saveUserAvatar = false
                        }
                        val overrideUri = requestUrl.toUri()
                        if (overrideUri.getQueryParameter("source-path") == "/profile-picture/updating") {
                            saveUserAvatar = true
                        }
                    } catch (e: Exception) {
                        Log.d(TAG, "shouldInterceptRequest: error", e)
                    }
                }
                return super.shouldInterceptRequest(view, request)
            }

            override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
                Log.d(TAG, "Navigating to $url")
                if (url.startsWith("intent:")) {
                    try {
                        val intent = Intent.parseUri(url, URI_INTENT_SCHEME)
                        if (intent.`package` == GMS_PACKAGE_NAME || PackageUtils.isGooglePackage(activity, intent.`package`)) {
                            // Only allow to start Google packages
                            activity.startActivity(intent)
                            return true
                        } else {
                            Log.w(TAG, "Ignoring request to start non-Google app")
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "Error invoking intent", e)
                    }
                    return false
                }
                if (url.startsWith("sms:")) {
                    try {
                        val fixedUrl = url.replaceFirst("sms://", "sms:")
                        val intent = Intent(Intent.ACTION_VIEW, fixedUrl.toUri())
                        activity.startActivity(intent)
                        return true
                    } catch (e: Exception) {
                        Log.w(TAG, "Failed to open SMS", e)
                    }
                    return false
                }
                val overrideUri = url.toUri()
                if (overrideUri.path?.endsWith("/signin/identifier") == true) {
                    val intent = Intent(activity, LoginActivity::class.java).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                    activity.startActivity(intent)
                    return true
                }
                if (overrideUri.path?.endsWith("/Logout") == true) {
                    val intent = Intent(Settings.ACTION_SYNC_SETTINGS).apply { putExtra(Settings.EXTRA_ACCOUNT_TYPES, arrayOf(AuthConstants.DEFAULT_ACCOUNT_TYPE)) }
                    activity.startActivity(intent)
                    return true
                }
                if (overrideUri.getQueryParameter(QUERY_GNOTS_ACTION) == ACTION_CLOSE || overrideUri.getQueryParameter(QUERY_WC_ACTION) == ACTION_CLOSE) {
                    accountName?.let { activity.updateVerifyNotification(it) }
                    activity.finishActivity()
                    return true
                }
                if (allowedPrefixes.isNotEmpty() && allowedPrefixes.none { url.startsWith(it) }) {
                    try {
                        // noinspection UnsafeImplicitIntentLaunch
                        val intent = Intent(Intent.ACTION_VIEW, overrideUri).apply { addCategory(Intent.CATEGORY_BROWSABLE) }
                        if (callingPackage?.let { PackageUtils.isGooglePackage(activity, it) } == true) {
                            try {
                                intent.`package` = GMS_PACKAGE_NAME
                                activity.startActivity(intent)
                            } catch (e: Exception) {
                                Log.w(TAG, "Error forwarding to GMS ", e)
                                intent.`package` = null
                                activity.startActivity(intent)
                            }
                        } else activity.startActivity(intent)
                    } catch (e: Exception) {
                        Log.w(TAG, "Error forwarding to browser", e)
                    }
                    activity.finishActivity()
                    return true
                }
                if (overrideUri.getQueryParameter("hl").isNullOrEmpty()) {
                    val urlWithLanguage = addLanguageParam(url)
                    if (urlWithLanguage != null) {
                        view.loadUrl(urlWithLanguage)
                        return true
                    }
                }
                return false
            }
        }

        val urlWithLanguage: String? = addLanguageParam(url)
        if (accountName != null) {
            activity.lifecycleScope.launch {
                withContext(Dispatchers.IO) {
                    openWebWithAccount(accountName, urlWithLanguage)
                }
            }
        } else {
            loadWebViewUrl(urlWithLanguage)
        }
    }

    // Identify supported signup pages.
    private fun isSignupPage(url: String?): Boolean {

        val uri = Uri.parse(url ?: return false)

        val path = uri.encodedPath.orEmpty()

        val isSignupPath =
            path == "/signup" ||
            path.startsWith("/signup/") ||
            path == "/lifecycle/steps/signup" ||
            path.startsWith("/lifecycle/steps/signup/")

        val isTrustedOrigin =
            uri.scheme.equals("https", true) &&
            uri.encodedAuthority.equals(
                "accounts.google.com",
                true
            )

        return isTrustedOrigin && isSignupPath
    }

    // Display browser tools only on signup pages.
    private fun updateSignupToolbar(
        browser: AuthBrowser?
    ) {
        if (browser == null ||
            activity.isFinishing ||
            activity.isDestroyed
        ) {
            return
        }

        if (isSignupPage(webView.url)) {
            browser.refresh()
        } else {
            browser.hide()
        }
    }

    // Reopen the supported Google signup entry point.
    internal fun restartSignup() {

        val signup = Uri.parse(
            "https://accounts.google.com/signup"
        ).buildUpon()

        val originalUrl =
            activity.intent?.getStringExtra(EXTRA_URL)

        if (originalUrl != null) {

            val biz = Uri.parse(originalUrl)
                .getQueryParameter("biz")

            if (biz != null) {
                signup.appendQueryParameter("biz", biz)
            }
        }

        loadWebViewUrl(
            addLanguageParam(signup.build().toString())
        )
    }

    private fun loadWebViewUrl(url: String?) {
        if (url != null) {
            webView.loadUrl(url)
        } else {
            activity.finishActivity()
        }
    }

    private fun addLanguageParam(url: String?): String? {
        val language = Locale.getDefault().language
        return if (language.isNotEmpty()) {
            url?.toUri()?.buildUpon()?.appendQueryParameter("hl", language)?.toString()
        } else {
            url
        }
    }

    private fun openWebWithAccount(accountName: String, url: String?) {
        try {
            val service = "weblogin:continue=" + URLEncoder.encode(url, "utf-8")
            val authManager = AuthManager(activity, accountName, GMS_PACKAGE_NAME, service)
            val authUrl = authManager.requestAuthWithForegroundResolution(false)?.auth
            if (authUrl?.contains("WILL_NOT_SIGN_IN") == true) {
                throw RuntimeException("Would not sign in")
            }
            Log.d(TAG, "Opening $authUrl")
            webView.post {
                if (SDK_INT >= 21) {
                    CookieManager.getInstance().removeAllCookies {
                        loadWebViewUrl(authUrl)
                    }
                } else {
                    CookieManager.getInstance().removeAllCookie()
                    loadWebViewUrl(authUrl)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to get weblogin auth.", e)
            activity.finishActivity()
        }
    }

    private fun prepareWebViewSettings(settings: WebSettings, callingPackage:String?) {
        settings.javaScriptEnabled = true
        settings.setSupportMultipleWindows(false)
        settings.allowFileAccess = false
        settings.databaseEnabled = false
        settings.setNeedInitialFocus(false)
        settings.useWideViewPort = false
        settings.setSupportZoom(false)
        settings.javaScriptCanOpenWindowsAutomatically = false
        settings.userAgentString = "${settings.userAgentString} ${
            String.format(Locale.getDefault(), "OcIdWebView (%s)", JSONObject().apply {
                put("os", "Android")
                put("osVersion", SDK_INT)
                put("app", GMS_PACKAGE_NAME)
                put("callingAppId", callingPackage ?: "")
                put("isDarkTheme", activity.isNightMode())
            }.toString())
        }"
    }
}