package io.github.benjaminbiber.quitt.lock

import android.os.SystemClock
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object AppLockModule {
    @Provides
    fun elapsedTime(): ElapsedTime = ElapsedTime(SystemClock::elapsedRealtime)

    @Provides
    fun authenticator(android: AndroidBiometricAuthenticator): BiometricAuthenticator = android
}
