package com.example.ui.screens.auth

import android.app.Activity
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.firebase.GoogleSignInButton
import com.example.data.firebase.findActivity
import com.example.model.AuthFormFeedback
import com.example.model.AuthMode
import com.example.model.AuthScreenState
import com.example.model.PhoneAuthUiState
import com.example.ui.components.PrototypeNoticeBanner
import com.example.ui.components.TikTokIndiaBrandMark
import com.example.ui.components.TricolorAccentBar
import com.google.firebase.auth.FirebaseUser
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TricolorGreen
import com.example.ui.theme.TricolorSaffron
import com.example.ui.theme.TricolorWhite

@Composable
fun AuthFlowScreen(
    screenState: AuthScreenState,
    authMode: AuthMode,
    feedback: AuthFormFeedback?,
    phoneAuthState: PhoneAuthUiState,
    onSelectScreenState: (AuthScreenState) -> Unit,
    onSelectAuthMode: (AuthMode) -> Unit,
    onPhoneInputChanged: (String) -> Unit,
    onSendPhoneOtp: (Activity?) -> Unit,
    onOtpCodeChanged: (String) -> Unit,
    onVerifyPhoneOtp: () -> Unit,
    onResendPhoneOtp: (Activity?) -> Unit,
    onBackFromOtp: () -> Unit,
    onSignInEmail: (String, String) -> Unit,
    onFirebaseGoogleSuccess: (FirebaseUser) -> Unit,
    onFirebaseGoogleError: (String) -> Unit,
    onCreateAccount: (String, String, String) -> Unit,
    onSendPasswordReset: (String) -> Unit,
    onContinueAsGuest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activity = LocalContext.current.findActivity()

    if (screenState == AuthScreenState.OTP_VERIFICATION) {
        BackHandler { onBackFromOtp() }
    } else if (screenState != AuthScreenState.LOGIN) {
        BackHandler { onSelectScreenState(AuthScreenState.LOGIN) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        ObsidianSurface,
                        ObsidianBlack,
                        ObsidianBlack
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when (screenState) {
                AuthScreenState.LOGIN -> LoginContent(
                    authMode = authMode,
                    feedback = feedback,
                    phoneAuthState = phoneAuthState,
                    onSelectAuthMode = onSelectAuthMode,
                    onPhoneInputChanged = onPhoneInputChanged,
                    onSendPhoneOtp = { onSendPhoneOtp(activity) },
                    onSignInEmail = onSignInEmail,
                    onFirebaseGoogleSuccess = onFirebaseGoogleSuccess,
                    onFirebaseGoogleError = onFirebaseGoogleError,
                    onNavigateSignUp = { onSelectScreenState(AuthScreenState.SIGN_UP) },
                    onNavigateForgot = { onSelectScreenState(AuthScreenState.FORGOT_PASSWORD) },
                    onContinueAsGuest = onContinueAsGuest
                )
                AuthScreenState.OTP_VERIFICATION -> OtpVerificationScreen(
                    phoneAuthState = phoneAuthState,
                    onOtpChange = onOtpCodeChanged,
                    onVerifyOtp = onVerifyPhoneOtp,
                    onResendOtp = { onResendPhoneOtp(activity) },
                    onBackToPhoneInput = onBackFromOtp
                )
                AuthScreenState.SIGN_UP -> SignUpContent(
                    feedback = feedback,
                    onCreateAccount = onCreateAccount,
                    onBackToLogin = { onSelectScreenState(AuthScreenState.LOGIN) }
                )
                AuthScreenState.FORGOT_PASSWORD -> ForgotPasswordContent(
                    feedback = feedback,
                    onSendReset = onSendPasswordReset,
                    onBackToLogin = { onSelectScreenState(AuthScreenState.LOGIN) }
                )
            }
        }
    }
}

