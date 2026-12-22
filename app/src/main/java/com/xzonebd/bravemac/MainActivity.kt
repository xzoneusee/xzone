package com.xzonebd.bravemac

import android.annotation.SuppressLint
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.webkit.ServiceWorkerControllerCompat
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var progressBar: ProgressBar
    private lateinit var statusText: TextView
    private var currentProfile = MacBraveProfile.generateProfile()

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }

        // কন্ট্রোল বাটন বার
        val controlBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(12, 12, 12, 12)
        }

        val btnFill = Button(this).apply {
            text = "অটো-ফিল"
            setOnClickListener { runAutoFill() }
        }

        val btnCode = Button(this).apply {
            text = "কোড পেস্ট"
            setOnClickListener { pasteVerificationCode() }
        }

        val btnNewProfile = Button(this).apply {
            text = "নতুন তথ্য"
            setOnClickListener {
                currentProfile = MacBraveProfile.generateProfile()
                updateStatus()
                Toast.makeText(this@MainActivity, "নতুন তথ্য রেডি: ${currentProfile.username}", Toast.LENGTH_SHORT).show()
            }
        }

        val btnClear = Button(this).apply {
            text = "ক্যাশ মুছুন"
            setOnClickListener { clearBrowserData() }
        }

        controlBar.addView(btnFill, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.1f))
        controlBar.addView(btnCode, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.1f))
        controlBar.addView(btnNewProfile, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.1f))
        controlBar.addView(btnClear, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f))
        rootLayout.addView(controlBar)

        // স্ট্যাটাস বার (নাম, ইউজারনেম ও পাসওয়ার্ড দেখাবে)
        statusText = TextView(this).apply {
            setPadding(16, 4, 16, 8)
            textSize = 12f
        }
        rootLayout.addView(statusText)
        updateStatus()

        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 8)
        }
        rootLayout.addView(progressBar)

        val webContainer = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }

        // MacBook Pro 16 + Brave Browser কনফিগারেশন
        webView = WebView(this).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                useWideViewPort = true
                loadWithOverviewMode = true
                builtInZoomControls = true
                displayZoomControls = false
                userAgentString = MacBraveProfile.USER_AGENT
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            }

            // X-Requested-With হেডার পুরোপুরি রিমুভ করা
            if (WebViewFeature.isFeatureSupported(WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST)) {
                WebSettingsCompat.setRequestedWithHeaderOriginAllowList(settings, emptySet())
                if (WebViewFeature.isFeatureSupported(WebViewFeature.SERVICE_WORKER_BASIC_USAGE)) {
                    ServiceWorkerControllerCompat.getInstance().serviceWorkerWebSettings.setRequestedWithHeaderOriginAllowList(emptySet())
                }
            }

            // পেজ লোড হওয়ার আগেই MacBook Pro ও Brave ফিঙ্গারপ্রিন্ট ইনজেক্ট
            val stealthJs = MacBraveProfile.getStealthJs()
            if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
                WebViewCompat.addDocumentStartJavaScript(this, stealthJs, setOf("*"))
            }

            CookieManager.getInstance().apply {
                setAcceptCookie(true)
                setAcceptThirdPartyCookies(this@apply, true)
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    progressBar.progress = newProgress
                    progressBar.visibility = if (newProgress == 100) ProgressBar.GONE else ProgressBar.VISIBLE
                }
            }

            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    if (!WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
                        view?.evaluateJavascript(stealthJs, null)
                    }
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    view?.evaluateJavascript(stealthJs, null)
                    // পেজ লোড হলে স্বয়ংক্রিয়ভাবে ফর্ম ফিলাপ করা
                    runAutoFill()
                }

                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val u = request?.url?.toString() ?: return false
                    return !(u.startsWith("http://") || u.startsWith("https://"))
                }
            }
        }

        webContainer.addView(webView)
        rootLayout.addView(webContainer)
        setContentView(rootLayout)

        webView.loadUrl("https://www.instagram.com/accounts/emailsignup/")
    }

    private fun getClipboardText(): String {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = clipboard?.primaryClip
        if (clip != null && clip.itemCount > 0) {
            return clip.getItemAt(0).text?.toString()?.trim().orEmpty()
        }
        return ""
    }

    private fun runAutoFill() {
        val clipText = getClipboardText()
        val emailToUse = if (clipText.contains("@") && clipText.contains(".")) clipText else ""

        val js = MacBraveProfile.getAutoFillJs(currentProfile, emailToUse)
        webView.evaluateJavascript(js) { r ->
            val count = r?.toIntOrNull() ?: 0
            if (count > 0) {
                val msg = if (emailToUse.isNotEmpty()) "ইমেইলসহ ফর্ম পূরণ হয়েছে!" else "ফর্ম পূরণ হয়েছে! (ক্লিপবোর্ডে ইমেইল পাওয়া যায়নি)"
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun pasteVerificationCode() {
        val raw = getClipboardText()
        val code = Regex("\\d{4,8}").find(raw)?.value
        if (code == null) {
            Toast.makeText(this, "ক্লিপবোর্ডে কোনো ওটিপি কোড নেই", Toast.LENGTH_SHORT).show()
            return
        }
        webView.evaluateJavascript(MacBraveProfile.getPasteCodeJs(code)) { r ->
            val ok = r?.toIntOrNull() ?: 0
            if (ok > 0) {
                Toast.makeText(this, "কোড বসানো হয়েছে: $code", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "কোড বক্স পাওয়া যায়নি (কোড: $code)", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateStatus() {
        statusText.text = "MacBook Pro 16 | নাম: ${currentProfile.fullName} | ইউজার: ${currentProfile.username} | পাস: ${currentProfile.password}"
    }

    private fun clearBrowserData() {
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
        webView.clearCache(true)
        webView.clearHistory()
        currentProfile = MacBraveProfile.generateProfile()
        updateStatus()
        webView.loadUrl("https://www.instagram.com/accounts/emailsignup/")
        Toast.makeText(this, "কুকি ও ক্যাশ ক্লিয়ার করা হয়েছে!", Toast.LENGTH_SHORT).show()
    }

    override fun onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
