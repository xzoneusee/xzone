package com.xzonebd.app.data

data class DeviceProfile(
    val id: String,
    val displayName: String,
    val brand: String,
    val model: String,
    val androidVersion: String,
    val chromeVersion: String,
    val screenW: Int,
    val screenH: Int,
    val dpr: Double,
    val cores: Int,
    val memoryGb: Int,
    val gpuVendor: String,
    val gpuRenderer: String,
    val lang: String = "en-US",
    val langs: String = "en-US,en,bn-BD",
    val tz: String = "Asia/Dhaka",
    val tzOffsetMin: Int = -360
) {
    fun resolveChromeVersion(actualWebViewVersion: String?): String {
        val clean = actualWebViewVersion?.trim().orEmpty()
        return if (Regex("^\\d+\\.\\d+\\.\\d+\\.\\d+$").matches(clean)) clean else chromeVersion
    }

    fun userAgentWith(actualWebViewVersion: String?): String {
        val cv = resolveChromeVersion(actualWebViewVersion)
        return "Mozilla/5.0 (Linux; Android $androidVersion; $model) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$cv Mobile Safari/537.36"
    }

    val userAgent: String
        get() = userAgentWith(null)
}

object DevicePresets {
    val all: List<DeviceProfile> = listOf(
        DeviceProfile(
            id = "s24_ultra",
            displayName = "Samsung Galaxy S24 Ultra",
            brand = "Samsung",
            model = "SM-S928B",
            androidVersion = "14",
            chromeVersion = "131.0.6778.200",
            screenW = 384,
            screenH = 824,
            dpr = 3.75,
            cores = 8,
            memoryGb = 8,
            gpuVendor = "Qualcomm",
            gpuRenderer = "Adreno (TM) 750"
        ),
        DeviceProfile(
            id = "pixel_9_pro",
            displayName = "Google Pixel 9 Pro",
            brand = "Google",
            model = "Pixel 9 Pro",
            androidVersion = "15",
            chromeVersion = "132.0.6834.163",
            screenW = 412,
            screenH = 915,
            dpr = 2.625,
            cores = 8,
            memoryGb = 8,
            gpuVendor = "ARM",
            gpuRenderer = "Mali-G715-Immortalis MC10"
        ),
        DeviceProfile(
            id = "xiaomi_14",
            displayName = "Xiaomi 14",
            brand = "Xiaomi",
            model = "23127PN0CG",
            androidVersion = "14",
            chromeVersion = "131.0.6778.200",
            screenW = 393,
            screenH = 873,
            dpr = 3.5,
            cores = 8,
            memoryGb = 8,
            gpuVendor = "Qualcomm",
            gpuRenderer = "Adreno (TM) 750"
        ),
        DeviceProfile(
            id = "oneplus_12",
            displayName = "OnePlus 12",
            brand = "OnePlus",
            model = "CPH2573",
            androidVersion = "14",
            chromeVersion = "131.0.6778.200",
            screenW = 412,
            screenH = 919,
            dpr = 3.5,
            cores = 8,
            memoryGb = 8,
            gpuVendor = "Qualcomm",
            gpuRenderer = "Adreno (TM) 750"
        ),
        DeviceProfile(
            id = "a55_5g",
            displayName = "Samsung Galaxy A55 5G",
            brand = "Samsung",
            model = "SM-A556B",
            androidVersion = "14",
            chromeVersion = "131.0.6778.135",
            screenW = 360,
            screenH = 800,
            dpr = 3.0,
            cores = 8,
            memoryGb = 8,
            gpuVendor = "ARM",
            gpuRenderer = "Mali-G68 MC4"
        ),
        DeviceProfile(
            id = "redmi_note_13_pro",
            displayName = "Redmi Note 13 Pro",
            brand = "Redmi",
            model = "23117RA68G",
            androidVersion = "14",
            chromeVersion = "130.0.6723.107",
            screenW = 393,
            screenH = 873,
            dpr = 2.75,
            cores = 8,
            memoryGb = 8,
            gpuVendor = "Qualcomm",
            gpuRenderer = "Adreno (TM) 710"
        )
    )

    fun defaultProfile(): DeviceProfile = all.first()

    fun byId(id: String): DeviceProfile = all.firstOrNull { it.id == id } ?: defaultProfile()

    fun random(): DeviceProfile = all.random()
}
