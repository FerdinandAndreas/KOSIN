package com.kosin.app.presentation.auth

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kosin.app.core.components.AnimatedSuccessOverlay
import com.kosin.app.core.components.KosinLogo
import com.kosin.app.core.theme.BadgePendingBg
import com.kosin.app.core.theme.BadgePendingText
import com.kosin.app.core.theme.KosinPrimaryGradientEnd
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.core.util.PasswordValidator

// Warna spesifik Figma Auth
private val AuthPurplePrimary = Color(0xFF5341CD)
private val AuthPurpleSoftBg = Color(0xFFF1EBFF)
private val AuthTextDark = Color(0xFF1B1736)
private val AuthTextMuted = Color(0xFF797587)
private val AuthBg = Color(0xFFFAF9FF)
private val AuthInputBorder = Color(0xFFF1EBFF)

@Composable
fun AuthScreen(
    initialIsRegister: Boolean = false,
    onNavigateBack: () -> Unit,
    onAuthSuccess: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isRegister by rememberSaveable { mutableStateOf(initialIsRegister) }

    var fullName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var selectedGender by rememberSaveable { mutableStateOf("Laki-laki") } // "Laki-laki" atau "Perempuan"

    var showForgotPasswordDialog by rememberSaveable { mutableStateOf(false) }
    var forgotPasswordEmail by rememberSaveable { mutableStateOf("") }
    var legalDocType by rememberSaveable { mutableStateOf<String?>(null) }

    val uiState by viewModel.uiState.collectAsState()
    val resetPasswordState by viewModel.resetPasswordState.collectAsState()
    val isLoading = uiState is AuthUiState.Loading

    // Memuat grafis bawah 'Madiun Smart Living' dari assets
    val bottomIllustrationBitmap = remember {
        try {
            context.assets.open("animasibawahlogin.png").use { stream ->
                val options = BitmapFactory.Options().apply {
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                BitmapFactory.decodeStream(stream, null, options)?.asImageBitmap()
            }
        } catch (e: Exception) {
            null
        }
    }

    if (legalDocType != null) {
        val isTerms = legalDocType == "terms"
        AlertDialog(
            onDismissRequest = { legalDocType = null },
            title = {
                Text(
                    text = if (isTerms) "Syarat & Ketentuan KOSIN" else "Kebijakan Privasi KOSIN",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    color = AuthTextDark
                )
            },
            text = {
                Text(
                    text = if (isTerms) {
                        "1. Pengguna wajib memberikan identitas dan nomor kontak WhatsApp aktif secara jujur saat mendaftar atau mengajukan minat kos.\n\n" +
                            "2. Pemilik kos bertanggung jawab penuh atas kebenaran informasi kamar, harga sewa, fasilitas, dan ketersediaan properti.\n\n" +
                            "3. KOSIN Madiun berperan sebagai penghubung pencari, penghuni, dan pemilik kos; transaksi sewa di luar aplikasi wajib tetap memperhatikan bukti sah."
                    } else {
                        "1. Data pribadi (nama, email, nomor telepon, dan data KYC pemilik) dienkripsi secara lokal menggunakan Android Keystore (AES-256-GCM) dan dikirim melalui koneksi HTTPS terenkripsi.\n\n" +
                            "2. Foto identitas KYC pemilik kos disimpan terbatas dan tidak dipublikasikan ke daftar pencarian kos.\n\n" +
                            "3. Anda dapat mengubah kata sandi, foto profil, atau keluar dari sesi akun kapan saja."
                    },
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 13.sp,
                    color = AuthTextMuted,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = { legalDocType = null },
                    colors = ButtonDefaults.buttonColors(containerColor = AuthPurplePrimary),
                    shape = RoundedCornerShape(50)
                ) {
                    Text("Tutup", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            shape = RoundedCornerShape(20.dp),
            containerColor = Color.White
        )
    }

    var lastVerificationSnapshot by remember { mutableStateOf<AuthUiState.EmailVerificationPending?>(null) }
    LaunchedEffect(uiState) {
        when (val state = uiState) {
            is AuthUiState.EmailVerificationPending -> lastVerificationSnapshot = state
            is AuthUiState.Success -> {
                // Pertahankan tampilan latar belakang verifikasi saat overlay sukses tampil.
            }
            else -> lastVerificationSnapshot = null
        }
    }

    val activeVerificationState = (uiState as? AuthUiState.EmailVerificationPending)
        ?: if (uiState is AuthUiState.Success) lastVerificationSnapshot else null
    val successState = uiState as? AuthUiState.Success

    Box(modifier = modifier.fillMaxSize()) {
        if (activeVerificationState != null) {
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME && uiState is AuthUiState.EmailVerificationPending) {
                        viewModel.checkEmailVerification(silent = true, onSuccess = onAuthSuccess)
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            BackHandler(enabled = successState == null) {
                viewModel.cancelEmailVerification()
            }

            EmailVerificationFrame(
                state = activeVerificationState,
                bottomIllustrationBitmap = bottomIllustrationBitmap,
                onVerifyClick = { viewModel.checkEmailVerification(silent = false, onSuccess = onAuthSuccess) },
                onResendClick = { viewModel.resendVerificationEmail() },
                onOpenEmailAppClick = {
                    val intent = Intent(Intent.ACTION_MAIN).apply {
                        addCategory(Intent.CATEGORY_APP_EMAIL)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try {
                        context.startActivity(intent)
                    } catch (_: ActivityNotFoundException) {
                        Toast.makeText(
                            context,
                            "Aplikasi email tidak ditemukan. Silakan buka Gmail atau browser Anda.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                onCancelToAuth = {
                    viewModel.cancelEmailVerification()
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AuthBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(top = 12.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Baris Navigasi Kembali Minimalis
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(1.dp, AuthInputBorder, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali",
                    tint = AuthTextDark,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 1. Logo KOSIN & Subtitle
        KosinLogo(size = 72.dp)

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "KOSIN",
            fontFamily = PlusJakartaSansFamily,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            color = AuthTextDark,
            letterSpacing = 1.sp
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Cari Kos dan Kelola Properti",
            fontFamily = PlusJakartaSansFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = AuthTextMuted
        )

        Spacer(modifier = Modifier.height(24.dp))

        // 2. Segmented Pill Tab: [ Masuk | Daftar ]
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(50))
                .background(AuthPurpleSoftBg)
                .padding(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Tab Masuk
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .   fillMaxHeight()
                        .shadow(
                            elevation = if (!isRegister) 2.dp else 0.dp,
                            shape = RoundedCornerShape(50),
                            spotColor = Color(0x335341CD)
                        )
                        .clip(RoundedCornerShape(50))
                        .background(if (!isRegister) AuthPurplePrimary else Color.Transparent)
                        .clickable {
                            isRegister = false
                            viewModel.resetState()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Masuk",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 14.sp,
                        fontWeight = if (!isRegister) FontWeight.Bold else FontWeight.Medium,
                        color = if (!isRegister) Color.White else AuthTextDark
                    )
                }

                // Tab Daftar
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .shadow(
                            elevation = if (isRegister) 2.dp else 0.dp,
                            shape = RoundedCornerShape(50),
                            spotColor = Color(0x335341CD)
                        )
                        .clip(RoundedCornerShape(50))
                        .background(if (isRegister) AuthPurplePrimary else Color.Transparent)
                        .clickable {
                            isRegister = true
                            viewModel.resetState()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Daftar",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 14.sp,
                        fontWeight = if (isRegister) FontWeight.Bold else FontWeight.Medium,
                        color = if (isRegister) Color.White else AuthTextDark
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // 3. Form Input Fields (Sesuai Mockup Figma Image 5 & 6)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (isRegister) {
                // Selector Identitas Gender: Laki-laki vs Perempuan
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Jenis Kelamin",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AuthTextDark
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(AuthPurpleSoftBg)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selectedGender == "Laki-laki") AuthPurplePrimary else Color.Transparent)
                                .clickable { selectedGender = "Laki-laki" },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Laki-laki",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 13.sp,
                                fontWeight = if (selectedGender == "Laki-laki") FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedGender == "Laki-laki") Color.White else AuthTextDark
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selectedGender == "Perempuan") AuthPurplePrimary else Color.Transparent)
                                .clickable { selectedGender = "Perempuan" },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Perempuan",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 13.sp,
                                fontWeight = if (selectedGender == "Perempuan") FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedGender == "Perempuan") Color.White else AuthTextDark
                            )
                        }
                    }
                }

                // Field 1: Nama Lengkap
                AuthFormField(
                    label = "Nama Lengkap",
                    value = fullName,
                    onValueChange = {
                        fullName = it
                        if (uiState is AuthUiState.Error) viewModel.resetState()
                    },
                    placeholder = "Contoh: Naufal Rizqi",
                    leadingIcon = Icons.Default.Person
                )

                // Field 2: Alamat Email
                AuthFormField(
                    label = "Alamat Email",
                    value = email,
                    onValueChange = {
                        email = it
                        if (uiState is AuthUiState.Error) viewModel.resetState()
                    },
                    placeholder = "nama@email.com",
                    leadingIcon = Icons.Default.Email,
                    keyboardType = KeyboardType.Email
                )

                // Field 3: Nomor WhatsApp / HP dengan prefix +62
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Nomor WhatsApp / HP",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AuthTextDark
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .shadow(elevation = 1.dp, shape = RoundedCornerShape(16.dp), spotColor = Color(0x1404164D))
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .border(1.dp, AuthInputBorder, RoundedCornerShape(16.dp))
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = null,
                            tint = AuthPurplePrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "+62",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AuthTextDark
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(20.dp)
                                .background(Color(0xFFE5DEFF))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (phone.isEmpty()) {
                                Text(
                                    text = "812 3456 7890",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 13.sp,
                                    color = AuthTextMuted
                                )
                            }
                            BasicTextField(
                                value = phone,
                                onValueChange = {
                                    phone = it
                                    if (uiState is AuthUiState.Error) viewModel.resetState()
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                textStyle = TextStyle(
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = AuthTextDark
                                ),
                                cursorBrush = SolidColor(AuthPurplePrimary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Field 4: Kata Sandi
                AuthFormField(
                    label = "Kata Sandi",
                    value = password,
                    onValueChange = {
                        password = it
                        if (uiState is AuthUiState.Error) viewModel.resetState()
                    },
                    placeholder = "Minimal 8 karakter",
                    leadingIcon = Icons.Default.Lock,
                    isPassword = true,
                    passwordVisible = passwordVisible,
                    onTogglePasswordVisible = { passwordVisible = !passwordVisible }
                )

                // Panduan & Validasi Real-Time Ketentuan Kata Sandi
                val passwordCheck = remember(password) { PasswordValidator.validate(password) }
                PasswordRequirementsSection(validation = passwordCheck)

                // Pesan Validasi saat Daftar jika ada ketentuan yang belum terpenuhi
                if (uiState is AuthUiState.Error) {
                    val errorMsg = (uiState as AuthUiState.Error).message
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp, start = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = Color(0xFFE53935),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = errorMsg,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFE53935)
                        )
                    }
                }
            } else {
                // Masuk Mode: Email & Password
                AuthFormField(
                    label = "Alamat Email",
                    value = email,
                    onValueChange = {
                        email = it
                        if (uiState is AuthUiState.Error) viewModel.resetState()
                    },
                    placeholder = "nama@email.com",
                    leadingIcon = Icons.Default.Email,
                    keyboardType = KeyboardType.Email
                )

                AuthFormField(
                    label = "Kata Sandi",
                    value = password,
                    onValueChange = {
                        password = it
                        if (uiState is AuthUiState.Error) viewModel.resetState()
                    },
                    placeholder = "Minimal 8 karakter",
                    leadingIcon = Icons.Default.Lock,
                    isPassword = true,
                    passwordVisible = passwordVisible,
                    onTogglePasswordVisible = { passwordVisible = !passwordVisible }
                )

                // Tautan Lupa Kata Sandi
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = "Lupa Kata Sandi?",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AuthPurplePrimary,
                        modifier = Modifier
                            .clickable {
                                forgotPasswordEmail = email.trim()
                                viewModel.clearResetPasswordState()
                                showForgotPasswordDialog = true
                            }
                            .padding(top = 2.dp, bottom = 4.dp, end = 2.dp)
                    )
                }

                // Pesan Kesalahan saat Masuk (Ditempatkan langsung di bawah kolom kata sandi dengan icon Image #5)
                val isAccountSuspended = !isRegister && uiState is AuthUiState.Suspended
                val isLoginError = !isRegister && uiState is AuthUiState.Error
                if (isAccountSuspended || isLoginError) {
                    val message = if (isAccountSuspended) {
                        val rem = (uiState as AuthUiState.Suspended).remainingMinutes
                        "Terlalu banyak percobaan login. Silakan coba kembali dalam $rem menit."
                    } else {
                        (uiState as AuthUiState.Error).message
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp, start = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = Color(0xFFE53935),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = message,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFE53935)
                        )
                    }
                }
            }
        }

        // Pesan Sukses hanya untuk pengiriman email reset kata sandi (sukses Masuk & Daftar memakai floating overlay animasi)
        val successBannerMessage = if (resetPasswordState is ResetPasswordUiState.Success && !isRegister) {
            (resetPasswordState as ResetPasswordUiState.Success).message
        } else {
            null
        }
        if (successBannerMessage != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFE8F5E9))
                    .border(1.dp, Color(0xFFA5D6A7), RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = successBannerMessage,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    color = Color(0xFF2E7D32),
                    lineHeight = 16.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 4. Syarat & Ketentuan Disclaimer (Dibedakan antara Masuk vs Daftar & tautan interaktif)
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (isRegister) "Dengan mendaftar, Anda menyetujui " else "Dengan masuk ke akun, Anda menyetujui ",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 12.sp,
                color = AuthTextMuted,
                lineHeight = 18.sp
            )
            Text(
                text = "Syarat & Ketentuan",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = AuthPurplePrimary,
                lineHeight = 18.sp,
                modifier = Modifier.clickable { legalDocType = "terms" }
            )
            Text(
                text = " serta ",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 12.sp,
                color = AuthTextMuted,
                lineHeight = 18.sp
            )
            Text(
                text = "Kebijakan Privasi",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = AuthPurplePrimary,
                lineHeight = 18.sp,
                modifier = Modifier.clickable { legalDocType = "privacy" }
            )
            Text(
                text = " KOSIN Madiun.",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 12.sp,
                color = AuthTextMuted,
                lineHeight = 18.sp
            )
        }

        if (isRegister) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AuthPurpleSoftBg)
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MarkEmailUnread,
                    contentDescription = null,
                    tint = AuthPurplePrimary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Tautan verifikasi akun akan dikirim ke alamat email Anda setelah mendaftar.",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = AuthTextDark,
                    lineHeight = 16.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 5. Tombol Aksi Utama (Daftar Sekarang / Masuk)
        val isSuspended = !isRegister && uiState is AuthUiState.Suspended
        val isButtonEnabled = !isLoading && !isSuspended
        val buttonBackground = if (isSuspended) Color(0xFFBDBDBD) else AuthPurplePrimary

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .shadow(elevation = if (isSuspended) 0.dp else 4.dp, shape = RoundedCornerShape(50), spotColor = Color(0x3D5341CD))
                .clip(RoundedCornerShape(50))
                .background(buttonBackground)
                .clickable(enabled = isButtonEnabled) {
                    if (isRegister) {
                        val trimmedPhone = phone.trim()
                        val rawForValidator = when {
                            trimmedPhone.isBlank() -> ""
                            trimmedPhone.startsWith("+") || trimmedPhone.startsWith("0") || trimmedPhone.startsWith("62") -> trimmedPhone
                            else -> "+62$trimmedPhone"
                        }
                        viewModel.register(
                            fullName = fullName,
                            email = email,
                            phone = rawForValidator,
                            gender = selectedGender,
                            password = password,
                            onSuccess = onAuthSuccess
                        )
                    } else {
                        viewModel.login(
                            email = email,
                            password = password,
                            onSuccess = onAuthSuccess
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.5.dp
                )
            } else if (isSuspended) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Terkunci",
                        tint = Color(0xFF757575),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Masuk",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF757575)
                    )
                }
            } else {
                Text(
                    text = if (isRegister) "Daftar Sekarang" else "Masuk",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 6. Footer Link Beralih Tab
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (isRegister) "Sudah punya akun? " else "Belum punya akun? ",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 13.sp,
                color = AuthTextMuted
            )
            Text(
                text = if (isRegister) "Masuk" else "Daftar",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = AuthPurplePrimary,
                modifier = Modifier.clickable {
                    isRegister = !isRegister
                    viewModel.resetState()
                }
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        // 7. Ilustrasi Dekorasi Bawah 'MADIUN SMART LIVING'
        if (bottomIllustrationBitmap != null) {
            Image(
                bitmap = bottomIllustrationBitmap,
                contentDescription = "Madiun Smart Living",
                contentScale = ContentScale.Fit,
                filterQuality = FilterQuality.High,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            )
        }
    }

    // Dialog Pemulihan Lupa Kata Sandi
    if (showForgotPasswordDialog) {
        val isResetLoading = resetPasswordState is ResetPasswordUiState.Loading
        AlertDialog(
            onDismissRequest = {
                if (!isResetLoading) {
                    viewModel.clearResetPasswordState()
                    showForgotPasswordDialog = false
                }
            },
            title = {
                Text(
                    text = "Lupa Kata Sandi",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = AuthTextDark
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Masukkan alamat email yang sudah terdaftar di aplikasi KOSIN. Firebase akan mengirimkan tautan (link) reset kata sandi ke Kotak Masuk atau folder Spam email Anda.",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.sp,
                        color = AuthTextMuted,
                        lineHeight = 18.sp
                    )
                    AuthFormField(
                        label = "Alamat Email",
                        value = forgotPasswordEmail,
                        onValueChange = {
                            forgotPasswordEmail = it
                            if (resetPasswordState is ResetPasswordUiState.Error) {
                                viewModel.clearResetPasswordState()
                            }
                        },
                        placeholder = "nama@email.com",
                        leadingIcon = Icons.Default.Email,
                        keyboardType = KeyboardType.Email
                    )

                    if (resetPasswordState is ResetPasswordUiState.Error) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = Color(0xFFE53935),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = (resetPasswordState as ResetPasswordUiState.Error).message,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFE53935),
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.sendPasswordReset(forgotPasswordEmail) {
                            showForgotPasswordDialog = false
                        }
                    },
                    enabled = !isResetLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = AuthPurplePrimary),
                    shape = RoundedCornerShape(50)
                ) {
                    if (isResetLoading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = "Kirim Tautan",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.clearResetPasswordState()
                        showForgotPasswordDialog = false
                    },
                    enabled = !isResetLoading
                ) {
                    Text(
                        text = "Batal",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = AuthTextMuted
                    )
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }
        }

        if (successState != null) {
            val proceedAction = {
                val pendingOutcome = successState.pendingVerificationOutcome
                if (pendingOutcome != null) {
                    viewModel.proceedAfterRegistrationSuccess(pendingOutcome)
                } else {
                    onAuthSuccess()
                }
            }

            BackHandler {
                proceedAction()
            }

            AnimatedSuccessOverlay(
                title = successState.title,
                subtitle = successState.message,
                actionLabel = successState.actionLabel,
                onContinue = proceedAction
            )
        }
    }
}

