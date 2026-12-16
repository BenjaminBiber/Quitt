package io.github.benjaminbiber.quitt.lock

import androidx.fragment.app.FragmentActivity

class FakeAuthenticator(var current: AuthAvailability = AuthAvailability.Available) : BiometricAuthenticator {
    override fun availability() = current

    override suspend fun authenticate(activity: FragmentActivity, title: String): AuthResult = AuthResult.Cancelled
}
