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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.presentation.owner.components.OwnerStepIndicator

private val PrimaryPurple = Color(0xFF5B3CEE)
private val BorderInactive = Color(0xFFE4DCFF)
private val TextDark = Color(0xFF1B1736)
private val TextMuted = Color(0xFF7A7694)
private val RequiredRed = Color(0xFFE53935)

/**
 * Layar Step 1: Data Diri Pemilik Kos (Figma Image #5)
 */
@Composable
fun OwnerRegisterStep1Screen(
    viewModel: OwnerViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToStep2: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val registrationData by viewModel.registrationData.collectAsState()

    var fullName by remember { mutableStateOf(registrationData.fullName) }
    var nik by remember { mutableStateOf(registrationData.nik) }
    var whatsapp by remember { mutableStateOf(registrationData.whatsapp) }
    var domicileAddress by remember { mutableStateOf(registrationData.domicileAddress) }
    var selectedKtpUri by remember { mutableStateOf<Uri?>(registrationData.ktpPhotoUri) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedKtpUri = uri
            registrationData.ktpPhotoUri = uri
        }
    }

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

        // 2. Step Indicator (Langkah 1 Aktif)
        OwnerStepIndicator(currentStep = 1)

        Spacer(modifier = Modifier.height(10.dp))

        // 3. Form Input Data Diri
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            // Field 1: Nama Lengkap
            FormLabel(label = "Nama Lengkap")
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = defaultFieldColors(),
                singleLine = true,
                placeholder = { Text("Masukkan nama lengkap Anda", color = TextMuted) }
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Field 2: NIK
            FormLabel(label = "NIK")
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = nik,
                onValueChange = { if (it.length <= 16) nik = it },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = defaultFieldColors(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                placeholder = { Text("Contoh: 351912345678", color = TextMuted) }
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Field 3: No. WhatsApp
            FormLabel(label = "No. WhatsApp")
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = whatsapp,
                onValueChange = { whatsapp = it },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = defaultFieldColors(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                placeholder = { Text("Contoh: 081234567890", color = TextMuted) }
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Field 4: Alamat Domisili
            FormLabel(label = "Alamat Domisili")
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = domicileAddress,
                onValueChange = { domicileAddress = it },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = defaultFieldColors(),
                singleLine = true,
                placeholder = { Text("Alamat tempat tinggal pemilik", color = TextMuted) }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Field 5: Foto KTP (Upload Box dengan Dashed Border)
            Text(
                text = "Foto KTP",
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
                if (selectedKtpUri != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(selectedKtpUri)
                            .crossfade(true)
                            .build(),
                        contentDescription = "Foto KTP Terpilih",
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
                                contentDescription = "Kamera KTP",
                                tint = PrimaryPurple,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Unggah Foto",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = "Pilih foto dari galeri atau kamera",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Normal,
                            color = TextMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(36.dp))

            // Tombol "Selanjutnya"
            Button(
                onClick = {
                    val cleanName = fullName.trim()
                    if (cleanName.isBlank()) {
                        Toast.makeText(context, "Nama lengkap wajib diisi.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (cleanName.length < 3) {
                        Toast.makeText(context, "Nama lengkap minimal 3 karakter.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    val cleanNik = nik.trim()
                    if (cleanNik.isBlank()) {
                        Toast.makeText(context, "NIK wajib diisi.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (cleanNik.length != 16 || !cleanNik.all { it.isDigit() }) {
                        Toast.makeText(context, "NIK harus 16 digit angka sesuai KTP.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    val cleanWa = whatsapp.trim().replace(" ", "").replace("-", "")
                    if (cleanWa.isBlank()) {
                        Toast.makeText(context, "Nomor WhatsApp wajib diisi.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (cleanWa.length < 10 || !cleanWa.all { it.isDigit() || it == '+' }) {
                        Toast.makeText(context, "Nomor WhatsApp minimal 10 digit angka valid.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    val cleanAddress = domicileAddress.trim()
                    if (cleanAddress.isBlank()) {
                        Toast.makeText(context, "Alamat domisili wajib diisi.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (cleanAddress.length < 5) {
                        Toast.makeText(context, "Alamat domisili minimal 5 karakter.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    viewModel.updateStep1Data(
                        fullName = cleanName,
                        nik = cleanNik,
                        whatsapp = cleanWa,
                        domicileAddress = cleanAddress
                    )
                    onNavigateToStep2()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .shadow(elevation = 5.dp, shape = RoundedCornerShape(28.dp), spotColor = PrimaryPurple.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
            ) {
                Text(
                    text = "Selanjutnya",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun FormLabel(label: String) {
    Text(
        text = buildAnnotatedString {
            append(label)
            withStyle(style = SpanStyle(color = RequiredRed, fontWeight = FontWeight.Bold)) {
                append(" *")
            }
        },
        fontFamily = PlusJakartaSansFamily,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = TextDark
    )
}

@Composable
fun defaultFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = PrimaryPurple,
    unfocusedBorderColor = BorderInactive,
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White,
    cursorColor = PrimaryPurple
)
