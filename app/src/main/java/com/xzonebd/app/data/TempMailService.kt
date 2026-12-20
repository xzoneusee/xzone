package com.xzonebd.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.SecureRandom

enum class MailProvider(val label: String) {
    MAIL_TM("Mail.tm"),
    MAIL_GW("Mail.gw"),
    GUERRILLA("Guerrilla")
}

data class TempMailbox(
    val email: String,
    val provider: MailProvider,
    val password: String = "",
    val token: String = "",
    val sid: String = ""
)

data class OtpFetchResult(
    val code: String?,
    val subject: String = "",
    val from: String = "",
    val preview: String = "",
    val updatedToken: String? = null,
    val error: String? = null
)

object TempMailService {
    private const val UA =
        "Mozilla/5.0 (Linux; Android 14; SM-S928B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    private val rng = SecureRandom()

    suspend fun createMailbox(preferred: MailProvider? = null): Result<TempMailbox> =
        withContext(Dispatchers.IO) {
            val order = if (preferred != null) {
                listOf(preferred) + MailProvider.values().filter { it != preferred }
            } else {
                listOf(MailProvider.MAIL_TM, MailProvider.MAIL_GW, MailProvider.GUERRILLA)
            }
            var lastError: Throwable? = null
            for (provider in order) {
                val res = runCatching {
                    when (provider) {
                        MailProvider.MAIL_TM -> createMailTmStyle("https://api.mail.tm", MailProvider.MAIL_TM)
                        MailProvider.MAIL_GW -> createMailTmStyle("https://api.mail.gw", MailProvider.MAIL_GW)
                        MailProvider.GUERRILLA -> createGuerrilla()
                    }
                }
                if (res.isSuccess) return@withContext res
                lastError = res.exceptionOrNull()
            }
            Result.failure(lastError ?: IllegalStateException("সব টেম্প-মেইল সার্ভার ব্যস্ত আছে"))
        }

    suspend fun fetchLatestOtp(account: Account): OtpFetchResult =
        withContext(Dispatchers.IO) {
            val provider = runCatching { MailProvider.valueOf(account.mailProvider) }.getOrNull()
                ?: return@withContext OtpFetchResult(null, error = "এটি কাস্টম ইমেইল; ইনবক্স থেকে কোড কপি করুন")
            runCatching {
                when (provider) {
                    MailProvider.MAIL_TM -> fetchMailTmStyle("https://api.mail.tm", account)
                    MailProvider.MAIL_GW -> fetchMailTmStyle("https://api.mail.gw", account)
                    MailProvider.GUERRILLA -> fetchGuerrilla(account)
                }
            }.getOrElse { e ->
                OtpFetchResult(null, error = e.message ?: "ইনবক্স চেক ব্যর্থ হয়েছে")
            }
        }

    private fun randomLocalPart(): String {
        val chars = "abcdefghijklmnopqrstuvwxyz0123456789"
        val prefix = listOf("alex", "nabil", "sara", "tariq", "farah", "rafi", "mina", "zayn").random()
        val tail = (1..7).map { chars[rng.nextInt(chars.length)] }.joinToString("")
        return "$prefix$tail"
    }

    private fun randomMailPass(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789"
        return (1..14).map { chars[rng.nextInt(chars.length)] }.joinToString("")
    }

    private fun createMailTmStyle(baseUrl: String, provider: MailProvider): TempMailbox {
        val (_, domBody) = http("GET", "$baseUrl/domains")
        val domJson = JSONObject(domBody)
        val members = domJson.optJSONArray("hydra:member") ?: JSONArray()
        val domains = mutableListOf<String>()
        for (i in 0 until members.length()) {
            val obj = members.optJSONObject(i) ?: continue
            val d = obj.optString("domain")
            val active = obj.optBoolean("isActive", true)
            val priv = obj.optBoolean("isPrivate", false)
            if (d.isNotBlank() && active && !priv) domains += d
        }
        if (domains.isEmpty()) error("${provider.label}: কোনো ডোমেইন পাওয়া যায়নি")

        val domain = domains[rng.nextInt(domains.size)]
        val email = "${randomLocalPart()}@$domain"
        val password = randomMailPass()

        val createBody = JSONObject().apply {
            put("address", email)
            put("password", password)
        }.toString()
        val (accCode, accResp) = http("POST", "$baseUrl/accounts", body = createBody)
        if (accCode !in 200..201) error("${provider.label} অ্যাকাউন্ট তৈরি ব্যর্থ ($accCode): $accResp")

        val (tokCode, tokResp) = http("POST", "$baseUrl/token", body = createBody)
        if (tokCode != 200) error("${provider.label} টোকেন পাওয়া যায়নি ($tokCode)")
        val token = JSONObject(tokResp).optString("token")
        if (token.isBlank()) error("${provider.label} টোকেন খালি")

        return TempMailbox(
            email = email,
            provider = provider,
            password = password,
            token = token
        )
    }

