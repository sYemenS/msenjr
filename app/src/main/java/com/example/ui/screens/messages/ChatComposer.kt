package com.example.ui.screens.messages

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.DividerLight
import com.example.ui.theme.InputBackground
import com.example.ui.theme.ModernPurple
import com.example.ui.theme.ModernPurpleDark
import com.example.ui.theme.PastelPrimaryBg
import com.example.ui.theme.PastelPrimaryBorder
import com.example.ui.theme.PastelPrimaryText
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

private val QuickReplyPrompts = listOf(
    "السلام عليكم، أرغب في الاستفسار",
    "هل العرض لا يزال متاحاً؟",
    "ما هي التفاصيل والشروط؟",
    "أود التواصل بخصوص الزواج الجاد"
)

@Composable
fun ChatComposer(
    text: String,
    isUploadingImage: Boolean,
    showQuickReplies: Boolean,
    onTextChange: (String) -> Unit,
    onSendText: () -> Unit,
    onImageSelected: (Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onImageSelected(uri)
        }
    }

    val canSend = text.isNotBlank() && !isUploadingImage
    val shakeOffset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    fun triggerEmptyInputShake() {
        scope.launch {
            val offsets = listOf(-14f, 14f, -10f, 10f, -6f, 6f, 0f)
            offsets.forEach { target ->
                shakeOffset.animateTo(target, animationSpec = tween(durationMillis = 42))
            }
        }
    }

    Surface(
        color = CardSurface,
        shadowElevation = 6.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            HorizontalDivider(color = DividerLight, thickness = 1.dp)

            // Image upload progress strip
            AnimatedVisibility(visible = isUploadingImage) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PastelPrimaryBg.copy(alpha = 0.7f))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        color = ModernPurple,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "جاري تجهيز وإرسال الصورة...",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PastelPrimaryText
                    )
                }
            }

            // Quick reply chips for starting conversations smoothly
            AnimatedVisibility(visible = showQuickReplies && text.isBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickReplyPrompts.forEach { chipText ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = PastelPrimaryBg,
                            border = BorderStroke(1.dp, PastelPrimaryBorder.copy(alpha = 0.7f)),
                            modifier = Modifier.clickable {
                                onTextChange(chipText)
                            }
                        ) {
                            Text(
                                text = chipText,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = PastelPrimaryText,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            // Main composer row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Zero-permission Photo Picker button
                Surface(
                    shape = CircleShape,
                    color = PastelPrimaryBg,
                    border = BorderStroke(1.dp, PastelPrimaryBorder.copy(alpha = 0.6f))
                ) {
                    IconButton(
                        onClick = {
                            if (!isUploadingImage) {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        },
                        enabled = !isUploadingImage,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_attach_photo_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = "إرفاق صورة",
                            tint = ModernPurple,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Pill text input field
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = InputBackground,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (text.isNotBlank()) ModernPurple.copy(alpha = 0.55f) else CardBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (text.isEmpty()) {
                            Text(
                                text = "اكتب رسالتك هنا...",
                                fontSize = 14.sp,
                                color = TextMuted
                            )
                        }
                        BasicTextField(
                            value = text,
                            onValueChange = onTextChange,
                            textStyle = TextStyle(
                                fontSize = 14.5.sp,
                                lineHeight = 20.sp,
                                color = TextPrimary
                            ),
                            cursorBrush = SolidColor(ModernPurple),
                            maxLines = 5,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Send
                            ),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (canSend) onSendText() else if (!isUploadingImage) triggerEmptyInputShake()
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chat_message_input")
                        )
                    }
                }

                // Circular Send button (triggers subtle shake feedback if tapped while empty)
                Surface(
                    shape = CircleShape,
                    color = if (canSend) ModernPurple else InputBackground,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (canSend) ModernPurpleDark else CardBorder
                    ),
                    shadowElevation = if (canSend) 2.dp else 0.dp
                ) {
                    IconButton(
                        onClick = {
                            if (canSend) onSendText() else if (!isUploadingImage) triggerEmptyInputShake()
                        },
                        enabled = !isUploadingImage,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_send_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "إرسال الرسالة",
                            tint = if (canSend) Color.White else TextMuted,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    }
}
