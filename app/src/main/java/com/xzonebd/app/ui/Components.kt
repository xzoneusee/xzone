package com.xzonebd.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xzonebd.app.data.Account
import com.xzonebd.app.data.Platform
import com.xzonebd.app.data.Status

fun statusColor(s: Status): Color = when (s) {
    Status.DRAFT -> Color(0xFF8E8E9A)
    Status.IN_PROGRESS -> Color(0xFF2F80ED)
    Status.OTP_PENDING -> Color(0xFFF2994A)
    Status.COMPLETED -> Color(0xFF27AE60)
    Status.FAILED -> Color(0xFFEB5757)
}

@Composable
fun StatusChip(status: Status) {
    val c = statusColor(status)
    Text(
        status.label,
        color = c,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(c.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

@Composable
fun PlatformBadge(p: Platform) {
    val bg = if (p == Platform.INSTAGRAM) Color(0xFFE1306C) else Color(0xFF1877F2)
    Box(
        Modifier.size(42.dp).clip(CircleShape).background(bg),
        contentAlignment = Alignment.Center
    ) { Text(p.short, color = Color.White, fontWeight = FontWeight.Bold) }
}

@Composable
fun AccountCard(
    a: Account,
    onClick: (() -> Unit)? = null,
    actions: @Composable (RowScope.() -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth().let { if (onClick != null) it.clickable { onClick() } else it },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlatformBadge(a.platform)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(a.label.ifBlank { a.fullName.ifBlank { "নামহীন" } }, fontWeight = FontWeight.SemiBold)
                    Text(a.email.ifBlank { "ইমেইল নেই" }, fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
                StatusChip(a.status)
            }
            if (actions != null) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions
                )
            }
        }
    }
}
