package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import java.io.ByteArrayOutputStream
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import coil.size.Scale
import com.example.data.model.ListingWithMatchmaker
import com.example.data.model.MatchmakerEntity
import com.example.data.model.formatShortCountryName
import com.example.ui.theme.BrideCardBorder
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.GroomCardBorder
import com.example.ui.theme.InputBackground
import com.example.ui.theme.InputBorder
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
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val base64AvatarCache = LruCache<String, ImageBitmap>(64)

@Composable
fun modernInputColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedContainerColor = CardSurface,
    unfocusedContainerColor = InputBackground,
    focusedBorderColor = ModernPurple,
    unfocusedBorderColor = InputBorder,
    focusedLabelColor = ModernPurple,
    unfocusedLabelColor = TextSecondary,
    cursorColor = ModernPurple
)

@Composable
fun ModernFilterPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50.dp),
        color = if (selected) ModernPurple else CardSurface,
        contentColor = if (selected) Color.White else PastelSecondaryText,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.2.dp,
            color = if (selected) ModernPurpleDark else InputBorder
        ),
        shadowElevation = if (selected) 2.dp else 1.dp,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color.White else PastelSecondaryText
            )
        }
    }
}

@Composable
fun ModernSelectableCityChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50.dp),
        color = if (selected) PastelPrimaryBg else CardSurface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.2.dp,
            color = if (selected) ModernPurple else InputBorder
        ),
        shadowElevation = if (selected) 1.dp else 0.dp,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = ModernPurple,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = text,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (selected) PastelPrimaryText else PastelSecondaryText
            )
        }
    }
}

@Composable
fun ModernStatusDotBadge(
    text: String,
    bgColor: Color = PastelVerifyBg,
    textColor: Color = PastelVerifyText,
    dotColor: Color = PastelVerifyText,
    modifier: Modifier = Modifier
) {
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(50.dp),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = text,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        }
    }
}

@Composable
fun VerifiedBadge(modifier: Modifier = Modifier) {
    ModernStatusDotBadge(
        text = "موثقة",
        bgColor = PastelVerifyBg,
        textColor = PastelVerifyText,
        dotColor = PastelVerifyText,
        modifier = modifier
    )
}

private fun calculateInSampleSize(
    outWidth: Int,
    outHeight: Int,
    maxDimensionPx: Int
): Int {
    var inSampleSize = 1
    if (outHeight > maxDimensionPx || outWidth > maxDimensionPx) {
        val halfHeight = outHeight / 2
        val halfWidth = outWidth / 2
        while ((halfHeight / inSampleSize) >= maxDimensionPx || (halfWidth / inSampleSize) >= maxDimensionPx) {
            inSampleSize *= 2
        }
    }
    return inSampleSize.coerceAtLeast(1)
}

private fun decodeSampledBitmapFromBytes(
    bytes: ByteArray,
    maxDimensionPx: Int = 512
): Bitmap? {
    val bounds = BitmapFactory.Options().apply {
        inJustDecodeBounds = true
    }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    val sampleSize = calculateInSampleSize(
        outWidth = bounds.outWidth,
        outHeight = bounds.outHeight,
        maxDimensionPx = maxDimensionPx
    )
    val decodeOptions = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
    }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOptions)
}

