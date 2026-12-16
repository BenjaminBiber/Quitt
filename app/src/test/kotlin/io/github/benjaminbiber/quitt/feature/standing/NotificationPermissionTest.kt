package io.github.benjaminbiber.quitt.feature.standing

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class NotificationPermissionTest {
    @Test
    fun `vor Android 13 wird nie gefragt`() {
        assertThat(shouldAskNotificationPermission(sdk = 32, granted = false, askedBefore = false)).isFalse()
    }

    @Test
    fun `ab Android 13 genau einmal, solange die Berechtigung fehlt`() {
        assertThat(shouldAskNotificationPermission(sdk = 33, granted = false, askedBefore = false)).isTrue()
        assertThat(shouldAskNotificationPermission(sdk = 33, granted = true, askedBefore = false)).isFalse()
    }

    @Test
    fun `nach einer Ablehnung keine weitere Nachfrage`() {
        assertThat(shouldAskNotificationPermission(sdk = 34, granted = false, askedBefore = true)).isFalse()
    }
}
