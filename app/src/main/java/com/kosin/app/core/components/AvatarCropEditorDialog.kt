package com.kosin.app.core.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect as ComposeRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.kosin.app.core.theme.KosinPrimary
import com.kosin.app.core.theme.KosinPrimaryLight
import com.kosin.app.core.theme.KosinPrimaryLighter
import com.kosin.app.core.theme.KosinTextPrimary
import com.kosin.app.core.theme.KosinTextSecondary
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.core.util.ImageUploadHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Bottom Sheet pilihan sumber foto profil modern sebagai pengganti pop-up dialog standar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AvatarSourcePickerSheet(
    currentAvatarUrl: String?,
    onDismiss: () -> Unit,
    onPickGallery: () -> Unit,
    onTakeCamera: () -> Unit,
    onRemoveAvatar: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(KosinPrimaryLight)
                        .border(1.5.dp, KosinPrimary.copy(alpha = 0.25f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (!currentAvatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = currentAvatarUrl,
                            contentDescription = "Foto Profil Saat Ini",
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = KosinPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ubah Foto Profil",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = KosinTextPrimary
                    )
                    Text(
                        text = "Pilih gambar lalu atur ukuran & crop agar pas di profil.",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.sp,
                        color = KosinTextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            AvatarActionOptionCard(
                icon = Icons.Default.PhotoLibrary,
                iconBg = KosinPrimaryLight,
                iconTint = KosinPrimary,
                title = "Pilih dari Galeri",
                subtitle = "Ambil foto tersimpan lalu potong & sesuaikan posisi",
                onClick = onPickGallery
            )

            AvatarActionOptionCard(
                icon = Icons.Default.CameraAlt,
                iconBg = Color(0xFFE0F2FE),
                iconTint = Color(0xFF0284C7),
                title = "Ambil dari Kamera",
                subtitle = "Potret langsung lalu atur crop lingkaran",
                onClick = onTakeCamera
            )

            if (!currentAvatarUrl.isNullOrBlank() && onRemoveAvatar != null) {
                AvatarActionOptionCard(
                    icon = Icons.Default.DeleteOutline,
                    iconBg = Color(0xFFFEE2E2),
                    iconTint = Color(0xFFDC2626),
                    title = "Hapus Foto Profil",
                    subtitle = "Kembalikan ke avatar ikon bawaan akun",
                    titleColor = Color(0xFFDC2626),
                    onClick = onRemoveAvatar
                )
            }
        }
    }
}

@Composable
private fun AvatarActionOptionCard(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    titleColor: Color = KosinTextPrimary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(KosinPrimaryLighter.copy(alpha = 0.55f))
            .border(1.dp, Color(0xFFEAE5FC), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = titleColor
            )
            Text(
                text = subtitle,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 11.5.sp,
                color = KosinTextSecondary
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = Color(0xFF94A3B8),
            modifier = Modifier.size(18.dp)
        )
    }
}

/**
 * Editor Full-Screen Foto Profil: mendukung pinch/slider zoom (1x-4x), geser (pan), putar 90 derajat,
 * masking lingkaran presisi, dan ekspor bitmap 512x512 px sesuai area yang terlihat.
 */