@Composable
private fun AuthFormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: ImageVector,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePasswordVisible: () -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = AuthTextDark
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .shadow(elevation = 1.dp, shape = RoundedCornerShape(16.dp), spotColor = Color(0x1404164D))
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .border(1.dp, AuthInputBorder, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = AuthPurplePrimary,
                modifier = Modifier.size(20.dp)
            )

            Spacer(modifier = Modifier.width(10.dp))

            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.sp,
                        color = AuthTextMuted
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
                    keyboardOptions = if (isPassword) KeyboardOptions(keyboardType = KeyboardType.Password) else KeyboardOptions(keyboardType = keyboardType),
                    textStyle = TextStyle(
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = AuthTextDark
                    ),
                    cursorBrush = SolidColor(AuthPurplePrimary),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (isPassword) {
                IconButton(
                    onClick = onTogglePasswordVisible,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = if (passwordVisible) "Sembunyikan" else "Tampilkan",
                        tint = AuthTextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PasswordRequirementsSection(
    validation: PasswordValidator.ValidationResult
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Kata sandi harus terdiri dari:",
            fontFamily = PlusJakartaSansFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = AuthTextDark
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PasswordRequirementItem(
                    text = "Minimal 8 karakter",
                    isMet = validation.hasMinLength
                )
                PasswordRequirementItem(
                    text = "Menggunakan huruf kapital (A-Z)",
                    isMet = validation.hasUppercase
                )
                PasswordRequirementItem(
                    text = "Menggunakan huruf kecil (a-z)",
                    isMet = validation.hasLowercase
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PasswordRequirementItem(
                    text = "Menggunakan angka (0-9)",
                    isMet = validation.hasDigit
                )
                PasswordRequirementItem(
                    text = "Menggunakan karakter khusus (!@#$%^&*)",
                    isMet = validation.hasSpecialChar
                )
            }
        }
    }
}

