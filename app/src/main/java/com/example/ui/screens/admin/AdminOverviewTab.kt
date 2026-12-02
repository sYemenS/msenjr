package com.example.ui.screens.admin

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppRemoteConfig
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.InputBackground
import com.example.ui.theme.ModernPurple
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

@Composable
fun AdminOverviewTab(
    matchmakersCount: Int,
    activeListingsCount: Int,
    hiddenListingsCount: Int,
    inquiriesCount: Int,
    liveChatCount: Int,
    remoteConfig: AppRemoteConfig,
    onAddMatchmaker: () -> Unit,
    onAddListing: () -> Unit,
    onToggleLiveChatLock: () -> Unit,
    onToggleMaintenance: () -> Unit,
    onOpenSettingsTab: () -> Unit,
    onOpenModerationTab: () -> Unit,
    onSyncNow: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 2x2 KPI Summary Grid
        Text(
            text = "ملخص المنصة المباشر",
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TextPrimary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ExecutiveKpiCard(
                title = "الخطّابات",
                value = matchmakersCount.toString(),
                subtitle = "حساب معتمد",
                icon = Icons.Rounded.People,
                accentBg = PastelPrimaryBg,
                accentBorder = PastelPrimaryBorder,
                accentColor = ModernPurple,
                modifier = Modifier.weight(1f)
            )
            ExecutiveKpiCard(
                title = "عروض الزواج",
                value = activeListingsCount.toString(),
                subtitle = if (hiddenListingsCount > 0) "نشط • $hiddenListingsCount مخفي" else "عرض نشط",
                icon = Icons.Rounded.AddCircleOutline,
                accentBg = PastelVerifyBg,
                accentBorder = PastelVerifyBorder,
                accentColor = PastelVerifyText,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ExecutiveKpiCard(
                title = "طلبات التواصل",
                value = inquiriesCount.toString(),
                subtitle = "طلب وارد",
                icon = Icons.Rounded.MailOutline,
                accentBg = PastelEditBg,
                accentBorder = PastelEditBorder,
                accentColor = PastelEditText,
                modifier = Modifier.weight(1f)
            )
            ExecutiveKpiCard(
                title = "الدردشة والمحظورين",
                value = liveChatCount.toString(),
                subtitle = "رسالة • ${remoteConfig.bannedUserIds.size} محظور",
                icon = Icons.Rounded.Forum,
                accentBg = if (remoteConfig.bannedUserIds.isNotEmpty()) PastelDeleteBg else PastelPrimaryBg,
                accentBorder = if (remoteConfig.bannedUserIds.isNotEmpty()) PastelDeleteBorder else PastelPrimaryBorder,
                accentColor = if (remoteConfig.bannedUserIds.isNotEmpty()) PastelDeleteText else ModernPurple,
                modifier = Modifier.weight(1f)
            )
        }

        // Quick Control Actions Grid
        Text(
            text = "إجراءات سريعة بضغطة واحدة",
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TextPrimary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickActionTile(
                title = "إضافة خطّابة",
                subtitle = "إنشاء حساب وكلمة مرور",
                icon = Icons.Rounded.PersonAdd,
                tint = PastelVerifyText,
                bg = PastelVerifyBg,
                border = PastelVerifyBorder,
                onClick = onAddMatchmaker,
                testTag = "overview_add_mm_tile",
                modifier = Modifier.weight(1f)
            )
            QuickActionTile(
                title = "نشر عرض جديد",
                subtitle = "يظهر فوراً للجميع",
                icon = Icons.Rounded.PostAdd,
                tint = ModernPurple,
                bg = PastelPrimaryBg,
                border = PastelPrimaryBorder,
                onClick = onAddListing,
                testTag = "overview_add_listing_tile",
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickActionTile(
                title = if (remoteConfig.liveChatLocked) "فتح الدردشة" else "قفل الدردشة",
                subtitle = if (remoteConfig.liveChatLocked) "مقفلة حالياً للقراءة فقط" else "مفتوحة للكتابة حالياً",
                icon = if (remoteConfig.liveChatLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                tint = if (remoteConfig.liveChatLocked) PastelVerifyText else PastelEditText,
                bg = if (remoteConfig.liveChatLocked) PastelVerifyBg else PastelEditBg,
                border = if (remoteConfig.liveChatLocked) PastelVerifyBorder else PastelEditBorder,
                onClick = onToggleLiveChatLock,
                testTag = "overview_toggle_chat_lock_tile",
                modifier = Modifier.weight(1f)
            )
            QuickActionTile(
                title = "اللافتة والإعدادات",
                subtitle = if (remoteConfig.announcementEnabled) "اللافتة مفعّلة حالياً" else "تحكم بالاسم والواجهة",
                icon = Icons.Rounded.Campaign,
                tint = ModernPurple,
                bg = PastelPrimaryBg,
                border = PastelPrimaryBorder,
                onClick = onOpenSettingsTab,
                testTag = "overview_settings_tile",
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickActionTile(
                title = if (remoteConfig.maintenanceMode) "إنهاء الصيانة" else "وضع الصيانة",
                subtitle = if (remoteConfig.maintenanceMode) "التطبيق متوقف للزوار" else "التطبيق يعمل بشكل طبيعي",
                icon = Icons.Rounded.Build,
                tint = if (remoteConfig.maintenanceMode) PastelDeleteText else TextSecondary,
                bg = if (remoteConfig.maintenanceMode) PastelDeleteBg else InputBackground,
                border = if (remoteConfig.maintenanceMode) PastelDeleteBorder else CardBorder,
                onClick = onToggleMaintenance,
                testTag = "overview_maintenance_tile",
                modifier = Modifier.weight(1f)
            )
            QuickActionTile(
                title = "مزامنة السحابة",
                subtitle = "تحديث فوري للبيانات",
                icon = Icons.Rounded.Sync,
                tint = PastelPrimaryText,
                bg = InputBackground,
                border = CardBorder,
                onClick = onSyncNow,
                testTag = "overview_sync_tile",
                modifier = Modifier.weight(1f)
            )
        }

        // Active Control System Status Summary
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface),
            border = BorderStroke(1.2.dp, CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "حالة التحكم المباشر بالتطبيق",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "إدارة الدردشة ←",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = ModernPurple,
                        modifier = Modifier.clickable { onOpenModerationTab() }
                    )
                }

                StatusSummaryRow("اسم التطبيق الظاهر", remoteConfig.appName, true)
                StatusSummaryRow(
                    "الدردشة المباشرة",
                    when {
                        !remoteConfig.liveChatEnabled -> "موقفة مؤقتاً"
                        remoteConfig.liveChatLocked -> "للقراءة فقط"
                        else -> "مفعّلة ومفتوحة"
                    },
                    remoteConfig.liveChatEnabled && !remoteConfig.liveChatLocked
                )
                StatusSummaryRow(
                    "المراسلة الخاصة",
                    if (remoteConfig.allowPrivateMessaging) "مفعّلة للجميع" else "موقفة مؤقتاً",
                    remoteConfig.allowPrivateMessaging
                )
                StatusSummaryRow(
                    "اللافتة الترحيبية بالرئيسية",
                    if (remoteConfig.announcementEnabled && remoteConfig.announcementText.isNotBlank()) "ظاهرة للجميع" else "غير مفعّلة",
                    remoteConfig.announcementEnabled && remoteConfig.announcementText.isNotBlank()
                )
                StatusSummaryRow(
                    "العروض المثبّتة بالأعلى",
                    "${remoteConfig.pinnedListingIds.size} عروض",
                    remoteConfig.pinnedListingIds.isNotEmpty()
                )
            }
        }

        // Silent-mode guarantee hint for Admin
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = PastelVerifyBg.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, PastelVerifyBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Block,
                    contentDescription = null,
                    tint = PastelVerifyText,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "وضع التحكم الصامت مفعّل: أي تعديل تجريه هنا أو من داخل الشاشات يظهر للمستخدمين فوراً بشكل طبيعي تماماً دون أي إشارة للإدارة.",
                    fontSize = 11.5.sp,
                    color = PastelVerifyText,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun ExecutiveKpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentBg: Color,
    accentBorder: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = BorderStroke(1.2.dp, CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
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
                Text(
                    text = title,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(accentBg)
                        .border(1.dp, accentBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = value,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextPrimary
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    bg: Color,
    border: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CardSurface,
        border = BorderStroke(1.2.dp, border),
        shadowElevation = 1.dp,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = tint,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 10.5.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StatusSummaryRow(
    label: String,
    value: String,
    positive: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 12.5.sp, color = TextSecondary)
        Surface(
            shape = RoundedCornerShape(50),
            color = if (positive) PastelVerifyBg else InputBackground,
            border = BorderStroke(1.dp, if (positive) PastelVerifyBorder else CardBorder)
        ) {
            Text(
                text = value,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (positive) PastelVerifyText else TextSecondary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }
    }
}
