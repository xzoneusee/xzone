package com.xzonebd.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.xzonebd.app.data.Account
import com.xzonebd.app.data.Platform
import com.xzonebd.app.data.Status

@Composable
fun StatCard(title: String, value: Int, modifier: Modifier = Modifier) {
    Card(
        modifier, shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(Modifier.padding(14.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value.toString(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(title, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun HomeScreen(accounts: List<Account>, onNew: (Platform) -> Unit, onOpen: (Account) -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("X ZONE BD", style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            Text("রেজিস্ট্রেশন সহকারী", style = MaterialTheme.typography.bodyMedium)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("মোট", accounts.size, Modifier.weight(1f))
                StatCard("সম্পন্ন", accounts.count { it.status == Status.COMPLETED }, Modifier.weight(1f))
                StatCard("চলমান", accounts.count {
                    it.status == Status.IN_PROGRESS || it.status == Status.OTP_PENDING
                }, Modifier.weight(1f))
            }
        }
        item {
            Text("নতুন অ্যাকাউন্ট শুরু করুন", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onNew(Platform.INSTAGRAM) }, Modifier.weight(1f)) { Text("Instagram") }
                Button(onClick = { onNew(Platform.FACEBOOK) }, Modifier.weight(1f)) { Text("Facebook") }
            }
        }
        item { Text("সাম্প্রতিক", style = MaterialTheme.typography.titleMedium) }
        if (accounts.isEmpty()) {
            item { Text("এখনো কোনো অ্যাকাউন্ট নেই। উপরের বাটন দিয়ে শুরু করুন।") }
        } else {
            items(accounts.sortedByDescending { it.createdAt }.take(5), key = { it.id }) {
                AccountCard(it, onClick = { onOpen(it) })
            }
        }
    }
}
