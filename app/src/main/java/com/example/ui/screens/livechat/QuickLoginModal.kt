package com.example.ui.screens.livechat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.PrivateChatTarget
import com.example.data.model.PublicChatMessage
import com.example.ui.components.MatchmakerAvatar
import com.example.ui.theme.CardSurface
import com.example.ui.theme.GroomCardBorder
import com.example.ui.theme.InputBackground
import com.example.ui.theme.ModernPurple
import com.example.ui.theme.ModernPurpleDark
import com.example.ui.theme.ModernPurpleLight
import com.example.ui.theme.PastelDeleteBg
import com.example.ui.theme.PastelDeleteText
import com.example.ui.theme.PastelPrimaryBg
import com.example.ui.theme.PastelPrimaryText
import com.example.ui.theme.PastelVerifyBg
import com.example.ui.theme.PastelVerifyBorder
import com.example.ui.theme.PastelVerifyText
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Stylish "دخول سريع" modal dialog for first-time Live Chat visitors.
 * Layout (RTL):
 * - Top: Purple lightning bolt inside soft lavender circle on the right, circular gray × close button on the left.
 * - Bold title: "دخول سريع"
 * - Gray subtitle: "اختر اسماً مستعاراً وابدأ الدردشة فوراً"
 * - Rounded input field with soft purple border, purple person icon, and placeholder "أكتب اسمك هنا"
 * - Wide purple rounded button with login icon and label "اضغط هنا للدخول"
 */
