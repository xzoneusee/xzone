package com.xzonebd.app.ui

import android.annotation.SuppressLint
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.xzonebd.app.data.Account
import com.xzonebd.app.data.Status
import kotlinx.coroutines.launch
import org.json.JSONObject

private fun q(s: String) = JSONObject.quote(s)

/** পেজে থাকা ফর্ম-ফিল্ডগুলোতে তথ্য বসায়। যে ফিল্ড পাওয়া যায় না সেটা বাদ যায়। */
private fun buildFillJs(a: Account): String {
    val parts = a.fullName.trim().split(Regex("\\s+"))
    val first = parts.firstOrNull().orEmpty()
    val last = parts.drop(1).joinToString(" ").ifBlank { first }
    val dob = a.birthDate.split("-")
    val y = dob.getOrNull(0).orEmpty()
    val m = dob.getOrNull(1)?.toIntOrNull()?.toString().orEmpty()
    val d = dob.getOrNull(2)?.toIntOrNull()?.toString().orEmpty()
    return """
    (function(){
      function setVal(el, v){
        if(!el || !v) return 0;
        var proto = el.tagName === 'SELECT' ? HTMLSelectElement.prototype : HTMLInputElement.prototype;
        Object.getOwnPropertyDescriptor(proto, 'value').set.call(el, v);
        el.dispatchEvent(new Event('input', {bubbles:true}));
        el.dispatchEvent(new Event('change', {bubbles:true}));
        return 1;
      }
      function f(names, v){
        for (var i=0;i<names.length;i++){
          var e = document.querySelector('[name="'+names[i]+'"]');
          if (e) return setVal(e, v);
        }
        return 0;
      }
      var n = 0;
      n += f(['emailOrPhone','reg_email__'], ${q(a.email)});
      n += f(['reg_email_confirmation__'], ${q(a.email)});
      n += f(['fullName'], ${q(a.fullName)});
      n += f(['username'], ${q(a.username)});
      n += f(['password','reg_passwd__'], ${q(a.password)});
      n += f(['firstname'], ${q(first)});
      n += f(['lastname'], ${q(last)});
      n += f(['birthday_day'], ${q(d)});
      n += f(['birthday_month'], ${q(m)});
      n += f(['birthday_year'], ${q(y)});
      return n;
    })();
    """.trimIndent()
}

private fun buildOtpJs(code: String): String = """
    (function(){
      var names = ['email_confirmation_code','confirmationCode','code','confirmation_code'];
      for (var i=0;i<names.length;i++){
        var e = document.querySelector('[name="'+names[i]+'"]');
        if (e){
          Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value').set.call(e, ${q(code)});
          e.dispatchEvent(new Event('input',{bubbles:true}));
          return 1;
        }
      }
      return 0;
    })();
""".trimIndent()

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(account: Account, onStatus: (Status) -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var web by remember { mutableStateOf<WebView?>(null) }
    var loading by remember { mutableStateOf(true) }
    var diag by remember { mutableStateOf("") }
    val wvVersion = remember { runCatching { WebView.getCurrentWebViewPackage()?.versionName }.getOrNull() ?: "অজানা" }
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    BackHandler { if (web?.canGoBack() == true) web?.goBack() else onBack() }
    DisposableEffect(Unit) { onDispose { web?.destroy() } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("${account.platform.label} রেজিস্ট্রেশন") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "পিছনে") }
                },
                actions = { StatusChip(account.status); Spacer(Modifier.width(12.dp)) }
            )
        },
        snackbarHost = { SnackbarHost(snack) }
    ) { pad ->
        Column(Modifier.padding(pad)) {
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            AndroidView(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                factory = { c ->
                    WebView(c).apply {
                        val wv = this
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        settings.javaScriptCanOpenWindowsAutomatically = true
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        // সাধারণ মোবাইল Chrome-এর পরিচয় ব্যবহার (WebView চিহ্ন বাদ)
                        settings.userAgentString =
                            "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 " +
                            "(KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
                        CookieManager.getInstance().apply {
                            setAcceptCookie(true)
                            setAcceptThirdPartyCookies(wv, true)
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onConsoleMessage(m: ConsoleMessage): Boolean {
                                if (m.messageLevel() == ConsoleMessage.MessageLevel.ERROR)
                                    diag = "JS এরর: " + m.message().take(140)
                                return true
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(v: WebView?, url: String?, f: Bitmap?) { loading = true }
                            override fun onPageFinished(v: WebView?, url: String?) { loading = false }
                            override fun onReceivedError(v: WebView?, r: WebResourceRequest?, e: WebResourceError?) {
                                if (r?.isForMainFrame == true) diag = "লোড এরর: ${e?.description} (${e?.errorCode})"
                            }
                            override fun onReceivedHttpError(v: WebView?, r: WebResourceRequest?, e: WebResourceResponse?) {
                                if (r?.isForMainFrame == true) diag = "HTTP এরর: ${e?.statusCode}"
                            }
                            override fun onRenderProcessGone(v: WebView?, d: RenderProcessGoneDetail?): Boolean {
                                diag = "WebView রেন্ডারার বন্ধ হয়েছে (ক্র্যাশ/মেমরি)"
                                return true
                            }
                        }
                        loadUrl(account.platform.signupUrl)
                        web = this
                    }
                }
            )
            Surface(tonalElevation = 3.dp) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(account.platform.signupUrl)))
                        }) { Text("ব্রাউজারে") }
                        Button(
                            onClick = {
                                web?.evaluateJavascript(buildFillJs(account)) { r ->
                                    val n = r?.toIntOrNull() ?: 0
                                    scope.launch {
                                        snack.showSnackbar(
                                            if (n > 0) "$n টি ফিল্ড পূরণ হয়েছে। বাকি ধাপ নিজে সম্পন্ন করুন।"
                                            else "এই পেজে কোনো ফিল্ড পাওয়া যায়নি। পেজ লোড হলে আবার চেষ্টা করুন।"
                                        )
                                    }
                                }
                            },
                            Modifier.weight(1f)
                        ) { Text("অটো-ফিল") }
                        OutlinedButton(
                            onClick = {
                                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val raw = cm.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                                val code = Regex("\\d{4,8}").find(raw)?.value
                                if (code == null) {
                                    scope.launch { snack.showSnackbar("ক্লিপবোর্ডে OTP কোড পাওয়া যায়নি। ইমেইল থেকে কোডটি কপি করুন।") }
                                } else {
                                    web?.evaluateJavascript(buildOtpJs(code)) { r ->
                                        scope.launch {
                                            snack.showSnackbar(if (r == "1") "OTP বসানো হয়েছে" else "OTP ঘর পাওয়া যায়নি")
                                        }
                                    }
                                }
                            },
                            Modifier.weight(1f)
                        ) { Text("OTP পেস্ট") }
                    }
                    Text(
                        "WebView: $wvVersion" + if (diag.isNotEmpty()) "\n$diag" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    OutlinedButton(onClick = { diag = ""; web?.loadUrl("https://example.com") }) { Text("WebView টেস্ট (example.com)") }
                    Text(
                        "OTP আপনার ইমেইল/ফোনে আসবে। কোড কপি করে 'OTP পেস্ট' চাপুন, তারপর নিজে Confirm করুন।",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(Status.IN_PROGRESS, Status.OTP_PENDING, Status.COMPLETED, Status.FAILED).forEach { s ->
                            FilterChip(selected = account.status == s, onClick = { onStatus(s) }, label = { Text(s.label) })
                        }
                    }
                }
            }
        }
    }
}
