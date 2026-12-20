package com.xzonebd.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(mode: Int, onMode: (Int) -> Unit, onClear: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("সেটিংস", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        Text("থিম", style = MaterialTheme.typography.titleMedium)
        listOf("সিস্টেম অনুযায়ী", "লাইট", "ডার্ক").forEachIndexed { i, t ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = mode == i, onClick = { onMode(i) })
                Text(t)
            }
        }

        HorizontalDivider()
        Text("ডেটা ও নিরাপত্তা", style = MaterialTheme.typography.titleMedium)
        Text("সব তথ্য শুধু আপনার ফোনে এনক্রিপ্টেড অবস্থায় থাকে। কোনো সার্ভারে পাঠানো হয় না।", style = MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick = { confirm = true }) { Text("সব অ্যাকাউন্ট ডেটা মুছুন") }

        HorizontalDivider()
        Text("গুরুত্বপূর্ণ নির্দেশনা", style = MaterialTheme.typography.titleMedium)
        Text(
            "• এই অ্যাপ শুধু আপনার নিজের অ্যাকাউন্ট খোলার ফর্ম পূরণে সাহায্য করে।\n" +
            "• OTP ও CAPTCHA আপনাকে নিজে সম্পন্ন করতে হবে।\n" +
            "• Instagram/Facebook-এর নীতিমালা মেনে চলুন; ভুয়া বা স্প্যাম অ্যাকাউন্ট তৈরি করবেন না।\n" +
            "• এই অ্যাপ Meta-র সাথে যুক্ত নয়।",
            style = MaterialTheme.typography.bodySmall
        )

        HorizontalDivider()
        Text("X ZONE BD  •  সংস্করণ 1.0.0", style = MaterialTheme.typography.bodySmall)
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("সব ডেটা মুছবেন?") },
            text = { Text("এটি ফেরত আনা যাবে না।") },
            confirmButton = { TextButton(onClick = { onClear(); confirm = false }) { Text("মুছুন") } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("বাতিল") } }
        )
    }
}
