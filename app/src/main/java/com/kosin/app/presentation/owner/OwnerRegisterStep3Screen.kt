package com.kosin.app.presentation.owner

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.presentation.owner.components.OwnerStepIndicator

private val PrimaryPurple = Color(0xFF5B3CEE)
private val SoftPurpleBg = Color(0xFFEDE8FF)
private val TextDark = Color(0xFF1B1736)
private val TextMuted = Color(0xFF7A7694)

/**
 * Layar Step 3: Dokumen & Rekening Penerima Sewa
 */
@Composable
fun OwnerRegisterStep3Screen(
    viewModel: OwnerViewModel,
    onNavigateBack: () -> Unit,
    onRegistrationSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val registrationData by viewModel.registrationData.collectAsState()
    val isSubmitting by viewModel.isSubmitting.collectAsState()

    var selectedSelfieUri by remember { mutableStateOf<Uri?>(registrationData.selfiePhotoUri) }
    var selectedBank by remember { mutableStateOf(registrationData.bankName) }
    var bankAccountNo by remember { mutableStateOf(registrationData.bankAccountNumber) }
    var bankAccountName by remember { mutableStateOf(registrationData.bankAccountName) }
    var isAgreed by remember { mutableStateOf(registrationData.isAgreed) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedSelfieUri = uri
            viewModel.updateSelfiePhotoUri(uri)
        }
    }

    val bankOptions = listOf("BCA", "Mandiri", "BRI", "BNI", "Bank Jatim")
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .verticalScroll(scrollState)
    ) {
        // 1. Top Bar: Tombol Kembali + Judul Layar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF1EBFF)),
                contentAlignment = Alignment.Center
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali",
                        tint = Color(0xFF2C225B),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Text(
                text = "Registrasi Pemilik Kos",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
        }

        // 2. Step Indicator (Langkah 3 Aktif)
        OwnerStepIndicator(currentStep = 3)

        Spacer(modifier = Modifier.height(10.dp))

        // 3. Form Input Dokumen & Rekening
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            // Field 1: Foto Selfie dengan KTP
            Text(
                text = "Foto Selfie Memegang KTP",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextDark
            )

            Spacer(modifier = Modifier.height(8.dp))

            val dashedBorderColor = Color(0xFFC7B9FF)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFFAF8FF))
                    .drawBehind {
                        val stroke = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                        )
                        drawRoundRect(
                            color = dashedBorderColor,
                            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                            style = stroke
                        )
                    }
                    .clickable { photoPickerLauncher.launch("image/*") },
                contentAlignment = Alignment.Center
            ) {
                if (selectedSelfieUri != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(selectedSelfieUri)
                            .crossfade(true)
                            .build(),
                        contentDescription = "Foto Selfie Terpilih",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEDE8FF)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = "Kamera Selfie",
                                tint = PrimaryPurple,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Unggah Foto Selfie",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = "Pastikan wajah dan teks KTP terlihat jelas",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            color = TextMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Field 2: Nama Bank Penerima Sewa
            FormLabel(label = "Nama Bank Penerima Sewa")
            Spacer(modifier = Modifier.height(8.dp))
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                bankOptions.forEach { bank ->
                    val isSelected = selectedBank.equals(bank, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .height(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) PrimaryPurple else SoftPurpleBg)
                            .clickable { selectedBank = bank }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = bank,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else Color(0xFF2C225B)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Field 3: Nomor Rekening
            FormLabel(label = "Nomor Rekening")
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = bankAccountNo,
                onValueChange = { bankAccountNo = it },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = defaultFieldColors(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                placeholder = { Text("Contoh: 1234567890", color = TextMuted) }
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Field 4: Nama Pemilik Rekening
            FormLabel(label = "Nama Pemilik Rekening")
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = bankAccountName,
                onValueChange = { bankAccountName = it },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = defaultFieldColors(),
                singleLine = true,
                placeholder = { Text("Sesuai buku tabungan bank", color = TextMuted) }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Field 5: Checkbox Syarat & Ketentuan
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isAgreed = !isAgreed },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = isAgreed,
                    onCheckedChange = { isAgreed = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = PrimaryPurple,
                        uncheckedColor = Color(0xFFC7B9FF)
                    )
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Saya menyatakan bahwa data yang diisi benar dan menyetujui ketentuan mitra pemilik KOSIN.",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    color = Color(0xFF4A4468),
                    lineHeight = 17.sp
                )
            }

            Spacer(modifier = Modifier.height(30.dp))

            // Tombol Kirim & Masuk Dashboard
            Button(
                onClick = {
                    val cleanAccNo = bankAccountNo.trim()
                    if (cleanAccNo.isBlank()) {
                        Toast.makeText(context, "Nomor rekening bank wajib diisi.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (cleanAccNo.length < 5 || !cleanAccNo.all { it.isDigit() || it == '-' }) {
                        Toast.makeText(context, "Nomor rekening bank minimal 5 digit angka.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    val cleanAccName = bankAccountName.trim()
                    if (cleanAccName.isBlank()) {
                        Toast.makeText(context, "Nama pemilik rekening wajib diisi sesuai buku tabungan.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (cleanAccName.length < 3) {
                        Toast.makeText(context, "Nama pemilik rekening minimal 3 karakter.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    if (!isAgreed) {
                        Toast.makeText(context, "Silakan setujui pernyataan untuk melanjutkan.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    viewModel.updateStep3Data(
                        bankName = selectedBank,
                        bankAccountNumber = cleanAccNo,
                        bankAccountName = cleanAccName,
                        isAgreed = isAgreed
                    )
                    viewModel.submitCompleteRegistration(
                        onSuccess = {
                            Toast.makeText(context, "Selamat! Akun Anda aktif sebagai Pemilik Kos.", Toast.LENGTH_LONG).show()
                            onRegistrationSuccess()
                        },
                        onError = { errMsg ->
                            Toast.makeText(context, errMsg, Toast.LENGTH_SHORT).show()
                        }
                    )
                },
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .shadow(elevation = 5.dp, shape = RoundedCornerShape(28.dp), spotColor = PrimaryPurple.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = Color.White,
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Text(
                        text = "Kirim & Masuk Dashboard",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(36.dp))
        }
    }
}
