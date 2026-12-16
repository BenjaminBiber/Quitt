package io.github.benjaminbiber.quitt.lock

import android.app.KeyguardManager
import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.fragment.app.FragmentActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine

class AndroidBiometricAuthenticator @Inject constructor(@ApplicationContext private val context: Context) :
    BiometricAuthenticator {
    override fun availability(): AuthAvailability {
        if (BiometricManager.from(context).canAuthenticate(ALLOWED) == BiometricManager.BIOMETRIC_SUCCESS) {
            return AuthAvailability.Available
        }
        val deviceSecure = context.getSystemService<KeyguardManager>()?.isDeviceSecure == true
        return if (deviceSecure) AuthAvailability.TemporarilyUnavailable else AuthAvailability.NoDeviceLock
    }

    override suspend fun authenticate(activity: FragmentActivity, title: String): AuthResult =
        suspendCancellableCoroutine { continuation ->
            // Wird die Coroutine abgebrochen (Drehen), bleibt die Abfrage stehen; der nächste Aufruf übernimmt sie.
            val prompt = BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), Callback(continuation))
            prompt.authenticate(
                BiometricPrompt.PromptInfo.Builder()
                    .setTitle(title)
                    .setAllowedAuthenticators(ALLOWED)
                    .setConfirmationRequired(false)
                    .build(),
            )
        }

    private class Callback(private val continuation: CancellableContinuation<AuthResult>) :
        BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) =
            finish(AuthResult.Success)

        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) = finish(
            when (errorCode) {
                BiometricPrompt.ERROR_USER_CANCELED,
                BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                BiometricPrompt.ERROR_CANCELED,
                -> AuthResult.Cancelled
                else -> AuthResult.Failed(errString.toString())
            },
        )

        private fun finish(result: AuthResult) {
            if (continuation.isActive) continuation.resume(result)
        }
    }

    private companion object {
        const val ALLOWED = BIOMETRIC_WEAK or DEVICE_CREDENTIAL
    }
}