@Composable
fun AvatarCropEditorDialog(
    sourceUri: Uri,
    onDismiss: () -> Unit,
    onCropConfirmed: (croppedUri: Uri) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var baseBitmap by remember(sourceUri) { mutableStateOf<Bitmap?>(null) }
    var loadError by remember(sourceUri) { mutableStateOf<String?>(null) }
    var rotationDegrees by remember(sourceUri) { mutableIntStateOf(0) }
    var zoomScale by remember(sourceUri) { mutableFloatStateOf(1f) }
    var offsetX by remember(sourceUri) { mutableFloatStateOf(0f) }
    var offsetY by remember(sourceUri) { mutableFloatStateOf(0f) }
    var isExporting by remember { mutableStateOf(false) }

    LaunchedEffect(sourceUri) {
        loadError = null
        val decoded = withContext(Dispatchers.IO) {
            decodeOrientedBitmap(context, sourceUri, maxDim = 1600)
        }
        if (decoded == null) {
            loadError = "Foto tidak dapat dimuat. Silakan pilih gambar lain."
        } else {
            baseBitmap = decoded
        }
    }

    val orientedBitmap = remember(baseBitmap, rotationDegrees) {
        val src = baseBitmap ?: return@remember null
        if (rotationDegrees % 360 == 0) src else rotateBitmap(src, rotationDegrees.toFloat())
    }

    Dialog(
        onDismissRequest = { if (!isExporting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF141126))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Area Kanvas Crop Lingkaran
            var viewportPx by remember { mutableFloatStateOf(0f) }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { if (!isExporting) onDismiss() },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Batal",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Atur Foto Profil",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Color.White
                    )
                    Text(
                        text = "Geser, cubit untuk perbesar, atau putar",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.sp,
                        color = Color(0xFFC4B5FD)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (orientedBitmap != null && !isExporting) KosinPrimary else Color.White.copy(alpha = 0.2f)
                        )
                        .clickable(enabled = orientedBitmap != null && !isExporting) {
                            val bmp = orientedBitmap ?: return@clickable
                            isExporting = true
                            coroutineScope.launch {
                                val savedUri = withContext(Dispatchers.IO) {
                                    exportCroppedSquareAvatar(
                                        context = context,
                                        bitmap = bmp,
                                        zoomScale = zoomScale,
                                        offsetX = offsetX,
                                        offsetY = offsetY,
                                        viewportSizePx = viewportPx
                                    )
                                }
                                isExporting = false
                                if (savedUri != null) {
                                    onCropConfirmed(savedUri)
                                } else {
                                    loadError = "Gagal memotong foto. Silakan coba lagi."
                                }
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Pakai",
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                when {
                    loadError != null -> {
                        Text(
                            text = loadError.orEmpty(),
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 13.sp,
                            color = Color(0xFFFCA5A5)
                        )
                    }
                    orientedBitmap == null -> {
                        CircularProgressIndicator(color = Color(0xFFA78BFA))
                    }
                    else -> {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0xFF0C0A18))
                        ) {
                            val density = LocalDensity.current
                            val boxSizePx = with(density) { maxWidth.toPx() }
                            viewportPx = boxSizePx

                            val bmpW = orientedBitmap.width.toFloat().coerceAtLeast(1f)
                            val bmpH = orientedBitmap.height.toFloat().coerceAtLeast(1f)
                            val baseScale = max(boxSizePx / bmpW, boxSizePx / bmpH)
                            val renderedW = bmpW * baseScale
                            val renderedH = bmpH * baseScale

                            fun clampOffset(rawX: Float, rawY: Float, zoom: Float): Offset {
                                val maxX = max(0f, (renderedW * zoom - boxSizePx) / 2f)
                                val maxY = max(0f, (renderedH * zoom - boxSizePx) / 2f)
                                return Offset(
                                    x = rawX.coerceIn(-maxX, maxX),
                                    y = rawY.coerceIn(-maxY, maxY)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(orientedBitmap, boxSizePx) {
                                        detectTransformGestures { _, pan, zoom, _ ->
                                            val newZoom = (zoomScale * zoom).coerceIn(1f, 4f)
                                            val clamped = clampOffset(offsetX + pan.x, offsetY + pan.y, newZoom)
                                            zoomScale = newZoom
                                            offsetX = clamped.x
                                            offsetY = clamped.y
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = orientedBitmap.asImageBitmap(),
                                    contentDescription = "Pratinjau Crop Foto",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = zoomScale
                                            scaleY = zoomScale
                                            translationX = offsetX
                                            translationY = offsetY
                                        }
                                )

                                // Masking overlay gelap + lubang lingkaran presisi + grid halus
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                ) {
                                    val w = size.width
                                    val h = size.height
                                    val radius = minOf(w, h) / 2f
                                    val center = Offset(w / 2f, h / 2f)

                                    drawRect(color = Color.Black.copy(alpha = 0.58f))
                                    drawCircle(
                                        color = Color.Transparent,
                                        radius = radius - 1.dp.toPx(),
                                        center = center,
                                        blendMode = BlendMode.Clear
                                    )
                                    drawCircle(
                                        color = Color.White.copy(alpha = 0.92f),
                                        radius = radius - 1.dp.toPx(),
                                        center = center,
                                        style = Stroke(width = 2.dp.toPx())
                                    )

                                    // Grid aturan sepertiga di dalam lingkaran
                                    val circlePath = Path().apply {
                                        addOval(ComposeRect(Offset(center.x - radius, center.y - radius), Size(radius * 2f, radius * 2f)))
                                    }
                                    drawPath(
                                        path = circlePath,
                                        color = Color.White.copy(alpha = 0.12f),
                                        style = Stroke(width = 0.8.dp.toPx())
                                    )
                                    val thirdW = w / 3f
                                    val thirdH = h / 3f
                                    drawLine(Color.White.copy(alpha = 0.18f), Offset(thirdW, 0f), Offset(thirdW, h), strokeWidth = 0.7.dp.toPx())
                                    drawLine(Color.White.copy(alpha = 0.18f), Offset(thirdW * 2f, 0f), Offset(thirdW * 2f, h), strokeWidth = 0.7.dp.toPx())
                                    drawLine(Color.White.copy(alpha = 0.18f), Offset(0f, thirdH), Offset(w, thirdH), strokeWidth = 0.7.dp.toPx())
                                    drawLine(Color.White.copy(alpha = 0.18f), Offset(0f, thirdH * 2f), Offset(w, thirdH * 2f), strokeWidth = 0.7.dp.toPx())
                                }
                            }
                        }
                    }
                }
            }

            // Panel Kontrol Bawah: Zoom Slider, Putar 90°, Reset, & Info Output
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                    .background(Color(0xFF1F1B3A))
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Perbesar (${(zoomScale * 100).roundToInt()}%)",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                        color = Color.White
                    )
                    Text(
                        text = "Output: 512 × 512 px • Sudut ${rotationDegrees % 360}°",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.sp,
                        color = Color(0xFFC4B5FD)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            val nextZoom = (zoomScale - 0.25f).coerceIn(1f, 4f)
                            zoomScale = nextZoom
                            val bmp = orientedBitmap
                            if (bmp != null && viewportPx > 0f) {
                                val bs = max(viewportPx / bmp.width.toFloat(), viewportPx / bmp.height.toFloat())
                                val mx = max(0f, (bmp.width * bs * nextZoom - viewportPx) / 2f)
                                val my = max(0f, (bmp.height * bs * nextZoom - viewportPx) / 2f)
                                offsetX = offsetX.coerceIn(-mx, mx)
                                offsetY = offsetY.coerceIn(-my, my)
                            }
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Perkecil", tint = Color.White)
                    }

                    Slider(
                        value = zoomScale,
                        onValueChange = { nextZoom ->
                            zoomScale = nextZoom
                            val bmp = orientedBitmap
                            if (bmp != null && viewportPx > 0f) {
                                val bs = max(viewportPx / bmp.width.toFloat(), viewportPx / bmp.height.toFloat())
                                val mx = max(0f, (bmp.width * bs * nextZoom - viewportPx) / 2f)
                                val my = max(0f, (bmp.height * bs * nextZoom - viewportPx) / 2f)
                                offsetX = offsetX.coerceIn(-mx, mx)
                                offsetY = offsetY.coerceIn(-my, my)
                            }
                        },
                        valueRange = 1f..4f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color(0xFF8B7BFF),
                            inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(
                        onClick = { zoomScale = (zoomScale + 0.25f).coerceIn(1f, 4f) },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Perbesar", tint = Color.White)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CropToolButton(
                        icon = Icons.AutoMirrored.Filled.RotateRight,
                        label = "Putar 90°",
                        onClick = {
                            rotationDegrees = (rotationDegrees + 90) % 360
                            offsetX = 0f
                            offsetY = 0f
                        },
                        modifier = Modifier.weight(1f)
                    )

                    CropToolButton(
                        icon = Icons.Default.Refresh,
                        label = "Reset Posisi",
                        onClick = {
                            zoomScale = 1f
                            offsetX = 0f
                            offsetY = 0f
                            rotationDegrees = 0
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CropToolButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.12f))
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.5.sp,
            color = Color.White
        )
    }
}