@Composable
private fun LoginContent(
    authMode: AuthMode,
    feedback: AuthFormFeedback?,
    phoneAuthState: PhoneAuthUiState,
    onSelectAuthMode: (AuthMode) -> Unit,
    onPhoneInputChanged: (String) -> Unit,
    onSendPhoneOtp: () -> Unit,
    onSignInEmail: (String, String) -> Unit,
    onFirebaseGoogleSuccess: (FirebaseUser) -> Unit,
    onFirebaseGoogleError: (String) -> Unit,
    onNavigateSignUp: () -> Unit,
    onNavigateForgot: () -> Unit,
    onContinueAsGuest: () -> Unit
) {
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    Spacer(modifier = Modifier.height(8.dp))
    TikTokIndiaBrandMark(size = 76.dp, animateGlow = true)
    Spacer(modifier = Modifier.height(14.dp))

    Text(
        text = stringResource(R.string.auth_welcome_title),
        style = MaterialTheme.typography.headlineMedium,
        color = TextPrimary
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.auth_welcome_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary
    )
    Spacer(modifier = Modifier.height(12.dp))
    TricolorAccentBar(modifier = Modifier.width(88.dp), height = 3.dp)

    Spacer(modifier = Modifier.height(20.dp))

    // Phone vs Email segmented switch
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianSurfaceVariant)
            .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
            .padding(4.dp)
    ) {
        AuthModeChip(
            label = stringResource(R.string.auth_tab_phone),
            selected = authMode == AuthMode.PHONE,
            onClick = { onSelectAuthMode(AuthMode.PHONE) },
            modifier = Modifier.weight(1f).testTag("auth_mode_phone")
        )
        AuthModeChip(
            label = stringResource(R.string.auth_tab_email),
            selected = authMode == AuthMode.EMAIL,
            onClick = { onSelectAuthMode(AuthMode.EMAIL) },
            modifier = Modifier.weight(1f).testTag("auth_mode_email")
        )
    }

    Spacer(modifier = Modifier.height(18.dp))

    if (authMode == AuthMode.PHONE) {
        OutlinedTextField(
            value = phoneAuthState.phoneDigits,
            onValueChange = onPhoneInputChanged,
            enabled = !phoneAuthState.isSendingOtp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("login_phone_input"),
            label = { Text("Indian Mobile Number") },
            placeholder = { Text("98765 43210", color = TextMuted) },
            prefix = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(TricolorSaffron, TricolorWhite, TricolorGreen)
                                )
                            )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("+91 ", color = NeonCyan, fontWeight = FontWeight.Bold)
                }
            },
            leadingIcon = {
                Icon(Icons.Filled.PhoneAndroid, contentDescription = null, tint = NeonCyan)
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            shape = RoundedCornerShape(16.dp),
            colors = neonFieldColors()
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "We will send a 6-digit SMS verification code via Firebase Authentication.",
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
            modifier = Modifier.fillMaxWidth()
        )
    } else {
        OutlinedTextField(
            value = emailInput,
            onValueChange = { emailInput = it },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("login_email_input"),
            label = { Text("Email Address") },
            leadingIcon = {
                Icon(Icons.Filled.AlternateEmail, contentDescription = null, tint = NeonCyan)
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            shape = RoundedCornerShape(16.dp),
            colors = neonFieldColors()
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = passwordInput,
            onValueChange = { passwordInput = it },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("login_password_input"),
            label = { Text("Password") },
            leadingIcon = {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = NeonPink)
            },
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (passwordVisible) "Hide password" else "Show password",
                        tint = TextSecondary
                    )
                }
            },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            shape = RoundedCornerShape(16.dp),
            colors = neonFieldColors()
        )
    }

    if (authMode == AuthMode.EMAIL) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(
                onClick = onNavigateForgot,
                modifier = Modifier.testTag("forgot_password_button")
            ) {
                Text(stringResource(R.string.auth_forgot_password), color = NeonCyan)
            }
        }
    } else {
        Spacer(modifier = Modifier.height(8.dp))
    }

    val effectiveFeedback = feedback ?: phoneAuthState.errorMessage?.let {
        if (authMode == AuthMode.PHONE) AuthFormFeedback(false, it) else null
    }
    AuthFeedbackBanner(effectiveFeedback)

    Spacer(modifier = Modifier.height(6.dp))

    val isSendingPhoneOtp = authMode == AuthMode.PHONE && phoneAuthState.isSendingOtp
    Button(
        onClick = {
            if (authMode == AuthMode.PHONE) {
                onSendPhoneOtp()
            } else {
                onSignInEmail(emailInput, passwordInput)
            }
        },
        enabled = !isSendingPhoneOtp,
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("login_submit_button"),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = NeonPink,
            contentColor = TricolorWhite,
            disabledContainerColor = ObsidianElevated,
            disabledContentColor = TextMuted
        )
    ) {
        if (isSendingPhoneOtp) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = TricolorWhite,
                strokeWidth = 2.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Sending OTP...",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        } else {
            Text(
                text = if (authMode == AuthMode.PHONE) {
                    stringResource(R.string.auth_send_otp)
                } else {
                    stringResource(R.string.auth_login_cta)
                },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = ObsidianBorder)
        Text(
            text = "  OR  ",
            style = MaterialTheme.typography.labelMedium,
            color = TextMuted
        )
        HorizontalDivider(modifier = Modifier.weight(1f), color = ObsidianBorder)
    }

    Spacer(modifier = Modifier.height(16.dp))

    GoogleSignInButton(
        onAuthSuccess = onFirebaseGoogleSuccess,
        onAuthError = onFirebaseGoogleError
    )

    Spacer(modifier = Modifier.height(10.dp))

    OutlinedButton(
        onClick = onContinueAsGuest,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("guest_preview_button"),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan)
    ) {
        Text(
            text = stringResource(R.string.auth_guest_cta),
            style = MaterialTheme.typography.labelLarge
        )
    }

    Spacer(modifier = Modifier.height(16.dp))

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("New to TikTok India?", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
        TextButton(
            onClick = onNavigateSignUp,
            modifier = Modifier.testTag("create_account_link")
        ) {
            Text(
                text = stringResource(R.string.auth_create_account),
                color = NeonCyan,
                fontWeight = FontWeight.Bold
            )
        }
    }

    Spacer(modifier = Modifier.height(8.dp))
    PrototypeNoticeBanner(text = stringResource(R.string.prototype_notice))
}

