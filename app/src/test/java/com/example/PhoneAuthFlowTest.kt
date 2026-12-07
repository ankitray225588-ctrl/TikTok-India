package com.example

import com.example.data.firebase.IndianPhoneValidator
import com.example.data.firebase.PhoneAuthGateway
import com.example.model.AuthScreenState
import com.example.model.MainNavDestination
import com.example.viewmodel.TikTokIndiaViewModel
import com.google.firebase.auth.FirebaseUser
import android.app.Activity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PhoneAuthFlowTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun indianMobileValidationRejectsInvalidNumbersAndNormalizesValidOnes() {
        assertTrue(IndianPhoneValidator.validateIndianMobile("").isFailure)
        assertTrue(IndianPhoneValidator.validateIndianMobile("98765").isFailure)
        assertTrue(IndianPhoneValidator.validateIndianMobile("5123456789").isFailure)
        assertTrue(IndianPhoneValidator.validateIndianMobile("1234567890").isFailure)

        val valid = IndianPhoneValidator.validateIndianMobile("9876543210")
        assertTrue(valid.isSuccess)
        assertEquals("+919876543210", valid.getOrNull())

        val prefixed = IndianPhoneValidator.validateIndianMobile("+91 81234-56789")
        assertTrue(prefixed.isSuccess)
        assertEquals("+918123456789", prefixed.getOrNull())
        assertEquals("+91 81234 56789", IndianPhoneValidator.formatDisplayPhone("+918123456789"))
    }

    @Test
    fun invalidPhoneShowsErrorWithoutCallingGatewayOrOpeningOtpScreen() {
        var gatewayCalled = false
        val fakeGateway = object : PhoneAuthGateway {
            override fun sendVerificationCode(
                activity: Activity,
                e164Phone: String,
                isResend: Boolean,
                onCodeSent: (String) -> Unit,
                onAutoVerified: (FirebaseUser) -> Unit,
                onVerificationFailed: (String) -> Unit
            ) {
                gatewayCalled = true
            }

            override suspend fun verifyOtpCode(verificationId: String, otpCode: String) =
                Result.failure<FirebaseUser>(IllegalStateException("unused"))

            override fun clearSession() = Unit
        }

        val vm = TikTokIndiaViewModel(phoneAuthGateway = fakeGateway)
        vm.updatePhoneDigits("4123456789")
        vm.sendPhoneOtp(activity = null)

        assertFalse(gatewayCalled)
        assertEquals(AuthScreenState.LOGIN, vm.uiState.value.authScreenState)
        assertNotNull(vm.uiState.value.phoneAuthState.errorMessage)
        assertFalse(vm.uiState.value.isAuthenticated)
    }

    @Test
    fun verifyOtpValidationRejectsIncompleteCodeAndMissingSession() = runTest {
        val fakeGateway = object : PhoneAuthGateway {
            override fun sendVerificationCode(
                activity: Activity,
                e164Phone: String,
                isResend: Boolean,
                onCodeSent: (String) -> Unit,
                onAutoVerified: (FirebaseUser) -> Unit,
                onVerificationFailed: (String) -> Unit
            ) = Unit

            override suspend fun verifyOtpCode(verificationId: String, otpCode: String) =
                Result.failure<FirebaseUser>(IllegalStateException("Invalid OTP"))

            override fun clearSession() = Unit
        }

        val vm = TikTokIndiaViewModel(phoneAuthGateway = fakeGateway)
        vm.verifyPhoneOtp()
        assertNotNull(vm.uiState.value.phoneAuthState.errorMessage)
        assertFalse(vm.uiState.value.isAuthenticated)

        vm.updateOtpCode("123")
        assertEquals("123", vm.uiState.value.phoneAuthState.otpCode)

        vm.backFromOtpVerification()
        assertEquals(AuthScreenState.LOGIN, vm.uiState.value.authScreenState)
        assertEquals("", vm.uiState.value.phoneAuthState.otpCode)
        assertNull(vm.uiState.value.phoneAuthState.errorMessage)
        assertEquals(MainNavDestination.HOME, vm.uiState.value.currentNav)

        advanceUntilIdle()
    }
}
