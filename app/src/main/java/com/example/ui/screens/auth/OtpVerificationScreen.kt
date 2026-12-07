package com.example.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.firebase.IndianPhoneValidator
import com.example.model.PhoneAuthUiState
import com.example.ui.components.TricolorAccentBar
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TricolorGreen
import com.example.ui.theme.TricolorSaffron
import com.example.ui.theme.TricolorWhite

@Composable
fun OtpVerificationScreen(
    phoneAuthState: PhoneAuthUiState,
    onOtpChange: (String) -> Unit,
    onVerifyOtp: () -> Unit,
    onResendOtp: () -> Unit,
    onBackToPhoneInput: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val displayPhone = remember(phoneAuthState.formattedPhoneE164, phoneAuthState.phoneDigits) {
        IndianPhoneValidator.formatDisplayPhone(
            phoneAuthState.formattedPhoneE164.ifBlank { phoneAuthState.phoneDigits }
        )
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackToPhoneInput,
                enabled = !phoneAuthState.isVerifyingOtp,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("otp_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to phone number",
                    tint = TextPrimary
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.auth_otp_title),
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(ObsidianElevated)
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(listOf(TricolorSaffron, NeonCyan, NeonPink, TricolorGreen)),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Sms,
                contentDescription = null,
                tint = NeonCyan,
                modifier = Modifier.size(30.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        TricolorAccentBar(modifier = Modifier.width(88.dp), height = 3.dp)
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Enter the 6-digit verification code sent via SMS to",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = displayPhone,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = NeonCyan
            )
            TextButton(
                onClick = onBackToPhoneInput,
                enabled = !phoneAuthState.isVerifyingOtp,
                modifier = Modifier.testTag("otp_change_number_button")
            ) {
                Text(
                    text = "Change",
                    style = MaterialTheme.typography.labelLarge,
                    color = NeonPink
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // 6-digit OTP Input backed by BasicTextField for seamless keyboard + SMS autofill
        BasicTextField(
            value = phoneAuthState.otpCode,
            onValueChange = { raw -> onOtpChange(raw.filter { it.isDigit() }.take(6)) },
            enabled = !phoneAuthState.isVerifyingOtp,
            singleLine = true,
            cursorBrush = SolidColor(NeonCyan),
            textStyle = TextStyle(color = TricolorWhite, fontSize = 1.sp),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.NumberPassword,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    keyboardController?.hide()
                    if (phoneAuthState.otpCode.length == 6 && !phoneAuthState.isVerifyingOtp) {
                        onVerifyOtp()
                    }
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .testTag("otp_code_input"),
            decorationBox = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            focusRequester.requestFocus()
                            keyboardController?.show()
                        },
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val code = phoneAuthState.otpCode
                    for (index in 0 until 6) {
                        val char = code.getOrNull(index)?.toString() ?: ""
                        val isFocusedCell = index == code.length.coerceAtMost(5)
                        val borderColor = when {
                            phoneAuthState.errorMessage != null -> ErrorRose
                            char.isNotEmpty() -> NeonCyan
                            isFocusedCell -> NeonPink
                            else -> ObsidianBorder
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(ObsidianSurfaceVariant)
                                .border(
                                    width = if (isFocusedCell || char.isNotEmpty()) 1.5.dp else 1.dp,
                                    color = borderColor,
                                    shape = RoundedCornerShape(14.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = char,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        val errorMsg = phoneAuthState.errorMessage
        val statusMsg = phoneAuthState.statusMessage
        if (!errorMsg.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ErrorRose.copy(alpha = 0.14f))
                    .border(1.dp, ErrorRose.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    .padding(12.dp)
                    .testTag("otp_error_banner")
            ) {
                Text(
                    text = errorMsg,
                    style = MaterialTheme.typography.bodySmall,
                    color = ErrorRose
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        } else if (!statusMsg.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SuccessGreen.copy(alpha = 0.14f))
                    .border(1.dp, SuccessGreen.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = statusMsg,
                    style = MaterialTheme.typography.bodySmall,
                    color = SuccessGreen
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        Button(
            onClick = {
                keyboardController?.hide()
                onVerifyOtp()
            },
            enabled = phoneAuthState.otpCode.length == 6 &&
                !phoneAuthState.isVerifyingOtp &&
                !phoneAuthState.isSendingOtp,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("otp_verify_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = NeonPink,
                contentColor = TricolorWhite,
                disabledContainerColor = ObsidianElevated,
                disabledContentColor = TextMuted
            )
        ) {
            if (phoneAuthState.isVerifyingOtp) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = TricolorWhite,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Verifying OTP...",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            } else {
                Text(
                    text = stringResource(R.string.auth_verify_otp),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Didn't receive the SMS?",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.width(4.dp))
            if (phoneAuthState.isSendingOtp) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = NeonCyan,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Sending...",
                    style = MaterialTheme.typography.labelLarge,
                    color = NeonCyan
                )
            } else if (phoneAuthState.resendSecondsRemaining > 0) {
                Text(
                    text = "Resend in ${phoneAuthState.resendSecondsRemaining}s",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextMuted,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                )
            } else {
                TextButton(
                    onClick = onResendOtp,
                    enabled = !phoneAuthState.isVerifyingOtp,
                    modifier = Modifier.testTag("otp_resend_button")
                ) {
                    Text(
                        text = stringResource(R.string.auth_resend_otp),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = NeonCyan
                    )
                }
            }
        }
    }
}