@Composable
private fun SignUpContent(
    feedback: AuthFormFeedback?,
    onCreateAccount: (String, String, String) -> Unit,
    onBackToLogin: () -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var handle by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBackToLogin,
            modifier = Modifier.testTag("signup_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back to sign in",
                tint = TextPrimary
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "Create Account",
            style = MaterialTheme.typography.headlineSmall,
            color = TextPrimary
        )
    }

    Spacer(modifier = Modifier.height(12.dp))
    TricolorAccentBar(modifier = Modifier.fillMaxWidth(0.35f), height = 3.dp)
    Spacer(modifier = Modifier.height(16.dp))

    Text(
        text = "Claim your Bharat creator handle and explore the prototype feed.",
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
        modifier = Modifier.fillMaxWidth()
    )

    Spacer(modifier = Modifier.height(18.dp))

    OutlinedTextField(
        value = fullName,
        onValueChange = { fullName = it },
        modifier = Modifier.fillMaxWidth().testTag("signup_name_input"),
        label = { Text("Full Name") },
        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, tint = NeonCyan) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = neonFieldColors()
    )

    Spacer(modifier = Modifier.height(12.dp))

    OutlinedTextField(
        value = handle,
        onValueChange = { handle = it },
        modifier = Modifier.fillMaxWidth().testTag("signup_handle_input"),
        label = { Text("Creator Handle (e.g. @aarav_vibes)") },
        leadingIcon = { Icon(Icons.Filled.AlternateEmail, contentDescription = null, tint = TricolorSaffron) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = neonFieldColors()
    )

    Spacer(modifier = Modifier.height(12.dp))

    OutlinedTextField(
        value = contact,
        onValueChange = { contact = it },
        modifier = Modifier.fillMaxWidth().testTag("signup_contact_input"),
        label = { Text("Mobile (+91) or Email") },
        leadingIcon = { Icon(Icons.Filled.PhoneAndroid, contentDescription = null, tint = NeonCyan) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = neonFieldColors()
    )

    Spacer(modifier = Modifier.height(12.dp))

    OutlinedTextField(
        value = password,
        onValueChange = { password = it },
        modifier = Modifier.fillMaxWidth().testTag("signup_password_input"),
        label = { Text("Create Password") },
        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = NeonPink) },
        visualTransformation = PasswordVisualTransformation(),
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = neonFieldColors()
    )

    Spacer(modifier = Modifier.height(12.dp))
    AuthFeedbackBanner(feedback)
    Spacer(modifier = Modifier.height(12.dp))

    Button(
        onClick = { onCreateAccount(fullName, handle, contact) },
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("signup_submit_button"),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = NeonCyan,
            contentColor = ObsidianBlack
        )
    ) {
        Text(
            text = "Create Prototype Account",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
    }

    Spacer(modifier = Modifier.height(16.dp))
    PrototypeNoticeBanner(text = stringResource(R.string.prototype_notice))
}

