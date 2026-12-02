package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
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
fun GuidelinesDialog(
    onDismiss: () -> Unit,
    customGuidelinesText: String = ""
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 24.dp)
                .testTag("guidelines_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(PastelPrimaryBg, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = null,
                                tint = ModernPurple,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "ميثاق الشرف والضوابط الشرعية",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "منصة ${com.example.data.model.LocalAppName.current}",
                                fontSize = 11.5.sp,
                                color = TextMuted
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "إغلاق", tint = TextSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (customGuidelinesText.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PastelPrimaryBg.copy(alpha = 0.65f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Text(
                            text = customGuidelinesText,
                            fontSize = 13.sp,
                            color = TextPrimary,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                // Intro banner
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PastelPrimaryBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "﴿ وَمِنْ آيَاتِهِ أَنْ خَلَقَ لَكُم مِّنْ أَنفُسِكُمْ أَزْوَاجًا لِّتَسْكُنُوا إِلَيْهَا وَجَعَلَ بَيْنَكُم مَّوَدَّةً وَرَحْمَةً ﴾\nالزواج رباط مقدس وميثاق غليظ؛ لذا وضعت المنصة هذه الضوابط لضمان الجدية والأمانة التامة.",
                        fontSize = 12.sp,
                        color = PastelPrimaryText,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(14.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Guidelines List
                GuidelineItem(
                    icon = Icons.Default.VerifiedUser,
                    title = "١. اعتماد الخطّابات الموثقات",
                    description = "تخضع جميع الخطّابات في هذا الدليل للتحقق المباشر من قِبل إدارة المنصة، ويُمنع التسجيل العشوائي لحماية الأعراض من الدخلاء والوسطاء غير المؤهلين."
                )

                GuidelineItem(
                    icon = Icons.Default.Lock,
                    title = "٢. سرية المعلومات وحرمة البيوت",
                    description = "تُعامل جميع بيانات ومواصفات الباحثين والباحثات عن الزواج بسرية تامة وأمانة بالغة، ولا تُنشر أي أسماء صريحة أو أرقام شخصية علناً على المنصة."
                )

                GuidelineItem(
                    icon = Icons.Default.Security,
                    title = "٣. ضوابط الصور والشوفة الشرعية",
                    description = "يُمنع منعاً باتاً تداول الصور الشخصية لغير المحارم؛ وتتم الرؤية الشرعية وتبادل التفاصيل الحساسة وفق الأعراف الإسلامية المرعية وبمعرفة ولي الأمر وبإشراف الخطابة."
                )

                GuidelineItem(
                    icon = Icons.Default.MonetizationOn,
                    title = "٤. حق وسعي التوفيق",
                    description = "أتعاب وسعي الخطابة حق مشروع مقابل الجهد والبحث والتوفيق، ويتم الالتزام به وسداده وفق الشروط المعلنة بكل وضوح عند إتمام كتب الكتاب إبراءً للذمة."
                )

                GuidelineItem(
                    icon = Icons.Default.Handshake,
                    title = "٥. الجدية والصدق في المواصفات",
                    description = "يجب تحري الصدق التام في ذكر السن، والحالة الاجتماعية، والمؤهل، والوضع الصحي والمالي، وتجنب أي تدليس أو كتمان لأمور جوهرية في عقد الزواج."
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PastelPrimaryBg,
                        contentColor = PastelPrimaryText
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text("قرأت الضوابط وأتعهد بالالتزام بها", fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun GuidelineItem(
    icon: ImageVector,
    title: String,
    description: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AppBackground,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(CardSurface, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ModernPurple,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = description,
                    fontSize = 12.sp,
                    color = TextSecondary,
                    lineHeight = 18.sp
                )
            }
        }
    }
}
