package com.kosin.app.presentation.profile

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wc
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.kosin.app.core.components.KosinLogo
import com.kosin.app.core.theme.BadgeAvailableBg
import com.kosin.app.core.theme.BadgeAvailableText
import com.kosin.app.core.theme.KosinBackground
import com.kosin.app.core.theme.KosinPrimary
import com.kosin.app.core.theme.KosinPrimaryGradientEnd
import com.kosin.app.core.theme.KosinPrimaryLight
import com.kosin.app.core.theme.KosinPrimaryLighter
import com.kosin.app.core.theme.KosinTextPrimary
import com.kosin.app.core.theme.KosinTextSecondary
import com.kosin.app.core.theme.KosinWhatsApp
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.core.util.PasswordValidator
import com.kosin.app.core.util.PhoneValidator
import com.kosin.app.data.model.UserProfile

private val ModalBorder = Color(0xFFEAE5FC)
private val ModalDivider = Color(0xFFF3EFFE)

@Composable
private fun SmoothFullFrameDialog(
    canDismiss: Boolean = true,
    onDismiss: () -> Unit,
    content: @Composable (requestDismiss: () -> Unit) -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { visible = true }

    fun requestDismiss() {
        if (!canDismiss || !visible) return
        visible = false
        scope.launch {
            delay(200)
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = { requestDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 14 },
            exit = fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { it / 14 }
        ) {
            content(::requestDismiss)
        }
    }
}

@Composable
private fun ModalFrameTopBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(KosinPrimaryLighter)
                    .border(1.dp, ModalBorder, CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali",
                    tint = KosinTextPrimary,
                    modifier = Modifier.size(19.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = KosinTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.5.sp,
                        color = KosinTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
    HorizontalDivider(color = ModalDivider, thickness = 1.dp)
}

@Composable
private fun ModalSectionCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(22.dp), spotColor = Color(0x146C5CE7)),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, ModalBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun DetailInfoRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(KosinPrimaryLight),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = KosinPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 11.sp,
                color = KosinTextSecondary
            )
            Text(
                text = value,
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp,
                color = KosinTextPrimary
            )
        }
    }
}

/**
 * 1. Frame Informasi Akun & Pengaturan (dibuka dari ikon gerigi maupun menu Informasi Akun).
 */
