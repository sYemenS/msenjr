package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppRemoteConfig
import com.example.data.model.DirectInquiryEntity
import com.example.data.model.PublicChatMessage
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.InputBackground
import com.example.ui.theme.ModernPurple
import com.example.ui.theme.ModernPurpleDark
import com.example.ui.theme.PastelDeleteBg
import com.example.ui.theme.PastelDeleteBorder
import com.example.ui.theme.PastelDeleteText
import com.example.ui.theme.PastelEditBg
import com.example.ui.theme.PastelEditBorder
import com.example.ui.theme.PastelEditText
import com.example.ui.theme.PastelPrimaryBg
import com.example.ui.theme.PastelPrimaryBorder
import com.example.ui.theme.PastelPrimaryText
import com.example.ui.theme.PastelVerifyBg
import com.example.ui.theme.PastelVerifyBorder
import com.example.ui.theme.PastelVerifyText
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AppViewModel

@Composable
fun AdminModerationTab(
    viewModel: AppViewModel,
    liveMessages: List<PublicChatMessage>,
    inquiries: List<DirectInquiryEntity>,
    remoteConfig: AppRemoteConfig
) {
    var subTab by remember { mutableIntStateOf(0) } // 0: Live Chat & Bans, 1: Inquiries
    var inquiryFilter by remember { mutableStateOf("الكل") }
    var showClearChatConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(subTab) {
        if (subTab == 0) {
            viewModel.refreshLiveChatMessages(silent = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Sub-tab switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SubPillButton(
                title = "الدردشة والمحظورين (${liveMessages.size})",
                selected = subTab == 0,
                onClick = { subTab = 0 },
                modifier = Modifier.weight(1f)
            )
            SubPillButton(
                title = "طلبات التواصل (${inquiries.size})",
                selected = subTab == 1,
                onClick = { subTab = 1 },
                modifier = Modifier.weight(1f)
            )
        }

        if (subTab == 0) {
            // Live Chat Quick Control Strip
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                border = BorderStroke(1.2.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "أدوات إدارة الدردشة المباشرة",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.adminUpdateRemoteConfig(
                                    feedbackMessage = if (remoteConfig.liveChatLocked) "تم فتح الكتابة في الدردشة" else "تم قفل الكتابة في الدردشة (للقراءة فقط)"
                                ) { it.copy(liveChatLocked = !it.liveChatLocked) }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (remoteConfig.liveChatLocked) PastelVerifyBg else PastelEditBg,
                                contentColor = if (remoteConfig.liveChatLocked) PastelVerifyText else PastelEditText
                            ),
                            border = BorderStroke(1.dp, if (remoteConfig.liveChatLocked) PastelVerifyBorder else PastelEditBorder),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (remoteConfig.liveChatLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (remoteConfig.liveChatLocked) "فتح الدردشة" else "قفل الدردشة",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = { showClearChatConfirm = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PastelDeleteBg,
                                contentColor = PastelDeleteText
                            ),
                            border = BorderStroke(1.dp, PastelDeleteBorder),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تنظيف الدردشة", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "أحدث الرسائل (${liveMessages.size})",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSecondary
                        )
                        TextButton(onClick = { viewModel.refreshLiveChatMessages(silent = false) }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تحديث الرسائل", fontSize = 12.sp)
                        }
                    }
                }
            }

            // Globally Banned Users List
            if (remoteConfig.bannedUserIds.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CardSurface),
                    border = BorderStroke(1.2.dp, PastelDeleteBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "الأعضاء المحظورون عالمياً (${remoteConfig.bannedUserIds.size})",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = PastelDeleteText
                        )
                        remoteConfig.bannedUserIds.forEach { uid ->
                            val name = remoteConfig.bannedUserNames[uid] ?: uid
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = InputBackground,
                                border = BorderStroke(1.dp, CardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(name, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                        Text(uid, fontSize = 10.5.sp, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    TextButton(onClick = { viewModel.adminUnbanUserGlobally(uid) }) {
                                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp), tint = PastelVerifyText)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("رفع الحظر", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PastelVerifyText)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Live Chat Messages list (newest first for moderation)
            if (liveMessages.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CardSurface,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "لا توجد رسائل حالياً في الدردشة المباشرة",
                        fontSize = 13.sp,
                        color = TextSecondary,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            } else {
                liveMessages.asReversed().take(40).forEach { msg ->
                    val isBanned = msg.senderId in remoteConfig.bannedUserIds
                    Card(
                        shape = RoundedCornerShape(15.dp),
                        colors = CardDefaults.cardColors(containerColor = CardSurface),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = msg.senderName.ifBlank { "عضو" },
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                    if (isBanned) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = PastelDeleteBg
                                        ) {
                                            Text(
                                                text = "محظور",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = PastelDeleteText,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = msg.content,
                                    fontSize = 12.5.sp,
                                    color = TextSecondary,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (!msg.isAdmin && msg.senderId.isNotBlank() && !isBanned) {
                                IconButton(
                                    onClick = { viewModel.adminBanUserGlobally(msg.senderId, msg.senderName) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Block,
                                        contentDescription = "حظر العضو",
                                        tint = PastelEditText,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            IconButton(
                                onClick = { viewModel.adminDeletePublicChatMessage(msg.id) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "حذف الرسالة",
                                    tint = PastelDeleteText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Direct Inquiries Management
            val statuses = listOf("الكل", "جديد", "قيد المتابعة", "تم التواصل", "مكتمل")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                statuses.forEach { st ->
                    val sel = inquiryFilter == st
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (sel) ModernPurple else CardSurface,
                        border = BorderStroke(1.dp, if (sel) ModernPurpleDark else CardBorder),
                        modifier = Modifier.clickable { inquiryFilter = st }
                    ) {
                        Text(
                            text = st,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (sel) Color.White else TextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            val filteredInquiries = remember(inquiries, inquiryFilter) {
                if (inquiryFilter == "الكل") inquiries else inquiries.filter { it.status == inquiryFilter }
            }

            if (filteredInquiries.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CardSurface,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "لا توجد طلبات تواصل ضمن هذا التصنيف",
                        fontSize = 13.sp,
                        color = TextSecondary,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            } else {
                filteredInquiries.forEach { inq ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardSurface),
                        border = BorderStroke(1.2.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${inq.senderName} (${inq.senderGender} • ${inq.senderAge} سنة)",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "${inq.senderCountry} - ${inq.senderCity} • ${inq.senderPhone}",
                                        fontSize = 11.5.sp,
                                        color = TextSecondary
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.adminDeleteInquiry(inq.id) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "حذف الطلب",
                                        tint = PastelDeleteText,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Text(
                                text = inq.specificationsRequested,
                                fontSize = 12.5.sp,
                                color = TextPrimary,
                                lineHeight = 18.sp
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("جديد", "قيد المتابعة", "تم التواصل", "مكتمل").forEach { st ->
                                    val isCurrent = inq.status == st
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (isCurrent) PastelPrimaryBg else InputBackground,
                                        border = BorderStroke(1.dp, if (isCurrent) PastelPrimaryBorder else CardBorder),
                                        modifier = Modifier.clickable {
                                            if (!isCurrent) viewModel.adminUpdateInquiryStatus(inq.id, st)
                                        }
                                    ) {
                                        Text(
                                            text = st,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isCurrent) PastelPrimaryText else TextSecondary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearChatConfirm) {
        AlertDialog(
            onDismissRequest = { showClearChatConfirm = false },
            containerColor = CardSurface,
            shape = RoundedCornerShape(20.dp),
            title = { Text("تنظيف الدردشة المباشرة", fontWeight = FontWeight.Bold, color = TextPrimary) },
            text = { Text("هل تريد حذف جميع الرسائل الحالية في الدردشة المباشرة لدى جميع المستخدمين؟", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        showClearChatConfirm = false
                        viewModel.adminClearAllPublicChatMessages()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PastelDeleteText)
                ) {
                    Text("نعم، تنظيف الدردشة", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearChatConfirm = false }) {
                    Text("إلغاء", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun SubPillButton(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) ModernPurple else CardSurface,
        border = BorderStroke(1.2.dp, if (selected) ModernPurpleDark else CardBorder),
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("admin_mod_subtab_$title")
    ) {
        Text(
            text = title,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) Color.White else TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}
