package com.xzonebd.app.data

import java.security.SecureRandom
import java.time.LocalDate
import java.util.Locale

object ProfileGenerator {
    private val rng = SecureRandom()

    private val firstNames = listOf(
        "Arafat", "Tanvir", "Rakibul", "Mahmudul", "Mehedi", "Nafis", "Sajid", "Farhan",
        "Tariqul", "Shafiqul", "Ibrahim", "Ashraful", "Kamrul", "Zahin", "Rayhan", "Sabbir",
        "Nadia", "Sadia", "Tasnim", "Farzana", "Nusrat", "Maliha", "Samira", "Lamia",
        "Fariha", "Tanjina", "Raisa", "Anika", "Mim", "Sumaiya", "Arifa", "Jannatul",
        "Liam", "Noah", "Ethan", "Mason", "Lucas", "Aria", "Maya", "Elena"
    )

    private val lastNames = listOf(
        "Rahman", "Ahmed", "Islam", "Hasan", "Hossain", "Chowdhury", "Karim", "Uddin",
        "Mahmud", "Sarker", "Talukder", "Bhuiyan", "Akter", "Sultana", "Khatun", "Begum",
        "Siddiqui", "Kabir", "Molla", "Patwary", "Khan", "Biswas", "Roy", "Sen"
    )

    private val middleTags = listOf(
        "official", "bd", "diary", "vibes", "zone", "hub", "craft", "cloud",
        "daily", "studio", "frame", "space", "notes", "world", "spark", "plus"
    )

    fun randomFullName(): String {
        val f = firstNames[rng.nextInt(firstNames.size)]
        var l = lastNames[rng.nextInt(lastNames.size)]
        if (f.equals(l, ignoreCase = true)) l = "Ahmed"
        return "$f $l"
    }

    /** Instagram-এর জন্য বড় ও ইউনিক ইউজারনেম (১৪–২৪ অক্ষর) তৈরি করে। */
    fun randomUsername(fullName: String = randomFullName()): String {
        val parts = fullName.lowercase(Locale.US)
            .replace(Regex("[^a-z\\s]"), "")
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }

        val p1 = parts.getOrNull(0)?.take(8) ?: "user"
        val p2 = parts.getOrNull(1)?.take(8) ?: "bd"
        val tag = middleTags[rng.nextInt(middleTags.size)]
        val num = 100 + rng.nextInt(8999)
        val sep1 = if (rng.nextBoolean()) "_" else "."
        val sep2 = if (sep1 == "_") "." else "_"
        val twoDigits = 10 + rng.nextInt(90)
        val letter = ('a'..'z').random()

        val candidates = listOf(
            "$p1$sep1$p2$sep2$tag$num",
            "${p1}${p2}$sep1$tag$twoDigits$letter",
            "$tag$sep1$p1$sep2$p2$num",
            "$p1$sep1$tag$sep2$p2$twoDigits"
        )

        val picked = candidates[rng.nextInt(candidates.size)]
            .replace(Regex("\\.{2,}"), ".")
            .trim('.')
        return picked.take(24)
    }

    fun randomPassword(len: Int = 12): String {
        val sets = listOf("ABCDEFGHJKLMNPQRSTUVWXYZ", "abcdefghijkmnopqrstuvwxyz", "23456789", "!@#%&*?")
        val all = sets.joinToString("")
        val chars = sets.map { it[rng.nextInt(it.length)] }.toMutableList()
        while (chars.size < len) chars += all[rng.nextInt(all.length)]
        chars.shuffle(rng)
        return chars.joinToString("")
    }

    fun randomBirthDate(): String {
        val year = LocalDate.now().year - (19 + rng.nextInt(15))
        val month = 1 + rng.nextInt(12)
        val day = 1 + rng.nextInt(28)
        return String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
    }

    fun randomCanvasSeed(): Int = 100 + rng.nextInt(99000)

    fun randomAccount(platform: Platform): Account {
        val name = randomFullName()
        val dev = DevicePresets.random()
        return Account(
            platform = platform,
            label = name,
            fullName = name,
            username = randomUsername(name),
            password = randomPassword(),
            birthDate = randomBirthDate(),
            deviceId = dev.id,
            canvasSeed = randomCanvasSeed()
        )
    }
}
