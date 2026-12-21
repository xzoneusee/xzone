package com.xzonebd.app.ui

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.xzonebd.app.data.Account
import com.xzonebd.app.data.Platform
import java.io.File
import java.io.FileOutputStream

private fun exportAccountsToTxt(context: Context, accounts: List<Account>) {
    val sb = StringBuilder()
    sb.append("=== X ZONE BD INSTAGRAM ACCOUNTS EXPORT ===\n\n")
    accounts.forEach { a ->
        sb.append("Label: ${a.label}\n")
        sb.append("Full Name: ${a.fullName}\n")
        sb.append("Username: ${a.username}\n")
        sb.append("Email: ${a.email}\n")
        sb.append("Password: ${a.password}\n")
        sb.append("BirthDate: ${a.birthDate}\n")
        sb.append("Status: ${a.status.label}\n")
        if (a.notes.isNotBlank()) sb.append("Notes / Error: ${a.notes}\n")
        sb.append("--------------------------------------------------\n")
    }
    try {
        val file = File(context.getExternalFilesDir(null), "xzone_instagram_accounts.txt")
        FileOutputStream(file).use { it.write(sb.toString().toByteArray(Charsets.UTF_8)) }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "টেক্সট ফাইল সেভ বা শেয়ার করুন"))
    } catch (e: Exception) {
        // Fallback
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountsScreen(
    accounts: List<Account>,
    onNew: (Platform) -> Unit,
    onRegister: (Account) -> Unit,
    onEdit: (Account) -> Unit,
    onDelete: (Account) -> Unit
) {
    val ctx = LocalContext.current
    var toDelete by remember { mutableStateOf<Account?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (accounts.isNotEmpty()) {
                Surface(tonalElevation = 3.dp) {
                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        Button(
                            onClick = { exportAccountsToTxt(ctx, accounts) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("TXT ফাইল ডাউনলোড/শেয়ার করুন")
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { onNew(Platform.INSTAGRAM) }) {
                Icon(Icons.Default.Add, "নতুন")
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad)) {
            val list = accounts.sortedByDescending { it.createdAt }
            if (list.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("কোনো অ্যাকাউন্ট নেই। নিচে + চাপুন।")
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(list, key = { it.id }) { a ->
                        AccountCard(a) {
                            IconButton(onClick = { toDelete = a }) { Icon(Icons.Default.Delete, "মুছুন") }
                            IconButton(onClick = { onEdit(a) }) { Icon(Icons.Default.Edit, "এডিট") }
                            Button(onClick = { onRegister(a) }) { Text("শুরু করুন") }
                        }
                    }
                }
            }
        }
    }

    toDelete?.let { a ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("মুছে ফেলবেন?") },
            text = { Text("\"${a.label.ifBlank { a.fullName }}\" স্থায়ীভাবে মুছে যাবে।") },
            confirmButton = { TextButton(onClick = { onDelete(a); toDelete = null }) { Text("মুছুন") } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("বাতিল") } }
        )
    }
}