private fun decodeOrientedBitmap(context: Context, uri: Uri, maxDim: Int = 1600): Bitmap? {
    return try {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val sample = if (boundsOpts.outWidth > 0 && boundsOpts.outHeight > 0) {
            ImageUploadHelper.calculateInSampleSize(boundsOpts, maxDim, maxDim)
        } else {
            1
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        } ?: return null

        val exifRot = try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        } catch (_: Exception) {
            0f
        }

        if (exifRot == 0f) decoded else rotateBitmap(decoded, exifRot)
    } catch (_: Exception) {
        null
    }
}

private fun rotateBitmap(source: Bitmap, degrees: Float): Bitmap {
    val matrix = Matrix().apply { postRotate(degrees) }
    return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
}

private fun exportCroppedSquareAvatar(
    context: Context,
    bitmap: Bitmap,
    zoomScale: Float,
    offsetX: Float,
    offsetY: Float,
    viewportSizePx: Float,
    outputSize: Int = 512
): Uri? {
    return try {
        val bw = bitmap.width.toFloat().coerceAtLeast(1f)
        val bh = bitmap.height.toFloat().coerceAtLeast(1f)
        val boxPx = if (viewportSizePx > 0f) viewportSizePx else minOf(bw, bh)
        val baseScale = max(boxPx / bw, boxPx / bh)
        val totalScale = (baseScale * zoomScale).coerceAtLeast(0.01f)

        val cropSide = (boxPx / totalScale).coerceIn(1f, minOf(bw, bh))
        val cropLeft = (bw / 2f - (boxPx / 2f + offsetX) / totalScale).coerceIn(0f, max(0f, bw - cropSide))
        val cropTop = (bh / 2f - (boxPx / 2f + offsetY) / totalScale).coerceIn(0f, max(0f, bh - cropSide))

        val srcRect = Rect(
            cropLeft.roundToInt(),
            cropTop.roundToInt(),
            (cropLeft + cropSide).roundToInt().coerceAtMost(bitmap.width),
            (cropTop + cropSide).roundToInt().coerceAtMost(bitmap.height)
        )
        val outBmp = Bitmap.createBitmap(outputSize, outputSize, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(outBmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(bitmap, srcRect, RectF(0f, 0f, outputSize.toFloat(), outputSize.toFloat()), paint)

        val outFile = File(context.cacheDir, "cropped_avatar_${System.currentTimeMillis()}.jpg")
        FileOutputStream(outFile).use { fos ->
            outBmp.compress(Bitmap.CompressFormat.JPEG, 92, fos)
        }
        outBmp.recycle()
        Uri.fromFile(outFile)
    } catch (_: Exception) {
        null
    }
}
