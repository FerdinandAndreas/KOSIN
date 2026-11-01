package com.kosin.app.core.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kosin.app.R

/**
 * Komponen Logo Resmi KOSIN Madiun
 * Menggunakan aset asli LogoKosin berkualitas tinggi.
 */
@Composable
fun KosinLogo(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    contentDescription: String? = "Logo Kosin Madiun"
) {
    Image(
        painter = painterResource(id = R.drawable.logo_kosin),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}
