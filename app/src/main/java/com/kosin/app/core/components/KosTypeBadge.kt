package com.kosin.app.core.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kosin.app.core.theme.BadgeCampurBg
import com.kosin.app.core.theme.BadgeCampurText
import com.kosin.app.core.theme.BadgePutraBg
import com.kosin.app.core.theme.BadgePutraText
import com.kosin.app.core.theme.BadgePutriBg
import com.kosin.app.core.theme.BadgePutriText
import com.kosin.app.core.theme.PlusJakartaSansFamily

@Composable
fun KosTypeBadge(
    type: String,
    modifier: Modifier = Modifier
) {
    val (bgColor, textColor, label) = when (type.lowercase()) {
        "putra" -> Triple(BadgePutraBg, BadgePutraText, "Kos Putra")
        "putri" -> Triple(BadgePutriBg, BadgePutriText, "Kos Putri")
        "campur" -> Triple(BadgeCampurBg, BadgeCampurText, "Kos Campur")
        else -> Triple(BadgeCampurBg, BadgeCampurText, "Kos ${type.replaceFirstChar { it.uppercase() }}")
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}
