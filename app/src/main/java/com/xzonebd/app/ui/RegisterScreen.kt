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
 * মানুষের মতো একটা একটা অক্ষর করে ধাপে ধাপে টাইপ করে ফর্ম পূরণ করে।
 */
private fun buildHumanFillJs(a: Account): String {
    val parts = a.fullName.trim().split(Regex("\\s+"))
    val first = parts.firstOrNull().orEmpty()
    val last = parts.drop(1).joinToString(" ").ifBlank { first }
    val dob = a.birthDate.split("-")
    val y = dob.getOrNull(0).orEmpty()
    val m = dob.getOrNull(1)?.toIntOrNull()?.toString().orEmpty()
    val d = dob.getOrNull(2)?.toIntOrNull()?.toString().orEmpty()
    return """
    (function(){
      if(window.__xzFilling) return -1;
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
      var plan = [
        { sels: ['[name="emailOrPhone"]','[name="reg_email__"]','input[type="email"]','input[autocomplete="email"]'], val: ${q(a.email)} },
        { sels: ['[name="reg_email_confirmation__"]'], val: ${q(a.email)} },
        { sels: ['[name="fullName"]','input[autocomplete="name"]'], val: ${q(a.fullName)} },
        { sels: ['[name="firstname"]','input[autocomplete="given-name"]'], val: ${q(first)} },
        { sels: ['[name="lastname"]','input[autocomplete="family-name"]'], val: ${q(last)} },
        { sels: ['[name="username"]','input[autocomplete="username"]'], val: ${q(a.username)} },
        { sels: ['[name="password"]','[name="reg_passwd__"]','input[type="password"]'], val: ${q(a.password)} },
        { sels: ['[name="birthday_month"]','select[title*="Month"]'], val: ${q(m)} },
        { sels: ['[name="birthday_day"]','select[title*="Day"]'], val: ${q(d)} },
        { sels: ['[name="birthday_year"]','select[title*="Year"]'], val: ${q(y)} }
      ];

      var queue = [];
      for(var i=0;i<plan.length;i++){
        if(!plan[i].val) continue;
        var el = findEl(plan[i].sels);
        if(el) queue.push({ el: el, val: plan[i].val });
      }
      if(queue.length === 0) return 0;

      window.__xzFilling = true;
      function setNative(el, v){
        var proto = el.tagName === 'SELECT' ? HTMLSelectElement.prototype : HTMLInputElement.prototype;
        var desc = Object.getOwnPropertyDescriptor(proto, 'value');
        if(desc && desc.set) desc.set.call(el, v); else el.value = v;
        el.dispatchEvent(new Event('input', {bubbles:true}));
      }

      var stepIdx = 0;
      function runNext(){
        if(stepIdx >= queue.length){
          window.__xzFilling = false;
          return;
        }
        var item = queue[stepIdx++];
        var el = item.el;
        var text = item.val;
        try{ el.scrollIntoView({block:'center', behavior:'smooth'}); }catch(e){}
        el.focus();
        el.dispatchEvent(new Event('focus', {bubbles:true}));

        if(el.tagName === 'SELECT'){
          setTimeout(function(){
            setNative(el, text);
            el.dispatchEvent(new Event('change', {bubbles:true}));
            setTimeout(runNext, 450);
          }, 350);
          return;
        }

        setNative(el, '');
        var c = 0;
        function typeChar(){
          if(c >= text.length){
            el.dispatchEvent(new Event('change', {bubbles:true}));
            el.dispatchEvent(new Event('blur', {bubbles:true}));
            setTimeout(runNext, 500 + Math.floor(Math.random()*400));
            return;
          }
          c++;
          var ch = text.charAt(c - 1);
          el.dispatchEvent(new KeyboardEvent('keydown', {bubbles:true, key: ch}));
          setNative(el, text.slice(0, c));
          el.dispatchEvent(new KeyboardEvent('keyup', {bubbles:true, key: ch}));
          setTimeout(typeChar, 45 + Math.floor(Math.random()*55));
        }
        setTimeout(typeChar, 300);
      }
      setTimeout(runNext, 250);
      return queue.length;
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
    var shouldPollOtp by remember { mutableStateOf(false) }
    var mailInfo by remember {
        mutableStateOf(
            if (account.mailProvider.isNotBlank()) "ইমেইল রেডি (${account.mailProvider})" else "কাস্টম ইমেইল"
        )
    }
    var checkingOtp by remember { mutableStateOf(false) }

    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val latestAccount by rememberUpdatedState(account)

    fun copyToClipboard(text: String) {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("OTP", text))
    }

    fun applyOtpToPage(code: String, showFeedback: Boolean) {
        copyToClipboard(code)
        web?.evaluateJavascript(buildOtpJs(code)) { r ->
            if (showFeedback) {
                scope.launch {
                    snack.showSnackbar(
                        if (r == "1") "OTP ($code) কোড বক্সে বসানো হয়েছে!"
                        else "OTP ($code) কপি হয়েছে; কোড বক্স এলে পেস্ট করুন।"
                    )
                }
            }
        }
    }

    suspend fun checkInboxOnce(manual: Boolean) {
        if (latestAccount.mailProvider.isBlank() || checkingOtp) return
        checkingOtp = true
        mailInfo = "ইনবক্স চেক করা হচ্ছে..."
        val res = TempMailService.fetchLatestOtp(latestAccount)
        checkingOtp = false

        res.updatedToken?.let { newTok ->
            if (newTok.isNotBlank() && newTok != latestAccount.mailToken) {
                onUpdateAccount(latestAccount.copy(mailToken = newTok))
            }
        }

        if (res.code != null) {
            val isNew = detectedOtp != res.code
            detectedOtp = res.code
            shouldPollOtp = false
            mailInfo = "OTP পাওয়া গেছে: ${res.code}"
            if (latestAccount.status == Status.IN_PROGRESS || latestAccount.status == Status.DRAFT) {
                onStatus(Status.OTP_PENDING)
            }
            if (isNew || manual) {
                applyOtpToPage(res.code, showFeedback = true)
            }
        } else if (res.error != null) {
            mailInfo = res.error
            if (manual) scope.launch { snack.showSnackbar(res.error) }
        } else {
            mailInfo = if (res.subject.isNotBlank()) "সর্বশেষ মেইল: ${res.subject.take(40)}" else "ইনবক্স অপেক্ষমাণ (৫ সে. পরপর চেক)..."
            if (manual) scope.launch { snack.showSnackbar("এখনো OTP আসেনি; অটো-চেক চালু হয়েছে।") }
        }
    }

    // ইউজার "OTP আনুন" চাপার পরই প্রতি ৫ সেকেন্ডে ইনবক্স চেক করবে
    LaunchedEffect(shouldPollOtp, account.id) {
        if (!shouldPollOtp || account.mailProvider.isBlank()) return@LaunchedEffect
        while (shouldPollOtp && detectedOtp == null) {
            checkInboxOnce(manual = false)
            delay(5000)
        }
    }

    BackHandler { if (web?.canGoBack() == true) web?.goBack() else onBack() }
    DisposableEffect(Unit) { onDispose { web?.destroy() } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("${account.platform.label} • ${dev.model}") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "পিছনে") }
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

            // FrameLayout + MATCH_PARENT দিলে Compose-এ WebView সাদা/কলাপ্স হয় না
            AndroidView(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                factory = { c ->
                    val container = FrameLayout(c).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                    val wv = WebView(c).apply {
                        layoutParams = FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT
                        )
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
                            runCatching {
                                WebSettingsCompat.setRequestedWithHeaderOriginAllowList(settings, emptySet())
                            }
                        }
                        if (WebViewFeature.isFeatureSupported(WebViewFeature.SERVICE_WORKER_BASIC_USAGE) &&
                            WebViewFeature.isFeatureSupported(WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST)
                        ) {
                            runCatching {
                                ServiceWorkerControllerCompat.getInstance()
                                    .serviceWorkerWebSettings
                                    .setRequestedWithHeaderOriginAllowList(emptySet())
                            }
                        }

                        val hasDocStart = WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)
                        if (hasDocStart) {
                            runCatching {
                                WebViewCompat.addDocumentStartJavaScript(this, stealthJs, setOf("*"))
                            }
                        }

                        CookieManager.getInstance().apply {
                            setAcceptCookie(true)
                            setAcceptThirdPartyCookies(this@apply, true)
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onConsoleMessage(m: ConsoleMessage): Boolean {
                                if (m.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                                    diag = "JS: " + m.message().take(120)
                                }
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
                                // http/https ছাড়া intent:// বা instagram:// অ্যাপ-রিডাইরেক্ট ব্লক করা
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                web?.evaluateJavascript(buildHumanFillJs(account)) { r ->
                                    val n = r?.toIntOrNull() ?: 0
                                    scope.launch {
                                        snack.showSnackbar(
                                            when {
                                                n == -1 -> "টাইপিং চলছে, একটু অপেক্ষা করুন..."
                                                n > 0 -> "$n টি ফিল্ডে ধাপে ধাপে টাইপ হচ্ছে..."
                                                else -> "এই পেজে ফিল্ড পাওয়া যায়নি। পেজ লোড হলে আবার চেষ্টা করুন।"
                                            }
                                        )
                                    }
                                }
                            },
                            Modifier.weight(1f)
                        ) { Text("অটো-ফিল") }

                        OutlinedButton(
                            onClick = {
                                val known = detectedOtp
                                if (known != null) {
                                    applyOtpToPage(known, showFeedback = true)
                                } else if (account.mailProvider.isNotBlank()) {
                                    shouldPollOtp = true
                                    scope.launch { checkInboxOnce(manual = true) }
                                } else {
                                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val raw = cm.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                                    val code = Regex("\\d{4,8}").find(raw)?.value
                                    if (code == null) {
                                        scope.launch { snack.showSnackbar("ক্লিপবোর্ডে OTP পাওয়া যায়নি।") }
                                    } else {
                                        applyOtpToPage(code, showFeedback = true)
                                    }
                                }
                            },
                            Modifier.weight(1f)
                        ) {
                            Text(
                                when {
                                    detectedOtp != null -> "OTP ($detectedOtp)"
                                    checkingOtp -> "চেক হচ্ছে..."
                                    account.mailProvider.isNotBlank() -> "OTP আনুন"
                                    else -> "OTP পেস্ট"
                                }
                            )
                        }

                        OutlinedButton(onClick = {
                            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(account.platform.signupUrl)))
                        }) { Text("ব্রাউজার") }
                    }

                    Text(
                        "${account.email}  •  $mailInfo",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (detectedOtp != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (diag.isNotEmpty()) {
                        Text(
                            "$diag (WV: ${wvVersion ?: "অজানা"})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Status.IN_PROGRESS,
                            Status.OTP_PENDING,
                            Status.COMPLETED,
                            Status.FAILED
                        ).forEach { s ->
                            FilterChip(
                                selected = account.status == s,
                                onClick = { onStatus(s) },
                                label = { Text(s.label) }
                            )
                        }
                    }
                }
            }
        }
    }
}
