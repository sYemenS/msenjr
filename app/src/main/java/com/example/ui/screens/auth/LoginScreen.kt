package com.example.ui.screens.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.modernInputColors
import com.example.ui.components.openWhatsApp
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.DividerLight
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
import com.example.ui.theme.PastelSecondaryBg
import com.example.ui.theme.PastelSecondaryBorder
import com.example.ui.theme.PastelSecondaryText
import com.example.ui.theme.PastelVerifyBg
import com.example.ui.theme.PastelVerifyBorder
import com.example.ui.theme.PastelVerifyText
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AppViewModel

@Composable
fun LoginScreen(
    viewModel: AppViewModel,
    onLoginSuccess: () -> Unit,
    onNavigateToMessages: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val billingState by viewModel.playBillingManager.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(2) } // 0: Admin, 1: Matchmaker, 2: Visitor

    BackHandler(enabled = billingState.showConfirmationDialog || selectedTab != 2) {
        when {
            billingState.showConfirmationDialog -> viewModel.playBillingManager.dismissConfirmationDialog()
            selectedTab != 2 -> selectedTab = 2
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Three Clear Login Options Tabs with Crisp Card Border
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface),
            border = BorderStroke(1.5.dp, CardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = CardSurface,
                contentColor = ModernPurple,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = ModernPurple,
                        height = 3.dp
                    )
                },
                divider = {}
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            "دخول الإدارة",
                            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.sp,
                            color = if (selectedTab == 0) ModernPurple else TextMuted
                        )
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = null,
                            tint = if (selectedTab == 0) ModernPurple else TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            "دخول الخطابة",
                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.sp,
                            color = if (selectedTab == 1) ModernPurple else TextMuted
                        )
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = null,
                            tint = if (selectedTab == 1) ModernPurple else TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = {
                        Text(
                            "دخول زائر",
                            fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.sp,
                            color = if (selectedTab == 2) ModernPurple else TextMuted
                        )
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = if (selectedTab == 2) ModernPurple else TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Tab Content
        Box(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
        ) {
            when (selectedTab) {
                0 -> AdminLoginSection(viewModel = viewModel, onLoginSuccess = onLoginSuccess)
                1 -> MatchmakerLoginSection(viewModel = viewModel, onLoginSuccess = onLoginSuccess)
                2 -> VisitorLoginSection(
                    viewModel = viewModel,
                    onLoginSuccess = onLoginSuccess,
                    onNavigateToMessages = onNavigateToMessages
                )
            }
        }

        Spacer(modifier = Modifier.height(30.dp))
    }
}

