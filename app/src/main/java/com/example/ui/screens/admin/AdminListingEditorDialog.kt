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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ArabCountriesData
import com.example.data.model.MarriageListingEntity
import com.example.data.model.MatchmakerEntity
import com.example.ui.components.ModernSelectableCityChip
import com.example.ui.components.modernInputColors
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.InputBackground
import com.example.ui.theme.ModernPurple
import com.example.ui.theme.ModernPurpleDark
import com.example.ui.theme.PastelPrimaryBg
import com.example.ui.theme.PastelPrimaryBorder
import com.example.ui.theme.PastelPrimaryText
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Reusable Admin dialog for silently publishing a new marriage listing under any matchmaker
 * OR editing any existing listing's complete details.
 */
@Composable
fun AdminListingEditorDialog(
    initialListing: MarriageListingEntity?,
    matchmakers: List<MatchmakerEntity>,
    onDismiss: () -> Unit,
    onSave: (MarriageListingEntity) -> Unit
) {
    val isEditMode = initialListing != null
    var selectedMatchmakerId by remember {
        mutableLongStateOf(initialListing?.matchmakerId ?: matchmakers.firstOrNull()?.id ?: 0L)
    }
    var title by remember { mutableStateOf(initialListing?.title ?: "") }
    var gender by remember { mutableStateOf(initialListing?.gender ?: "عروسة") }
    var ageText by remember { mutableStateOf((initialListing?.age ?: 26).toString()) }
    var country by remember {
        mutableStateOf(
            initialListing?.country?.ifBlank { ArabCountriesData.countries.first().countryName }
                ?: ArabCountriesData.countries.first().countryName
        )
    }
    var city by remember {
        mutableStateOf(
            initialListing?.city?.ifBlank { ArabCountriesData.getCitiesForCountry(country).firstOrNull() ?: "الرياض" }
                ?: (ArabCountriesData.getCitiesForCountry(country).firstOrNull() ?: "الرياض")
        )
    }
    var nationality by remember { mutableStateOf(initialListing?.nationality ?: "سعودي / سعودية") }
    var maritalStatus by remember { mutableStateOf(initialListing?.maritalStatus ?: "أعزب / عزباء") }
    var education by remember { mutableStateOf(initialListing?.education ?: "بكالوريوس") }
    var job by remember { mutableStateOf(initialListing?.job ?: "موظف / موظفة") }
    var mahr by remember { mutableStateOf(initialListing?.mahrConditions ?: "مهر ميسر حسب العرف والشرع") }
    var specifications by remember { mutableStateOf(initialListing?.specificationsSought ?: "") }
    var notes by remember { mutableStateOf(initialListing?.notes ?: "") }
    var isActive by remember { mutableStateOf(initialListing?.isActive ?: true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val availableCities = remember(country) { ArabCountriesData.getCitiesForCountry(country) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        shape = RoundedCornerShape(22.dp),
        title = {
            Column {
                Text(
                    text = if (isEditMode) "تعديل عرض الزواج" else "نشر عرض زواج جديد",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "التغييرات تُحفظ وتظهر بشكل طبيعي وفوري لجميع المستخدمين",
                    fontSize = 11.5.sp,
                    color = TextSecondary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (matchmakers.isNotEmpty()) {
                    Text("الخطّابة المسؤولة عن العرض:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        matchmakers.forEach { mm ->
                            val selected = mm.id == selectedMatchmakerId
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) ModernPurple else InputBackground,
                                border = BorderStroke(1.dp, if (selected) ModernPurpleDark else CardBorder),
                                modifier = Modifier.clickable { selectedMatchmakerId = mm.id }
                            ) {
                                Text(
                                    text = mm.fullName,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else TextPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                // Gender Type selector
                Text("نوع العرض:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("عروسة" to "عروسة (أنثى)", "عريس" to "عريس (ذكر)").forEach { (value, label) ->
                        val isSel = (value == "عروسة" && (gender.contains("عروس") || gender.contains("أنثى"))) ||
                            (value == "عريس" && (gender.contains("عريس") || gender.contains("ذكر")))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSel) PastelPrimaryBg else InputBackground,
                            border = BorderStroke(1.2.dp, if (isSel) ModernPurple else CardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { gender = value }
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSel) PastelPrimaryText else TextSecondary,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMessage = null },
                    label = { Text("عنوان العرض") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = modernInputColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_listing_title_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { ageText = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("العمر") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = modernInputColors(),
                        modifier = Modifier.weight(0.4f)
                    )
                    OutlinedTextField(
                        value = nationality,
                        onValueChange = { nationality = it },
                        label = { Text("الجنسية") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = modernInputColors(),
                        modifier = Modifier.weight(0.6f)
                    )
                }

                // Country chips
                Text("الدولة:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ArabCountriesData.countries.forEach { c ->
                        val sel = country == c.countryName || country == c.displayName
                        ModernSelectableCityChip(
                            text = "${c.flag} ${c.displayName}",
                            selected = sel,
                            onClick = {
                                country = c.countryName
                                val cities = ArabCountriesData.getCitiesForCountry(c.countryName)
                                if (cities.isNotEmpty()) city = cities.first()
                            }
                        )
                    }
                }

                // City chips
                if (availableCities.isNotEmpty()) {
                    Text("المدينة:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        availableCities.forEach { cName ->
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
                        value = maritalStatus,
                        onValueChange = { maritalStatus = it },
                        label = { Text("الحالة الاجتماعية") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = modernInputColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = education,
                        onValueChange = { education = it },
                        label = { Text("المؤهل") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = modernInputColors(),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = job,
                    onValueChange = { job = it },
                    label = { Text("الوظيفة / العمل") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = modernInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = mahr,
                    onValueChange = { mahr = it },
                    label = { Text("المهر والشروط") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = modernInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = specifications,
                    onValueChange = { specifications = it; errorMessage = null },
                    label = { Text("المواصفات المطلوبة والتفاصيل") },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(12.dp),
                    colors = modernInputColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_listing_specs_input")
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظات إضافية (اختياري)") },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    colors = modernInputColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = InputBackground,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("إظهار العرض للجميع", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Text("عند الإيقاف يُخفى العرض فوراً دون حذفه", fontSize = 11.sp, color = TextSecondary)
                        }
                        Switch(
                            checked = isActive,
                            onCheckedChange = { isActive = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = ModernPurple)
                        )
                    }
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        fontSize = 12.sp,
                        color = Color(0xFFB91C1C),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val cleanSpecs = specifications.trim()
                    val parsedAge = ageText.toIntOrNull() ?: 25
                    if (selectedMatchmakerId <= 0L) {
                        errorMessage = "يرجى إضافة خطابة أولاً لربط العرض بها"
                        return@Button
                    }
                    if (cleanTitle.isBlank()) {
                        errorMessage = "يرجى كتابة عنوان العرض"
                        return@Button
                    }
                    if (cleanSpecs.isBlank()) {
                        errorMessage = "يرجى كتابة المواصفات المطلوبة"
                        return@Button
                    }
                    val resultEntity = if (initialListing != null) {
                        initialListing.copy(
                            matchmakerId = selectedMatchmakerId,
                            title = cleanTitle,
                            gender = gender,
                            age = parsedAge.coerceIn(18, 80),
                            country = country,
                            city = city,
                            nationality = nationality.ifBlank { "عربي" },
                            maritalStatus = maritalStatus.ifBlank { "غير محدد" },
                            education = education.ifBlank { "جامعي" },
                            job = job.ifBlank { "موظف" },
                            mahrConditions = mahr.ifBlank { "مهر ميسر" },
                            specificationsSought = cleanSpecs,
                            notes = notes.trim(),
                            isActive = isActive
                        )
                    } else {
                        MarriageListingEntity(
                            matchmakerId = selectedMatchmakerId,
                            title = cleanTitle,
                            gender = gender,
                            age = parsedAge.coerceIn(18, 80),
                            country = country,
                            city = city,
                            nationality = nationality.ifBlank { "عربي" },
                            maritalStatus = maritalStatus.ifBlank { "غير محدد" },
                            education = education.ifBlank { "جامعي" },
                            job = job.ifBlank { "موظف" },
                            mahrConditions = mahr.ifBlank { "مهر ميسر" },
                            specificationsSought = cleanSpecs,
                            notes = notes.trim(),
                            isActive = isActive,
                            createdAt = System.currentTimeMillis()
                        )
                    }
                    onSave(resultEntity)
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ModernPurple),
                modifier = Modifier.testTag("admin_save_listing_btn")
            ) {
                Text(
                    text = if (isEditMode) "حفظ التعديلات" else "نشر العرض الآن",
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = TextSecondary)
            }
        }
    )
}
