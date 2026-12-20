package com.xzonebd.app.ui

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.ServiceWorkerControllerCompat
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.xzonebd.app.data.Account
import com.xzonebd.app.data.DevicePresets
import com.xzonebd.app.data.Status
import com.xzonebd.app.data.TempMailService
import com.xzonebd.app.web.StealthScript
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject

private fun q(s: String) = JSONObject.quote(s)

/**
 * ইনস্টাগ্রামের ফর্ম পূরণ এবং স্বয়ংক্রিয়ভাবে Next/Sign up বাটনে ক্লিক করার স্ক্রিপ্ট
 */
private fun buildAutoPilotJs(a: Account): String {
    val parts = a.fullName.trim().split(Regex("\\s+"))
    val first = parts.firstOrNull().orEmpty()
    val last = parts.drop(1).joinToString(" ").ifBlank { first }
    val dob = a.birthDate.split("-")
    val y = dob.getOrNull(0).orEmpty()
    val m = dob.getOrNull(1)?.toIntOrNull()?.toString().orEmpty()
    val d = dob.getOrNull(2)?.toIntOrNull()?.toString().orEmpty()
    return """
    (function(){
      function isVisible(el){
        if(!el || el.disabled) return false;
        var r = el.getBoundingClientRect();
        return r.width > 0 && r.height > 0;
      }
      function findEl(sels){
        for(var i=0;i<sels.length;i++){
          var list = document.querySelectorAll(sels[i]);
          for(var j=0;j<list.length;j++){
            if(isVisible(list[j])) return list[j];
          }
        }
        return null;
      }

      // ১. ইমেল ট্যাব সিলেক্ট করা (যদি ফোন নম্বর ট্যাব থাকে)
      var tabs = document.querySelectorAll('button, span, a');
      for(var t=0; t<tabs.length; t++){
        if(tabs[t].innerText && tabs[t].innerText.toLowerCase().includes('email')){
          tabs[t].click();
          break;
        }
      }

      // ২. ফিল্ডগুলোতে ডেটা বসানো
      function setNative(el, v){
        var proto = el.tagName === 'SELECT' ? HTMLSelectElement.prototype : HTMLInputElement.prototype;
        var desc = Object.getOwnPropertyDescriptor(proto, 'value');
        if(desc && desc.set) desc.set.call(el, v); else el.value = v;
        el.dispatchEvent(new Event('input', {bubbles:true}));
        el.dispatchEvent(new Event('change', {bubbles:true}));
      }

      var filled = false;
      var emailEl = findEl(['[name="emailOrPhone"]','[name="reg_email__"]','input[type="email"]','input[name="email"]']);
      if(emailEl && !emailEl.value){
        setNative(emailEl, ${q(a.email)});
        filled = true;
      }
      var nameEl = findEl(['[name="fullName"]','input[autocomplete="name"]','input[name="fullName"]']);
      if(nameEl && !nameEl.value){
        setNative(nameEl, ${q(a.fullName)});
        filled = true;
      }
      var userEl = findEl(['[name="username"]','input[autocomplete="username"]','input[name="username"]']);
      if(userEl && !userEl.value){
        setNative(userEl, ${q(a.username)});
        filled = true;
      }
      var passEl = findEl(['[name="password"]','[name="reg_passwd__"]','input[type="password"]']);
      if(passEl && !passEl.value){
        setNative(passEl, ${q(a.password)});
        filled = true;
      }

      // জন্মতারিখ
      var dEl = findEl(['[name="birthday_day"]','select[title*="Day"]']);
      var mEl = findEl(['[name="birthday_month"]','select[title*="Month"]']);
      var yEl = findEl(['[name="birthday_year"]','select[title*="Year"]']);
      if(dEl && mEl && yEl && !dEl.value){
        setNative(dEl, ${q(d)});
        setNative(mEl, ${q(m)});
        setNative(yEl, ${q(y)});
        filled = true;
      }

      // ৩. যদি ফিল্ড ফিলাপ হয়ে থাকে বা পেজে থেকে থাকে, তবে অটো Next/Continue বাটনে ক্লিক করা
      var buttons = document.querySelectorAll('button[type="submit"], button, div[role="button"]');
      for(var b=0; b<buttons.length; b++){
        var txt = (buttons[b].innerText || '').toLowerCase();
        if((txt.includes('next') || txt.includes('sign up') || txt.includes('continue') || txt.includes('পরবর্তী') || txt.includes('নিবন্ধন')) && isVisible(buttons[b])){
          // একটু ডিলে করে ক্লিক করবে যাতে ইউজার দেখতে পায়
          setTimeout(function(btn){ btn.click(); }, 800, buttons[b]);
          break;
        }
      }

      return filled ? 1 : 0;
    })();
    """.trimIndent()
}

