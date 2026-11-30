package com.kosin.app.core.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.core.util.TenantAvatarUtils

/**
 * Komponen foto profil penghuni kos yang menampilkan foto asli bila tersedia
 * dan fallback inisial nama penghuni secara otomatis.
 */
@Composable
fun TenantAvatarBadge(
    name: String,
    avatarUrl: String?,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    backgroundColor: Color = Color(0xFFF1EBFF),
    borderColor: Color? = Color(0x4D5B3CEE),
    borderWidth: Dp = 1.dp,
    textColor: Color = Color(0xFF5B3CEE),
    fontSize: TextUnit = 17.sp
) {
    val context = LocalContext.current
    val remoteUrl = remember(avatarUrl) {
        TenantAvatarUtils.normalizeRemoteAvatarUrl(avatarUrl)
    }
    val initial = remember(name) {
        name.trim().take(1).uppercase().ifBlank { "P" }
    }

    val boxModifier = modifier
        .size(size)
        .clip(CircleShape)
        .background(backgroundColor)
        .let { base ->
            if (borderColor != null && borderWidth > 0.dp) {
                base.border(borderWidth, borderColor, CircleShape)
            } else {
                base
            }
        }

    Box(
        modifier = boxModifier,
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial,
            fontFamily = PlusJakartaSansFamily,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            color = textColor
        )

        if (remoteUrl != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(remoteUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = "Foto profil $name",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
    }
}
