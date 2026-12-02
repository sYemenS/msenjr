package com.example.ui.screens.admin

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ArabCountriesData
import com.example.data.model.MatchmakerEntity
import com.example.ui.components.MatchmakerAvatar
import com.example.ui.components.ModernSelectableCityChip
import com.example.ui.components.encodeImageUriToBase64
import com.example.ui.components.modernInputColors
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.InputBackground
import com.example.ui.theme.ModernPurple
import com.example.ui.theme.ModernPurpleDark
import com.example.ui.theme.PastelPrimaryBg
import com.example.ui.theme.PastelPrimaryBorder
import com.example.ui.theme.PastelPrimaryText
import com.example.ui.theme.PastelVerifyBg
import com.example.ui.theme.PastelVerifyBorder
import com.example.ui.theme.PastelVerifyText
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AppViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AdminCreateMatchmakerDialog(
    viewModel: AppViewModel,
    onDismiss: () -> Unit,
    onCreated: (name: String, username: String, password: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var fullName by remember { mutableStateOf("") }
    var country by remember { mutableStateOf(ArabCountriesData.countries.first().countryName) }
    var city by remember { mutableStateOf(ArabCountriesData.getCitiesForCountry(country).firstOrNull() ?: "الرياض") }
    var phone by remember { mutableStateOf("") }
    var whatsapp by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var fee by remember { mutableStateOf("سعي ميسر عند التوفيق") }
    var ratingText by remember { mutableStateOf("4.9") }
    var matchesText by remember { mutableStateOf("18") }
    var avatarUrl by remember { mutableStateOf("") }

    val initialCreds = remember { viewModel.repository.generateSecureCredentials("khataba") }
    var username by remember { mutableStateOf(initialCreds.first) }
    var password by remember { mutableStateOf(initialCreds.second) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = withContext(Dispatchers.IO) { encodeImageUriToBase64(context, uri) }
                if (!encoded.isNullOrBlank()) avatarUrl = encoded
            }
        }
    }

    val cities = remember(country) { ArabCountriesData.getCitiesForCountry(country) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = "إضافة خطّابة معتمدة جديدة",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MatchmakerAvatar(
                        fullName = fullName.ifBlank { "خطابة" },
                        avatarUrl = avatarUrl,
                        size = 56.dp,
                        fontSize = 18.sp
                    )
                    Button(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PastelPrimaryBg,
                            contentColor = PastelPrimaryText
                        ),
                        border = BorderStroke(1.dp, PastelPrimaryBorder),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                    ) {
                        Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("اختيار صورة شخصية", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; errorMsg = null },
                    label = { Text("الاسم الكامل للخطّابة") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = modernInputColors(),
                    modifier = Modifier.fillMaxWidth().testTag("admin_new_mm_name")
                )

                Text("الدولة:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ArabCountriesData.countries.forEach { c ->
                        ModernSelectableCityChip(
                            text = "${c.flag} ${c.displayName}",
                            selected = country == c.countryName || country == c.displayName,
                            onClick = {
                                country = c.countryName
                                val list = ArabCountriesData.getCitiesForCountry(c.countryName)
                                if (list.isNotEmpty()) city = list.first()
                            }
                        )
                    }
                }

                if (cities.isNotEmpty()) {
                    Text("المدينة:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        cities.forEach { cName ->
                            ModernSelectableCityChip(
                                text = cName,
                                selected = city == cName,
                                onClick = { city = cName }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("رقم الجوال") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(12.dp),
                        colors = modernInputColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = whatsapp,
                        onValueChange = { whatsapp = it },
                        label = { Text("واتساب") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(12.dp),
                        colors = modernInputColors(),
                        modifier = Modifier.weight(1f).testTag("admin_new_mm_wa")
                    )
                }

                OutlinedTextField(
                    value = fee,
                    onValueChange = { fee = it },
                    label = { Text("رسوم السعي / الاستشارة") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = modernInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ratingText,
                        onValueChange = { ratingText = it },
                        label = { Text("التقييم (1-5)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        colors = modernInputColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = matchesText,
                        onValueChange = { matchesText = it.filter { c -> c.isDigit() } },
                        label = { Text("حالات التوفيق") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        colors = modernInputColors(),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("نبذة تعريفية عن الخطّابة") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    colors = modernInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = InputBackground,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("بيانات الدخول للخطّابة", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            TextButton(
                                onClick = {
                                    val gen = viewModel.repository.generateSecureCredentials("khataba")
                                    username = gen.first
                                    password = gen.second
                                }
                            ) {
                                Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("توليد تلقائي", fontSize = 11.5.sp)
                            }
                        }

                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text("اسم المستخدم") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = modernInputColors(),
                            modifier = Modifier.fillMaxWidth().testTag("admin_new_mm_uname")
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("كلمة المرور") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = modernInputColors(),
                            modifier = Modifier.fillMaxWidth().testTag("admin_new_mm_pass")
                        )
                    }
                }

                if (errorMsg != null) {
                    Text(errorMsg!!, color = Color(0xFFB91C1C), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (fullName.isBlank() || username.isBlank() || password.isBlank()) {
                        errorMsg = "يرجى إدخال الاسم واسم المستخدم وكلمة المرور"
                        return@Button
                    }
                    viewModel.adminCreateMatchmaker(
                        username = username.trim(),
                        pass = password.trim(),
                        fullName = fullName.trim(),
                        country = country,
                        city = city,
                        phone = phone.trim(),
                        whatsapp = whatsapp.trim().ifBlank { phone.trim() },
                        bio = bio.trim().ifBlank { "خطّابة معتمدة للتوفيق الشرعي والزواج الجاد." },
                        fee = fee.trim(),
                        rating = ratingText.toDoubleOrNull()?.coerceIn(1.0, 5.0) ?: 4.9,
                        totalSuccessMatches = matchesText.toIntOrNull()?.coerceAtLeast(0) ?: 15,
                        avatarUrl = avatarUrl,
                        onSuccess = {
                            onCreated(fullName.trim(), username.trim(), password.trim())
                        }
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ModernPurple),
                modifier = Modifier.testTag("admin_confirm_create_mm")
            ) {
                Text("إنشاء واعتماد الحساب", fontWeight = FontWeight.Bold, color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = TextSecondary)
            }
        }
    )
}

@Composable
fun AdminEditMatchmakerDialog(
    matchmaker: MatchmakerEntity,
    viewModel: AppViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var fullName by remember { mutableStateOf(matchmaker.fullName) }
    var country by remember { mutableStateOf(matchmaker.country) }
    var city by remember { mutableStateOf(matchmaker.city) }
    var phone by remember { mutableStateOf(matchmaker.phone) }
    var whatsapp by remember { mutableStateOf(matchmaker.whatsapp) }
    var bio by remember { mutableStateOf(matchmaker.bio) }
    var fee by remember { mutableStateOf(matchmaker.consultationFee) }
    var ratingText by remember { mutableStateOf(matchmaker.rating.toString()) }
    var matchesText by remember { mutableStateOf(matchmaker.totalSuccessMatches.toString()) }
    var username by remember { mutableStateOf(matchmaker.username) }
    var password by remember { mutableStateOf(matchmaker.password) }
    var avatarUrl by remember { mutableStateOf(matchmaker.avatarUrl) }
    var isVerified by remember { mutableStateOf(matchmaker.isVerified) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = withContext(Dispatchers.IO) { encodeImageUriToBase64(context, uri) }
                if (!encoded.isNullOrBlank()) avatarUrl = encoded
            }
        }
    }

    val cities = remember(country) { ArabCountriesData.getCitiesForCountry(country) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        shape = RoundedCornerShape(22.dp),
        title = {
            Column {
                Text("تعديل بيانات الخطّابة", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text("التعديل يُحفظ فورياً لدى جميع المستخدمين", fontSize = 11.5.sp, color = TextSecondary)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MatchmakerAvatar(
                        fullName = fullName,
                        avatarUrl = avatarUrl,
                        size = 56.dp,
                        fontSize = 18.sp
                    )
                    Button(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PastelPrimaryBg,
                            contentColor = PastelPrimaryText
                        ),
                        border = BorderStroke(1.dp, PastelPrimaryBorder),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                        modifier = Modifier.testTag("admin_edit_mm_pick_photo_btn")
                    ) {
                        Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تغيير الصورة", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("الاسم الكامل") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = modernInputColors(),
                    modifier = Modifier.fillMaxWidth().testTag("admin_edit_mm_name_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ratingText,
                        onValueChange = { ratingText = it },
                        label = { Text("التقييم") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        colors = modernInputColors(),
                        modifier = Modifier.weight(1f).testTag("admin_edit_mm_rating_input")
                    )
                    OutlinedTextField(
                        value = matchesText,
                        onValueChange = { matchesText = it.filter { c -> c.isDigit() } },
                        label = { Text("حالات التوفيق") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        colors = modernInputColors(),
                        modifier = Modifier.weight(1f).testTag("admin_edit_mm_matches_input")
                    )
                }

                Text("الدولة:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ArabCountriesData.countries.forEach { c ->
                        ModernSelectableCityChip(
                            text = "${c.flag} ${c.displayName}",
                            selected = country == c.countryName || country == c.displayName,
                            onClick = {
                                country = c.countryName
                                val list = ArabCountriesData.getCitiesForCountry(c.countryName)
                                if (list.isNotEmpty()) city = list.first()
                            }
                        )
                    }
                }

                if (cities.isNotEmpty()) {
                    Text("المدينة:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        cities.forEach { cName ->
                            ModernSelectableCityChip(
                                text = cName,
                                selected = city == cName,
                                onClick = { city = cName }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("الجوال") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = modernInputColors(),
                        modifier = Modifier.weight(1f).testTag("admin_edit_mm_phone_input")
                    )
                    OutlinedTextField(
                        value = whatsapp,
                        onValueChange = { whatsapp = it },
                        label = { Text("واتساب") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = modernInputColors(),
                        modifier = Modifier.weight(1f).testTag("admin_edit_mm_whatsapp_input")
                    )
                }

                OutlinedTextField(
                    value = fee,
                    onValueChange = { fee = it },
                    label = { Text("السعي / الرسوم") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = modernInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("النبذة التعريفية") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    colors = modernInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("اسم المستخدم") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = modernInputColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("كلمة المرور") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = modernInputColors(),
                        modifier = Modifier.weight(1f)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = InputBackground,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("شارة التوثيق الرسمية (معتمدة)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Switch(
                            checked = isVerified,
                            onCheckedChange = { isVerified = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = ModernPurple)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val updated = matchmaker.copy(
                        fullName = fullName.trim().ifBlank { matchmaker.fullName },
                        country = country.trim(),
                        city = city.trim(),
                        phone = phone.trim(),
                        whatsapp = whatsapp.trim(),
                        bio = bio.trim(),
                        consultationFee = fee.trim(),
                        rating = ratingText.toDoubleOrNull()?.coerceIn(1.0, 5.0) ?: matchmaker.rating,
                        totalSuccessMatches = matchesText.toIntOrNull()?.coerceAtLeast(0) ?: matchmaker.totalSuccessMatches,
                        username = username.trim().ifBlank { matchmaker.username },
                        password = password.trim().ifBlank { matchmaker.password },
                        avatarUrl = avatarUrl,
                        isVerified = isVerified
                    )
                    viewModel.adminUpdateMatchmaker(
                        updated = updated,
                        previousUsername = matchmaker.username,
                        onSuccess = onDismiss
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ModernPurple),
                modifier = Modifier.testTag("admin_confirm_edit_mm_btn")
            ) {
                Text("حفظ التعديلات", fontWeight = FontWeight.Bold, color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = TextSecondary)
            }
        }
    )
}

@Composable
fun AdminCredentialsSuccessDialog(
    matchmakerName: String,
    username: String,
    password: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val shareText = "بيانات الدخول لحساب الخطّابة ($matchmakerName):\nاسم المستخدم: $username\nكلمة المرور: $password"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = PastelVerifyText,
                modifier = Modifier.size(40.dp)
            )
        },
        title = {
            Text(
                text = "تم إنشاء حساب $matchmakerName بنجاح",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        },
        text = {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PastelVerifyBg.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, PastelVerifyBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("اسم المستخدم: $username", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text("كلمة المرور: $password", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("matchmaker_creds", shareText))
                    Toast.makeText(context, "تم نسخ بيانات الدخول بنجاح", Toast.LENGTH_SHORT).show()
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ModernPurple)
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("نسخ البيانات", fontWeight = FontWeight.Bold, color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("تم", color = TextSecondary, fontWeight = FontWeight.Bold)
            }
        }
    )
}
