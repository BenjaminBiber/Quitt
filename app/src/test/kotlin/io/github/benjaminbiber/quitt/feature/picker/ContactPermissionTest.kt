package io.github.benjaminbiber.quitt.feature.picker

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ContactPermissionTest {
    @Test
    fun `erteilt geht vor allem anderen`() {
        assertThat(contactPermission(granted = true, askedBefore = true, showRationale = false))
            .isEqualTo(ContactPermission.Granted)
    }

    @Test
    fun `noch nie gefragt`() {
        assertThat(contactPermission(granted = false, askedBefore = false, showRationale = false))
            .isEqualTo(ContactPermission.NotAsked)
    }

    @Test
    fun `einmal abgelehnt`() {
        assertThat(contactPermission(granted = false, askedBefore = true, showRationale = true))
            .isEqualTo(ContactPermission.Denied)
    }

    @Test
    fun `dauerhaft abgelehnt`() {
        assertThat(contactPermission(granted = false, askedBefore = true, showRationale = false))
            .isEqualTo(ContactPermission.DeniedPermanently)
    }
}
