package com.kosin.app.core.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.request.ImageRequest
import com.kosin.app.core.theme.PlusJakartaSansFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private val ProofAccentPurple = Color(0xFF6C5CE7)
private val ProofMutedText = Color(0xFF6B6785)

private sealed interface DecodedProofState {
    data object Loading : DecodedProofState
    data class Success(val bitmap: ImageBitmap) : DecodedProofState
    data object Error : DecodedProofState
}

/**
 * Menampilkan gambar bukti transfer baik dari data URI Base64 (`data:image/...;base64,...`),
 * path file lokal (`file://...`), maupun URL remote (`https://...`).
 */
@Composable
fun ProofImageDisplay(
    proofUrl: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    isThumbnail: Boolean = false,
    emptyMessage: String = "Belum ada foto bukti pembayaran"
) {
    val cleanUrl = proofUrl?.trim().orEmpty()
    if (cleanUrl.isBlank()) {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            if (isThumbnail) {
                Icon(
                    imageVector = Icons.Default.ReceiptLong,
                    contentDescription = contentDescription,
                    tint = ProofAccentPurple.copy(alpha = 0.65f),
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ReceiptLong,
                        contentDescription = null,
                        tint = ProofAccentPurple.copy(alpha = 0.65f),
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = emptyMessage,
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = ProofMutedText,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        return
    }

    if (cleanUrl.startsWith("data:image/", ignoreCase = true) && cleanUrl.contains(";base64,")) {
        val decodedState by produceState<DecodedProofState>(
            initialValue = DecodedProofState.Loading,
            key1 = cleanUrl
        ) {
            value = withContext(Dispatchers.Default) {
                runCatching {
                    val base64Part = cleanUrl.substringAfter(";base64,", missingDelimiterValue = "")
                    if (base64Part.isBlank()) return@runCatching DecodedProofState.Error
                    val bytes = Base64.decode(base64Part, Base64.DEFAULT)
                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                    if (bitmap != null) DecodedProofState.Success(bitmap) else DecodedProofState.Error
                }.getOrDefault(DecodedProofState.Error)
            }
        }
        when (val state = decodedState) {
            is DecodedProofState.Success -> {
                Image(
                    bitmap = state.bitmap,
                    contentDescription = contentDescription,
                    contentScale = contentScale,
                    modifier = modifier
                )
            }
            is DecodedProofState.Loading -> {
                Box(modifier = modifier, contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(if (isThumbnail) 18.dp else 28.dp),
                        strokeWidth = 2.dp,
                        color = ProofAccentPurple
                    )
                }
            }
            is DecodedProofState.Error -> {
                ProofErrorPlaceholder(
                    contentDescription = contentDescription,
                    isThumbnail = isThumbnail,
                    modifier = modifier
                )
            }
        }
        return
    }

    val context = LocalContext.current
    val resolvedModel: Any = remember(cleanUrl) {
        if (cleanUrl.startsWith("file://")) {
            File(cleanUrl.removePrefix("file://"))
        } else {
            cleanUrl
        }
    }
    var painterState by remember(cleanUrl) {
        mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty)
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(resolvedModel)
                .crossfade(true)
                .build(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            onState = { painterState = it },
            modifier = Modifier.fillMaxSize()
        )
        when (painterState) {
            is AsyncImagePainter.State.Loading -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(if (isThumbnail) 18.dp else 28.dp),
                    strokeWidth = 2.dp,
                    color = ProofAccentPurple
                )
            }
            is AsyncImagePainter.State.Error -> {
                ProofErrorPlaceholder(
                    contentDescription = contentDescription,
                    isThumbnail = isThumbnail,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> Unit
        }
    }
}

@Composable
private fun ProofErrorPlaceholder(
    contentDescription: String,
    isThumbnail: Boolean,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (isThumbnail) {
            Icon(
                imageVector = Icons.Default.BrokenImage,
                contentDescription = contentDescription,
                tint = ProofMutedText,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.BrokenImage,
                    contentDescription = null,
                    tint = ProofMutedText,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = "Foto bukti pembayaran tidak dapat dimuat.",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = ProofMutedText,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