@Composable
fun QuickLoginDialog(
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onSubmitNickname: (String, onError: (String) -> Unit) -> Unit
) {
    var nickname by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun submit() {
        val trimmed = nickname.trim()
        if (trimmed.length < 2) {
            errorMessage = "يرجى كتابة اسم مستعار لا يقل عن حرفين"
            return
        }
        errorMessage = null
        onSubmitNickname(trimmed) { err ->
            errorMessage = err
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = CardSurface,
            shadowElevation = 16.dp,
            border = BorderStroke(1.dp, Color(0xFFE9E2FF)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .testTag("quick_login_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 20.dp)
            ) {
                // Top Header Row (RTL: Start = Right, End = Left)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Right: Purple lightning icon inside soft lavender circle
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(ModernPurpleLight),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = "دخول سريع",
                            tint = ModernPurple,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    // Left: Light gray circular close button (48dp touch target)
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("quick_login_close_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFF1F5F9)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "إغلاق",
                                tint = TextSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Title
                Text(
                    text = "دخول سريع",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Subtitle
                Text(
                    text = "اختر اسماً مستعاراً وابدأ الدردشة فوراً",
                    fontSize = 13.5.sp,
                    color = TextMuted,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Nickname Input Field
                OutlinedTextField(
                    value = nickname,
                    onValueChange = { value ->
                        if (value.length <= 40) {
                            nickname = value
                            if (errorMessage != null) errorMessage = null
                        }
                    },
                    placeholder = {
                        Text(
                            text = "أكتب اسمك هنا",
                            color = TextMuted,
                            fontSize = 14.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = "الاسم المستعار",
                            tint = ModernPurple,
                            modifier = Modifier.size(22.dp)
                        )
                    },
                    singleLine = true,
                    isError = errorMessage != null,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ModernPurple,
                        unfocusedBorderColor = GroomCardBorder,
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = InputBackground,
                        errorBorderColor = PastelDeleteText,
                        cursorColor = ModernPurple,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_login_nickname_input")
                )

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = errorMessage!!,
                        fontSize = 12.sp,
                        color = PastelDeleteText,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Primary Enter Button
                Button(
                    onClick = { submit() },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ModernPurple,
                        contentColor = Color.White,
                        disabledContainerColor = ModernPurple.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("quick_login_submit_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "جاري الدخول...",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Login,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "اضغط هنا للدخول",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dialog for reporting an inappropriate Live Chat message (saved to Supabase `blocks_reports`).
 */
@Composable
fun ReportMessageDialog(
    message: PublicChatMessage,
    onDismiss: () -> Unit,
    onConfirmReport: (String) -> Unit
) {
    val reasons = listOf(
        "محتوى غير لائق أو مسيء",
        "إزعاج أو رسائل عشوائية (سبام)",
        "مخالفة ضوابط الزواج الشرعي",
        "نشر أرقام أو روابط مشبوهة"
    )
    var selectedReason by remember { mutableStateOf(reasons.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFEE2E2)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Flag,
                    contentDescription = "إبلاغ",
                    tint = PastelDeleteText,
                    modifier = Modifier.size(22.dp)
                )
            }
        },
        title = {
            Text(
                text = "الإبلاغ عن رسالة (${message.senderName})",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "اختر سبب البلاغ ليتم مراجعته من قبل الإدارة:",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                reasons.forEach { reason ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedReason = reason }
                            .padding(vertical = 4.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason },
                            colors = RadioButtonDefaults.colors(selectedColor = ModernPurple)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = reason,
                            fontSize = 13.5.sp,
                            color = TextPrimary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmReport(selectedReason) },
                colors = ButtonDefaults.buttonColors(containerColor = PastelDeleteText),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("confirm_report_button")
            ) {
                Text("إرسال البلاغ", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("إلغاء", color = TextSecondary)
            }
        }
    )
}

/**
 * Sleek mini-profile popup Dialog shown when tapping any other user's avatar or name in Live Chat.
 * Displays avatar, login/quick-login display name, role badge (عضو / خطابة / إدارة),
 * a wide primary "دردشة خاصة" button, and subtle report/block actions.
 */
@Composable
fun ChatUserProfileDialog(
    target: PrivateChatTarget,
    onDismiss: () -> Unit,
    onStartPrivateChat: () -> Unit,
    onReportClick: (() -> Unit)? = null,
    onBlockClick: (() -> Unit)? = null
) {
    val isAdmin = target.role.equals("admin", ignoreCase = true) || target.role == "إدارة"
    val isMatchmaker = target.role.equals("matchmaker", ignoreCase = true) || target.role == "خطابة"

    val roleLabel = when {
        isAdmin -> "إدارة"
        isMatchmaker -> "خطابة"
        else -> "عضو"
    }

    val (badgeBg, badgeTextColor) = when {
        isAdmin -> ModernPurpleDark to Color.White
        isMatchmaker -> PastelVerifyBg to PastelVerifyText
        else -> PastelPrimaryBg to PastelPrimaryText
    }

    val avatarRingColor = when {
        isAdmin -> ModernPurpleDark
        isMatchmaker -> PastelVerifyBorder
        else -> ModernPurple
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = CardSurface,
            shadowElevation = 16.dp,
            border = BorderStroke(1.2.dp, Color(0xFFE9E2FF)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .testTag("chat_user_profile_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Row: Subtle title + Circular Close Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ملف العضو",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextMuted
                    )

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_profile_close_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFF1F5F9)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "إغلاق الملف",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Large Avatar with role ring and corner role badge
                Box(contentAlignment = Alignment.BottomCenter) {
                    if (target.avatarUrl.isNotBlank()) {
                        MatchmakerAvatar(
                            fullName = target.displayName,
                            avatarUrl = target.avatarUrl,
                            size = 78.dp,
                            fontSize = 26.sp,
                            borderWidth = 2.5.dp,
                            initialsCount = 1
                        )
                    } else {
                        val avatarBg = when {
                            isAdmin -> PastelPrimaryBg
                            isMatchmaker -> PastelVerifyBg
                            else -> ModernPurpleLight
                        }
                        val avatarTextColor = when {
                            isAdmin -> ModernPurpleDark
                            isMatchmaker -> PastelVerifyText
                            else -> ModernPurple
                        }
                        Box(
                            modifier = Modifier
                                .size(78.dp)
                                .clip(CircleShape)
                                .background(avatarBg)
                                .border(2.5.dp, avatarRingColor, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = target.displayName.trim().take(1).ifBlank { "ع" },
                                fontSize = 28.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = avatarTextColor
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isAdmin -> ModernPurpleDark
                                    isMatchmaker -> Color(0xFF10B981)
                                    else -> ModernPurple
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                isAdmin -> Icons.Filled.AdminPanelSettings
                                isMatchmaker -> Icons.Filled.Verified
                                else -> Icons.Filled.Person
                            },
                            contentDescription = roleLabel,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Display Name
                Text(
                    text = target.displayName.ifBlank { "عضو" },
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Role Badge (+ optional country / gender chip)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = badgeBg
                    ) {
                        Text(
                            text = roleLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = badgeTextColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }

                    if (target.country.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = InputBackground,
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                        ) {
                            Text(
                                text = target.country,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Primary Wide "دردشة خاصة" Button
                Button(
                    onClick = onStartPrivateChat,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ModernPurple,
                        contentColor = Color.White
                    ),
                    border = BorderStroke(1.5.dp, ModernPurpleDark),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("start_private_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Chat,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "دردشة خاصة",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                // Secondary Report & Block actions
                if (onReportClick != null || onBlockClick != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (onReportClick != null) {
                            OutlinedButton(
                                onClick = onReportClick,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("profile_dialog_report_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Flag,
                                    contentDescription = "إبلاغ",
                                    tint = Color(0xFFD97706),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "إبلاغ",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextSecondary
                                )
                            }
                        }

                        if (onBlockClick != null) {
                            Button(
                                onClick = onBlockClick,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PastelDeleteBg,
                                    contentColor = PastelDeleteText
                                ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("profile_dialog_block_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Block,
                                    contentDescription = "حظر",
                                    tint = PastelDeleteText,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "حظر",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PastelDeleteText
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

