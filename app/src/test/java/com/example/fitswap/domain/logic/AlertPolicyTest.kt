package com.example.fitswap.domain.logic

import org.junit.Assert.assertEquals
import org.junit.Test

class AlertPolicyTest {
    private val normal = AlertDeviceState(ringerNormal = true, ringerSilent = false, doNotDisturb = false, notificationVolumeAudible = true)

    @Test fun `normal y activado suena y vibra`() =
        assertEquals(AlertOutput(true, true, true), AlertPolicy.decide(true, normal))

    @Test fun `desactivado no suena ni vibra`() =
        assertEquals(AlertOutput(false, false, false), AlertPolicy.decide(false, normal))

    @Test fun `modo vibracion solo vibra`() =
        assertEquals(AlertOutput(false, true, true), AlertPolicy.decide(true, normal.copy(ringerNormal = false)))

    @Test fun `silencio total no suena ni vibra`() =
        assertEquals(AlertOutput(false, false, true), AlertPolicy.decide(true, normal.copy(ringerNormal = false, ringerSilent = true)))

    @Test fun `no molestar bloquea todo`() =
        assertEquals(AlertOutput(false, false, true), AlertPolicy.decide(true, normal.copy(doNotDisturb = true)))

    @Test fun `volumen de notificaciones en cero no suena pero vibra`() =
        assertEquals(AlertOutput(false, true, true), AlertPolicy.decide(true, normal.copy(notificationVolumeAudible = false)))
}