private fun buildOtpJs(code: String): String = """
    (function(){
      var selectors = [
        '[name="email_confirmation_code"]',
        '[name="confirmationCode"]',
        '[name="code"]',
        '[name="confirmation_code"]',
        'input[autocomplete="one-time-code"]',
        'input[inputmode="numeric"]',
        'input[type="tel"]',
        'input[maxlength="6"]'
      ];
      for (var i=0;i<selectors.length;i++){
        var e = document.querySelector(selectors[i]);
        if (e && !e.disabled){
          e.focus();
          var desc = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value');
          if(desc && desc.set) desc.set.call(e, ${q(code)}); else e.value = ${q(code)};
          e.dispatchEvent(new Event('input',{bubbles:true}));
          e.dispatchEvent(new Event('change',{bubbles:true}));
          return 1;
        }
      }
      return 0;
    })();
""".trimIndent()

@SuppressLint("SetJavaScriptEnabled", "RequiresFeature")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(
    account: Account,
    onStatus: (Status) -> Unit,
    onUpdateAccount: (Account) -> Unit,
    onBack: () -> Unit
) {
    val ctx = LocalContext.current
    val wvVersion = remember {
        runCatching { WebViewCompat.getCurrentWebViewPackage(ctx)?.versionName }.getOrNull()
    }
    val dev = remember(account.deviceId) { DevicePresets.byId(account.deviceId) }
    val stealthJs = remember(account.deviceId, account.canvasSeed, wvVersion) {
        StealthScript.build(dev, account.canvasSeed, wvVersion)
    }

    var web by remember { mutableStateOf<WebView?>(null) }
    var loading by remember { mutableStateOf(true) }
    var diag by remember { mutableStateOf("") }
    var detectedOtp by remember { mutableStateOf<String?>(null) }
    var mailInfo by remember {
        mutableStateOf(if (account.mailProvider.isNotBlank()) "৯০ সেকেন্ডের অটো-OTP চালু (${account.mailProvider})" else "কাস্টম ইমেইল")
    }

    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val latestAccount by rememberUpdatedState(account)

    fun applyOtpToPage(code: String) {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("OTP", code))
        web?.evaluateJavascript(buildOtpJs(code)) { r ->
            scope.launch {
                snack.showSnackbar(if (r == "1") "OTP ($code) অটো-বসানো হয়েছে!" else "OTP ($code) কপি হয়েছে; বক্সে পেস্ট করুন।")
            }
        }
    }

    // ৯০ সেকেন্ডের কাউন্টডাউন ও অটো-OTP চেকিং লজিক
    LaunchedEffect(account.id) {
        if (account.mailProvider.isBlank()) return$LaunchedEffect
        onStatus(Status.IN_PROGRESS)
        
        val startTime = System.currentTimeMillis()
        val timeoutMs = 90000L // ৯০ সেকেন্ড

        while (System.currentTimeMillis() - startTime < timeoutMs) {
            val res = TempMailService.fetchLatestOtp(latestAccount)
            res.updatedToken?.let { newTok ->
                if (newTok.isNotBlank() && newTok != latestAccount.mailToken) {
                    onUpdateAccount(latestAccount.copy(mailToken = newTok))
                }
            }

            if (res.code != null) {
                detectedOtp = res.code
                mailInfo = "সফল! OTP পাওয়া গেছে: ${res.code}"
                onStatus(Status.COMPLETED)
                onUpdateAccount(latestAccount.copy(status = Status.COMPLETED, notes = "Success: OTP received"))
                applyOtpToPage(res.code)
                return$LaunchedEffect
            } else {
                val leftSec = (timeoutMs - (System.currentTimeMillis() - startTime)) / 1000
                mailInfo = "OTP এর জন্য অপেক্ষা করা হচ্ছে... (${leftSec}সে বাকি)"
            }
            delay(4000) // প্রতি ৪ সেকেন্ড পর পর চেক করবে
        }

        // ৯০ সেকেন্ড পার হয়ে গেলে টাইমআউট / ফেইল
        if (detectedOtp == null && latestAccount.status != Status.COMPLETED) {
            onStatus(Status.FAILED)
            onUpdateAccount(latestAccount.copy(status = Status.FAILED, notes = "Failed: OTP timeout (90s)"))
            mailInfo = "সময় শেষ! কোনো OTP আসেনি (Failed)"
            scope.launch { snack.showSnackbar("৯০ সেকেন্ড পার হয়েছে, কোনো কোড আসেনি। অ্যাকাউন্ট বাতিল (Failed) করা হলো।") }
        }
    }

    // পেজ লোড হওয়ার সাথে সাথে অটো-পাইলট (অটো-ফিল ও নেক্সট ক্লিক) রান করা
    LaunchedEffect(web) {
        if (web != null) {
            while (true) {
                delay(2000)
                web?.evaluateJavascript(buildAutoPilotJs(account), null)
            }
        }
    }

    BackHandler { if (web?.canGoBack() == true) web?.goBack() else onBack() }
    DisposableEffect(Unit) { onDispose { web?.destroy() } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("অটোমেশন • ${dev.model}") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "পিчне") }
                },
                actions = {
                    IconButton(onClick = { diag = ""; web?.reload() }) {
                        Icon(Icons.Default.Refresh, "রিফ্রেশ")
                    }
                    StatusChip(account.status)
                    Spacer(Modifier.width(12.dp))
                }
            )
        },
        snackbarHost = { SnackbarHost(snack) }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())

            AndroidView(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                factory = { c ->
                    val container = FrameLayout(c).apply {
                        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    }
                    val wv = WebView(c).apply {
                        val currentWebView = this
                        layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        settings.javaScriptCanOpenWindowsAutomatically = true
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        settings.userAgentString = dev.userAgentWith(wvVersion)

                        if (WebViewFeature.isFeatureSupported(WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST)) {
                            runCatching { WebSettingsCompat.setRequestedWithHeaderOriginAllowList(settings, emptySet()) }
                        }
                        if (WebViewFeature.isFeatureSupported(WebViewFeature.SERVICE_WORKER_BASIC_USAGE) &&
                            WebViewFeature.isFeatureSupported(WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST)
                        ) {
                            runCatching {
                                ServiceWorkerControllerCompat.getInstance().serviceWorkerWebSettings.setRequestedWithHeaderOriginAllowList(emptySet())
                            }
                        }

                        val hasDocStart = WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)
                        if (hasDocStart) {
                            runCatching { WebViewCompat.addDocumentStartJavaScript(currentWebView, stealthJs, setOf("*")) }
                        }

                        CookieManager.getInstance().apply {
                            setAcceptCookie(true)
                            setAcceptThirdPartyCookies(currentWebView, true)
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onConsoleMessage(m: ConsoleMessage): Boolean {
                                if (m.messageLevel() == ConsoleMessage.MessageLevel.ERROR) diag = "JS: " + m.message().take(120)
                                return true
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(v: WebView?, url: String?, f: Bitmap?) {
                                loading = true
                                diag = ""
                                if (!hasDocStart) v?.evaluateJavascript(stealthJs, null)
                            }
                            override fun onPageFinished(v: WebView?, url: String?) {
                                loading = false
                                v?.evaluateJavascript(stealthJs, null)
                            }
                            override fun shouldOverrideUrlLoading(v: WebView?, r: WebResourceRequest?): Boolean {
                                val u = r?.url?.toString() ?: return false
                                return !(u.startsWith("http://") || u.startsWith("https://") || u.startsWith("about:"))
                            }
                            override fun onReceivedError(v: WebView?, r: WebResourceRequest?, e: WebResourceError?) {
                                if (r?.isForMainFrame == true) diag = "লোড এরর: ${e?.description} (${e?.errorCode})"
                            }
                            override fun onReceivedHttpError(v: WebView?, r: WebResourceRequest?, e: WebResourceResponse?) {
                                if (r?.isForMainFrame == true) diag = "HTTP এরর: ${e?.statusCode}"
                            }
                            override fun onRenderProcessGone(v: WebView?, d: RenderProcessGoneDetail?): Boolean {
                                diag = "WebView রেন্ডারার ক্র্যাশ হয়েছে (রিফ্রেশ চাপুন)"
                                return true
                            }
                        }
                        loadUrl(account.platform.signupUrl)
                    }
                    web = wv
                    container.addView(wv)
                    container
                }
            )

            Surface(tonalElevation = 3.dp) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "${account.email}  •  $mailInfo",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (account.status == Status.COMPLETED) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (diag.isNotEmpty()) {
                        Text(diag, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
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
