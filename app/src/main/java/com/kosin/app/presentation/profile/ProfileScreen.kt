package com.kosin.app.presentation.profile

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.kosin.app.core.theme.KosinPrimary

@Composable
fun ProfileScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToRegister: () -> Unit,
    onNavigateToOwnerMode: () -> Unit,
    onNavigateToOccupiedKos: () -> Unit = {},
    onNavigateToInquiries: () -> Unit = {},
    viewModel: ProfileViewModel = hiltViewModel(),
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val notificationSettings by viewModel.notificationPrivacySettings.collectAsState()

    AnimatedContent(
        targetState = uiState,
        transitionSpec = {
            (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                scaleIn(initialScale = 0.985f, animationSpec = tween(240, easing = FastOutSlowInEasing)))
                .togetherWith(fadeOut(tween(180, easing = FastOutSlowInEasing)))
        },
        label = "profile_state_transition"
    ) { state ->
        when (state) {
            is ProfileUiState.Loading -> {
                Box(
                    modifier = modifier
                        .fillMaxSize()
                        .background(Color(0xFFF8F9FD)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(36.dp),
                        color = KosinPrimary,
                        strokeWidth = 3.dp
                    )
                }
            }

            is ProfileUiState.Guest -> {
                GuestProfileScreen(
                    onNavigateToLogin = onNavigateToLogin,
                    onNavigateToRegister = onNavigateToRegister,
                    modifier = modifier
                )
            }

            is ProfileUiState.LoggedIn -> {
                UserProfileScreen(
                    profile = state.profile,
                    notifInquiryEnabled = notificationSettings.notifInquiryEnabled,
                    notifPromoEnabled = notificationSettings.notifPromoEnabled,
                    onSaveNotificationSettings = { inquiryEnabled, promoEnabled ->
                        viewModel.saveNotificationPrivacySettings(inquiryEnabled, promoEnabled)
                    },
                    onLogout = { viewModel.logout() },
                    onNavigateToOwnerMode = onNavigateToOwnerMode,
                    onNavigateToOccupiedKos = onNavigateToOccupiedKos,
                    onNavigateToInquiries = onNavigateToInquiries,
                    onUpdateAvatar = { url -> viewModel.updateUserAvatar(url) },
                    onChangePassword = { oldPwd, newPwd, onOk, onErr ->
                        viewModel.changePassword(oldPwd, newPwd, onOk, onErr)
                    },
                    modifier = modifier
                )
            }
        }
    }
}
