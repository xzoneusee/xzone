package com.xzonebd.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.xzonebd.app.data.Account
import com.xzonebd.app.data.Platform

@Composable
fun AccountsScreen(
    accounts: List<Account>,
    onNew: (Platform) -> Unit,
    onRegister: (Account) -> Unit,
    onEdit: (Account) -> Unit,
    onDelete: (Account) -> Unit
) {
    var pickPlatform by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<Account?>(null) }
    var filter by remember { mutableStateOf<Platform?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(onClick = { pickPlatform = true }) { Icon(Icons.Default.Add, "নতুন") }
        }
    ) { pad ->
        Column(Modifier.padding(pad)) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = filter == null, onClick = { filter = null }, label = { Text("সব") })
                Platform.values().forEach { p ->
                    FilterChip(selected = filter == p, onClick = { filter = p }, label = { Text(p.label) })
                }
            }
            val list = accounts.filter { filter == null || it.platform == filter }
                .sortedByDescending { it.createdAt }
            if (list.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("কোনো অ্যাকাউন্ট নেই") }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(list, key = { it.id }) { a ->
                        AccountCard(a) {
                            IconButton(onClick = { toDelete = a }) { Icon(Icons.Default.Delete, "মুছুন") }
                            IconButton(onClick = { onEdit(a) }) { Icon(Icons.Default.Edit, "এডিট") }
                            Button(onClick = { onRegister(a) }) { Text("রেজিস্ট্রেশন") }
                        }
                    }
                }
            }
        }
    }

    if (pickPlatform) {
        AlertDialog(
            onDismissRequest = { pickPlatform = false },
            title = { Text("প্ল্যাটফর্ম বাছাই করুন") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Platform.values().forEach { p ->
                        Button(onClick = { pickPlatform = false; onNew(p) }, Modifier.fillMaxWidth()) { Text(p.label) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { pickPlatform = false }) { Text("বাতিল") } }
        )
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
