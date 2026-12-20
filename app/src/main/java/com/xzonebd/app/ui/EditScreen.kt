package com.xzonebd.app.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.xzonebd.app.data.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditScreen(existing: Account?, platform: Platform, onSave: (Account) -> Unit, onBack: () -> Unit) {
    val base = remember(existing?.id, platform) {
        existing ?: ProfileGenerator.randomAccount(platform)
    }
    var label by remember { mutableStateOf(base.label) }
    var fullName by remember { mutableStateOf(base.fullName) }
    var email by remember { mutableStateOf(base.email) }
    var username by remember { mutableStateOf(base.username) }
    var password by remember { mutableStateOf(base.password) }
    var birth by remember { mutableStateOf(base.birthDate) }
    var notes by remember { mutableStateOf(base.notes) }
    var status by remember { mutableStateOf(base.status) }
    var deviceId by remember { mutableStateOf(base.deviceId) }
    var canvasSeed by remember { mutableStateOf(base.canvasSeed) }

    var mailProvider by remember { mutableStateOf(base.mailProvider) }
    var mailPassword by remember { mutableStateOf(base.mailPassword) }
    var mailToken by remember { mutableStateOf(base.mailToken) }
    var mailSid by remember { mutableStateOf(base.mailSid) }

    var showPw by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var mailLoading by remember { mutableStateOf(false) }
    var mailMsg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun fetchTempMail(preferred: MailProvider? = null) {
        if (mailLoading) return
        scope.launch {
            mailLoading = true
            mailMsg = "টেম্প মেইল আনা হচ্ছে..."
            val res = TempMailService.createMailbox(preferred)
            mailLoading = false
            res.onSuccess { box ->
                email = box.email
                mailProvider = box.provider.name
                mailPassword = box.password
                mailToken = box.token
                mailSid = box.sid
                mailMsg = "অটো ইমেইল যুক্ত হয়েছে (${box.provider.label})"
                error = null
            }.onFailure { e ->
                mailMsg = "ইমেইল আনা যায়নি: ${e.message ?: "নেটওয়ার্ক সমস্যা"}"
            }
        }
    }

    // নতুন অ্যাকাউন্ট হলে এবং ইমেইল খালি থাকলে অটোমেটিক টেম্প মেইল আনা
    LaunchedEffect(existing?.id) {
        if (existing == null && email.isBlank()) {
            fetchTempMail()
        }
    }

    fun validate(): String? {
        if (fullName.isBlank()) return "পুরো নাম দিন"
        if (!email.contains("@") || !email.contains(".")) return "সঠিক ইমেইল দিন বা টেম্প মেইল নিন"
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
                },
                actions = {
                    TextButton(onClick = {
                        val r = ProfileGenerator.randomAccount(platform)
                        fullName = r.fullName
                        label = r.fullName
                        username = r.username
                        password = r.password
                        birth = r.birthDate
                        deviceId = r.deviceId
                        canvasSeed = r.canvasSeed
                    }) { Text("সব র‍্যান্ডম") }
                }
            )
        }
    ) { pad ->
        Column(
            Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                label, { label = it }, Modifier.fillMaxWidth(),
                label = { Text("লেবেল (যেমন: একাউন্ট ১)") }, singleLine = true
            )
            OutlinedTextField(
                fullName, { fullName = it }, Modifier.fillMaxWidth(),
                label = { Text("পুরো নাম") }, singleLine = true
            )

            // ইমেইল ও টেম্প মেইল সেকশন
            OutlinedTextField(
                email,
                { v ->
                    val trimmed = v.trim()
                    if (trimmed != email) {
                        mailProvider = ""
                        mailPassword = ""
                        mailToken = ""
                        mailSid = ""
                        mailMsg = "কাস্টম ইমেইল মোড"
                    }
                    email = trimmed
                },
                Modifier.fillMaxWidth(),
                label = {
                    Text(
                        if (mailProvider.isNotBlank()) "ইমেইল (টেম্প: $mailProvider)" else "ইমেইল (অটো বা কাস্টম)"
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
            )
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { fetchTempMail() },
                    enabled = !mailLoading
                ) {
                    Text(if (mailLoading) "আনা হচ্ছে..." else "নতুন টেম্প মেইল")
                }
                MailProvider.values().forEach { p ->
                    OutlinedButton(
                        onClick = { fetchTempMail(p) },
                        enabled = !mailLoading
                    ) { Text(p.label) }
                }
            }
            mailMsg?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }

            // ইউজারনেম + র‍্যান্ডম ইউজারনেম বাটন
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    username, { username = it.trim() },
                    Modifier.weight(1f),
                    label = { Text("ইউজারনেম (বড় ও ইউনিক)") },
                    singleLine = true
                )
                OutlinedButton(onClick = {
                    username = ProfileGenerator.randomUsername(fullName.ifBlank { ProfileGenerator.randomFullName() })
                }) { Text("নতুন") }
            }

            OutlinedTextField(
                password, { password = it }, Modifier.fillMaxWidth(),
                label = { Text("পাসওয়ার্ড") }, singleLine = true,
                visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    password = ProfileGenerator.randomPassword()
                    showPw = true
                }) { Text("শক্তিশালী পাসওয়ার্ড") }
                TextButton(onClick = { showPw = !showPw }) { Text(if (showPw) "লুকান" else "দেখুন") }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    birth, { birth = it.trim() }, Modifier.weight(1f),
                    label = { Text("জন্মতারিখ (YYYY-MM-DD)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedButton(onClick = { birth = ProfileGenerator.randomBirthDate() }) {
                    Text("র‍্যান্ডম")
                }
            }

            Text("ফোন প্রোফাইল (Chrome মাস্কিং)", style = MaterialTheme.typography.labelLarge)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DevicePresets.all.forEach { d ->
                    FilterChip(
                        selected = deviceId == d.id,
                        onClick = { deviceId = d.id },
                        label = { Text(d.displayName) }
                    )
                }
            }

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
                            label = label.ifBlank { fullName },
                            fullName = fullName.trim(),
                            email = email,
                            username = username,
                            password = password,
                            birthDate = birth,
                            status = status,
                            notes = notes,
                            deviceId = deviceId,
                            canvasSeed = canvasSeed,
                            mailProvider = mailProvider,
                            mailPassword = mailPassword,
                            mailToken = mailToken,
                            mailSid = mailSid
                        )
                    )
                },
                Modifier.fillMaxWidth()
            ) { Text("সংরক্ষণ করুন") }
        }
    }
}
