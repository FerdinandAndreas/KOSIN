package com.kosin.app.core.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kosin.app.core.theme.KosinBackground
import com.kosin.app.core.theme.KosinPrimary
import com.kosin.app.core.theme.KosinPrimaryLight
import com.kosin.app.core.theme.KosinPrimaryLighter
import com.kosin.app.core.theme.KosinTextPrimary
import com.kosin.app.core.theme.KosinTextSecondary
import com.kosin.app.core.theme.PlusJakartaSansFamily

enum class NotificationVisualType {
    HOUSING,
    CAMPUS,
    BILLING,
    ANNOUNCEMENT,
    SECURITY
}

data class KosinNotificationItem(
    val id: String,
    val category: String,
    val title: String,
    val message: String,
    val timeLabel: String,
    val visualType: NotificationVisualType = NotificationVisualType.HOUSING,
    val actionLabel: String? = null,
    val onClickAction: (() -> Unit)? = null
)

/**
 * Pusat Notifikasi Full-Screen bergaya aplikasi modern dengan filter kategori, status terbaca/belum dibaca, dan aksi langsung.
 */
@Composable
fun NotificationCenterFullFrame(
    headerTitle: String = "Notifikasi",
    items: List<KosinNotificationItem>,
    readIds: Set<String>,
    onMarkAsRead: (String) -> Unit,
    onMarkAllAsRead: () -> Unit,
    onDismiss: () -> Unit
) {
    val categories = remember(items) {
        listOf("Semua") + items.map { it.category }.distinct()
    }
    var selectedCategory by remember { mutableStateOf("Semua") }

    val filteredItems = remember(items, selectedCategory) {
        if (selectedCategory == "Semua") items else items.filter { it.category == selectedCategory }
    }
    val unreadCount = remember(items, readIds) {
        items.count { it.id !in readIds }
    }

    var visible by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { visible = true }

    fun requestDismiss() {
        if (!visible) return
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(KosinBackground)
                .navigationBarsPadding()
        ) {
            // Top AppBar Notifikasi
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
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(KosinPrimaryLighter)
                            .border(1.dp, Color(0xFFEAE5FC), CircleShape)
                            .clickable(onClick = { requestDismiss() }),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = KosinTextPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = headerTitle,
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = KosinTextPrimary
                            )
                            if (unreadCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(KosinPrimary)
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "$unreadCount Baru",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Informasi terbaru seputar KOSIN Madiun",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            color = KosinTextSecondary
                        )
                    }
                }

                if (unreadCount > 0) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(KosinPrimaryLight)
                            .clickable(onClick = onMarkAllAsRead)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DoneAll,
                            contentDescription = null,
                            tint = KosinPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Tandai Dibaca",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = KosinPrimary
                        )
                    }
                }
            }

            HorizontalDivider(color = Color(0xFFF3EFFE), thickness = 1.dp)

            // Baris Chip Filter Kategori
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(vertical = 10.dp),
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories) { category ->
                    val selected = selectedCategory == category
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) KosinPrimary else KosinPrimaryLighter)
                            .border(
                                width = 1.dp,
                                color = if (selected) KosinPrimary else Color(0xFFEAE5FC),
                                shape = RoundedCornerShape(50)
                            )
                            .clickable { selectedCategory = category }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = category,
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.sp,
                            color = if (selected) Color.White else KosinTextSecondary
                        )
                    }
                }
            }

            if (filteredItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(KosinPrimaryLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsNone,
                                contentDescription = null,
                                tint = KosinPrimary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Belum Ada Notifikasi",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                            color = KosinTextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Informasi terbaru kos, ketersediaan kamar, atau aktivitas akun akan muncul di sini.",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.5.sp,
                            color = KosinTextSecondary,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredItems, key = { it.id }) { notif ->
                        val isUnread = notif.id !in readIds
                        NotificationListItemCard(
                            item = notif,
                            isUnread = isUnread,
                            onClick = {
                                onMarkAsRead(notif.id)
                                notif.onClickAction?.invoke()
                            }
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun NotificationListItemCard(
    item: KosinNotificationItem,
    isUnread: Boolean,
    onClick: () -> Unit
) {
    val (icon, iconTint, iconBg) = when (item.visualType) {
        NotificationVisualType.HOUSING -> Triple(Icons.Default.Home, KosinPrimary, KosinPrimaryLight)
        NotificationVisualType.CAMPUS -> Triple(Icons.Default.School, Color(0xFF0284C7), Color(0xFFE0F2FE))
        NotificationVisualType.BILLING -> Triple(Icons.AutoMirrored.Filled.ReceiptLong, Color(0xFF15A06A), Color(0xFFD9F7E8))
        NotificationVisualType.ANNOUNCEMENT -> Triple(Icons.Default.Campaign, Color(0xFFD97706), Color(0xFFFEF3C7))
        NotificationVisualType.SECURITY -> Triple(Icons.Default.VerifiedUser, Color(0xFF7C3AED), Color(0xFFEDE9FE))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isUnread) 3.dp else 1.dp,
                shape = RoundedCornerShape(18.dp),
                spotColor = Color(0x186C5CE7)
            )
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isUnread) Color(0xFFF6F4FF) else Color.White
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isUnread) KosinPrimary.copy(alpha = 0.28f) else Color(0xFFEAE5FC)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(iconBg.copy(alpha = 0.75f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = item.category,
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = iconTint
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.timeLabel,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            color = KosinTextSecondary
                        )
                        if (isUnread) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(KosinPrimary)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = item.title,
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = KosinTextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = item.message,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    color = KosinTextSecondary,
                    lineHeight = 17.sp
                )

                if (!item.actionLabel.isNullOrBlank() && item.onClickAction != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = item.actionLabel,
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = KosinPrimary
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = KosinPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
