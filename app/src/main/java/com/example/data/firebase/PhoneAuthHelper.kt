package com.example.data.firebase

import android.app.Activity
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthMissingActivityForRecaptchaException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

private const val TAG = "PhoneAuthHelper"

object IndianPhoneValidator {
    fun normalizeDigits(raw: String): String {
        val digitsOnly = raw.filter { it.isDigit() }
        return when {
            digitsOnly.length >= 12 && digitsOnly.startsWith("91") -> digitsOnly.drop(2).take(10)
            digitsOnly.length >= 11 && digitsOnly.startsWith("0") -> digitsOnly.drop(1).take(10)
            else -> digitsOnly.take(10)
        }
    }

    fun validateIndianMobile(raw: String): Result<String> {
        val digits = normalizeDigits(raw)
        if (digits.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter your 10-digit Indian mobile number."))
        }
        if (digits.length != 10) {
            return Result.failure(IllegalArgumentException("Enter a valid 10-digit Indian mobile number (+91)."))
        }
        if (digits.first() !in '6'..'9') {
            return Result.failure(IllegalArgumentException("Indian mobile numbers must start with 6, 7, 8, or 9."))
        }
        return Result.success("+91$digits")
    }

    fun formatDisplayPhone(e164OrDigits: String): String {
        val digits = normalizeDigits(e164OrDigits)
        return if (digits.length == 10) {
            "+91 ${digits.substring(0, 5)} ${digits.substring(5)}"
        } else {
            "+91 $digits"
        }
    }
}

interface PhoneAuthGateway {
    fun sendVerificationCode(
        activity: Activity,
        e164Phone: String,
        isResend: Boolean,
        onCodeSent: (verificationId: String) -> Unit,
        onAutoVerified: (FirebaseUser) -> Unit,
        onVerificationFailed: (String) -> Unit
    )

    suspend fun verifyOtpCode(
        verificationId: String,
        otpCode: String
    ): Result<FirebaseUser>

    fun clearSession()
}

class FirebasePhoneAuthGateway(
    private val authProvider: () -> FirebaseAuth = { Firebase.auth }
) : PhoneAuthGateway {

    private val auth: FirebaseAuth
        get() = authProvider()

    private var resendToken: PhoneAuthProvider.ForceResendingToken? = null
    private var lastPhoneE164: String? = null

    override fun sendVerificationCode(
        activity: Activity,
        e164Phone: String,
        isResend: Boolean,
        onCodeSent: (verificationId: String) -> Unit,
        onAutoVerified: (FirebaseUser) -> Unit,
        onVerificationFailed: (String) -> Unit
    ) {
        if (lastPhoneE164 != e164Phone) {
            resendToken = null
            lastPhoneE164 = e164Phone
        }

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                auth.signInWithCredential(credential)
                    .addOnSuccessListener { result ->
                        val user = result.user
                        if (user != null) {
                            onAutoVerified(user)
                        } else {
                            onVerificationFailed("Phone verification completed, but no user session was returned.")
                        }
                    }
                    .addOnFailureListener { error ->
                        Log.e(TAG, "Auto sign-in with PhoneAuthCredential failed", error)
                        onVerificationFailed(mapPhoneAuthException(error))
                    }
            }

            override fun onVerificationFailed(e: FirebaseException) {
                Log.e(TAG, "Phone verification failed: ${e::class.java.simpleName}", e)
                onVerificationFailed(mapPhoneAuthException(e))
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                resendToken = token
                onCodeSent(verificationId)
            }
        }

        val optionsBuilder = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(e164Phone)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)

        val currentToken = resendToken
        if (isResend && currentToken != null) {
            optionsBuilder.setForceResendingToken(currentToken)
        }

        try {
            PhoneAuthProvider.verifyPhoneNumber(optionsBuilder.build())
        } catch (t: Throwable) {
            Log.e(TAG, "verifyPhoneNumber threw exception", t)
            onVerificationFailed(mapPhoneAuthException(t))
        }
    }

    override suspend fun verifyOtpCode(
        verificationId: String,
        otpCode: String
    ): Result<FirebaseUser> {
        val cleanCode = otpCode.filter { it.isDigit() }
        if (verificationId.isBlank()) {
            return Result.failure(IllegalStateException("OTP session expired. Tap Resend OTP for a new code."))
        }
        if (cleanCode.length != 6) {
            return Result.failure(IllegalArgumentException("Enter the 6-digit OTP sent to your mobile number."))
        }

        return try {
            val credential = PhoneAuthProvider.getCredential(verificationId, cleanCode)
            val result = auth.signInWithCredential(credential).await()
            val user = result.user
            if (user != null) {
                resendToken = null
                Result.success(user)
            } else {
                Result.failure(IllegalStateException("Verification succeeded, but user session is unavailable."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Log.e(TAG, "signInWithCredential failed", t)
            Result.failure(IllegalStateException(mapPhoneAuthException(t), t))
        }
    }

    override fun clearSession() {
        resendToken = null
        lastPhoneE164 = null
    }

    private fun mapPhoneAuthException(error: Throwable): String {
        return when (error) {
            is FirebaseAuthMissingActivityForRecaptchaException ->
                "Unable to open verification challenge. Please try again from the login screen."
            is FirebaseTooManyRequestsException ->
                "Too many OTP attempts for this number or device. Please wait a while and try again."
            is FirebaseNetworkException ->
                "Network connection unavailable. Check your internet and try again."
            is FirebaseAuthInvalidCredentialsException -> {
                when (error.errorCode) {
                    "ERROR_INVALID_VERIFICATION_CODE" ->
                        "Incorrect OTP code. Please check the 6-digit SMS code and try again."
                    "ERROR_SESSION_EXPIRED" ->
                        "This OTP code has expired. Tap Resend OTP to receive a new one."
                    else ->
                        "Invalid phone number or verification code. Please check your +91 number and retry."
                }
            }
            is FirebaseAuthException -> {
                when (error.errorCode) {
                    "ERROR_OPERATION_NOT_ALLOWED" ->
                        "Phone sign-in is not enabled on this Firebase project yet. Enable Phone Authentication in Firebase Console."
                    "ERROR_CAPTCHA_CHECK_FAILED" ->
                        "Security verification failed. Please retry sending the OTP."
                    "ERROR_APP_NOT_AUTHORIZED" ->
                        "This app signature is not authorized for Phone Auth in Firebase Console."
                    "ERROR_QUOTA_EXCEEDED" ->
                        "SMS OTP quota exceeded for this Firebase project. Try again later."
                    "ERROR_SESSION_EXPIRED" ->
                        "This OTP code has expired. Tap Resend OTP to receive a new one."
                    "ERROR_INVALID_VERIFICATION_CODE" ->
                        "Incorrect OTP code. Please check the 6-digit SMS code and try again."
                    else ->
                        error.localizedMessage ?: "Phone authentication failed (${error.errorCode})."
                }
            }
            else -> error.localizedMessage ?: "Phone verification failed. Please try again."
        }
    }
}