    private fun fetchMailTmStyle(baseUrl: String, account: Account): OtpFetchResult {
        var token = account.mailToken
        if (token.isBlank() && account.mailPassword.isNotBlank()) {
            token = reauthMailTmStyle(baseUrl, account.email, account.mailPassword)
        }
        if (token.isBlank()) {
            return OtpFetchResult(null, error = "মেইল টোকেন নেই, নতুন টেম্প মেইল নিন")
        }

        var (code, body) = http("GET", "$baseUrl/messages?page=1", token = token)
        var refreshedToken: String? = null
        if (code == 401 && account.mailPassword.isNotBlank()) {
            token = reauthMailTmStyle(baseUrl, account.email, account.mailPassword)
            refreshedToken = token
            val retry = http("GET", "$baseUrl/messages?page=1", token = token)
            code = retry.first
            body = retry.second
        }
        if (code != 200) {
            return OtpFetchResult(null, updatedToken = refreshedToken, error = "ইনবক্স এরর ($code)")
        }

        val list = JSONObject(body).optJSONArray("hydra:member") ?: JSONArray()
        if (list.length() == 0) {
            return OtpFetchResult(null, updatedToken = refreshedToken)
        }

        var latestSub = ""
        var latestFrom = ""
        var latestPreview = ""
        val count = minOf(list.length(), 4)
        for (i in 0 until count) {
            val item = list.optJSONObject(i) ?: continue
            val id = item.optString("id")
            val subject = item.optString("subject")
            val fromAddr = item.optJSONObject("from")?.optString("address").orEmpty()
            val intro = item.optString("intro")
            if (i == 0) {
                latestSub = subject
                latestFrom = fromAddr
                latestPreview = intro
            }

            // প্রথমে সাবজেক্ট ও ইন্ট্রো দেখে কোড খোঁজা
            val quickOtp = extractOtp(subject, intro)
            if (quickOtp != null) {
                return OtpFetchResult(quickOtp, subject, fromAddr, intro, refreshedToken)
            }

            // পুরো মেসেজ পড়া
            if (id.isNotBlank()) {
                val (mCode, mBody) = http("GET", "$baseUrl/messages/$id", token = token)
                if (mCode == 200) {
                    val full = JSONObject(mBody)
                    val text = full.optString("text")
                    val htmlArr = full.optJSONArray("html")
                    val html = buildString {
                        if (htmlArr != null) {
                            for (j in 0 until htmlArr.length()) append(htmlArr.optString(j)).append(' ')
                        } else {
                            append(full.optString("html"))
                        }
                    }
                    val combinedBody = "$text ${stripHtml(html)}".trim()
                    if (i == 0 && combinedBody.isNotBlank()) {
                        latestPreview = combinedBody.take(120)
                    }
                    val otp = extractOtp(subject, combinedBody)
                    if (otp != null) {
                        return OtpFetchResult(otp, subject, fromAddr, combinedBody.take(120), refreshedToken)
                    }
                }
            }
        }
        return OtpFetchResult(null, latestSub, latestFrom, latestPreview, refreshedToken)
    }

    private fun reauthMailTmStyle(baseUrl: String, email: String, password: String): String {
        val body = JSONObject().apply {
            put("address", email)
            put("password", password)
        }.toString()
        val (code, resp) = http("POST", "$baseUrl/token", body = body)
        if (code != 200) return ""
        return JSONObject(resp).optString("token")
    }

    private fun createGuerrilla(): TempMailbox {
        val (_, body) = http("GET", "https://api.guerrillamail.com/ajax.php?f=get_email_address&lang=en")
        val o = JSONObject(body)
        val email = o.optString("email_addr")
        val sid = o.optString("sid_token")
        if (email.isBlank() || sid.isBlank()) error("Guerrilla মেইল পাওয়া যায়নি")
        return TempMailbox(
            email = email,
            provider = MailProvider.GUERRILLA,
            sid = sid
        )
    }

