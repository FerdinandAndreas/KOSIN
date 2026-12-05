package com.kosin.app.presentation.owner.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kosin.app.core.theme.PlusJakartaSansFamily

private val ActivePurple = Color(0xFF6C5CE7)
private val InactivePurple = Color(0xFFC7B9FF)
private val InactiveBg = Color(0xFFEFEAFF)
private val TextDark = Color(0xFF1B1736)
private val TextMuted = Color(0xFF7A7694)

/**
 * Step Indicator 3 Langkah: Data Diri (1) -> Informasi Kos (2) -> Dokumen (3)
 * Sesuai Figma Image #5 & #6
 */
@Composable
fun OwnerStepIndicator(
    currentStep: Int, // 1, 2, atau 3
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            // Step 1
            StepCircle(
                number = 1,
                isActive = currentStep >= 1,
                isCompleted = currentStep > 1
            )

            // Line 1-2
            HorizontalDivider(
                modifier = Modifier
                    .weight(1f)
                    .height(2.dp)
                    .background(if (currentStep >= 2) ActivePurple else InactivePurple),
                thickness = 2.dp,
                color = if (currentStep >= 2) ActivePurple else InactivePurple
            )

            // Step 2
            StepCircle(
                number = 2,
                isActive = currentStep >= 2,
                isCompleted = currentStep > 2
            )

            // Line 2-3
            HorizontalDivider(
                modifier = Modifier
                    .weight(1f)
                    .height(2.dp)
                    .background(if (currentStep >= 3) ActivePurple else InactivePurple),
                thickness = 2.dp,
                color = if (currentStep >= 3) ActivePurple else InactivePurple
            )

            // Step 3
            StepCircle(
                number = 3,
                isActive = currentStep >= 3,
                isCompleted = false
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Label teks di bawah masing-masing lingkaran
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Data Diri",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 11.5.sp,
                fontWeight = if (currentStep == 1) FontWeight.Bold else FontWeight.Medium,
                color = if (currentStep == 1) TextDark else TextMuted,
                modifier = Modifier.padding(start = 2.dp)
            )

            Text(
                text = "Informasi Kos",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 11.5.sp,
                fontWeight = if (currentStep == 2) FontWeight.Bold else FontWeight.Medium,
                color = if (currentStep == 2) TextDark else TextMuted
            )

            Text(
                text = "Dokumen",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 11.5.sp,
                fontWeight = if (currentStep == 3) FontWeight.Bold else FontWeight.Medium,
                color = if (currentStep == 3) TextDark else TextMuted,
                modifier = Modifier.padding(end = 4.dp)
            )
        }
    }
}

@Composable
private fun StepCircle(
    number: Int,
    isActive: Boolean,
    isCompleted: Boolean
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (isActive) ActivePurple else InactiveBg),
        contentAlignment = Alignment.Center
    ) {
        if (isCompleted) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        } else {
            Text(
                text = number.toString(),
                fontFamily = PlusJakartaSansFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = if (isActive) Color.White else ActivePurple
            )
        }
    }
}
