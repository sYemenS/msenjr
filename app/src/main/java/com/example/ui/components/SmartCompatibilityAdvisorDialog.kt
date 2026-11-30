package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ArabCountriesData
import com.example.data.model.ListingWithMatchmaker
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardSurface
import com.example.ui.theme.InputBorder
import com.example.ui.theme.ModernPurple
import com.example.ui.theme.PastelPrimaryBg
import com.example.ui.theme.PastelPrimaryText
import com.example.ui.theme.PastelSecondaryBg
import com.example.ui.theme.PastelSecondaryText
import com.example.ui.theme.PastelVerifyBg
import com.example.ui.theme.PastelVerifyText
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AppViewModel
import com.example.ui.viewmodel.CompatibilityResult

@Composable
fun SmartCompatibilityAdvisorDialog(
    viewModel: AppViewModel,
    onDismiss: () -> Unit,
    onViewListingDetail: (ListingWithMatchmaker) -> Unit,
    onViewMatchmakerProfile: (Long) -> Unit
) {
    val context = LocalContext.current

    // Steps: 1 = My Profile, 2 = Desired Criteria, 3 = Calculated Results
    var step by remember { mutableIntStateOf(1) }

    // User Profile
    var seekingGender by remember { mutableStateOf("عروس") } // "عروس" or "عريس"
    var myAge by remember { mutableIntStateOf(28) }
    var myCountry by remember { mutableStateOf("المملكة العربية السعودية") }
    var myCity by remember { mutableStateOf("الرياض") }

    // Desired Criteria
    var targetAgeMin by remember { mutableFloatStateOf(20f) }
    var targetAgeMax by remember { mutableFloatStateOf(28f) }
    var targetCountry by remember { mutableStateOf("المملكة العربية السعودية") }
    var targetCity by remember { mutableStateOf("الرياض") }
    var targetMaritalStatus by remember { mutableStateOf("الكل") }
    var targetTribe by remember { mutableStateOf("الكل") }

    var results by remember { mutableStateOf<List<CompatibilityResult>>(emptyList()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 18.dp),
            shape = RoundedCornerShape(20.dp),
            color = AppBackground
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Clean White Header
                Surface(
                    color = CardSurface,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(PastelPrimaryBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Psychology,
                                    contentDescription = null,
                                    tint = ModernPurple,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "مستشار التوافق والبحث الذكي",
                                    color = TextPrimary,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "خوارزمية قياس التكافؤ الشرعي والاجتماعي",
                                    color = TextMuted,
                                    fontSize = 11.5.sp
                                )
                            }
                        }

                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "إغلاق",
                                tint = TextSecondary
                            )
                        }
                    }
                }

                // Step Progress Bar
                LinearProgressIndicator(
                    progress = { step / 3f },
                    modifier = Modifier.fillMaxWidth(),
                    color = ModernPurple,
                    trackColor = PastelPrimaryBg
                )

                // Step Content
                when (step) {
                    1 -> {
                        // Step 1: My Profile
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "الخطوة ١ من ٣: بياناتك الأساسية",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "حدد صفتك لتوجيه خوارزمية التوافق بدقة نحو الطلبات المناسبة لك",
                                fontSize = 12.sp,
                                color = TextMuted
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Text("ما الذي تبحث عنه؟", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val isBrideSelected = seekingGender == "عروس"
                                Card(
                                    onClick = {
                                        seekingGender = "عروس"
                                        targetAgeMin = 19f
                                        targetAgeMax = 27f
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isBrideSelected) PastelPrimaryBg else CardSurface
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isBrideSelected) ModernPurple else InputBorder
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(text = "👰", fontSize = 26.sp)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "أبحث عن عروس",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isBrideSelected) PastelPrimaryText else TextPrimary
                                        )
                                        Text(
                                            text = "شاب أو ولي أمر",
                                            fontSize = 11.sp,
                                            color = if (isBrideSelected) ModernPurple else TextMuted
                                        )
                                    }
                                }

                                val isGroomSelected = seekingGender == "عريس"
                                Card(
                                    onClick = {
                                        seekingGender = "عريس"
                                        targetAgeMin = 26f
                                        targetAgeMax = 35f
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isGroomSelected) PastelPrimaryBg else CardSurface
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isGroomSelected) ModernPurple else InputBorder
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(text = "🤵", fontSize = 26.sp)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "أبحث عن عريس",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isGroomSelected) PastelPrimaryText else TextPrimary
                                        )
                                        Text(
                                            text = "فتاة أو ولية أمر",
                                            fontSize = 11.sp,
                                            color = if (isGroomSelected) ModernPurple else TextMuted
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            Text("عمرك الحالي: ($myAge سنة)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                (20..55).filter { it % 2 == 0 || it == myAge }.forEach { age ->
                                    ModernFilterPill(
                                        text = "$age سنة",
                                        selected = myAge == age,
                                        onClick = { myAge = age }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Text("بلد إقامتك الحالي:", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ArabCountriesData.countries.forEach { item ->
                                    val isSelected = myCountry == item.countryName
                                    ModernFilterPill(
                                        text = "${item.flag} ${item.displayName}",
                                        selected = isSelected,
                                        onClick = {
                                            myCountry = item.countryName
                                            myCity = ArabCountriesData.getCitiesForCountry(item.countryName).firstOrNull() ?: ""
                                            targetCountry = item.countryName
                                            targetCity = myCity
                                        }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Text("مدينتك:", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Spacer(modifier = Modifier.height(6.dp))
                            val cities = ArabCountriesData.getCitiesForCountry(myCountry)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                cities.forEach { c ->
                                    ModernSelectableCityChip(
                                        text = c,
                                        selected = myCity == c,
                                        onClick = {
                                            myCity = c
                                            targetCity = c
                                        }
                                    )
                                }
                            }
                        }

                        // Bottom Action
                        Surface(color = CardSurface, shadowElevation = 2.dp) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Button(
                                    onClick = { step = 2 },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PastelPrimaryBg,
                                        contentColor = PastelPrimaryText
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("المتابعة لتحديد الشريك المطلوب ⬅️", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    2 -> {
                        // Step 2: Desired Criteria
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "الخطوة ٢ من ٣: معايير الشريك المطلوب",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "حدد تفضيلاتك وسنقوم بحساب نسبة التوافق لكل عروض الخطابات المعتمدة",
                                fontSize = 12.sp,
                                color = TextMuted
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            // Age Range
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = CardSurface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("الفئة العمرية المفضلة:", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                        Text(
                                            text = "من ${targetAgeMin.toInt()} إلى ${targetAgeMax.toInt()} سنة",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ModernPurple
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    RangeSlider(
                                        value = targetAgeMin..targetAgeMax,
                                        onValueChange = { range ->
                                            targetAgeMin = range.start
                                            targetAgeMax = range.endInclusive
                                        },
                                        valueRange = 18f..65f,
                                        steps = 46,
                                        colors = SliderDefaults.colors(
                                            thumbColor = ModernPurple,
                                            activeTrackColor = ModernPurple,
                                            inactiveTrackColor = PastelPrimaryBg
                                        )
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Target Country
                            Text("البلد المفضل للشريك:", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ModernFilterPill(
                                    text = "أي بلد عربي 🌍",
                                    selected = targetCountry == "الكل",
                                    onClick = { targetCountry = "الكل" }
                                )
                                ArabCountriesData.countries.forEach { item ->
                                    val isSelected = targetCountry == item.countryName
                                    ModernFilterPill(
                                        text = "${item.flag} ${item.displayName}",
                                        selected = isSelected,
                                        onClick = {
                                            targetCountry = item.countryName
                                            targetCity = "الكل"
                                        }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Target Marital Status
                            Text("الحالة الاجتماعية المطلوبة:", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("الكل", "بكر (أعزب)", "مطلق", "أرمل").forEach { status ->
                                    val normalized = if (status.startsWith("بكر")) "أعزب" else status
                                    ModernFilterPill(
                                        text = status,
                                        selected = targetMaritalStatus == normalized,
                                        onClick = { targetMaritalStatus = normalized }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Lineage / Tribe
                            Text("النسب والقبيلة:", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("الكل", "قبلي", "خضيري", "لا مانع").forEach { tr ->
                                    ModernSelectableCityChip(
                                        text = tr,
                                        selected = targetTribe == tr,
                                        onClick = { targetTribe = tr }
                                    )
                                }
                            }
                        }

                        // Bottom Action
                        Surface(color = CardSurface, shadowElevation = 2.dp) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { step = 1 },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PastelSecondaryBg,
                                        contentColor = PastelSecondaryText
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("رجوع", fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = {
                                        results = viewModel.calculateCompatibilityList(
                                            seekingGender = seekingGender,
                                            myAge = myAge,
                                            myCountry = myCountry,
                                            myCity = myCity,
                                            targetMinAge = targetAgeMin.toInt(),
                                            targetMaxAge = targetAgeMax.toInt(),
                                            targetCountry = targetCountry,
                                            targetCity = targetCity,
                                            targetMaritalStatus = targetMaritalStatus,
                                            targetTribe = targetTribe
                                        )
                                        step = 3
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PastelPrimaryBg,
                                        contentColor = PastelPrimaryText
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("حساب نسبة التوافق الآن", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    3 -> {
                        // Step 3: Results
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "نتائج التوافق الشرعي والاجتماعي (${results.size})",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "مرتبة حسب النسبة المئوية للتطابق مع معاييرك",
                                        fontSize = 11.5.sp,
                                        color = TextMuted
                                    )
                                }

                                Button(
                                    onClick = { step = 2 },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PastelSecondaryBg,
                                        contentColor = PastelSecondaryText
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("تعديل", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            if (results.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("🔍", fontSize = 42.sp)
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            text = "لم نجد عروضاً تتطابق مع هذه المعايير حالياً",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = TextPrimary,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "يمكنك توسيع نطاق العمر أو اختيار 'أي بلد عربي' للحصول على نتائج أكثر، أو التواصل مباشرة مع إحدى الخطابات المعتمدات لتتولى البحث عن طلبك.",
                                            fontSize = 12.sp,
                                            color = TextSecondary,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(14.dp))
                                        Button(
                                            onClick = { step = 2 },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = PastelPrimaryBg,
                                                contentColor = PastelPrimaryText
                                            ),
                                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text("توسيع خيارات البحث", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            } else {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(results) { compItem ->
                                        CompatibilityResultCard(
                                            compResult = compItem,
                                            onViewDetail = { onViewListingDetail(compItem.listingWithMatchmaker) },
                                            onContactMatchmaker = {
                                                val mm = compItem.listingWithMatchmaker.matchmaker
                                                val currentAppName = com.example.data.remote.FirestoreSyncManager.appName.value
                                                val msg = "السلام عليكم ورحمة الله، أنا مهتم بعرض الزواج رقم #${compItem.listingWithMatchmaker.listing.id} في تطبيق $currentAppName، وظهرت نسبة التوافق معه في مستشار التوافق ${compItem.scorePercentage}%. أرجو التكرم بالإفادة حول إمكانية التكافؤ."
                                                if (mm != null && mm.whatsapp.isNotBlank()) {
                                                    openWhatsApp(context, mm.whatsapp, msg)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Bottom
                        Surface(color = CardSurface, shadowElevation = 2.dp) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButtonWithIcon(
                                    text = "إعادة ضبط المعايير",
                                    icon = Icons.Default.RestartAlt,
                                    onClick = { step = 1 }
                                )

                                Button(
                                    onClick = onDismiss,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PastelPrimaryBg,
                                        contentColor = PastelPrimaryText
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("إغلاق والعودة للتصفح", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CompatibilityResultCard(
    compResult: CompatibilityResult,
    onViewDetail: () -> Unit,
    onContactMatchmaker: () -> Unit
) {
    val item = compResult.listingWithMatchmaker
    val l = item.listing
    val mm = item.matchmaker

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Top Row: Percentage Badge + Matchmaker Name
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Compatibility Badge
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = if (compResult.scorePercentage >= 85) PastelVerifyBg else PastelPrimaryBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = if (compResult.scorePercentage >= 85) PastelVerifyText else PastelPrimaryText,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${compResult.scorePercentage}% نسبة التوافق",
                            color = if (compResult.scorePercentage >= 85) PastelVerifyText else PastelPrimaryText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Text(
                    text = "بإشراف: ${mm?.fullName ?: "خطابة معتمدة"}",
                    fontSize = 11.5.sp,
                    color = TextSecondary,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Main Listing Title
            Text(
                text = "${l.badgeDisplayText} (${l.age} سنة) • ${l.maritalStatus} • ${l.city}، ${l.country}",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "التعليم: ${l.education} | المهنة: ${l.job} | النسب: ${l.tribeFamily}",
                fontSize = 12.sp,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Reasons Tags
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                compResult.matchReasons.forEach { reason ->
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = PastelVerifyBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = PastelVerifyText,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = reason, fontSize = 10.5.sp, color = PastelVerifyText, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onViewDetail,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PastelSecondaryBg,
                        contentColor = PastelSecondaryText
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(imageVector = Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("عرض التفاصيل", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onContactMatchmaker,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PastelPrimaryBg,
                        contentColor = PastelPrimaryText
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                    modifier = Modifier.weight(1.3f)
                ) {
                    Text("تواصل مع الخطابة 💬", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun TextButtonWithIcon(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = text, fontSize = 12.sp, color = TextMuted)
    }
}
