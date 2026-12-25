package com.xzonebd.app;

import android.app.Activity;
import android.content.ContentValues;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.view.Gravity;
import android.webkit.*;
import android.widget.*;
import java.io.File;
import java.io.FileWriter;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Random;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private static final String HOME = "https://www.instagram.com/accounts/emailsignup/";
    private static final String[] NAMES = {
        "X ZONE BD", "JAKIR", "X ZONE", "JAKIR AHMED", "XZ BD", "MR JAKIR"
    };
    private static final String PC_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
        + "(KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36";

    private final Random random = new Random();
    private WebView web;
    private String fillJs = "";

    // সাকসেস ট্র্যাকিংয়ের জন্য টেম্পোরারি ডাটা
    private String pendingName = "";
    private String pendingUser = "";
    private String pendingEmail = "";
    private String pendingPass = "";
    private boolean isAccountSaved = false;

    private Handler checkHandler;
    private Runnable checkRunnable;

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
                checkAccountStatus(url);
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

        // ব্যাকগ্রাউন্ডে ২ সেকেন্ড পর পর সাকসেস চেক চালু রাখা
        checkHandler = new Handler(Looper.getMainLooper());
        checkRunnable = new Runnable() {
            @Override
            public void run() {
                if (web != null && web.getUrl() != null) {
                    checkAccountStatus(web.getUrl());
                }
                checkHandler.postDelayed(this, 2000);
            }
        };
        checkHandler.postDelayed(checkRunnable, 2000);
    }

    private String generateStrongPassword() {
        String upper = "ABCDEFGHJKLMNPQRSTUVWXYZ";
        String lower = "abcdefghijkmnopqrstuvwxyz";
        String digits = "23456789";
        String special = "@#$&*!?";
        String all = upper + lower + digits + special;

        StringBuilder sb = new StringBuilder();
        sb.append(upper.charAt(random.nextInt(upper.length())));
        sb.append(lower.charAt(random.nextInt(lower.length())));
        sb.append(digits.charAt(random.nextInt(digits.length())));
        sb.append(special.charAt(random.nextInt(special.length())));

        for (int i = 4; i < 12; i++) {
            sb.append(all.charAt(random.nextInt(all.length())));
        }
        char[] arr = sb.toString().toCharArray();
        for (int i = arr.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            char temp = arr[i]; arr[i] = arr[j]; arr[j] = temp;
        }
        return new String(arr);
    }

    private void fill() {
        pendingName = NAMES[random.nextInt(NAMES.length)];
        pendingUser = "xzonebd." + (1000 + random.nextInt(9000));
        pendingEmail = copiedEmail();
        pendingPass = generateStrongPassword();
        isAccountSaved = false; // নতুন অ্যাকাউন্টের জন্য ফ্ল্যাগ রিসেট

        String call = fillJs + "(" + JSONObject.quote(pendingName) + ","
                                   + JSONObject.quote(pendingUser) + ","
                                   + JSONObject.quote(pendingEmail) + ","
                                   + JSONObject.quote(pendingPass) + ")";

        web.evaluateJavascript(call, result -> {
            Toast.makeText(this, "ফর্ম পূরণ করা হচ্ছে...", Toast.LENGTH_SHORT).show();
        });
    }

    // সাকসেস কুকি এবং URL চেক লজিক
    private void checkAccountStatus(String url) {
        if (isAccountSaved || pendingUser.isEmpty()) return;

        String cookies = CookieManager.getInstance().getCookie("https://www.instagram.com");
        boolean hasSession = (cookies != null && cookies.contains("sessionid"));

        // শর্ত ১: sessionid কুকি পাওয়া গেছে
        // শর্ত ২: লিংক চ্যালেঞ্জ/সাসপেন্ড বা সাইনআপ পেজে নেই
        if (hasSession && !url.contains("/challenge/") && !url.contains("/checkpoint/") && !url.contains("/emailsignup/")) {
            isAccountSaved = true;
            saveToDownloadTxt(pendingEmail, pendingPass, pendingUser, pendingName);
            Toast.makeText(this, "🎉 অ্যাকাউন্ট সফলভাবে তৈরি হয়েছে এবং সেভ হয়েছে!", Toast.LENGTH_LONG).show();
        } else if (url.contains("/challenge/") || url.contains("/checkpoint/")) {
            Toast.makeText(this, "⚠️ অ্যাকাউন্ট সাসপেন্ড বা ভেরিফিকেশন চেয়েছে!", Toast.LENGTH_SHORT).show();
            pendingUser = ""; // ফাইলে আর সেভ করবে না
        }
    }

    // ডাউনলোড ফোল্ডারে টেক্সট ফাইলে সেভ করা
    private void saveToDownloadTxt(String email, String pass, String user, String name) {
        String line = "Email: " + email + " | Password: " + pass + " | Username: " + user + " | Name: " + name + " | Date: " + new Date().toString() + "\n";
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.MediaColumns.DISPLAY_NAME, "Instagram_Accounts.txt");
                values.put(MediaStore.MediaColumns.MIME_TYPE, "text/plain");
                values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);

                Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri != null) {
                    try (OutputStream os = getContentResolver().openOutputStream(uri, "wa")) {
                        os.write(line.getBytes(StandardCharsets.UTF_8));
                    }
                }
            } else {
                File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                File file = new File(dir, "Instagram_Accounts.txt");
                try (FileWriter fw = new FileWriter(file, true)) {
                    fw.write(line);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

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
        if (checkHandler != null && checkRunnable != null) {
            checkHandler.removeCallbacks(checkRunnable);
        }
        if (isFinishing()) clearAll();
        web.destroy();
        super.onDestroy();
    }
}
