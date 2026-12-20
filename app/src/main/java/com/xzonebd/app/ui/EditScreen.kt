package com.xzonebd.app.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.xzonebd.app.data.Account
import com.xzonebd.app.data.Platform
import com.xzonebd.app.data.Status
import java.security.SecureRandom
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private fun generatePassword(len: Int = 12): String {
    val sets = listOf("ABCDEFGHJKLMNPQRSTUVWXYZ", "abcdefghijkmnopqrstuvwxyz", "23456789", "!@#%&*?")
    val all = sets.joinToString("")
    val r = SecureRandom()
    val chars = sets.map { it[r.nextInt(it.length)] }.toMutableList()
    while (chars.size < len) chars += all[r.nextInt(all.length)]
    chars.shuffle(r)
    return chars.joinToString("")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditScreen(existing: Account?, platform: Platform, onSave: (Account) -> Unit, onBack: () -> Unit) {
    val base = existing ?: Account(platform = platform)
    var label by remember { mutableStateOf(base.label) }
    var fullName by remember { mutableStateOf(base.fullName) }
    var email by remember { mutableStateOf(base.email) }
    var username by remember { mutableStateOf(base.username) }
    var password by remember { mutableStateOf(base.password) }
    var birth by remember { mutableStateOf(base.birthDate) }
    var notes by remember { mutableStateOf(base.notes) }
    var status by remember { mutableStateOf(base.status) }
    var showPw by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun validate(): String? {
        if (fullName.isBlank()) return "পুরো নাম দিন"
        if (!email.contains("@") || !email.contains(".")) return "সঠিক ইমেইল দিন"
        if (password.length < 8) return "পাসওয়ার্ড কমপক্ষে ৮ অক্ষরের হতে হবে"
        val d = runCatching { LocalDate.parse(birth) }.getOrNull()
            ?: return "জন্মতারিখ YYYY-MM-DD ফরম্যাটে দিন (যেমন 2000-05-21)"
        if (ChronoUnit.YEARS.between(d, LocalDate.now()) < 13) return "বয়স কমপক্ষে ১৩ বছর হতে হবে"
        return null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) "নতুন ${platform.label} অ্যাকাউন্ট" else "অ্যাকাউন্ট এডিট") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "পিছনে") }
                }
            )
        }
    ) { pad ->
        Column(
            Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(label, { label = it }, Modifier.fillMaxWidth(), label = { Text("লেবেল (যেমন: প্রথম অ্যাকাউন্ট)") }, singleLine = true)
            OutlinedTextField(fullName, { fullName = it }, Modifier.fillMaxWidth(), label = { Text("পুরো নাম") }, singleLine = true)
            OutlinedTextField(email, { email = it.trim() }, Modifier.fillMaxWidth(), label = { Text("ইমেইল") }, singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Email))
            OutlinedTextField(username, { username = it.trim() }, Modifier.fillMaxWidth(), label = { Text("ইউজারনেম (Instagram)") }, singleLine = true)
            OutlinedTextField(
                password, { password = it }, Modifier.fillMaxWidth(), label = { Text("পাসওয়ার্ড") }, singleLine = true,
                visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { password = generatePassword(); showPw = true }) { Text("শক্তিশালী পাসওয়ার্ড জেনারেট") }
                TextButton(onClick = { showPw = !showPw }) { Text(if (showPw) "লুকান" else "দেখুন") }
            }
            OutlinedTextField(birth, { birth = it.trim() }, Modifier.fillMaxWidth(), label = { Text("জন্মতারিখ (YYYY-MM-DD)") }, singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number))
            Text("স্ট্যাটাস", style = MaterialTheme.typography.labelLarge)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Status.values().forEach { s ->
                    FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s.label) })
                }
            }
            OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), label = { Text("নোট") }, minLines = 2)
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(
                onClick = {
                    val e = validate()
                    if (e != null) error = e else onSave(
                        base.copy(
                            label = label.ifBlank { fullName }, fullName = fullName.trim(), email = email,
                            username = username, password = password, birthDate = birth,
                            status = status, notes = notes
                        )
                    )
                },
                Modifier.fillMaxWidth()
            ) { Text("সংরক্ষণ করুন") }
        }
    }
}
