package com.example.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ModernPurple
import com.example.ui.theme.PastelPrimaryBg
import com.example.ui.theme.PastelPrimaryText
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MarriageGuidanceDialog(
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    val tabs = listOf(
        "الرؤية الشرعية" to Icons.Default.Visibility,
        "فقه التكافؤ" to Icons.Default.Favorite,
        "الفحص الطبي" to Icons.Default.HealthAndSafety,
        "إرشادات مع الخطّابة" to Icons.Default.People
    )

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
                // Header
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
                                    imageVector = Icons.Default.MenuBook,
                                    contentDescription = null,
                                    tint = ModernPurple,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "دليل المقبلين على الزواج والاستشارات الشرعية",
                                    color = TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "إرشادات شرعية ونفسية لتأسيس بيت إسلامي مبارك",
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

                // Tab Row
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = CardSurface,
                    contentColor = ModernPurple,
                    edgePadding = 12.dp,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = ModernPurple,
                            height = 3.dp
                        )
                    },
                    divider = {}
                ) {
                    tabs.forEachIndexed { index, (title, icon) ->
                        val isSelected = selectedTab == index
                        Tab(
                            selected = isSelected,
                            onClick = { selectedTab = index },
                            text = {
                                Text(
                                    text = title,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) ModernPurple else TextMuted
                                )
                            },
                            icon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (isSelected) ModernPurple else TextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }

                // Tab Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (selectedTab) {
                        0 -> VisionEtiquetteSection()
                        1 -> CompatibilitySection()
                        2 -> MedicalScreeningSection()
                        3 -> DealingWithMatchmakerSection()
                    }
                }

                // Bottom Close Button
                Surface(
                    color = CardSurface,
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PastelPrimaryBg,
                                contentColor = PastelPrimaryText
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                            modifier = Modifier.fillMaxWidth(0.65f)
                        ) {
                            Text("جزاكم الله خيراً (إغلاق)", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VisionEtiquetteSection() {
    GuidanceCard(
        title = "ضوابط الشوفة والرؤية الشرعية",
        points = listOf(
            "حكمها وسنتها: سنة مؤكدة ثبتت عن النبي ﷺ حين قال لمن أراد الزواج: (انْظُرْ إِلَيْهَا فَإِنَّهُ أَحْرَى أَنْ يُؤْدَمَ بَيْنَكُمَا).",
            "حضور محرم شرعي: لا تجوز الخلوة المنفردة، بل تكون الرؤية في مجلس عائلي محترم وبحضور ولي الأمر أو من ينوب عنه.",
            "ما يحل النظر إليه: الوجه والكفان وما يظهر غالباً، من غير مبالغة ولا تصوير بالجوال حفاظاً على عورات البيوت.",
            "الوقار والحديث الهادف: استغلال اللقاء في الحديث عن المبادئ العامة، والالتزام الديني، وتطلعات الحياة الأسرية بكل احترام وصراحة.",
            "أدب الصرف عند عدم القبول: إن لم يحصل ارتياح نفسي، فلا عيب ولا لوم؛ ويُعتذر بأسلوب راقٍ دون تجريح أو ذكر عيوب خلقية أبداً، استر تُستر."
        )
    )

    GuidanceCard(
        title = "أهم أسئلة التعارف في مجلس الرؤية الشرعية",
        points = listOf(
            "المحافظة على الصلوات الخمس والقرآن والأخلاق في التعامل مع الوالدين والأرحام.",
            "طبيعة العمل وأوقات الدوام والمسؤوليات المهنية وتأثيرها على الوقت الأسري.",
            "تصور إدارة الشؤون المالية للأسرة، والسكن المستقل وموقعه.",
            "موقف الطرفين من إكمال الدراسة، أو عمل المرأة، وتنسيق المسؤوليات المنزلية.",
            "طريقة إدارة الخلافات والتحاور عند حدوث وجهات نظر متباينة."
        )
    )
}

@Composable
private fun CompatibilitySection() {
    GuidanceCard(
        title = "معايير التكافؤ واختيار شريك الحياة",
        points = listOf(
            "الأصل والأساس (الدين والخلق): قال النبي ﷺ: (تُنْكَحُ الْمَرْأَةُ لأَرْبَعٍ: لِمَالِهَا وَلِحَسَبِهَا وَجَمَالِهَا وَلِدِينِهَا، فَاظْفَرْ بِذَاتِ الدِّينِ تَرِبَتْ يَدَاكَ).",
            "التكافؤ الفكري والثقافي: تقارب المستوى التعليمي ونمط التفكير يسهم بشكل مباشر في استمرار التفاهم وتقليل فجوات الحوار.",
            "التوافق الاجتماعي والعائلي: مراعاة الأعراف الكريمة والتقاليد العائلية السائدة التي تعزز الانسجام بين المصاهرين.",
            "الاستخارة والاستشارة: صلاة الاستخارة الشرعية مع استشارة أهل الصدق والحكمة من المقربين والخطابات الموثوقات.",
            "الواقعية والاعتدال: تجنب البحث عن الشخصية المثالية الخالية من النواقص؛ فكل إنسان فيه ميزات ونواقص، والموفق من رضي بالأساسيات وشارك في البناء."
        )
    )
}

@Composable
private fun MedicalScreeningSection() {
    GuidanceCard(
        title = "الفحص الطبي ما قبل الزواج (الأمان الصحي للذرية)",
        points = listOf(
            "الإلزامية النظامية: الفحص الطبي شرط رسمي ملزم في أغلب الدول العربية لتوثيق عقود النكاح لدى المحاكم الشرعية.",
            "الوقاية من أمراض الدم الوراثية: يكشف الفحص أمراض الثلاسيميا والأنيميا المنجلية لضمان ولادة أطفال أصحاء بإذن الله.",
            "الحد من الأمراض المعدية: فحص التهاب الكبد الوبائي ونقص المناعة لضمان سلامة كلا الزوجين والوقاية المبكرة.",
            "الشفافية والمكاشفة: في حال وجود أي عارض صحي أو وراثي، يجب مصارحة الطرف الآخر قبل التعلق وإتمام عقد القران.",
            "الاستشارة الوراثية: تتيح المراكز الطبية الحكومية جلسات استشارة للمقبلين على الزواج في حال وجود احتمالية عدم توافق وراثي."
        )
    )
}

@Composable
private fun DealingWithMatchmakerSection() {
    GuidanceCard(
        title = "إرشادات التعامل الأمثل مع الخطّابة المعتمدة",
        points = listOf(
            "الوضوح وتحديد الشروط الواقعية: اكتب شروطك بمرونة وواقعية، وتجنب الشروط التعجيزية التي تؤخر النصيب.",
            "احترام وقت الخطابة وجهدها: الخطّابة تبذل وقتاً ومساعي حثيثة بين الأسر، فاحرص على الرد السريع والالتزام بالمواعيد.",
            "حفظ الأمانة وسرية المعلومات: العروض والبيانات التي تزودك بها الخطابة أمانة شرعية في عنقك، لا تشاركها مع غير المعنيين.",
            "السعي وأتعاب التوفيق: يتم الاتفاق على السعي بوضوح، والأصل في الشريعة أن السعي يستحق عند تمام العقد والتوفيق بالحلال.",
            "الحذر من المحتالين: لا تتعامل إلا مع الخطابات الموثقات المعتمدات في الدليل، وتجنب الحسابات الوهمية أو التحويلات المشبوهة."
        )
    )
}

@Composable
private fun GuidanceCard(title: String, points: List<String>) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(10.dp))

            points.forEach { point ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 7.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(ModernPurple)
                    )
                    Text(
                        text = point,
                        fontSize = 12.5.sp,
                        color = TextSecondary,
                        lineHeight = 19.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