@Composable
private fun PasswordRequirementItem(
    text: String,
    isMet: Boolean
) {
    val badgeColor = if (isMet) Color(0xFF0FA958) else Color(0xFFCBD5E1)
    val textColor = if (isMet) AuthTextDark else AuthTextMuted

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .size(16.dp)
                .clip(CircleShape)
                .background(badgeColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(11.dp)
            )
        }

        Text(
            text = text,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 11.sp,
            fontWeight = if (isMet) FontWeight.Medium else FontWeight.Normal,
            color = textColor,
            lineHeight = 15.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun EmailVerificationFrame(
    state: AuthUiState.EmailVerificationPending,
    bottomIllustrationBitmap: ImageBitmap?,
    onVerifyClick: () -> Unit,
    onResendClick: () -> Unit,
    onOpenEmailAppClick: () -> Unit,
    onCancelToAuth: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canResend = !state.isResending && !state.isChecking && state.resendCooldownSeconds <= 0

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AuthBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(top = 12.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Baris Atas: Tombol Kembali Bulat + Badge Verifikasi
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onCancelToAuth,
                enabled = !state.isChecking && !state.isResending,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(1.dp, AuthInputBorder, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali",
                    tint = AuthTextDark,
                    modifier = Modifier.size(18.dp)
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(AuthPurpleSoftBg)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Verifikasi Email",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = AuthPurplePrimary
                )
            }

            Spacer(modifier = Modifier.size(38.dp))
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Hero Ilustrasi Ikon Email Ungu-Lavender Konsisten KOSIN
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(AuthPurpleSoftBg),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .shadow(elevation = 6.dp, shape = CircleShape, spotColor = Color(0x405341CD))
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(KosinPrimaryGradientEnd, AuthPurplePrimary)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.MarkEmailUnread,
                    contentDescription = "Verifikasi Email",
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "Verifikasi Email Anda",
            fontFamily = PlusJakartaSansFamily,
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            color = AuthTextDark,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Kami telah mengirimkan tautan aktivasi akun ke alamat email berikut:",
            fontFamily = PlusJakartaSansFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.Normal,
            color = AuthTextMuted,
            textAlign = TextAlign.Center,
            lineHeight = 19.sp
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Kartu Target Email + Status Menunggu
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 1.dp, shape = RoundedCornerShape(16.dp), spotColor = Color(0x1404164D))
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .border(1.dp, AuthInputBorder, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(AuthPurpleSoftBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Email,
                    contentDescription = null,
                    tint = AuthPurplePrimary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Text(
                text = state.email,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = AuthTextDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(BadgePendingBg)
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Menunggu",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = BadgePendingText
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Kartu Panduan 3 Langkah (Standar Aplikasi Umum)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 1.dp, shape = RoundedCornerShape(20.dp), spotColor = Color(0x1404164D))
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
                .border(1.dp, AuthInputBorder, RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Langkah Aktivasi Akun",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = AuthTextDark
            )

            VerificationGuideStepRow(
                number = "1",
                text = "Buka email Anda (periksa Kotak Masuk atau folder Spam)."
            )
            VerificationGuideStepRow(
                number = "2",
                text = "Buka pesan dari KOSIN lalu ketuk tautan verifikasi di dalamnya."
            )
            VerificationGuideStepRow(
                number = "3",
                text = "Kembali ke aplikasi ini lalu ketuk tombol 'Saya Sudah Verifikasi'."
            )

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AuthPurpleSoftBg)
                    .clickable(onClick = onOpenEmailAppClick)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    tint = AuthPurplePrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Buka Aplikasi Email",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = AuthPurplePrimary
                )
            }
        }

        // Banner Pesan Sukses atau Error (Konsisten dengan AuthScreen)
        if (!state.errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFFFEBEE))
                    .border(1.dp, Color(0xFFFFCDD2), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = Color(0xFFE53935),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = state.errorMessage,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFC62828),
                    lineHeight = 17.sp
                )
            }
        } else if (!state.infoMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFE8F5E9))
                    .border(1.dp, Color(0xFFA5D6A7), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF2E7D32),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = state.infoMessage,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF2E7D32),
                    lineHeight = 17.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Tombol Aksi Utama: Saya Sudah Verifikasi
        val verifyEnabled = !state.isChecking && !state.isResending
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .shadow(
                    elevation = if (verifyEnabled) 4.dp else 0.dp,
                    shape = RoundedCornerShape(50),
                    spotColor = Color(0x3D5341CD)
                )
                .clip(RoundedCornerShape(50))
                .background(if (verifyEnabled) AuthPurplePrimary else Color(0xFFBDBDBD))
                .clickable(enabled = verifyEnabled, onClick = onVerifyClick),
            contentAlignment = Alignment.Center
        ) {
            if (state.isChecking) {
                CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.5.dp
                )
            } else {
                Text(
                    text = "Saya Sudah Verifikasi",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Tombol Sekunder: Kirim Ulang Email Verifikasi + Hitung Mundur
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White)
                .border(
                    width = 1.2.dp,
                    color = if (canResend) AuthPurplePrimary else AuthInputBorder,
                    shape = RoundedCornerShape(50)
                )
                .clickable(enabled = canResend, onClick = onResendClick),
            contentAlignment = Alignment.Center
        ) {
            if (state.isResending) {
                CircularProgressIndicator(
                    color = AuthPurplePrimary,
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.2.dp
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = if (canResend) AuthPurplePrimary else AuthTextMuted,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = if (state.resendCooldownSeconds > 0) {
                            "Kirim Ulang dalam ${state.resendCooldownSeconds} detik"
                        } else {
                            "Kirim Ulang Email Verifikasi"
                        },
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (canResend) AuthPurplePrimary else AuthTextMuted
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Footer: Ganti Email / Kembali ke Login
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Salah email? ",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 12.5.sp,
                color = AuthTextMuted
            )
            Text(
                text = "Kembali ke Masuk / Daftar",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = AuthPurplePrimary,
                modifier = Modifier.clickable(
                    enabled = !state.isChecking && !state.isResending,
                    onClick = onCancelToAuth
                )
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (bottomIllustrationBitmap != null) {
            Image(
                bitmap = bottomIllustrationBitmap,
                contentDescription = "Madiun Smart Living",
                contentScale = ContentScale.Fit,
                filterQuality = FilterQuality.High,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            )
        }
    }
}

@Composable
private fun VerificationGuideStepRow(
    number: String,
    text: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(AuthPurpleSoftBg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = AuthPurplePrimary
            )
        }
        Text(
            text = text,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            color = AuthTextMuted,
            lineHeight = 18.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