    private fun fetchGuerrilla(account: Account): OtpFetchResult {
        val sid = account.mailSid
        if (sid.isBlank()) return OtpFetchResult(null, error = "Guerrilla সেশন পাওয়া যায়নি")
        val qSid = URLEncoder.encode(sid, "UTF-8")
        val (code, body) = http(
            "GET",
            "https://api.guerrillamail.com/ajax.php?f=check_email&sid_token=$qSid&seq=0",
            cookie = "PHPSESSID=$sid"
        )
        if (code != 200) return OtpFetchResult(null, error = "Guerrilla ইনবক্স এরর ($code)")
        val list = JSONObject(body).optJSONArray("list") ?: JSONArray()
        var latestSub = ""
        var latestFrom = ""
        var latestPreview = ""
        for (i in 0 until minOf(list.length(), 5)) {
            val m = list.optJSONObject(i) ?: continue
            val mailId = m.optString("mail_id")
            val subject = m.optString("mail_subject")
            val from = m.optString("mail_from")
            val excerpt = stripHtml(m.optString("mail_excerpt"))
            // Guerrilla-র ডিফল্ট ওয়েলকাম মেসেজ স্কিপ করা
            if (from.contains("guerrillamail", ignoreCase = true) && mailId == "1") continue
            if (latestSub.isBlank()) {
                latestSub = subject
                latestFrom = from
                latestPreview = excerpt
            }
            val quick = extractOtp(subject, excerpt)
            if (quick != null) return OtpFetchResult(quick, subject, from, excerpt)

            val qId = URLEncoder.encode(mailId, "UTF-8")
            val (fc, fb) = http(
                "GET",
                "https://api.guerrillamail.com/ajax.php?f=fetch_email&sid_token=$qSid&email_id=$qId",
                cookie = "PHPSESSID=$sid"
            )
            if (fc == 200) {
                val full = JSONObject(fb)
                val fullBody = stripHtml(full.optString("mail_body"))
                val otp = extractOtp(subject, fullBody)
                if (otp != null) return OtpFetchResult(otp, subject, from, fullBody.take(120))
            }
        }
        return OtpFetchResult(null, latestSub, latestFrom, latestPreview)
    }

    private fun stripHtml(html: String): String =
        html.replace(Regex("(?s)<style.*?</style>"), " ")
            .replace(Regex("(?s)<script.*?</script>"), " ")
            .replace(Regex("<[^>]+>"), " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace(Regex("\\s+"), " ")
            .trim()

    fun extractOtp(subject: String, body: String): String? {
        // ১. সাবজেক্টে ৬ ডিজিটের কোড (Instagram / Facebook সাধারণত সাবজেক্টেই কোড দেয়)
        Regex("\\b(\\d{6})\\b").find(subject)?.groupValues?.getOrNull(1)?.let { return it }
        Regex("\\bFB-(\\d{5,8})\\b", RegexOption.IGNORE_CASE).find("$subject $body")?.groupValues?.getOrNull(1)?.let { return it }
        Regex("\\b(\\d{5,8})\\b").find(subject)?.groupValues?.getOrNull(1)?.let { return it }

        val full = "$subject\n$body"
        // ২. কোড সম্পর্কিত শব্দের কাছাকাছি ৪-৮ ডিজিট খোঁজা
        val nearKeyword = Regex(
            "(?:code|otp|pin|confirm|confirmation|verification|verify|passcode|security|instagram|facebook|কোড)[^0-9]{0,40}(\\d{6}|\\d{5}|\\d{8}|\\d{4})",
            RegexOption.IGNORE_CASE
        )
        nearKeyword.find(full)?.groupValues?.getOrNull(1)?.let { return it }

        // ৩. সাধারণ ৬ ডিজিটের কোড (সাল বা সাধারণ বড় সংখ্যা এড়িয়ে)
        val sixes = Regex("(?<!\\d)(\\d{6})(?!\\d)").findAll(body).map { it.groupValues[1] }.toList()
        return sixes.firstOrNull { !it.startsWith("202") || it.toIntOrNull() !in 202000..203099 }
    }

    private fun http(
        method: String,
        urlStr: String,
        body: String? = null,
        token: String? = null,
        cookie: String? = null
    ): Pair<Int, String> {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 12000
            readTimeout = 12000
            setRequestProperty("User-Agent", UA)
            setRequestProperty("Accept", "application/json")
            if (!token.isNullOrBlank()) setRequestProperty("Authorization", "Bearer $token")
            if (!cookie.isNullOrBlank()) setRequestProperty("Cookie", cookie)
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                OutputStreamWriter(outputStream, Charsets.UTF_8).use { it.write(body) }
            }
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            val resp = stream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() } }.orEmpty()
            code to resp
        } finally {
            conn.disconnect()
        }
    }
}