@Composable
fun MatchmakerAvatar(
    fullName: String,
    avatarUrl: String,
    size: Dp = 58.dp,
    fontSize: TextUnit = 18.sp,
    borderWidth: Dp = 1.5.dp,
    initialsCount: Int = 2,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val targetSizePx = remember(size, density) {
        with(density) { size.roundToPx() }.coerceIn(64, 512)
    }
    val cleanAvatar = remember(avatarUrl) { avatarUrl.trim() }
    val initials = remember(fullName, initialsCount) {
        fullName.take(initialsCount).ifBlank { "خ" }
    }
    val isBase64Avatar = remember(cleanAvatar) {
        cleanAvatar.startsWith("data:image") || (cleanAvatar.length > 100 && !cleanAvatar.startsWith("http"))
    }
    val isNetworkOrUriAvatar = remember(cleanAvatar) {
        cleanAvatar.startsWith("http://") ||
            cleanAvatar.startsWith("https://") ||
            cleanAvatar.startsWith("content://") ||
            cleanAvatar.startsWith("file://")
    }

    val cachedBitmap = remember(cleanAvatar, isBase64Avatar) {
        if (isBase64Avatar) base64AvatarCache.get(cleanAvatar) else null
    }
    val decodedBitmap by produceState<ImageBitmap?>(
        initialValue = cachedBitmap,
        key1 = cleanAvatar,
        key2 = isBase64Avatar
    ) {
        if (!isBase64Avatar) {
            value = null
            return@produceState
        }
        val existing = base64AvatarCache.get(cleanAvatar)
        if (existing != null) {
            value = existing
            return@produceState
        }
        val decoded = withContext(Dispatchers.Default) {
            try {
                val base64Part = cleanAvatar.substringAfter("base64,", cleanAvatar)
                val bytes = Base64.decode(base64Part, Base64.DEFAULT)
                decodeSampledBitmapFromBytes(bytes, maxDimensionPx = 512)?.asImageBitmap()
            } catch (_: Exception) {
                null
            }
        }
        if (decoded != null) {
            base64AvatarCache.put(cleanAvatar, decoded)
        }
        value = decoded
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(PastelPrimaryBg)
            .border(borderWidth, PastelPrimaryBorder, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        when {
            decodedBitmap != null -> {
                Image(
                    bitmap = decodedBitmap!!,
                    contentDescription = fullName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            }
            isNetworkOrUriAvatar -> {
                val imageRequest = remember(cleanAvatar, targetSizePx, context) {
                    ImageRequest.Builder(context)
                        .data(cleanAvatar)
                        .crossfade(true)
                        .size(targetSizePx)
                        .scale(Scale.FILL)
                        .precision(Precision.INEXACT)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .build()
                }
                Text(
                    text = initials,
                    color = PastelPrimaryText,
                    fontSize = fontSize,
                    fontWeight = FontWeight.Bold
                )
                AsyncImage(
                    model = imageRequest,
                    contentDescription = fullName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            }
            else -> {
                Text(
                    text = initials,
                    color = PastelPrimaryText,
                    fontSize = fontSize,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

fun encodeImageUriToBase64(context: Context, uri: Uri): String? {
    return try {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        val original = decodeSampledBitmapFromBytes(bytes, maxDimensionPx = 512) ?: return null
        val minDim = minOf(original.width, original.height)
        val startX = (original.width - minDim) / 2
        val startY = (original.height - minDim) / 2
        val cropped = Bitmap.createBitmap(original, startX, startY, minDim, minDim)
        if (cropped != original) {
            original.recycle()
        }
        val targetSize = 240
        val scaled = if (minDim > targetSize) {
            Bitmap.createScaledBitmap(cropped, targetSize, targetSize, true)
        } else {
            cropped
        }
        if (scaled != cropped) {
            cropped.recycle()
        }
        val output = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 78, output)
        scaled.recycle()
        val base64Str = Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
        "data:image/jpeg;base64,$base64Str"
    } catch (_: Exception) {
        null
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ListingCard(
    item: ListingWithMatchmaker,
    onDetailsClick: () -> Unit,
    onMatchmakerClick: (Long) -> Unit,
    isBookmarked: Boolean = false,
    onToggleBookmark: () -> Unit = {},
    onShare: () -> Unit = {},
    onInAppChatClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val listing = item.listing
    val matchmaker = item.matchmaker
    val isBride = listing.isBrideListing

    val cardBorderColor = remember(isBride) { if (isBride) BrideCardBorder else GroomCardBorder }
    val accentColor = remember(isBride) { if (isBride) Color(0xFFDB2777) else ModernPurple }
    val avatarBgColor = remember(isBride) { if (isBride) Color(0xFFFDF2F8) else PastelPrimaryBg }
    val avatarBorderColor = remember(isBride) { if (isBride) Color(0xFFF472B6) else PastelPrimaryBorder }
    val genderEmoji = remember(isBride) { if (isBride) "👰‍♀️" else "🤵‍♂️" }
    val genderBadgeBg = remember(isBride) { if (isBride) Color(0xFFFCE7F3) else PastelPrimaryBg }
    val genderBadgeTextColor = remember(isBride) { if (isBride) Color(0xFFBE185D) else PastelPrimaryText }
    val genderLabel = remember(isBride) { if (isBride) "عروسة" else "عريس" }
    val orderIdLabel = remember(listing.id) { "طلب #${listing.id}" }
    val locationLine = remember(listing.city, listing.country, listing.age, listing.nationality) {
        "${listing.city}، ${formatShortCountryName(listing.country)} • ${listing.age} سنة • ${listing.nationality}"
    }
    val showTribe = remember(listing.tribeFamily) {
        listing.tribeFamily.isNotBlank() && listing.tribeFamily != "غير محدد"
    }
    val matchmakerTitle = remember(matchmaker?.fullName) {
        matchmaker?.let { "بإشراف الخطّابة: ${it.fullName}" } ?: ""
    }
    val matchmakerSubtitle = remember(matchmaker?.city, matchmaker?.rating) {
        matchmaker?.let { "${it.city} • تقييم ${it.rating} ★" } ?: ""
    }
    val matchmakerRowBg = remember { PastelPrimaryBg.copy(alpha = 0.45f) }
    val matchmakerRowBorder = remember { PastelPrimaryBorder.copy(alpha = 0.55f) }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = CardSurface
        ),
        border = BorderStroke(1.3.dp, cardBorderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable { onDetailsClick() }
            .testTag("listing_card_${listing.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Sleek Gradient Top Accent Strip for Immediate Visual Clarity
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = if (isBride) {
                                listOf(Color(0xFFBE185D), Color(0xFFDB2777), Color(0xFFF472B6))
                            } else {
                                listOf(ModernPurpleDark, ModernPurple, Color(0xFF9333EA))
                            }
                        )
                    )
            )

            Column(modifier = Modifier.padding(18.dp)) {
                // Top Row: Avatar + Framed Badge Underneath on Side, and Title + Hierarchy on Opposite Side
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Circular Avatar with clear border and badge underneath
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(avatarBgColor)
                                .border(
                                    width = 1.5.dp,
                                    color = avatarBorderColor,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = genderEmoji,
                                fontSize = 25.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = genderBadgeBg,
                            shape = RoundedCornerShape(50.dp),
                            border = BorderStroke(1.dp, avatarBorderColor)
                        ) {
                            Text(
                                text = genderLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = genderBadgeTextColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                            )
                        }
                    }

                    // Title, Inline Metadata, and Status Pill
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ModernStatusDotBadge(
                                    text = listing.maritalStatus,
                                    bgColor = PastelVerifyBg,
                                    textColor = PastelVerifyText,
                                    dotColor = PastelVerifyText
                                )

                                Surface(
                                    shape = RoundedCornerShape(50.dp),
                                    color = InputBackground,
                                    border = BorderStroke(1.dp, CardBorder)
                                ) {
                                    Text(
                                        text = orderIdLabel,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    onClick = onToggleBookmark,
                                    shape = CircleShape,
                                    color = if (isBookmarked) PastelDeleteBg else InputBackground,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isBookmarked) PastelDeleteBorder else InputBorder
                                    ),
                                    modifier = Modifier
                                        .size(34.dp)
                                        .testTag("bookmark_btn_${listing.id}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isBookmarked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                            contentDescription = "المفضلة",
                                            tint = if (isBookmarked) PastelDeleteText else TextSecondary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }

                                Surface(
                                    onClick = onShare,
                                    shape = CircleShape,
                                    color = PastelPrimaryBg,
                                    border = BorderStroke(1.dp, PastelPrimaryBorder),
                                    modifier = Modifier
                                        .size(34.dp)
                                        .testTag("share_btn_${listing.id}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Share,
                                            contentDescription = "مشاركة",
                                            tint = ModernPurple,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Title headline
                        Text(
                            text = listing.title,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        // Location, Age, Nationality
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = locationLine,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextSecondary
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (listing.job.isNotBlank()) {
                                AttributePill(listing.job, Icons.Default.Work)
                            }
                            if (listing.education.isNotBlank()) {
                                AttributePill(listing.education, Icons.Default.School)
                            }
                            if (showTribe) {
                                AttributePill(listing.tribeFamily)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Framed Specifications Sought Box for high readability
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = InputBackground,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(
                            text = "🎯 المواصفات المطلوبة في الشريك:",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = ModernPurpleDark
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = listing.specificationsSought,
                            fontSize = 13.sp,
                            color = TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 19.sp
                        )
                    }
                }

                // Publishing Matchmaker framed row
                if (matchmaker != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = matchmakerRowBg,
                        border = BorderStroke(1.dp, matchmakerRowBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onMatchmakerClick(matchmaker.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MatchmakerAvatar(
                                    fullName = matchmaker.fullName,
                                    avatarUrl = matchmaker.avatarUrl,
                                    size = 30.dp,
                                    fontSize = 12.sp,
                                    borderWidth = 1.dp,
                                    initialsCount = 1
                                )
                                Column {
                                    Text(
                                        text = matchmakerTitle,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = matchmakerSubtitle,
                                        fontSize = 11.sp,
                                        color = TextSecondary
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(50.dp),
                                color = CardSurface,
                                border = BorderStroke(1.dp, PastelPrimaryBorder)
                            ) {
                                Text(
                                    text = "ملف الخطابة ‹",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PastelPrimaryText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Clear, High-Contrast Bordered Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Button 1: كامل التفاصيل (Clear Purple Tint + Crisp Purple Border + Icon)
                    Button(
                        onClick = onDetailsClick,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PastelPrimaryBg,
                            contentColor = PastelPrimaryText
                        ),
                        border = BorderStroke(1.5.dp, ModernPurple),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = null,
                            tint = PastelPrimaryText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "كامل التفاصيل",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = PastelPrimaryText
                        )
                    }

                    // Button 2: تواصل واتساب (Rich Emerald Green + Crisp Border + White Text)
                    if (matchmaker != null && matchmaker.whatsapp.isNotBlank()) {
                        val currentAppName = com.example.data.model.LocalAppName.current
                        val whatsAppText = remember(listing.title, currentAppName) {
                            "السلام عليكم ورحمة الله، أتواصل معكم بخصوص عرض الزواج: '${listing.title}' المنشور في منصة $currentAppName."
                        }
                        Button(
                            onClick = {
                                openWhatsApp(
                                    context = context,
                                    phone = matchmaker.whatsapp,
                                    text = whatsAppText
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
                            Icon(
                                imageVector = Icons.Default.Chat,
                                contentDescription = "واتساب",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "تواصل واتساب",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                // Button 3: 💬 مراسلة الخطابة داخل التطبيق
                if (matchmaker != null && onInAppChatClick != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onInAppChatClick,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ModernPurple,
                            contentColor = Color.White
                        ),
                        border = BorderStroke(1.5.dp, ModernPurpleDark),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("in_app_chat_listing_btn_${listing.id}")
                    ) {
                        Text(
                            text = "💬 مراسلة الخطابة داخل التطبيق",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AttributePill(text: String, icon: ImageVector? = null) {
    Surface(
        shape = RoundedCornerShape(50.dp),
        color = PastelSecondaryBg,
        border = BorderStroke(1.dp, InputBorder)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ModernPurple,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = text,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = PastelSecondaryText
            )
        }
    }
}

@Composable
fun MatchmakerCard(
    matchmaker: MatchmakerEntity,
    onProfileClick: () -> Unit,
    onPayFeeClick: () -> Unit = {},
    isPayingFee: Boolean = false,
    onInAppChatClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = CardSurface
        ),
        border = BorderStroke(1.3.dp, CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable { onProfileClick() }
            .testTag("matchmaker_card_${matchmaker.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Sleek Gradient Top Accent Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(ModernPurpleDark, ModernPurple, Color(0xFF9333EA))
                        )
                    )
            )

            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Circular Avatar with clear border and badge below
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        MatchmakerAvatar(
                            fullName = matchmaker.fullName,
                            avatarUrl = matchmaker.avatarUrl,
                            size = 58.dp,
                            fontSize = 18.sp
                        )

                        if (matchmaker.isVerified) {
                            Spacer(modifier = Modifier.height(6.dp))
                            VerifiedBadge()
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = matchmaker.fullName,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            if (matchmaker.isVerified) {
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = "معتمدة",
                                    tint = ModernPurple,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = ModernPurple,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${matchmaker.city} - ${matchmaker.country}",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextSecondary
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50.dp),
                                color = PastelEditBg,
                                border = BorderStroke(1.dp, PastelEditBorder)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = PastelEditText,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = " ${matchmaker.rating}",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PastelEditText
                                    )
                                }
                            }

                            ModernStatusDotBadge(
                                text = "${matchmaker.totalSuccessMatches} توفيق ناجح",
                                bgColor = PastelVerifyBg,
                                textColor = PastelVerifyText,
                                dotColor = PastelVerifyText
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Bio preview inside subtle framed surface
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = InputBackground,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = matchmaker.bio,
                            fontSize = 13.sp,
                            color = TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 19.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "شرط السعي: ${matchmaker.consultationFee}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = ModernPurpleDark
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Clear, Bordered Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Button 1: عرض الملف وطلب خاص
                    Button(
                        onClick = onProfileClick,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PastelPrimaryBg,
                            contentColor = PastelPrimaryText
                        ),
                        border = BorderStroke(1.5.dp, ModernPurple),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                        modifier = Modifier
                            .weight(1.25f)
                            .height(42.dp)
                    ) {
                        Text(
                            text = "عرض الملف وطلب خاص",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = PastelPrimaryText
                        )
                    }

                    // Button 2: واتساب
                    if (matchmaker.whatsapp.isNotBlank()) {
                        val currentAppName = com.example.data.model.LocalAppName.current
                        Button(
                            onClick = {
                                openWhatsApp(
                                    context = context,
                                    phone = matchmaker.whatsapp,
                                    text = "السلام عليكم ورحمة الله، أرغب بالتواصل معكم عبر منصة $currentAppName."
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
                                .weight(0.95f)
                                .height(42.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Chat,
                                contentDescription = "واتساب",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "واتساب",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    if (matchmaker.phone.isNotBlank()) {
                        Surface(
                            onClick = { dialPhone(context, matchmaker.phone) },
                            shape = RoundedCornerShape(14.dp),
                            color = PastelSecondaryBg,
                            border = BorderStroke(1.2.dp, PastelSecondaryBorder),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Call,
                                    contentDescription = "اتصال",
                                    tint = PastelSecondaryText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Pay Matchmaker Fee Button (Google Play Billing - khataba_fee)
                Button(
                    onClick = onPayFeeClick,
                    enabled = !isPayingFee,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PastelVerifyBg,
                        contentColor = PastelVerifyText,
                        disabledContainerColor = PastelVerifyBg.copy(alpha = 0.6f),
                        disabledContentColor = PastelVerifyText.copy(alpha = 0.6f)
                    ),
                    border = BorderStroke(1.5.dp, PastelVerifyBorder),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("pay_matchmaker_fee_card_btn_${matchmaker.id}")
                ) {
                    if (isPayingFee) {
                        CircularProgressIndicator(
                            color = PastelVerifyText,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "جاري فتح نظام الدفع...",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = PastelVerifyText
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Payment,
                            contentDescription = "دفع أتعاب الخطابة",
                            tint = PastelVerifyText,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "دفع أتعاب الخطابة",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = PastelVerifyText
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun KhatabaFeePaymentConfirmedDialog(
    matchmakerName: String,
    matchmakerWhatsapp: String,
    orderId: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val resolvedOrderId = orderId.ifBlank { "GPA.KHATABA-FEE" }
    val resolvedName = matchmakerName.ifBlank { "الخطابة المعتمدة" }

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
                    contentDescription = "تم دفع أتعاب الخطابة",
                    tint = PastelVerifyText,
                    modifier = Modifier.size(34.dp)
                )
            }
        },
        title = {
            Text(
                text = "تأكيد دفع أتعاب الخطابة",
                fontSize = 18.sp,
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
                    text = "تم دفع أتعاب الخطابة بنجاح! اضغط بالأسفل لإرسال إيصال الدفع للخطابة عبر واتساب.",
                    fontSize = 13.5.sp,
                    color = PastelSecondaryText,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Official Receipt Box with Matchmaker Name & Google Play Order ID
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = InputBackground,
                    border = BorderStroke(1.2.dp, CardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirmed_fee_order_id_box")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "اسم الخطابة: $resolvedName",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "رقم عملية الدفع الرسمي من قوقل (Order ID):",
                            fontSize = 11.5.sp,
                            color = TextSecondary,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = resolvedOrderId,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = ModernPurpleDark,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Note under the receipt for the matchmaker regarding Administration Support WhatsApp (+966556164209)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PastelEditBg,
                    border = BorderStroke(1.dp, PastelEditBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fee_admin_support_note_box")
                ) {
                    Text(
                        text = "ملاحظة للخطابة: تستطيع الخطابة توجيه رسالة الإيصال هذه إلى واتساب دعم الإدارة (+966556164209) لصرف المبلغ لها بعد التحقق من رقم العملية.",
                        fontSize = 11.5.sp,
                        color = PastelEditText,
                        lineHeight = 18.sp,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = {
                        val targetPhone = matchmakerWhatsapp.ifBlank { "+966556164209" }
                        val receiptMessage = "السلام عليكم، قمت بدفع أتعاب الخطابة عبر التطبيق للخطابة ($resolvedName)، وهذا رقم إيصال الدفع الرسمي من متجر قوقل لتسليمه للإدارة واستلام مستحقاتك: ($resolvedOrderId)"
                        openWhatsApp(
                            context = context,
                            phone = targetPhone,
                            text = receiptMessage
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
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("send_fee_receipt_whatsapp_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Chat,
                        contentDescription = "إرسال الإيصال للخطابة عبر واتساب",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "إرسال الإيصال للخطابة عبر واتساب",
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
                modifier = Modifier.testTag("close_fee_payment_dialog_btn")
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

fun openWhatsApp(context: Context, phone: String, text: String) {
    try {
        val cleanPhone = phone
            .trim()
            .replace("+", "")
            .replace(" ", "")
            .replace("-", "")
            .let { if (it.startsWith("00")) it.removePrefix("00") else it }
        val encodedText = Uri.encode(text)
        val uri = Uri.parse("https://wa.me/$cleanPhone?text=$encodedText")
        val intent = Intent(Intent.ACTION_VIEW, uri)
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "تعذر فتح تطبيق واتساب: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

fun dialPhone(context: Context, phone: String) {
    try {
        val intent = Intent(Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:$phone")
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "تعذر بدء الاتصال: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

fun shareListing(context: Context, item: ListingWithMatchmaker) {
    try {
        val currentAppName = com.example.data.remote.FirestoreSyncManager.appName.value
        val l = item.listing
        val mm = item.matchmaker
        val text = buildString {
            appendLine("✨ عرض زواج - منصة $currentAppName ✨")
            appendLine("━━━━━━━━━━━━━━━━━━━")
            appendLine("📋 ${l.title}")
            appendLine("👤 الفئة: ${l.badgeDisplayText} | العمر: ${l.age} سنة")
            appendLine("📍 ${l.city} - ${l.country}")
            appendLine("💍 الحالة الاجتماعية: ${l.maritalStatus}")
            appendLine("💼 المهنة: ${l.job} | المؤهل: ${l.education}")
            if (l.tribeFamily.isNotBlank() && l.tribeFamily != "غير محدد") {
                appendLine("🏛 النسب: ${l.tribeFamily}")
            }
            appendLine()
            appendLine("🎯 المواصفات المطلوبة:")
            appendLine(l.specificationsSought)
            appendLine()
            if (mm != null) {
                appendLine("🧕 بإشراف الخطّابة المعتمدة: ${mm.fullName} (${mm.city})")
                if (mm.whatsapp.isNotBlank()) {
                    appendLine("💬 واتساب للتواصل: ${mm.whatsapp}")
                }
            }
            appendLine("━━━━━━━━━━━━━━━━━━━")
            appendLine("تطبيق $currentAppName - توفيق شرعي بالحلال والأمانة")
        }

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, l.title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(sendIntent, "مشاركة عرض الزواج عبر:"))
    } catch (e: Exception) {
        Toast.makeText(context, "تعذر مشاركة العرض", Toast.LENGTH_SHORT).show()
    }
}
