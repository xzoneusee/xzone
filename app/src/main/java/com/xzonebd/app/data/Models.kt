package com.xzonebd.app.data

import org.json.JSONObject
import java.util.UUID

enum class Platform(val label: String, val short: String, val signupUrl: String) {
    INSTAGRAM("Instagram", "IG", "https://www.instagram.com/accounts/emailsignup/"),
    FACEBOOK("Facebook", "FB", "https://m.facebook.com/reg/")
}

enum class Status(val label: String) {
    DRAFT("খসড়া"),
    IN_PROGRESS("চলমান"),
    OTP_PENDING("OTP অপেক্ষমাণ"),
    COMPLETED("সম্পন্ন"),
    FAILED("ব্যর্থ")
}

data class Account(
    val id: String = UUID.randomUUID().toString(),
    val platform: Platform = Platform.INSTAGRAM,
    val label: String = "",
    val fullName: String = "",
    val email: String = "",
    val username: String = "",
    val password: String = "",
    val birthDate: String = "", // yyyy-MM-dd
    val status: Status = Status.DRAFT,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("platform", platform.name); put("label", label)
        put("fullName", fullName); put("email", email); put("username", username)
        put("password", password); put("birthDate", birthDate)
        put("status", status.name); put("notes", notes); put("createdAt", createdAt)
    }

    companion object {
        fun fromJson(o: JSONObject) = Account(
            id = o.getString("id"),
            platform = runCatching { Platform.valueOf(o.optString("platform")) }.getOrDefault(Platform.INSTAGRAM),
            label = o.optString("label"),
            fullName = o.optString("fullName"),
            email = o.optString("email"),
            username = o.optString("username"),
            password = o.optString("password"),
            birthDate = o.optString("birthDate"),
            status = runCatching { Status.valueOf(o.optString("status")) }.getOrDefault(Status.DRAFT),
            notes = o.optString("notes"),
            createdAt = o.optLong("createdAt", System.currentTimeMillis())
        )
    }
}