@Composable
fun AccountInfoFullFrame(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onOpenChangePassword: () -> Unit,
    onOpenNotifPrivacy: () -> Unit
) {
    SmoothFullFrameDialog(onDismiss = onDismiss) { requestDismiss ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(KosinBackground)
                .navigationBarsPadding()
        ) {
            ModalFrameTopBar(
                title = "Informasi Akun",
                subtitle = "Detail profil dan pengaturan keamanan akun",
                onBack = requestDismiss
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Kartu Ringkas Profil
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(KosinPrimary, KosinPrimaryGradientEnd)
                                )
                            )
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .border(2.dp, Color.White.copy(alpha = 0.6f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!profile.avatarUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = profile.avatarUrl,
                                        contentDescription = profile.fullName,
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
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.fullName.ifBlank { "Pengguna KOSIN" },
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = profile.email.ifBlank { "-" },
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.9f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Color.White.copy(alpha = 0.22f))
                                        .padding(horizontal = 9.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = if (profile.isOwner) "Akun Pemilik & Umum" else "Akun Aktif KOSIN",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.5.sp,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                // Kartu Data Diri
                item {
                    ModalSectionCard {
                        Text(
                            text = "Data Diri Terdaftar",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = KosinTextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        DetailInfoRow(Icons.Default.Person, "Nama Lengkap", profile.fullName.ifBlank { "-" })
                        HorizontalDivider(color = ModalDivider, thickness = 1.dp)
                        DetailInfoRow(Icons.Default.Email, "Alamat Email", profile.email.ifBlank { "-" })
                        HorizontalDivider(color = ModalDivider, thickness = 1.dp)
                        DetailInfoRow(Icons.Default.Phone, "No. WhatsApp / HP", profile.phone.ifBlank { "-" })
                        HorizontalDivider(color = ModalDivider, thickness = 1.dp)
                        DetailInfoRow(Icons.Default.Wc, "Jenis Kelamin", profile.gender.ifBlank { "-" })
                    }
                }

                // Kartu Keamanan & Pintasan Pengaturan
                item {
                    ModalSectionCard {
                        Text(
                            text = "Keamanan & Preferensi",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = KosinTextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(KosinPrimaryLighter.copy(alpha = 0.6f))
                                .clickable(onClick = onOpenChangePassword)
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(KosinPrimaryLight),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = KosinPrimary, modifier = Modifier.size(18.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Ubah Kata Sandi", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = KosinTextPrimary)
                                Text("Perbarui kata sandi dengan verifikasi ulang aman", fontFamily = PlusJakartaSansFamily, fontSize = 11.5.sp, color = KosinTextSecondary)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color(0xFF94A3B8))
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(KosinPrimaryLighter.copy(alpha = 0.6f))
                                .clickable(onClick = onOpenNotifPrivacy)
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(KosinPrimaryLight),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = KosinPrimary, modifier = Modifier.size(18.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Notifikasi & Privasi", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = KosinTextPrimary)
                                Text("Kelola pemberitahuan kos & proteksi data", fontFamily = PlusJakartaSansFamily, fontSize = 11.5.sp, color = KosinTextSecondary)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color(0xFF94A3B8))
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(BadgeAvailableBg.copy(alpha = 0.55f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = BadgeAvailableText, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Data sensitif dilindungi enkripsi AES-256-GCM Android Keystore.",
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.5.sp,
                                color = BadgeAvailableText
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 2. Frame Ubah Kata Sandi Modern dengan tombol mata & validasi real-time PasswordValidator.
 */
@Composable
fun ChangePasswordFullFrame(
    onDismiss: () -> Unit,
    onSubmitChangePassword: (oldPwd: String, newPwd: String, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit,
    onPasswordUpdated: () -> Unit
) {
    var oldPwd by remember { mutableStateOf("") }
    var newPwd by remember { mutableStateOf("") }
    var confirmPwd by remember { mutableStateOf("") }
    var showOld by remember { mutableStateOf(false) }
    var showNew by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val validation = remember(newPwd) { PasswordValidator.validate(newPwd) }

    SmoothFullFrameDialog(
        canDismiss = !isSubmitting,
        onDismiss = onDismiss
    ) { requestDismiss ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(KosinBackground)
                .navigationBarsPadding()
        ) {
            ModalFrameTopBar(
                title = "Ubah Kata Sandi",
                subtitle = "Gunakan kata sandi kuat untuk keamanan akun",
                onBack = requestDismiss
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    ModalSectionCard {
                        StyledPasswordInput(
                            label = "Kata Sandi Lama",
                            value = oldPwd,
                            onValueChange = { oldPwd = it; errorMsg = null },
                            placeholder = "Masukkan kata sandi saat ini",
                            visible = showOld,
                            onToggleVisible = { showOld = !showOld }
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        StyledPasswordInput(
                            label = "Kata Sandi Baru",
                            value = newPwd,
                            onValueChange = { newPwd = it; errorMsg = null },
                            placeholder = "Buat kata sandi baru yang kuat",
                            visible = showNew,
                            onToggleVisible = { showNew = !showNew }
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        StyledPasswordInput(
                            label = "Konfirmasi Kata Sandi Baru",
                            value = confirmPwd,
                            onValueChange = { confirmPwd = it; errorMsg = null },
                            placeholder = "Ulangi kata sandi baru",
                            visible = showConfirm,
                            onToggleVisible = { showConfirm = !showConfirm }
                        )
                    }
                }

                item {
                    ModalSectionCard {
                        Text(
                            text = "Syarat Kata Sandi Baru",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = KosinTextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        PasswordRuleCheckRow("Minimal 8 karakter", validation.hasMinLength)
                        PasswordRuleCheckRow("Mengandung huruf kapital (A-Z)", validation.hasUppercase)
                        PasswordRuleCheckRow("Mengandung huruf kecil (a-z)", validation.hasLowercase)
                        PasswordRuleCheckRow("Mengandung angka (0-9)", validation.hasDigit)
                        PasswordRuleCheckRow("Mengandung simbol (!@#$%^&*)", validation.hasSpecialChar)
                    }
                }

                if (!errorMsg.isNullOrBlank()) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFFEBEE))
                                .border(1.dp, Color(0xFFFFCDD2), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
                            Text(
                                text = errorMsg.orEmpty(),
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.sp,
                                color = Color(0xFFB91C1C),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Button(
                    onClick = {
                        when {
                            oldPwd.isBlank() -> errorMsg = "Kata sandi lama wajib diisi."
                            !validation.isValid -> errorMsg = validation.errorMessage ?: "Kata sandi baru belum memenuhi ketentuan."
                            newPwd != confirmPwd -> errorMsg = "Konfirmasi kata sandi baru tidak cocok."
                            else -> {
                                isSubmitting = true
                                errorMsg = null
                                onSubmitChangePassword(
                                    oldPwd,
                                    newPwd,
                                    {
                                        isSubmitting = false
                                        onPasswordUpdated()
                                    },
                                    { err ->
                                        isSubmitting = false
                                        errorMsg = err
                                    }
                                )
                            }
                        }
                    },
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(25.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = KosinPrimary)
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
                    } else {
                        Text(
                            text = "Simpan Kata Sandi Baru",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StyledPasswordInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    visible: Boolean,
    onToggleVisible: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = KosinTextPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(KosinPrimaryLighter.copy(alpha = 0.45f))
                .border(1.dp, ModalBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = KosinPrimary, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(placeholder, fontFamily = PlusJakartaSansFamily, fontSize = 12.5.sp, color = KosinTextSecondary)
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    textStyle = TextStyle(
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = KosinTextPrimary
                    ),
                    cursorBrush = SolidColor(KosinPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            IconButton(onClick = onToggleVisible, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = if (visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                    contentDescription = null,
                    tint = KosinTextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun PasswordRuleCheckRow(label: String, isMet: Boolean) {
    Row(
        modifier = Modifier.padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(if (isMet) Color(0xFF16A34A) else Color(0xFFCBD5E1)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
        }
        Text(
            text = label,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 12.sp,
            color = if (isMet) KosinTextPrimary else KosinTextSecondary,
            fontWeight = if (isMet) FontWeight.Medium else FontWeight.Normal
        )
    }
}

/**
 * 3. Frame Pengaturan Notifikasi & Privasi Modern.
 */
@Composable
fun NotificationPrivacyFullFrame(
    notifInquiryEnabled: Boolean,
    notifPromoEnabled: Boolean,
    onInquiryToggle: (Boolean) -> Unit,
    onPromoToggle: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    SmoothFullFrameDialog(onDismiss = onDismiss) { requestDismiss ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(KosinBackground)
                .navigationBarsPadding()
        ) {
            ModalFrameTopBar(
                title = "Notifikasi & Privasi",
                subtitle = "Kelola pemberitahuan dan perlindungan akun",
                onBack = requestDismiss
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    ModalSectionCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.NotificationsNone, contentDescription = null, tint = KosinPrimary, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Preferensi Pemberitahuan",
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = KosinTextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        NotificationToggleRow(
                            title = "Pembaruan Status & Hunian Kos",
                            subtitle = "Pemberitahuan mengenai konfirmasi kamar, tagihan sewa, dan respon pengelola.",
                            checked = notifInquiryEnabled,
                            onCheckedChange = onInquiryToggle
                        )
                        HorizontalDivider(color = ModalDivider, thickness = 1.dp)
                        NotificationToggleRow(
                            title = "Ketersediaan Kamar & Kos Baru",
                            subtitle = "Info terbaru kos baru terdaftar dan rekomendasi kos dekat kampus Madiun.",
                            checked = notifPromoEnabled,
                            onCheckedChange = onPromoToggle
                        )
                    }
                }

                item {
                    ModalSectionCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = KosinPrimary, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Perlindungan Data & Privasi",
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = KosinTextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        PrivacyBulletRow("Enkripsi Lokal AES-256-GCM", "Sesi dan identitas sensitif diamankan dengan Android Keystore.")
                        Spacer(modifier = Modifier.height(8.dp))
                        PrivacyBulletRow("Kontrol Akses UID Firestore", "Data akun, bukti pembayaran, dan dokumen hanya dapat diakses pihak berwenang.")
                        Spacer(modifier = Modifier.height(8.dp))
                        PrivacyBulletRow("Privasi Dokumen Pemilik", "Foto KYC disimpan terenkripsi privat di perangkat dan tidak dipublikasikan ke daftar kos.")
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Button(
                    onClick = onSave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(25.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = KosinPrimary)
                ) {
                    Text(
                        text = "Simpan Pengaturan",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = KosinTextPrimary)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, fontFamily = PlusJakartaSansFamily, fontSize = 11.5.sp, color = KosinTextSecondary, lineHeight = 16.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = KosinPrimary)
        )
    }
}

@Composable
private fun PrivacyBulletRow(title: String, desc: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF15A06A), modifier = Modifier.padding(top = 2.dp).size(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, color = KosinTextPrimary)
            Text(desc, fontFamily = PlusJakartaSansFamily, fontSize = 11.5.sp, color = KosinTextSecondary, lineHeight = 16.sp)
        }
    }
}

private data class FaqItem(val question: String, val answer: String)

private val kosinFaqItems = listOf(
    FaqItem(
        "Bagaimana cara mencari kos terdekat dari kampus di Madiun?",
        "Di halaman Beranda, ketuk tab 'Dekat Kampus' lalu pilih kampus tujuan di panel 'Pilih Kampus di Madiun' (mendukung UNIPMA, PNM, PNM Kampus 2, UNMER, Univ. Bhakti Hasta Mulia, UKWMS Madiun, dan UMMAD). Anda juga bisa membuka tab Katalog atau Peta untuk filter lebih lanjut."
    ),
    FaqItem(
        "Bagaimana cara masuk ke menu Kos yang Saya Huni?",
        "Buka menu Profil -> 'Kos yang Saya Huni', lalu masukkan 8 digit Kode Kamar unik yang diberikan oleh pemilik kos. Setelah terhubung sekali, akun Anda akan mengingat kamar tersebut otomatis meski logout lalu login kembali."
    ),
    FaqItem(
        "Bagaimana cara mendaftar sebagai Pemilik / Pengelola Kos?",
        "Ketuk tombol 'Daftar Sebagai Pemilik Kos' di halaman Profil, lalu lengkapi 3 tahap pendaftaran (data diri & NIK terenkripsi, info properti kos, dan rekening penerimaan sewa). Anda kemudian dapat menambah kamar, membuat kode undangan, dan memverifikasi tagihan."
    ),
    FaqItem(
        "Mengapa foto profil penghuni muncul di akun pemilik kos?",
        "KOSIN menyinkronkan foto profil Anda secara otomatis agar pemilik kos mudah mengenali penghuni di daftar kamar, verifikasi tagihan, laporan pengaduan, dan layar Hubungi Penghuni."
    ),
    FaqItem(
        "Bagaimana cara menghubungi pemilik kos atau layanan bantuan?",
        "Pada halaman Detail Kos tersedia tombol 'Hubungi Pemilik' yang terhubung langsung ke WhatsApp pemilik kos. Untuk bantuan teknis aplikasi, gunakan tombol 'Chat CS KOSIN' di bawah halaman ini."
    )
)

/**
 * 4. Frame Pusat Bantuan & FAQ Modern dengan Accordion + Kontak WhatsApp CS KOSIN.
 */
@Composable
fun HelpFaqFullFrame(
    onDismiss: () -> Unit,
    onContactCsWhatsApp: () -> Unit
) {
    var expandedIndex by remember { mutableIntStateOf(0) }

    SmoothFullFrameDialog(onDismiss = onDismiss) { requestDismiss ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(KosinBackground)
                .navigationBarsPadding()
        ) {
            ModalFrameTopBar(
                title = "Pusat Bantuan & FAQ",
                subtitle = "Pertanyaan umum & dukungan CS KOSIN Madiun",
                onBack = requestDismiss
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(Brush.horizontalGradient(listOf(KosinPrimary, KosinPrimaryGradientEnd)))
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.HeadsetMic, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Butuh Panduan Cepat?",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = Color.White
                                )
                                Text(
                                    text = "Temukan jawaban seputar pencarian kos, penghuni, dan pengelolaan properti.",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 11.5.sp,
                                    color = Color.White.copy(alpha = 0.9f),
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }

                itemsIndexed(kosinFaqItems) { idx, item ->
                    val expanded = expandedIndex == idx
                    val arrowRot by animateFloatAsState(
                        targetValue = if (expanded) 180f else 0f,
                        label = "faq_arrow_rot"
                    )
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(elevation = 1.dp, shape = RoundedCornerShape(18.dp), spotColor = Color(0x126C5CE7))
                            .clickable { expandedIndex = if (expanded) -1 else idx },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, if (expanded) KosinPrimary.copy(alpha = 0.45f) else ModalBorder)
                    ) {
                        Column(modifier = Modifier.padding(15.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = item.question,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = KosinTextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = KosinPrimary,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .rotate(arrowRot)
                                )
                            }
                            AnimatedVisibility(visible = expanded) {
                                Column {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    HorizontalDivider(color = ModalDivider, thickness = 1.dp)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = item.answer,
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 12.sp,
                                        color = KosinTextSecondary,
                                        lineHeight = 18.sp
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    ModalSectionCard {
                        Text(
                            text = "Masih Mengalami Kendala?",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = KosinTextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tim dukungan KOSIN siap membantu kendala akun, kamar, atau pendaftaran mitra setiap Senin–Jumat (08.00–17.00 WIB).",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            color = KosinTextSecondary,
                            lineHeight = 17.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onContactCsWhatsApp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = KosinWhatsApp)
                        ) {
                            Text(
                                text = "Chat CS KOSIN via WhatsApp",
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 5. Frame Tentang Aplikasi KOSIN Modern.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutKosinFullFrame(
    onDismiss: () -> Unit
) {
    SmoothFullFrameDialog(onDismiss = onDismiss) { requestDismiss ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(KosinBackground)
                .navigationBarsPadding()
        ) {
            ModalFrameTopBar(
                title = "Tentang Aplikasi KOSIN",
                subtitle = "Informasi versi & ekosistem platform",
                onBack = requestDismiss
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero Logo & Versi
                item {
                    ModalSectionCard {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            KosinLogo(size = 76.dp)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "KOSIN MADIUN",
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 19.sp,
                                color = KosinTextPrimary,
                                letterSpacing = 0.8.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(KosinPrimaryLight)
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Versi 1.0.0 • Android Native",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = KosinPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Platform pencarian rumah kos dan manajemen hunian terpadu di Kota & Kabupaten Madiun yang menghubungkan pencari kos, penghuni aktif, dan pemilik kos secara real-time.",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.5.sp,
                                color = KosinTextSecondary,
                                textAlign = TextAlign.Center,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }

                // 3 Peran Ekosistem
                item {
                    ModalSectionCard {
                        Text(
                            text = "Ekosistem 3 Peran Terintegrasi",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = KosinTextPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        DetailInfoRow(Icons.Default.Home, "Pencari Kos (Umum)", "Cari kos per kampus Madiun, filter fasilitas, lihat peta OSMDroid, & hubungi pemilik.")
                        HorizontalDivider(color = ModalDivider, thickness = 1.dp)
                        DetailInfoRow(Icons.Default.Apartment, "Penghuni Kos Aktif", "Pantau rincian kamar, kirim bukti pembayaran tagihan, dan ajukan pengaduan fasilitas.")
                        HorizontalDivider(color = ModalDivider, thickness = 1.dp)
                        DetailInfoRow(Icons.Default.Info, "Pemilik / Pengelola Kos", "Kelola properti & kamar, kode undangan unik, verifikasi bayar, dan kontak penghuni.")
                    }
                }

                // 7 Kampus Madiun
                item {
                    ModalSectionCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.School, contentDescription = null, tint = KosinPrimary, modifier = Modifier.size(19.dp))
                            Text(
                                text = "Pemetaan 7 Kampus Madiun",
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = KosinTextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "UNIPMA",
                                "Politeknik Negeri Madiun",
                                "PNM Kampus 2",
                                "UNMER Madiun",
                                "Univ. Bhakti Hasta Mulia",
                                "UKWMS Madiun",
                                "UMMAD"
                            ).forEach { campus ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(KosinPrimaryLighter)
                                        .border(1.dp, ModalBorder, RoundedCornerShape(50))
                                        .padding(horizontal = 11.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = campus,
                                        fontFamily = PlusJakartaSansFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.5.sp,
                                        color = KosinPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "© 2026 KOSIN Madiun • Jurusan Teknologi Informasi",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.5.sp,
                        color = KosinTextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StyledAccountInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: ImageVector,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = KosinTextPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(KosinPrimaryLighter.copy(alpha = 0.45f))
                .border(1.dp, ModalBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = KosinPrimary, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(placeholder, fontFamily = PlusJakartaSansFamily, fontSize = 12.5.sp, color = KosinTextSecondary)
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    textStyle = TextStyle(
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = KosinTextPrimary
                    ),
                    cursorBrush = SolidColor(KosinPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/**
 * 6. Frame Ubah Informasi Akun Penghuni Modern.
 */
@Composable
fun TenantEditProfileFullFrame(
    initialName: String,
    initialPhone: String,
    initialEmail: String,
    onDismiss: () -> Unit,
    onSubmit: (name: String, phone: String, email: String, onFinished: () -> Unit) -> Unit
) {
    var editName by remember(initialName) { mutableStateOf(initialName) }
    var editPhone by remember(initialPhone) { mutableStateOf(initialPhone) }
    var editEmail by remember(initialEmail) { mutableStateOf(initialEmail) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    SmoothFullFrameDialog(
        canDismiss = !isSaving,
        onDismiss = onDismiss
    ) { requestDismiss ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(KosinBackground)
                .navigationBarsPadding()
        ) {
            ModalFrameTopBar(
                title = "Ubah Informasi Akun",
                subtitle = "Perbarui nama, nomor HP, atau email aktif",
                onBack = requestDismiss
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    ModalSectionCard {
                        StyledAccountInput(
                            label = "Nama Lengkap",
                            value = editName,
                            onValueChange = { editName = it; errorMsg = null },
                            placeholder = "Masukkan nama lengkap Anda",
                            icon = Icons.Default.Person
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        StyledAccountInput(
                            label = "Nomor WhatsApp / HP",
                            value = editPhone,
                            onValueChange = { editPhone = it; errorMsg = null },
                            placeholder = "Contoh: 081234567890",
                            icon = Icons.Default.Phone,
                            keyboardType = KeyboardType.Phone
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        StyledAccountInput(
                            label = "Alamat Email",
                            value = editEmail,
                            onValueChange = { editEmail = it; errorMsg = null },
                            placeholder = "nama@email.com",
                            icon = Icons.Default.Email,
                            keyboardType = KeyboardType.Email
                        )
                    }
                }

                item {
                    ModalSectionCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = BadgeAvailableText, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Nomor HP dan nama Anda tersinkronisasi aman ke data penghuni kamar kos.",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.5.sp,
                                color = KosinTextSecondary,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                if (!errorMsg.isNullOrBlank()) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFFEBEE))
                                .border(1.dp, Color(0xFFFFCDD2), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
                            Text(
                                text = errorMsg.orEmpty(),
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.sp,
                                color = Color(0xFFB91C1C),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Button(
                    onClick = {
                        val trimmedName = editName.trim()
                        val trimmedPhone = editPhone.trim()
                        val trimmedEmail = editEmail.trim()
                        val phoneValidation = PhoneValidator.validateIndonesianPhone(trimmedPhone)
                        when {
                            trimmedName.length < 3 -> errorMsg = "Nama lengkap minimal 3 karakter."
                            trimmedPhone.isBlank() || !phoneValidation.isValid -> {
                                errorMsg = phoneValidation.errorMessage ?: "Masukkan nomor WhatsApp / HP Indonesia yang valid."
                            }
                            trimmedEmail.isBlank() || !trimmedEmail.contains("@") -> {
                                errorMsg = "Masukkan alamat email yang valid."
                            }
                            else -> {
                                isSaving = true
                                errorMsg = null
                                onSubmit(
                                    trimmedName,
                                    phoneValidation.normalizedE164 ?: trimmedPhone,
                                    trimmedEmail
                                ) {
                                    isSaving = false
                                }
                            }
                        }
                    },
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(25.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = KosinPrimary)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
                    } else {
                        Text(
                            text = "Simpan Perubahan",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

/**
 * 7. Frame Pengaturan Notifikasi Penghuni Modern (tersimpan permanen ke DataStore).
 */
@Composable
fun TenantNotificationSettingsFullFrame(
    billNotifEnabled: Boolean,
    ownerNotifEnabled: Boolean,
    chatNotifEnabled: Boolean,
    onBillToggle: (Boolean) -> Unit,
    onOwnerToggle: (Boolean) -> Unit,
    onChatToggle: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    SmoothFullFrameDialog(onDismiss = onDismiss) { requestDismiss ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(KosinBackground)
                .navigationBarsPadding()
        ) {
            ModalFrameTopBar(
                title = "Pengaturan Notifikasi",
                subtitle = "Atur notifikasi tagihan, pengumuman, dan pesan",
                onBack = requestDismiss
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    ModalSectionCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.NotificationsNone, contentDescription = null, tint = KosinPrimary, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Preferensi Pemberitahuan Penghuni",
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = KosinTextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        NotificationToggleRow(
                            title = "Notifikasi Tagihan & Jatuh Tempo",
                            subtitle = "Pengingat tagihan sewa bulanan dan status verifikasi pembayaran.",
                            checked = billNotifEnabled,
                            onCheckedChange = onBillToggle
                        )
                        HorizontalDivider(color = ModalDivider, thickness = 1.dp)
                        NotificationToggleRow(
                            title = "Pengumuman Pemilik Kos",
                            subtitle = "Informasi kebersihan, perawatan fasilitas, dan aturan hunian kos.",
                            checked = ownerNotifEnabled,
                            onCheckedChange = onOwnerToggle
                        )
                        HorizontalDivider(color = ModalDivider, thickness = 1.dp)
                        NotificationToggleRow(
                            title = "Pesan Chat Baru",
                            subtitle = "Pemberitahuan pesan masuk dan tindak lanjut pengaduan dari pengelola kos.",
                            checked = chatNotifEnabled,
                            onCheckedChange = onChatToggle
                        )
                    }
                }

                item {
                    ModalSectionCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = KosinPrimary, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Penyimpanan & Privasi Preferensi",
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = KosinTextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        PrivacyBulletRow("Tersimpan Permanen di Perangkat", "Pengaturan notifikasi Anda disimpan di DataStore terisolasi per akun.")
                        Spacer(modifier = Modifier.height(8.dp))
                        PrivacyBulletRow("Privasi Data Penghuni", "Identitas dan riwayat pembayaran hanya dibagikan ke pengelola kos aktif Anda.")
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Button(
                    onClick = onSave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(25.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = KosinPrimary)
                ) {
                    Text(
                        text = "Simpan Pengaturan",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = Color.White
                    )
                }
            }
        }
    }
}

/**
 * 8. Frame Keamanan & Perangkat Modern.
 */
@Composable
fun SecurityDeviceFullFrame(
    deviceModel: String,
    androidRelease: String,
    isEmailVerified: Boolean,
    onOpenChangePassword: () -> Unit,
    onDismiss: () -> Unit
) {
    SmoothFullFrameDialog(onDismiss = onDismiss) { requestDismiss ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(KosinBackground)
                .navigationBarsPadding()
        ) {
            ModalFrameTopBar(
                title = "Keamanan & Perangkat",
                subtitle = "Perangkat aktif & perlindungan keamanan akun",
                onBack = requestDismiss
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    ModalSectionCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = KosinPrimary, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Perangkat Login Aktif",
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = KosinTextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        DetailInfoRow(
                            icon = Icons.Default.Shield,
                            label = "Perangkat Saat Ini",
                            value = "Android $androidRelease ($deviceModel)"
                        )
                        HorizontalDivider(color = ModalDivider, thickness = 1.dp)
                        DetailInfoRow(
                            icon = Icons.Default.Verified,
                            label = "Status Sesi",
                            value = "Sesi Firebase Auth • Aktif Sekarang"
                        )
                    }
                }

                item {
                    ModalSectionCard {
                        Text(
                            text = "Status Keamanan Akun",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = KosinTextPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isEmailVerified) BadgeAvailableBg.copy(alpha = 0.65f)
                                    else Color(0xFFFEF3C7)
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isEmailVerified) Icons.Default.CheckCircle else Icons.Default.Info,
                                contentDescription = null,
                                tint = if (isEmailVerified) BadgeAvailableText else Color(0xFFD97706),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isEmailVerified) "Email Terverifikasi" else "Email Belum Terverifikasi",
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                color = if (isEmailVerified) BadgeAvailableText else Color(0xFF92400E)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        PrivacyBulletRow(
                            title = "Enkripsi PII AES-256-GCM",
                            desc = "Nomor HP, kode kamar, dan data sesi dienkripsi menggunakan Android Keystore."
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        PrivacyBulletRow(
                            title = "Akses Data Berbasis UID",
                            desc = "Riwayat tagihan, pengaduan, dan kamar hunian dilindungi otorisasi Firebase."
                        )
                    }
                }

                item {
                    ModalSectionCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(KosinPrimaryLighter.copy(alpha = 0.65f))
                                .clickable(onClick = onOpenChangePassword)
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(KosinPrimaryLight),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = KosinPrimary, modifier = Modifier.size(18.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Ubah Kata Sandi", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = KosinTextPrimary)
                                Text("Perbarui kata sandi dengan verifikasi ulang aman", fontFamily = PlusJakartaSansFamily, fontSize = 11.5.sp, color = KosinTextSecondary)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color(0xFF94A3B8))
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(25.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = KosinPrimary)
                ) {
                    Text(
                        text = "Mengerti",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = Color.White
                    )
                }
            }
        }
    }
}
