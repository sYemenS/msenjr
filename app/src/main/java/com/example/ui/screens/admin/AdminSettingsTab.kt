package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AppSettingsAlt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppRemoteConfig
import com.example.data.model.LauncherAliasOption
import com.example.ui.components.modernInputColors
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.DividerLight
import com.example.ui.theme.InputBackground
import com.example.ui.theme.ModernPurple
import com.example.ui.theme.ModernPurpleDark
import com.example.ui.theme.PastelDeleteBg
import com.example.ui.theme.PastelDeleteBorder
import com.example.ui.theme.PastelDeleteText
import com.example.ui.theme.PastelPrimaryBg
import com.example.ui.theme.PastelPrimaryBorder
import com.example.ui.theme.PastelPrimaryText
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AppViewModel

@Composable
fun AdminSettingsTab(
    viewModel: AppViewModel,
    remoteConfig: AppRemoteConfig,
    activeLauncherAlias: LauncherAliasOption,
    onRequestWipeAllData: () -> Unit
) {
    var appNameInput by remember { mutableStateOf(remoteConfig.appName) }
    var appTaglineInput by remember { mutableStateOf(remoteConfig.appTagline) }
    var announcementTextInput by remember { mutableStateOf(remoteConfig.announcementText) }
    var maintenanceMsgInput by remember { mutableStateOf(remoteConfig.maintenanceMessage) }
    var guidelinesInput by remember { mutableStateOf(remoteConfig.customGuidelinesText) }
    var supportWaInput by remember { mutableStateOf(remoteConfig.supportWhatsapp) }
    var selectedAlias by remember { mutableStateOf(activeLauncherAlias) }

    LaunchedEffect(remoteConfig) {
        appNameInput = remoteConfig.appName
        appTaglineInput = remoteConfig.appTagline
        announcementTextInput = remoteConfig.announcementText
        maintenanceMsgInput = remoteConfig.maintenanceMessage
        guidelinesInput = remoteConfig.customGuidelinesText
        supportWaInput = remoteConfig.supportWhatsapp
    }
    LaunchedEffect(activeLauncherAlias) {
        selectedAlias = activeLauncherAlias
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Branding & Identity
        SettingsSectionCard(
            title = "هوية التطبيق والواجهة الرئيسية",
            subtitle = "أي تعديل ينعكس فوراً على جميع الأجهزة بشكل طبيعي",
            icon = Icons.Rounded.AppSettingsAlt,
            testTag = "admin_branding_card"
        ) {
            OutlinedTextField(
                value = appNameInput,
                onValueChange = { appNameInput = it },
                label = { Text("اسم التطبيق الظاهر للجميع") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = modernInputColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_app_name_input")
            )

            OutlinedTextField(
                value = appTaglineInput,
                onValueChange = { appTaglineInput = it },
                label = { Text("الوصف / الشعار الفرعي أعلى الرئيسية") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = modernInputColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    viewModel.adminUpdateRemoteConfig("تم تحديث اسم التطبيق والوصف لدى جميع المستخدمين") { cfg ->
                        cfg.copy(
                            appName = appNameInput.trim().ifBlank { cfg.appName },
                            appTagline = appTaglineInput.trim().ifBlank { cfg.appTagline }
                        )
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ModernPurple),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("admin_save_app_name_btn")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("حفظ وتطبيق الهوية الآن", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }

        // 2. Organic Home Announcement Banner
        SettingsSectionCard(
            title = "اللافتة الترحيبية بالصفحة الرئيسية",
            subtitle = "تظهر كرسالة ترحيب أو تنبيه طبيعي دون أي ذكر للإدارة",
            icon = Icons.Rounded.Campaign
        ) {
            ToggleControlRow(
                title = "إظهار اللافتة في الصفحة الرئيسية",
                subtitle = "تظهر أعلى قائمة عروض الزواج فور التفعيل",
                checked = remoteConfig.announcementEnabled,
                onCheckedChange = { enabled ->
                    viewModel.adminUpdateRemoteConfig(
                        if (enabled) "تم تفعيل اللافتة بالصفحة الرئيسية" else "تم إخفاء اللافتة"
                    ) { it.copy(announcementEnabled = enabled, announcementText = announcementTextInput.trim()) }
                }
            )

            OutlinedTextField(
                value = announcementTextInput,
                onValueChange = { announcementTextInput = it },
                label = { Text("نص اللافتة أو التنبيه") },
                placeholder = { Text("مثال: مرحباً بكم، تم إضافة عروض جديدة وموثّقة هذا الأسبوع...") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                colors = modernInputColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    viewModel.adminUpdateRemoteConfig("تم تحديث نص اللافتة فوراً") { cfg ->
                        cfg.copy(
                            announcementText = announcementTextInput.trim(),
                            announcementEnabled = announcementTextInput.isNotBlank()
                        )
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PastelPrimaryBg,
                    contentColor = PastelPrimaryText
                ),
                border = BorderStroke(1.2.dp, PastelPrimaryBorder),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                modifier = Modifier.fillMaxWidth().height(44.dp)
            ) {
                Text("حفظ ونشر اللافتة", fontWeight = FontWeight.Bold)
            }
        }

        // 3. Real-Time Feature Switches
        SettingsSectionCard(
            title = "مفاتيح التحكم الفوري بالميزات",
            subtitle = "تشغيل أو إيقاف أي قسم في التطبيق عن بُعد بضغطة زر",
            icon = Icons.Rounded.Tune
        ) {
            ToggleControlRow(
                title = "تفعيل الدردشة المباشرة",
                subtitle = "عند الإيقاف تختفي إمكانية المشاركة مؤقتاً للزوار",
                checked = remoteConfig.liveChatEnabled,
                onCheckedChange = { v ->
                    viewModel.adminUpdateRemoteConfig(
                        if (v) "تم تفعيل الدردشة المباشرة" else "تم إيقاف الدردشة المباشرة مؤقتاً"
                    ) { it.copy(liveChatEnabled = v) }
                }
            )
            HorizontalDivider(color = DividerLight)
            ToggleControlRow(
                title = "قفل الكتابة بالدردشة (وضع القراءة فقط)",
                subtitle = "يقرأ المستخدمون الرسائل دون إرسال رسائل جديدة",
                checked = remoteConfig.liveChatLocked,
                onCheckedChange = { v ->
                    viewModel.adminUpdateRemoteConfig(
                        if (v) "تم قفل الكتابة في الدردشة" else "تم فتح الكتابة في الدردشة"
                    ) { it.copy(liveChatLocked = v) }
                }
            )
            HorizontalDivider(color = DividerLight)
            ToggleControlRow(
                title = "تفعيل المراسلة الخاصة",
                subtitle = "التحكم في إرسال الرسائل والصور بين الأعضاء والخطابات",
                checked = remoteConfig.allowPrivateMessaging,
                onCheckedChange = { v ->
                    viewModel.adminUpdateRemoteConfig(
                        if (v) "تم تفعيل المراسلة الخاصة" else "تم إيقاف المراسلة الخاصة مؤقتاً"
                    ) { it.copy(allowPrivateMessaging = v) }
                }
            )
            HorizontalDivider(color = DividerLight)
            ToggleControlRow(
                title = "السماح بالدخول السريع باسم مستعار",
                subtitle = "عند الإيقاف يُطلب تسجيل الدخول بالحساب فقط",
                checked = remoteConfig.allowQuickLogin,
                onCheckedChange = { v ->
                    viewModel.adminUpdateRemoteConfig(
                        if (v) "تم تفعيل الدخول السريع" else "تم قصر الدخول على الحسابات المسجلة"
                    ) { it.copy(allowQuickLogin = v) }
                }
            )
            HorizontalDivider(color = DividerLight)
            ToggleControlRow(
                title = "وضع الصيانة المؤقت للتطبيق",
                subtitle = "يظهر للمستخدمين شاشة تحديث لطيفة بينما يبقى تحكمك مفتوحاً",
                checked = remoteConfig.maintenanceMode,
                onCheckedChange = { v ->
                    viewModel.adminUpdateRemoteConfig(
                        if (v) "تم تفعيل وضع الصيانة للزوار" else "تم إنهاء وضع الصيانة وعودة التطبيق للعمل"
                    ) { it.copy(maintenanceMode = v, maintenanceMessage = maintenanceMsgInput.trim()) }
                }
            )

            if (remoteConfig.maintenanceMode) {
                OutlinedTextField(
                    value = maintenanceMsgInput,
                    onValueChange = { maintenanceMsgInput = it },
                    label = { Text("رسالة الصيانة التي يراها المستخدمون") },
                    minLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    colors = modernInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        viewModel.adminUpdateRemoteConfig("تم تحديث رسالة الصيانة") {
                            it.copy(maintenanceMessage = maintenanceMsgInput.trim())
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ModernPurple),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("حفظ رسالة الصيانة", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        // 4. Guidelines & Official Support WhatsApp
        SettingsSectionCard(
            title = "الضوابط الشرعية ودعم الواتساب",
            subtitle = "تخصيص نص الضوابط الذي يظهر للمستخدمين ورقم الدعم",
            icon = Icons.Rounded.MenuBook
        ) {
            OutlinedTextField(
                value = guidelinesInput,
                onValueChange = { guidelinesInput = it },
                label = { Text("نص إضافي أو مخصص لميثاق الشرف والضوابط") },
                placeholder = { Text("اتركه فارغاً لاستخدام الميثاق الافتراضي...") },
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(12.dp),
                colors = modernInputColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = supportWaInput,
                onValueChange = { supportWaInput = it },
                label = { Text("رقم واتساب الدعم الفني (اختياري)") },
                placeholder = { Text("مثال: 9665XXXXXXXX") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = modernInputColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    viewModel.adminUpdateRemoteConfig("تم حفظ الضوابط وبيانات الدعم بنجاح") {
                        it.copy(
                            customGuidelinesText = guidelinesInput.trim(),
                            supportWhatsapp = supportWaInput.trim()
                        )
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PastelPrimaryBg,
                    contentColor = PastelPrimaryText
                ),
                border = BorderStroke(1.2.dp, PastelPrimaryBorder),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                modifier = Modifier.fillMaxWidth().height(44.dp)
            ) {
                Text("حفظ الضوابط والدعم", fontWeight = FontWeight.Bold)
            }
        }

        // 5. Launcher Icon Name Alias
        SettingsSectionCard(
            title = "اسم أيقونة التطبيق على شاشة الهاتف",
            subtitle = "تغيير الاسم الظاهر أسفل الأيقونة",
            icon = Icons.Rounded.PhoneAndroid
        ) {
            LauncherAliasOption.entries.forEach { option ->
                val isSelected = selectedAlias == option
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) PastelPrimaryBg else InputBackground,
                    border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) ModernPurple else CardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedAlias = option }
                        .testTag("admin_alias_option_${option.key}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = option.labelArabic,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) PastelPrimaryText else TextPrimary
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = ModernPurple,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            Button(
                onClick = { viewModel.adminUpdateLauncherAlias(selectedAlias) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ModernPurple),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("admin_apply_alias_btn")
            ) {
                Text("تطبيق اسم الأيقونة المختار", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }

        // 6. Danger Zone
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = PastelDeleteBg.copy(alpha = 0.45f)),
            border = BorderStroke(1.2.dp, PastelDeleteBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = PastelDeleteText)
                    Text(
                        text = "منطقة التصفير وإعادة الضبط",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = PastelDeleteText
                    )
                }
                Text(
                    text = "يحذف كافة الخطابات والعروض التجريبية والسابقة نهائياً من الجهاز والسحابة للبدء ببيانات نظيفة.",
                    fontSize = 12.sp,
                    color = TextSecondary,
                    lineHeight = 18.sp
                )
                Button(
                    onClick = onRequestWipeAllData,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PastelDeleteText),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Text("تصفير كافة البيانات نهائياً", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    testTag: String? = null,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = BorderStroke(1.2.dp, CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .let { if (testTag != null) it.testTag(testTag) else it }
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = PastelPrimaryBg,
                    border = BorderStroke(1.dp, PastelPrimaryBorder)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = ModernPurple,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text(subtitle, fontSize = 11.5.sp, color = TextSecondary)
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            content()
        }
    }
}

@Composable
private fun ToggleControlRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text(subtitle, fontSize = 11.5.sp, color = TextSecondary, lineHeight = 16.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = ModernPurple,
                checkedThumbColor = Color.White
            )
        )
    }
}
