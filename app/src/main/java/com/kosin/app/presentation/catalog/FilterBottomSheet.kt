package com.kosin.app.presentation.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Bathtub
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoorSliding
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import com.kosin.app.core.util.FacilityUtils
import com.kosin.app.data.remote.dto.KosUiModel
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.core.util.CurrencyUtils
import kotlin.math.roundToInt

// Warna spesifik Figma Prominent Rounded Filter Bottom Sheet (Node: 367:8442)
private val FilterPurplePrimary = Color(0xFF5341CD)
private val FilterPurpleAccent = Color(0xFF6C5CE7)
private val FilterPillSelected = Color(0xFF5341CD)
private val FilterPillUnselected = Color(0xFFF1EBFF)
private val FilterBoxSelected = Color(0xFFE5DEFF)
private val FilterBoxUnselected = Color(0xFFF7F1FF)
private val FilterTextDark = Color(0xFF1B1736)
private val FilterTextMuted = Color(0xFF474554)
private val FilterGreenMadiun = Color(0xFF006641)

private const val SLIDER_MIN_PRICE = 350_000f
private const val SLIDER_MID_PRICE = 2_000_000f
private const val SLIDER_MAX_PRICE = 3_500_000f
private const val SLIDER_STEP = 50_000f

private fun priceToSliderFraction(price: Float): Float {
    val clamped = price.coerceIn(SLIDER_MIN_PRICE, SLIDER_MAX_PRICE)
    return if (clamped <= SLIDER_MID_PRICE) {
        0.5f * (clamped - SLIDER_MIN_PRICE) / (SLIDER_MID_PRICE - SLIDER_MIN_PRICE)
    } else {
        0.5f + 0.5f * (clamped - SLIDER_MID_PRICE) / (SLIDER_MAX_PRICE - SLIDER_MID_PRICE)
    }
}

