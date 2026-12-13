package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueBorder
import com.example.ui.theme.BrandBlueContainer
import com.example.ui.theme.CharcoalPrimary
import com.example.ui.theme.CharcoalSecondary
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SoftCardSurface
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.viewmodel.AuthFlowUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Facebook-style Public User Account creation & login with Mobile Number + SMS OTP.
 * Binds each account's private vault to a hardware-backed Android Keystore AES-256-GCM key on this device.
 */
@Composable
fun PhoneOtpAuthScreen(
    authState: AuthFlowUiState,
    onRequestOtp: (phone: String) -> Unit,
    onVerifyOtp: (phone: String, displayName: String, otpCode: String) -> Unit,
    onResetOtp: () -> Unit,
    onSecretOwnerTrigger: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var displayName by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }

    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val hasActiveChallenge = authState.activeChallenge != null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PureWhite)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp),
        ) {
            // App Emblem (with hidden 3-second hold for App Owner Maintenance Login)
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .testTag("auth_brand_emblem")
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp))
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            var triggered = false
                            val job = scope.launch {
                                delay(3_000L)
                                triggered = true
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSecretOwnerTrigger()
                            }
                            waitForUpOrCancellation()
                            if (!triggered) job.cancel()
                        }
                    },
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_app_icon_emblem_1797091280081),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.auth_title),
                style = MaterialTheme.typography.headlineMedium,
                color = CharcoalPrimary,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.auth_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = CharcoalSecondary,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Form Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(SoftCardSurface)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(22.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { if (it.length <= 40) displayName = it },
                    label = { Text("Full Name / Public Handle") },
                    placeholder = { Text("e.g., Rahul Sharma", color = SlateMuted) },
                    leadingIcon = {
                        Icon(Icons.Filled.Person, contentDescription = null, tint = BrandBlue)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = lightFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_name_input"),
                )

                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { if (it.length <= 16) phoneNumber = it },
                    label = { Text("Mobile Number") },
                    placeholder = { Text("+91 9876543210", color = SlateMuted) },
                    leadingIcon = {
                        Icon(Icons.Filled.Phone, contentDescription = null, tint = BrandBlue)
                    },
                    enabled = !hasActiveChallenge,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(14.dp),
                    colors = lightFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_phone_input"),
                )

                if (hasActiveChallenge) {
                    OutlinedTextField(
                        value = otpCode,
                        onValueChange = { next ->
                            if (next.length <= 6 && next.all { it.isDigit() }) otpCode = next
                        },
                        label = { Text("6-Digit SMS OTP") },
                        placeholder = { Text("Enter 6-digit code", color = SlateMuted) },
                        leadingIcon = {
                            Icon(Icons.Filled.Sms, contentDescription = null, tint = SuccessGreen)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        shape = RoundedCornerShape(14.dp),
                        colors = lightFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_otp_input"),
                    )
                }

                if (!authState.infoMessage.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(BrandBlueContainer)
                            .border(1.dp, BrandBlueBorder, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                    ) {
                        Text(
                            text = authState.infoMessage,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = BrandBlue,
                        )
                    }
                }

                if (!authState.errorMessage.isNullOrBlank()) {
                    Text(
                        text = authState.errorMessage,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = ErrorCrimson,
                    )
                }

                if (!hasActiveChallenge) {
                    Button(
                        onClick = { onRequestOtp(phoneNumber) },
                        enabled = phoneNumber.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandBlue,
                            contentColor = PureWhite,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("auth_send_otp_button"),
                    ) {
                        Text(
                            text = "Send SMS OTP",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                } else {
                    Button(
                        onClick = { onVerifyOtp(phoneNumber, displayName, otpCode) },
                        enabled = otpCode.length == 6,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandBlue,
                            contentColor = PureWhite,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("auth_verify_otp_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Verify OTP & Unlock Device Vault",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }

                    TextButton(
                        onClick = {
                            otpCode = ""
                            onResetOtp()
                        },
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Text("Change Phone Number / Resend OTP", color = BrandBlue)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Hardware-Backed E2EE Guarantee Banner
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SuccessGreenContainer)
                    .padding(14.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Hardware encryption",
                    tint = SuccessGreen,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Device-Locked E2EE: Your private profile & UPI ID are encrypted with an Android Keystore AES-256-GCM key on this device. Even the App Owner cannot view or log into your account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CharcoalPrimary,
                )
            }
        }
    }
}

@Composable
fun lightFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = PureWhite,
    unfocusedContainerColor = PureWhite,
    disabledContainerColor = SoftCardSurface,
    focusedBorderColor = BrandBlue,
    unfocusedBorderColor = HairlineBorder,
    disabledBorderColor = HairlineBorder,
    focusedTextColor = CharcoalPrimary,
    unfocusedTextColor = CharcoalPrimary,
    disabledTextColor = SlateMuted,
    focusedLabelColor = BrandBlue,
    unfocusedLabelColor = SlateMuted,
    cursorColor = BrandBlue,
)
