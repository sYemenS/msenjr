package com.example.ui.screens.feed

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ListingWithMatchmaker
import com.example.ui.components.AttributePill
import com.example.ui.components.ModernStatusDotBadge
import com.example.ui.components.dialPhone
import com.example.ui.components.openWhatsApp
import com.example.ui.theme.BrideCardBorder
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.GroomCardBorder
import com.example.ui.theme.InputBackground
import com.example.ui.theme.ModernPurple
import com.example.ui.theme.PastelDeleteText
import com.example.ui.theme.PastelPrimaryBg
import com.example.ui.theme.PastelPrimaryBorder
import com.example.ui.theme.PastelPrimaryText
import com.example.ui.theme.PastelSecondaryBg
import com.example.ui.theme.PastelSecondaryBorder
import com.example.ui.theme.PastelSecondaryText
import com.example.ui.theme.PastelVerifyBg
import com.example.ui.theme.PastelVerifyText
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ListingDetailDialog(
    item: ListingWithMatchmaker,
    onDismiss: () -> Unit,
    onViewMatchmakerProfile: (Long) -> Unit,
    isBookmarked: Boolean = false,
    onToggleBookmark: () -> Unit = {},
    onShare: () -> Unit = {},
    onInAppChatClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val l = item.listing
    val mm = item.matchmaker
    val isBride = l.isBrideListing

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface),
            border = BorderStroke(1.5.dp, if (isBride) BrideCardBorder else GroomCardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 20.dp)
                .testTag("listing_detail_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                // Header with actions & close button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = if (isBride) Color(0xFFFCE7F3) else PastelPrimaryBg,
                            border = BorderStroke(
                                1.dp,
                                if (isBride) Color(0xFFF472B6) else PastelPrimaryBorder
                            )
                        ) {
                            Text(
                                text = if (isBride) "👰‍♀️ عروسة (أنثى)" else "🤵‍♂️ عريس (ذكر)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isBride) Color(0xFFBE185D) else PastelPrimaryText,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }

                        ModernStatusDotBadge(
                            text = l.maritalStatus,
                            bgColor = PastelVerifyBg,
                            textColor = PastelVerifyText,
                            dotColor = PastelVerifyText
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = onToggleBookmark,
                            modifier = Modifier.testTag("dialog_bookmark_btn")
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "حفظ في المفضلة",
                                tint = if (isBookmarked) PastelDeleteText else TextSecondary
                            )
                        }

                        IconButton(
                            onClick = onShare,
                            modifier = Modifier.testTag("dialog_share_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "مشاركة العرض",
                                tint = ModernPurple
                            )
                        }

                        IconButton(onClick = onDismiss) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "إغلاق", tint = PastelSecondaryText)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Title
                Text(
                    text = l.title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    lineHeight = 26.sp
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Icon(imageVector = Icons.Default.LocationOn, contentDescription = null, tint = ModernPurple, modifier = Modifier.size(15.dp))
                    Text(text = "${l.city} - ${l.country}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Primary Specs Soft Pills
                Text(text = "البيانات والمواصفات الشخصية:", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Spacer(modifier = Modifier.height(8.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AttributePill("العمر: ${l.age} سنة")
                    AttributePill("الحالة الاجتماعية: ${l.maritalStatus}")
                    AttributePill("الجنسية: ${l.nationality}")
                    if (l.tribeFamily.isNotBlank()) AttributePill("النسب: ${l.tribeFamily}")
                    AttributePill("الوظيفة: ${l.job}", Icons.Default.Work)
                    AttributePill("المؤهل: ${l.education}", Icons.Default.School)
                    if (l.height > 0) AttributePill("الطول: ${l.height} سم")
                    if (l.weight > 0) AttributePill("الوزن: ${l.weight} كغ")
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Matrimonial Details
                DetailSection(title = "الالتزام الديني والأخلاقي", content = l.religiousStatus)
                DetailSection(title = "حالة السكن والاستقرار", content = l.housingStatus)
                DetailSection(title = "المهر والشروط المالية", content = l.mahrConditions)

                Spacer(modifier = Modifier.height(10.dp))

                // Target Specifications
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = InputBackground,
                    border = BorderStroke(1.2.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "🎯 المواصفات والشروط المطلوبة في شريك الحياة:",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = ModernPurple
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = l.specificationsSought,
                            fontSize = 13.5.sp,
                            color = TextPrimary,
                            lineHeight = 21.sp
                        )
                    }
                }

                if (l.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "ملاحظات إضافية: ${l.notes}",
                        fontSize = 12.5.sp,
                        color = TextSecondary
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Matchmaker info box
                if (mm != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = InputBackground,
                        border = BorderStroke(1.2.dp, PastelPrimaryBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                com.example.ui.components.MatchmakerAvatar(
                                    fullName = mm.fullName,
                                    avatarUrl = mm.avatarUrl,
                                    size = 46.dp,
                                    fontSize = 14.sp
                                )

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(text = "الخطّابة: ${mm.fullName}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
                                        if (mm.isVerified) {
                                            Icon(imageVector = Icons.Default.Verified, contentDescription = null, tint = ModernPurple, modifier = Modifier.size(15.dp))
                                        }
                                    }
                                    Text(text = "${mm.city} • تقييم: ${mm.rating} ★ (${mm.totalSuccessMatches} توفيق ناجح)", fontSize = 11.5.sp, color = TextSecondary)
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (mm.whatsapp.isNotBlank()) {
                                    val currentAppName = com.example.data.model.LocalAppName.current
                                    Button(
                                        onClick = {
                                            openWhatsApp(
                                                context = context,
                                                phone = mm.whatsapp,
                                                text = "السلام عليكم ورحمة الله، أتواصل معكم بخصوص العرض: '${l.title}' المنشور في منصة $currentAppName."
                                            )
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF059669),
                                            contentColor = Color.White
                                        ),
                                        border = BorderStroke(1.5.dp, Color(0xFF047857)),
                                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.Chat, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("تواصل واتساب", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                                    }
                                }

                                if (mm.phone.isNotBlank()) {
                                    Button(
                                        onClick = { dialPhone(context, mm.phone) },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = PastelSecondaryBg,
                                            contentColor = PastelSecondaryText
                                        ),
                                        border = BorderStroke(1.2.dp, PastelSecondaryBorder),
                                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                        modifier = Modifier
                                            .weight(0.75f)
                                            .height(44.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.Call, contentDescription = null, tint = PastelSecondaryText, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("اتصال", color = PastelSecondaryText, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                }
                            }

                            if (onInAppChatClick != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        onDismiss()
                                        onInAppChatClick()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ModernPurple,
                                        contentColor = Color.White
                                    ),
                                    border = BorderStroke(1.5.dp, ModernPurple),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .testTag("dialog_in_app_chat_btn")
                                ) {
                                    Text(
                                        text = "💬 مراسلة الخطابة داخل التطبيق",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Button(
                                onClick = {
                                    onDismiss()
                                    onViewMatchmakerProfile(mm.id)
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PastelPrimaryBg,
                                    contentColor = PastelPrimaryText
                                ),
                                border = BorderStroke(1.5.dp, ModernPurple),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                            ) {
                                Text("زيارة الملف الكامل للخطابة وتقديم طلب خاص ‹", fontSize = 12.5.sp, color = PastelPrimaryText, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DetailSection(title: String, content: String) {
    if (content.isBlank()) return
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(text = "$title:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
        Text(text = content, fontSize = 13.5.sp, color = TextPrimary)
    }
}