private fun sliderFractionToPrice(fraction: Float): Float {
    val clamped = fraction.coerceIn(0f, 1f)
    val raw = if (clamped <= 0.5f) {
        SLIDER_MIN_PRICE + (clamped / 0.5f) * (SLIDER_MID_PRICE - SLIDER_MIN_PRICE)
    } else {
        SLIDER_MID_PRICE + ((clamped - 0.5f) / 0.5f) * (SLIDER_MAX_PRICE - SLIDER_MID_PRICE)
    }
    return ((raw / SLIDER_STEP).roundToInt() * SLIDER_STEP).coerceIn(SLIDER_MIN_PRICE, SLIDER_MAX_PRICE)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterBottomSheet(
    currentMinPrice: Int,
    currentMaxPrice: Int,
    currentType: String,
    currentDistrict: String,
    currentFacilities: Set<String>,
    totalMatchingKos: Int,
    allProperties: List<KosUiModel> = emptyList(),
    onDismiss: () -> Unit,
    onApplyFilter: (min: Int, max: Int, type: String, district: String, facilities: Set<String>) -> Unit,
    onResetFilter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // State Lokal di dalam Sheet
    var localMinPrice by remember { mutableStateOf(currentMinPrice.toFloat().coerceIn(350000f, 3500000f)) }
    var localMaxPrice by remember { mutableStateOf(currentMaxPrice.toFloat().coerceIn(350000f, 3500000f)) }
    var localType by remember { mutableStateOf(currentType) }
    var localDistrict by remember { mutableStateOf(currentDistrict) }
    var localFacilities by remember { mutableStateOf(currentFacilities.toMutableSet()) }

    val dynamicMatchingKos = remember(localMinPrice, localMaxPrice, localType, localDistrict, localFacilities, allProperties) {
        if (allProperties.isEmpty()) {
            totalMatchingKos
        } else {
            allProperties.count { kos ->
                val matchesDistrict = localDistrict == "Semua" || kos.district.equals(localDistrict, ignoreCase = true)
                val matchesType = localType == "Semua" || kos.propertyType.equals(localType, ignoreCase = true)
                val minP = localMinPrice.toInt()
                val maxP = localMaxPrice.toInt()
                val matchesPrice = if (maxP >= 3500000) kos.priceIdr >= minP else kos.priceIdr in minP..maxP
                val matchesFacilities = FacilityUtils.matchesAll(kos.facilities, localFacilities)
                matchesDistrict && matchesType && matchesPrice && matchesFacilities
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color.White,
        dragHandle = null,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            // 1. Drag Handle & Sticky Header (Figma Node: 367:8443)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Drag handle pill
                Box(
                    modifier = Modifier
                        .size(width = 40.dp, height = 4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFC8C4D7).copy(alpha = 0.6f))
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Tombol Tutup Silang
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF1EBFF))
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Tutup Filter",
                            tint = FilterPurplePrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    // Judul & Subtitle Kawasan Madiun
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Filter Katalog",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FilterTextDark
                        )
                        Text(
                            text = "Kawasan Kota Madiun",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FilterTextMuted
                        )
                    }

                    // Tombol Reset
                    Text(
                        text = "Reset",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FilterPurplePrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                localMinPrice = 350000f
                                localMaxPrice = 2000000f
                                localType = "Semua"
                                localDistrict = "Semua"
                                localFacilities = mutableSetOf()
                                onResetFilter()
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Garis pembatas halus
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color(0xFFF1EBFF))
            )

            // 2. Scrollable Body Content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Section 1: Rentang Harga (Figma Node: 367:8458)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AttachMoney,
                                contentDescription = null,
                                tint = FilterPurplePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Rentang Harga",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = FilterTextDark
                            )
                        }

                        Text(
                            text = "Per kamar / bulan",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FilterTextMuted
                        )
                    }

                    // 2 Price Cards: Minimum & Maksimum
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Card Minimum
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(24.dp))
                                .background(FilterBoxUnselected)
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "Minimum",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = FilterTextMuted
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = CurrencyUtils.formatRupiah(localMinPrice.toInt()),
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = FilterPurplePrimary
                            )
                        }

                        // Card Maksimum
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(24.dp))
                                .background(FilterBoxUnselected)
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "Maksimum",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = FilterTextMuted
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = CurrencyUtils.formatRupiah(localMaxPrice.toInt()),
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = FilterPurplePrimary
                            )
                        }
                    }

                    // Dual Slider Visual (RangeSlider Material 3 - Titik Tengah Akurat di Rp 2 jt)
                    val sliderRange = priceToSliderFraction(localMinPrice)..priceToSliderFraction(localMaxPrice)
                    RangeSlider(
                        value = sliderRange,
                        onValueChange = { range ->
                            val newMin = sliderFractionToPrice(range.start)
                            val newMax = sliderFractionToPrice(range.endInclusive)
                            localMinPrice = newMin.coerceAtMost(newMax)
                            localMaxPrice = newMax.coerceAtLeast(newMin)
                        },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = FilterPurplePrimary,
                            activeTrackColor = FilterPurpleAccent,
                            inactiveTrackColor = FilterPillUnselected
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Rp 350 rb",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FilterTextMuted
                        )
                        Text(
                            text = "Rp 2 jt",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FilterTextMuted
                        )
                        Text(
                            text = "Rp 3,5 jt+",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FilterTextMuted
                        )
                    }
                }

                // Section 2: Tipe Kos (Figma Node: 367:8490)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.People,
                            contentDescription = null,
                            tint = FilterPurplePrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Tipe Kos",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FilterTextDark
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val types = listOf(
                            "Semua" to "Semua",
                            "putra" to "♂ Putra",
                            "putri" to "Putri",
                            "campur" to "Campur"
                        )
                        types.forEach { (key, label) ->
                            val isSelected = localType.equals(key, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (isSelected) FilterPillSelected else FilterPillUnselected)
                                    .clickable { localType = key },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) Color.White else FilterTextMuted
                                )
                            }
                        }
                    }
                }

                // Section 3: Lokasi Kecamatan (Figma Node: 367:8507)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = FilterPurplePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Lokasi Kecamatan",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = FilterTextDark
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MyLocation,
                                contentDescription = null,
                                tint = FilterGreenMadiun,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Kota Madiun",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = FilterGreenMadiun
                            )
                        }
                    }

                    // Chips Kecamatan
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val districts = listOf("Semua", "Kartoharjo", "Taman", "Manguharjo")
                        districts.forEach { dist ->
                            val isSelected = localDistrict.equals(dist, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (isSelected) FilterPillSelected else FilterPillUnselected)
                                    .clickable { localDistrict = dist }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (isSelected && dist != "Semua") {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    Text(
                                        text = dist,
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) Color.White else FilterTextMuted
                                    )
                                }
                            }
                        }
                    }
                }

                // Section 4: Fasilitas Wajib (Figma Node: 367:8529)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bed,
                                contentDescription = null,
                                tint = FilterPurplePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Fasilitas Wajib",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = FilterTextDark
                            )
                        }

                        Text(
                            text = "Bisa pilih lebih dari 1",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FilterTextMuted
                        )
                    }

                    // 2-Column Grid of 6 Facilities
                    val facilitiesList = listOf(
                        "WiFi Cepat" to Icons.Default.Wifi,
                        "KM Dalam" to Icons.Default.Bathtub,
                        "AC Dingin" to Icons.Default.AcUnit,
                        "Parkir Motor" to Icons.Default.TwoWheeler,
                        "Dapur Bersama" to Icons.Default.Kitchen,
                        "Kasur & Lemari" to Icons.Default.DoorSliding
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (i in facilitiesList.indices step 2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val item1 = facilitiesList[i]
                                val isSelected1 = localFacilities.contains(item1.first)
                                FacilitySelectBox(
                                    name = item1.first,
                                    icon = item1.second,
                                    isSelected = isSelected1,
                                    onToggle = {
                                        val newSet = localFacilities.toMutableSet()
                                        if (isSelected1) newSet.remove(item1.first) else newSet.add(item1.first)
                                        localFacilities = newSet
                                    },
                                    modifier = Modifier.weight(1f)
                                )

                                if (i + 1 < facilitiesList.size) {
                                    val item2 = facilitiesList[i + 1]
                                    val isSelected2 = localFacilities.contains(item2.first)
                                    FacilitySelectBox(
                                        name = item2.first,
                                        icon = item2.second,
                                        isSelected = isSelected2,
                                        onToggle = {
                                            val newSet = localFacilities.toMutableSet()
                                            if (isSelected2) newSet.remove(item2.first) else newSet.add(item2.first)
                                            localFacilities = newSet
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Section 5: Tip Madiun Card (Figma Node: 367:8593)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFFF1EBFF))
                        .padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(FilterPurplePrimary.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = FilterPurplePrimary,
                                modifier = Modifier.size(15.dp)
                            )
                        }

                        Text(
                            text = "Tip Madiun: Kos di area Kartoharjo paling dekat ke kampus Poltrans & RSUD Sogaten.",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            color = FilterTextMuted,
                            lineHeight = 17.sp
                        )
                    }
                }
            }

            // 3. Fixed Action Bar di Bawah (Figma Node: 367:8600)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Tombol Reset Kiri
                Button(
                    onClick = {
                        localMinPrice = 350000f
                        localMaxPrice = 2000000f
                        localType = "Semua"
                        localDistrict = "Semua"
                        localFacilities = mutableSetOf()
                        onResetFilter()
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF1EBFF)),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(
                        text = "Reset",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FilterPurplePrimary
                    )
                }

                // Tombol Terapkan Filter Kanan (dengan badge jumlah kos)
                Button(
                    onClick = {
                        onApplyFilter(
                            localMinPrice.toInt(),
                            localMaxPrice.toInt(),
                            localType,
                            localDistrict,
                            localFacilities
                        )
                        onDismiss()
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = FilterPurpleAccent),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .shadow(elevation = 4.dp, shape = RoundedCornerShape(50))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Terapkan Filter",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.22f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "($dynamicMatchingKos Kos)",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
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
 * Kotak Pilihan Fasilitas Wajib (Bisa dicentang/dipilih)
 */
@Composable
private fun FacilitySelectBox(
    name: String,
    icon: ImageVector,
    isSelected: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (isSelected) FilterBoxSelected else FilterBoxUnselected)
            .clickable { onToggle() }
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isSelected) FilterPurplePrimary else FilterTextMuted,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = name,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isSelected) FilterTextDark else FilterTextMuted
                )
            }

            // Badge centang atau plus
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) FilterPurplePrimary else Color(0xFFEBE5FF)),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Terpilih",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                } else {
                    Text(
                        text = "+",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = FilterTextMuted
                    )
                }
            }
        }
    }
}
