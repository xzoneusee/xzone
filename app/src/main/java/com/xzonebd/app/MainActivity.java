package com.xzonebd.app;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.webkit.*;
import android.widget.*;
import java.io.InputStream;
import java.util.Random;
import org.json.JSONObject;

public class MainActivity extends Activity {
    // এখানে শুরুর ওয়েবসাইট বদলাতে পারবেন
    private static final String HOME = "https://www.instagram.com/accounts/emailsignup/";
    // এখানে নাম যোগ/বাদ দিতে পারবেন
    private static final String[] NAMES = {
        "X ZONE BD", "JAKIR", "X ZONE", "JAKIR AHMED", "XZ BD", "MR JAKIR"
    };
    private static final String PC_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
        + "(KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36";

    private final Random random = new Random();
    private WebView web;
    private String fillJs = "";

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(null);
        web = new WebView(this);
        clearAll();

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setUserAgentString(PC_UA);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setSupportZoom(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView v, String url) {
                v.evaluateJavascript(
                    "(function(){var m=document.querySelector('meta[name=viewport]');"
                    + "if(!m){m=document.createElement('meta');m.name='viewport';"
                    + "document.head.appendChild(m);}m.content='width=1280';})()", null);
            }
        });
        web.setWebChromeClient(new WebChromeClient());
        fillJs = readAsset("fill.js");

        FrameLayout root = new FrameLayout(this);
        root.setFitsSystemWindows(true);
        root.addView(web, new FrameLayout.LayoutParams(-1, -1));

        TextView pencil = new TextView(this);
        pencil.setText("✏️");
        pencil.setTextSize(24);
        pencil.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(Color.WHITE);
        bg.setStroke(dp(1), Color.LTGRAY);
        pencil.setBackground(bg);
        pencil.setElevation(dp(8));
        pencil.setOnClickListener(v -> fill());

        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(dp(56), dp(56),
            Gravity.BOTTOM | Gravity.END);
        p.setMargins(0, 0, dp(18), dp(24));
        root.addView(pencil, p);

        setContentView(root);
        web.loadUrl(HOME);
    }

    // স্ট্রং পাসওয়ার্ড জেনারেটর (বড় হাত, ছোট হাত, সংখ্যা ও স্পেশাল ক্যারেক্টার)
    private String generateStrongPassword() {
        String upper = "ABCDEFGHJKLMNPQRSTUVWXYZ";
        String lower = "abcdefghijkmnopqrstuvwxyz";
        String digits = "23456789";
        String special = "@#$&*!?";
        String all = upper + lower + digits + special;

        StringBuilder sb = new StringBuilder();
        // প্রতিটি গ্রুপ থেকে অন্তত একটি করে নেওয়া নিশ্চিত করা হচ্ছে
        sb.append(upper.charAt(random.nextInt(upper.length())));
        sb.append(lower.charAt(random.nextInt(lower.length())));
        sb.append(digits.charAt(random.nextInt(digits.length())));
        sb.append(special.charAt(random.nextInt(special.length())));

        // বাকি অংশ তৈরি করা (মোট ১২ ডিজিটের স্ট্রং পাসওয়ার্ড)
        for (int i = 4; i < 12; i++) {
            sb.append(all.charAt(random.nextInt(all.length())));
        }

        // ক্যারেক্টারগুলো এলোমেলো (Shuffle) করা
        char[] arr = sb.toString().toCharArray();
        for (int i = arr.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            char temp = arr[i];
            arr[i] = arr[j];
            arr[j] = temp;
        }
        return new String(arr);
    }

    private void fill() {
        String name = NAMES[random.nextInt(NAMES.length)];
        String user = "xzonebd." + (1000 + random.nextInt(9000));
        String pass = generateStrongPassword(); // স্ট্রং পাসওয়ার্ড জেনারেট হচ্ছে

        // JS ফাংশনে পাসওয়ার্ডও (৪র্থ প্যারামিটার হিসেবে) পাঠানো হচ্ছে
        String call = fillJs + "(" + JSONObject.quote(name) + "," 
                                   + JSONObject.quote(user) + "," 
                                   + JSONObject.quote(copiedEmail()) + "," 
                                   + JSONObject.quote(pass) + ")";

        web.evaluateJavascript(call, result -> {
            if ("0".equals(result)) {
                Toast.makeText(this, "ফর্মের ফিল্ডগুলো পাওয়া যায়নি", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "সব তথ্য ও স্ট্রং পাসওয়ার্ড বসানো হয়েছে!", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // কপি করা লেখায় ইমেইল থাকলে সেটা ফেরত দেয়
    private String copiedEmail() {
        android.content.ClipboardManager cm =
            (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        android.content.ClipData clip = cm.getPrimaryClip();
        if (clip == null || clip.getItemCount() == 0) return "";
        CharSequence text = clip.getItemAt(0).coerceToText(this);
        if (text == null) return "";
        java.util.regex.Matcher m = android.util.Patterns.EMAIL_ADDRESS.matcher(text);
        return m.find() ? m.group() : "";
    }

    private void clearAll() {
        CookieManager.getInstance().removeAllCookies(null);
        CookieManager.getInstance().flush();
        WebStorage.getInstance().deleteAllData();
        web.clearCache(true);
        web.clearFormData();
        web.clearHistory();
    }

    private String readAsset(String file) {
        try (InputStream in = getAssets().open(file)) {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toString("UTF-8");
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) {
            web.goBack();
        } else {
            clearAll();
            finish();
        }
    }

    @Override
    protected void onDestroy() {
        if (isFinishing()) clearAll();
        web.destroy();
        super.onDestroy();
    }
}