@Composable
private fun ForgotPasswordContent(
    feedback: AuthFormFeedback?,
    onSendReset: (String) -> Unit,
    onBackToLogin: () -> Unit
) {
    var recoveryInput by remember { mutableStateOf("") }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBackToLogin,
            modifier = Modifier.testTag("forgot_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back to sign in",
                tint = TextPrimary
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "Reset Password",
            style = MaterialTheme.typography.headlineSmall,
            color = TextPrimary
        )
    }

    Spacer(modifier = Modifier.height(16.dp))
    Text(
        text = "Enter your registered +91 mobile number or email address to preview the recovery flow.",
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
        modifier = Modifier.fillMaxWidth()
    )

    Spacer(modifier = Modifier.height(20.dp))

    OutlinedTextField(
        value = recoveryInput,
        onValueChange = { recoveryInput = it },
        modifier = Modifier.fillMaxWidth().testTag("forgot_contact_input"),
        label = { Text("Phone (+91) or Email") },
        leadingIcon = { Icon(Icons.Filled.AlternateEmail, contentDescription = null, tint = NeonCyan) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = neonFieldColors()
    )

    Spacer(modifier = Modifier.height(14.dp))
    AuthFeedbackBanner(feedback)
    Spacer(modifier = Modifier.height(14.dp))

    Button(
        onClick = { onSendReset(recoveryInput) },
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("forgot_submit_button"),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = NeonPink,
            contentColor = TricolorWhite
        )
    ) {
        Text(
            text = "Send Reset Preview",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
    }

    Spacer(modifier = Modifier.height(12.dp))
    TextButton(onClick = onBackToLogin) {
        Text(stringResource(R.string.auth_back_to_login), color = NeonCyan)
    }
}

@Composable
private fun AuthModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) ObsidianElevated else Color.Transparent)
            .border(
                width = if (selected) 1.dp else 0.dp,
                brush = if (selected) Brush.horizontalGradient(listOf(NeonCyan, NeonPink)) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent)),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) TextPrimary else TextMuted
        )
    }
}

@Composable
private fun AuthFeedbackBanner(feedback: AuthFormFeedback?) {
    if (feedback == null) return
    val accent = if (feedback.isSuccess) SuccessGreen else ErrorRose
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Text(
            text = feedback.message,
            style = MaterialTheme.typography.bodySmall,
            color = accent
        )
    }
}

@Composable
private fun neonFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = NeonCyan,
    unfocusedBorderColor = ObsidianBorder,
    focusedContainerColor = ObsidianSurfaceVariant,
    unfocusedContainerColor = ObsidianSurfaceVariant,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedLabelColor = NeonCyan,
    unfocusedLabelColor = TextMuted,
    cursorColor = NeonCyan
)