@Composable
fun AdminLoginSection(
    viewModel: AppViewModel,
    onLoginSuccess: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = BorderStroke(1.5.dp, CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_login_card")
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(PastelPrimaryBg)
                        .border(1.5.dp, PastelPrimaryBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = ModernPurple
                    )
                }
                Column {
                    Text(
                        text = "دخول الإدارة",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "صلاحيات حصرية لإدارة المنصة واعتماد الخطابات",
                        fontSize = 11.5.sp,
                        color = TextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("البريد الإلكتروني للإدارة") },
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Email, contentDescription = null, tint = ModernPurple)
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                textStyle = LocalTextStyle.current.copy(color = TextPrimary, fontSize = 15.sp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                colors = modernInputColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_email_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("كلمة المرور") },
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = ModernPurple)
                },
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = "إظهار كلمة المرور",
                            tint = TextMuted
                        )
                    }
                },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                textStyle = LocalTextStyle.current.copy(color = TextPrimary, fontSize = 15.sp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    if (viewModel.loginAsAdmin(email, password)) onLoginSuccess()
                }),
                colors = modernInputColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_password_input")
            )

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = {
                    if (viewModel.loginAsAdmin(email, password)) {
                        onLoginSuccess()
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ModernPurple,
                    contentColor = Color.White
                ),
                border = BorderStroke(1.5.dp, ModernPurpleDark),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_login_submit_btn")
            ) {
                Text("تسجيل الدخول كمسؤول", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
fun MatchmakerLoginSection(
    viewModel: AppViewModel,
    onLoginSuccess: () -> Unit
) {
    val context = LocalContext.current
    val billingState by viewModel.playBillingManager.uiState.collectAsStateWithLifecycle()
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = BorderStroke(1.5.dp, CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("matchmaker_login_card")
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(PastelPrimaryBg)
                        .border(1.5.dp, PastelPrimaryBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = null,
                        tint = ModernPurple
                    )
                }
                Column {
                    Text(
                        text = "بوابة الخطابات المعتمدات",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "الدخول بالحساب المعتمد من قبل الإدارة",
                        fontSize = 11.5.sp,
                        color = TextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Crucial Notice regarding No self-registration for matchmakers
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PastelEditBg,
                border = BorderStroke(1.dp, PastelEditBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = PastelEditText,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "تنويه أمان: لا يُسمح بالتسجيل الذاتي للخطابات. يتم إنشاء وتوليد بيانات الدخول حصرياً عبر إدارة المنصة بعد التحقق والاعتماد.",
                        fontSize = 11.5.sp,
                        color = PastelEditText,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("اسم المستخدم للخطابة") },
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Person, contentDescription = null, tint = ModernPurple)
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                textStyle = LocalTextStyle.current.copy(color = TextPrimary, fontSize = 15.sp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                colors = modernInputColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("matchmaker_username_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("كلمة المرور") },
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = ModernPurple)
                },
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = "إظهار كلمة المرور",
                            tint = TextMuted
                        )
                    }
                },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                textStyle = LocalTextStyle.current.copy(color = TextPrimary, fontSize = 15.sp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    viewModel.loginAsMatchmaker(username, password) { ok ->
                        if (ok) onLoginSuccess()
                    }
                }),
                colors = modernInputColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("matchmaker_password_input")
            )

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = {
                    viewModel.loginAsMatchmaker(username, password) { ok ->
                        if (ok) onLoginSuccess()
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ModernPurple,
                    contentColor = Color.White
                ),
                border = BorderStroke(1.5.dp, ModernPurpleDark),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("matchmaker_login_submit_btn")
            ) {
                Text("دخول للوحة تحكم الخطابة", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = DividerLight)
            Spacer(modifier = Modifier.height(16.dp))

            // New Matchmaker Subscription via Google Play Billing (Product ID: khataba_sub)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AppBackground,
                border = BorderStroke(1.2.dp, CardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_matchmaker_register_box")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = null,
                            tint = ModernPurple,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "قسم الخطابات الجدد (ليس لديكِ حساب؟)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "للانضمام كخطابة معتمدة في المنصة والحصول على اسم مستخدم وكلمة مرور خاصة بكِ، قومي بدفع رسوم اشتراك التسجيل لمرة واحدة عبر متجر قوقل بلاي ثم إرسال إيصال الدفع للإدارة:",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = {
                            viewModel.playBillingManager.launchKhatabaPurchaseFlow(context)
                        },
                        enabled = !billingState.isLoading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PastelVerifyBg,
                            contentColor = PastelVerifyText
                        ),
                        border = BorderStroke(1.5.dp, PastelVerifyBorder),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("khataba_sub_billing_btn")
                    ) {
                        if (billingState.isLoading) {
                            CircularProgressIndicator(
                                color = PastelVerifyText,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "جاري فتح متجر قوقل بلاي...",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = PastelVerifyText
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.CreditCard,
                                contentDescription = "دفع اشتراك خطابة",
                                tint = PastelVerifyText,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "تسجيل اشتراك خطابة (10$)",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = PastelVerifyText
                            )
                        }
                    }

                    if (billingState.isPaid && billingState.orderId.isNotBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = PastelVerifyBg.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, PastelVerifyBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "✅ تم تأكيد دفع الاشتراك مسبقاً | رقم العملية: ${billingState.orderId}",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PastelVerifyText,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = { viewModel.playBillingManager.showSavedReceiptDialog() },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PastelPrimaryBg,
                                        contentColor = PastelPrimaryText
                                    ),
                                    border = BorderStroke(1.2.dp, ModernPurple),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .testTag("show_saved_receipt_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ReceiptLong,
                                        contentDescription = null,
                                        tint = PastelPrimaryText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "عرض إيصال الدفع وإرساله للإدارة عبر واتساب",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PastelPrimaryText
                                    )
                                }
                            }
                        }
                    }

                    billingState.statusMessage?.let { msg ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = PastelDeleteBg,
                            border = BorderStroke(1.dp, PastelDeleteBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = msg,
                                fontSize = 11.5.sp,
                                color = PastelDeleteText,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (billingState.showConfirmationDialog) {
        KhatabaPaymentConfirmedDialog(
            orderId = billingState.orderId,
            onSendWhatsAppReceipt = {
                val receiptMessage = "السلام عليكم، قمت بدفع رسوم تسجيل اشتراك خطابة (10$) عبر متجر قوقل، وهذا رقم عملية الدفع لتأكيد حسابي وإرسال بيانات الدخول: ${billingState.orderId}"
                openWhatsApp(
                    context = context,
                    phone = "+966556164209",
                    text = receiptMessage
                )
            },
            onDismiss = {
                viewModel.playBillingManager.dismissConfirmationDialog()
            }
        )
    }
}

@Composable
fun KhatabaPaymentConfirmedDialog(
    orderId: String,
    onSendWhatsAppReceipt: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        shape = RoundedCornerShape(20.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(PastelVerifyBg)
                    .border(1.5.dp, PastelVerifyBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "تم الدفع بنجاح",
                    tint = PastelVerifyText,
                    modifier = Modifier.size(34.dp)
                )
            }
        },
        title = {
            Text(
                text = "تأكيد دفع اشتراك الخطابة",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "تم تأكيد دفع الاشتراك بنجاح! يرجى إرسال إيصال الدفع للإدارة على الواتساب لتفعيل حسابك واستلام اسم المستخدم وكلمة المرور الخاصة بك.",
                    fontSize = 13.5.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AppBackground,
                    border = BorderStroke(1.2.dp, CardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirmed_order_id_box")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "رقم عملية الدفع الفعلي (Order ID):",
                            fontSize = 11.5.sp,
                            color = TextMuted,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = orderId.ifBlank { "GPA.KHATABA-SUB" },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = ModernPurple,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = onSendWhatsAppReceipt,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF059669),
                        contentColor = Color.White
                    ),
                    border = BorderStroke(1.5.dp, Color(0xFF047857)),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("send_receipt_whatsapp_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Chat,
                        contentDescription = "واتساب الإدارة",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "إرسال الإيصال للإدارة عبر واتساب",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PastelSecondaryBg,
                    contentColor = PastelSecondaryText
                ),
                border = BorderStroke(1.2.dp, PastelSecondaryBorder),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("close_payment_dialog_btn")
            ) {
                Text(
                    text = "إغلاق",
                    color = PastelSecondaryText,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

@Composable
fun VisitorLoginSection(
    viewModel: AppViewModel,
    onLoginSuccess: () -> Unit,
    onNavigateToMessages: () -> Unit = {}
) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    val isAuthLoading by viewModel.isAuthLoading.collectAsStateWithLifecycle()
    val unreadCount by viewModel.totalUnreadMessagesCount.collectAsStateWithLifecycle()

    // Mode: false = تسجيل الدخول بالبريد, true = إنشاء حساب جديد
    var isRegisterMode by remember { mutableStateOf(false) }
    var visitorName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    // Verification Dialog & Banner state
    var verificationBannerMessage by remember { mutableStateOf<String?>(null) }
    var errorBannerMessage by remember { mutableStateOf<String?>(null) }
    var showVerificationDialog by remember { mutableStateOf(false) }
    var verificationDialogStatusText by remember { mutableStateOf("") }

    if (session.isVerifiedVisitor) {
        // Signed-in & Email-Verified Visitor Profile Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface),
            border = BorderStroke(1.5.dp, PastelVerifyBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("verified_visitor_profile_card")
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(PastelVerifyBg)
                            .border(1.5.dp, PastelVerifyBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = PastelVerifyText,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "مرحباً بك، ${session.visitorName}",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = session.visitorEmail,
                            fontSize = 12.5.sp,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = PastelVerifyBg,
                            border = BorderStroke(1.dp, PastelVerifyBorder)
                        ) {
                            Text(
                                text = "✅ حساب زائر موثق البريد الإلكتروني",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = PastelVerifyText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PastelPrimaryBg.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, PastelPrimaryBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "💬 حسابك مفعل وموثق بالكامل! يمكنك الآن مراسلة أي خطابة معتمدة مباشرة من داخل التطبيق وحفظ سجل محادثاتك بأمان.",
                        fontSize = 12.5.sp,
                        color = PastelPrimaryText,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onNavigateToMessages,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ModernPurple,
                        contentColor = Color.White
                    ),
                    border = BorderStroke(1.5.dp, ModernPurpleDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("verified_visitor_open_messages_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Chat,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (unreadCount > 0) "مراسلاتي مع الخطابات ($unreadCount جديدة)" else "فتح مراسلاتي مع الخطابات",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onLoginSuccess,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PastelPrimaryBg,
                        contentColor = PastelPrimaryText
                    ),
                    border = BorderStroke(1.2.dp, ModernPurple),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text(
                        text = "تصفح عروض الزواج والخطابات",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = PastelPrimaryText
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = { viewModel.logout() },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PastelDeleteBg,
                        contentColor = PastelDeleteText
                    ),
                    border = BorderStroke(1.2.dp, PastelDeleteBorder),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("visitor_logout_btn")
                ) {
                    Text(
                        text = "تسجيل الخروج من الحساب",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = PastelDeleteText
                    )
                }
            }
        }
        return
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = BorderStroke(1.5.dp, CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("visitor_login_card")
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(PastelPrimaryBg)
                        .border(1.5.dp, PastelPrimaryBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Email,
                        contentDescription = null,
                        tint = ModernPurple
                    )
                }
                Column {
                    Text(
                        text = "حساب الزائر / الباحث عن زواج",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "سجّل ببريدك الإلكتروني وأكده لتفعيل مراسلة الخطابات",
                        fontSize = 11.5.sp,
                        color = TextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Mode Switcher: تسجيل الدخول vs إنشاء حساب جديد
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppBackground, RoundedCornerShape(14.dp))
                    .border(1.dp, CardBorder, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = {
                        isRegisterMode = false
                        errorBannerMessage = null
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = if (!isRegisterMode) ModernPurple else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("visitor_mode_signin_tab")
                ) {
                    Text(
                        text = "تسجيل الدخول",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (!isRegisterMode) Color.White else TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                }

                Surface(
                    onClick = {
                        isRegisterMode = true
                        errorBannerMessage = null
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isRegisterMode) ModernPurple else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("visitor_mode_signup_tab")
                ) {
                    Text(
                        text = "إنشاء حساب جديد",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isRegisterMode) Color.White else TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Verification Link Sent Banner
            verificationBannerMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PastelVerifyBg,
                    border = BorderStroke(1.2.dp, PastelVerifyBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("verification_sent_banner")
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "📧 تأكيد البريد الإلكتروني مطلوب",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = PastelVerifyText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = msg,
                            fontSize = 12.sp,
                            color = PastelVerifyText,
                            lineHeight = 18.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                verificationDialogStatusText = msg
                                showVerificationDialog = true
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CardSurface,
                                contentColor = PastelVerifyText
                            ),
                            border = BorderStroke(1.dp, PastelVerifyBorder),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "فتح نافذة التحقق أو إعادة إرسال الرابط",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = PastelVerifyText
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Error Banner
            errorBannerMessage?.let { err ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PastelDeleteBg,
                    border = BorderStroke(1.dp, PastelDeleteBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = err,
                        fontSize = 12.sp,
                        color = PastelDeleteText,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 18.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Name Input (Required in Register mode, optional in Sign-in mode)
            OutlinedTextField(
                value = visitorName,
                onValueChange = { visitorName = it },
                label = {
                    Text(if (isRegisterMode) "الاسم أو الكنية *" else "الاسم أو الكنية (اختياري)")
                },
                placeholder = { Text("مثال: أبو راشد أو أم خالد") },
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Person, contentDescription = null, tint = ModernPurple)
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                textStyle = LocalTextStyle.current.copy(color = TextPrimary, fontSize = 15.sp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                colors = modernInputColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("visitor_name_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Email Input
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("البريد الإلكتروني *") },
                placeholder = { Text("example@email.com") },
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Email, contentDescription = null, tint = ModernPurple)
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                textStyle = LocalTextStyle.current.copy(color = TextPrimary, fontSize = 15.sp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                colors = modernInputColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("visitor_email_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Password Input
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("كلمة المرور (6 أحرف أو أكثر) *") },
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = ModernPurple)
                },
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = "إظهار كلمة المرور",
                            tint = TextMuted
                        )
                    }
                },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                textStyle = LocalTextStyle.current.copy(color = TextPrimary, fontSize = 15.sp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                colors = modernInputColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("visitor_password_input")
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Primary Submit Button (Sign Up & Send Verification OR Sign In & Verify)
            Button(
                onClick = {
                    errorBannerMessage = null
                    if (isRegisterMode) {
                        viewModel.registerVisitorWithEmail(
                            name = visitorName,
                            email = email,
                            password = password,
                            onVerificationSent = { msg ->
                                verificationBannerMessage = msg
                                verificationDialogStatusText = msg
                                isRegisterMode = false
                                showVerificationDialog = true
                            },
                            onError = { err ->
                                errorBannerMessage = err
                            }
                        )
                    } else {
                        viewModel.loginVisitorWithEmail(
                            email = email,
                            password = password,
                            fallbackName = visitorName,
                            onVerifiedSuccess = {
                                showVerificationDialog = false
                                onLoginSuccess()
                            },
                            onUnverifiedBlocked = { unverifiedMsg ->
                                verificationBannerMessage = unverifiedMsg
                                verificationDialogStatusText = unverifiedMsg
                                showVerificationDialog = true
                            },
                            onError = { err ->
                                errorBannerMessage = err
                            }
                        )
                    }
                },
                enabled = !isAuthLoading,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ModernPurple,
                    contentColor = Color.White
                ),
                border = BorderStroke(1.5.dp, ModernPurpleDark),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("visitor_login_submit_btn")
            ) {
                if (isAuthLoading) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "جاري التحقق...",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                } else {
                    Text(
                        text = if (isRegisterMode) {
                            "إنشاء الحساب وإرسال رابط التفعيل للبريد"
                        } else {
                            "تسجيل الدخول بالحساب المؤكد"
                        },
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Mandatory Verification Benefits Info Box
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PastelPrimaryBg.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, PastelPrimaryBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "✨ مميزات تأكيد حسابك بالبريد الإلكتروني:",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = PastelPrimaryText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "• مراسلة الخطابات المعتمدات مباشرة داخل التطبيق في نفس اللحظة\n• حفظ سجل محادثاتك وطلباتك بشكل دائم حتى بعد إغلاق أو تحديث التطبيق\n• خصوصية وسرية تامة وضمان جدية المتقدمين للزواج",
                        fontSize = 12.sp,
                        color = TextPrimary,
                        lineHeight = 19.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Browse-only guest option (note: cannot use in-app direct chat until email is verified)
            Button(
                onClick = {
                    viewModel.loginAsVisitor(visitorName)
                    onLoginSuccess()
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PastelSecondaryBg,
                    contentColor = PastelSecondaryText
                ),
                border = BorderStroke(1.dp, PastelSecondaryBorder),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .testTag("visitor_guest_browse_btn")
            ) {
                Text(
                    text = "تصفح العروض كزائر فقط (بدون ميزة المراسلة المباشرة)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = PastelSecondaryText
                )
            }
        }
    }

    // Interactive Email Verification Modal Dialog (Resend + Instant Reload Check)
    if (showVerificationDialog) {
        AlertDialog(
            onDismissRequest = { showVerificationDialog = false },
            containerColor = CardSurface,
            shape = RoundedCornerShape(22.dp),
            icon = {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(PastelVerifyBg)
                        .border(1.5.dp, PastelVerifyBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Email,
                        contentDescription = null,
                        tint = PastelVerifyText,
                        modifier = Modifier.size(28.dp)
                    )
                }
            },
            title = {
                Text(
                    text = "تأكيد البريد الإلكتروني",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AppBackground,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = verificationDialogStatusText.ifBlank {
                                "تم إرسال رابط التفعيل إلى بريدك الإلكتروني. يرجى فتح بريدك (وتفقد الرسائل غير المرغوب فيها Spam/Junk) والضغط على رابط التأكيد ثم العودة لتسجيل الدخول."
                            },
                            fontSize = 13.sp,
                            color = TextPrimary,
                            textAlign = TextAlign.Center,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Button 1: ✅ لقد أكدت بريدي، تحقق الآن (calls user.reload())
                    Button(
                        onClick = {
                            viewModel.verifyPendingEmailNow(
                                email = email,
                                password = password,
                                fallbackName = visitorName,
                                onVerifiedSuccess = {
                                    showVerificationDialog = false
                                    onLoginSuccess()
                                },
                                onStillUnverified = { msg ->
                                    verificationDialogStatusText = msg
                                }
                            )
                        },
                        enabled = !isAuthLoading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ModernPurple,
                            contentColor = Color.White
                        ),
                        border = BorderStroke(1.5.dp, ModernPurpleDark),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("verify_email_now_btn")
                    ) {
                        Text(
                            text = "✅ لقد أكدت بريدي، تحقق الآن",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Button 2: 🔄 إعادة إرسال رابط التأكيد (calls user.sendEmailVerification())
                    Button(
                        onClick = {
                            viewModel.resendVerificationEmail(
                                email = email,
                                password = password
                            ) { _, msg ->
                                verificationDialogStatusText = msg
                                verificationBannerMessage = msg
                            }
                        },
                        enabled = !isAuthLoading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PastelPrimaryBg,
                            contentColor = PastelPrimaryText
                        ),
                        border = BorderStroke(1.2.dp, ModernPurple),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("resend_verification_email_btn")
                    ) {
                        Text(
                            text = "🔄 إعادة إرسال رابط التأكيد",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = PastelPrimaryText
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showVerificationDialog = false },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PastelSecondaryBg,
                        contentColor = PastelSecondaryText
                    ),
                    border = BorderStroke(1.dp, PastelSecondaryBorder),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "إغلاق",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = PastelSecondaryText
                    )
                }
            }
        )
    }
}

