package com.streamshere.app

import com.streamshere.app.data.BroadcastEvent
import com.streamshere.app.data.BroadcastKeys
import com.streamshere.app.data.BroadcastSessionMachine
import com.streamshere.app.data.BroadcastStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BroadcastTest {

    @Test
    fun une_cle_fait_32_octets_en_base64url() {
        val key = BroadcastKeys.generate()
        assertEquals(43, key.length)
        assertTrue(BroadcastKeys.isValidFormat(key))
        assertTrue(key.all { it.isLetterOrDigit() || it == '-' || it == '_' })
    }

    @Test
    fun deux_cles_ne_sont_jamais_identiques() {
        val keys = (1..200).map { BroadcastKeys.generate() }.toSet()
        assertEquals(200, keys.size)
    }

    @Test
    fun le_masquage_ne_laisse_voir_que_les_quatre_derniers() {
        val key = "abcdefghijklmnopqrstuvwxyz0123456789-_ABCDEFG"
        val masked = BroadcastKeys.mask(key)
        assertTrue(masked.endsWith(key.takeLast(4)))
        assertFalse(masked.contains(key.dropLast(4)))
        assertEquals(16, masked.length)
    }

    @Test
    fun un_format_invalide_est_refuse() {
        assertFalse(BroadcastKeys.isValidFormat("trop court"))
        assertFalse(BroadcastKeys.isValidFormat("a".repeat(43) + "!"))
        assertFalse(BroadcastKeys.isValidFormat(""))
    }

    @Test
    fun le_chemin_nominal_va_de_brouillon_a_termine() {
        var status = BroadcastStatus.DRAFT
        status = BroadcastSessionMachine.apply(status, BroadcastEvent.ARM)
        assertEquals(BroadcastStatus.WAITING, status)
        status = BroadcastSessionMachine.apply(status, BroadcastEvent.CONNECT)
        assertEquals(BroadcastStatus.CONNECTING, status)
        status = BroadcastSessionMachine.apply(status, BroadcastEvent.CONNECTED)
        assertEquals(BroadcastStatus.LIVE, status)
        status = BroadcastSessionMachine.apply(status, BroadcastEvent.STOP)
        assertEquals(BroadcastStatus.ENDED, status)
        assertTrue(status.isTerminal)
    }

    @Test
    fun une_coupure_passe_par_reconnexion_et_revient() {
        var status = BroadcastStatus.LIVE
        status = BroadcastSessionMachine.apply(status, BroadcastEvent.CONNECTION_LOST)
        assertEquals(BroadcastStatus.RECONNECTING, status)
        assertTrue(status.isActive)
        status = BroadcastSessionMachine.apply(status, BroadcastEvent.RECONNECTED)
        assertEquals(BroadcastStatus.LIVE, status)
    }

    @Test
    fun une_transition_interdite_laisse_l_etat_inchange() {
        assertEquals(
            BroadcastStatus.ENDED,
            BroadcastSessionMachine.apply(BroadcastStatus.ENDED, BroadcastEvent.CONNECTED)
        )
        assertEquals(
            BroadcastStatus.DRAFT,
            BroadcastSessionMachine.apply(BroadcastStatus.DRAFT, BroadcastEvent.CONNECTED)
        )
        assertFalse(BroadcastSessionMachine.canTransition(BroadcastStatus.CANCELLED, BroadcastEvent.ARM))
    }

    @Test
    fun un_echec_de_connexion_finit_en_failed() {
        val status = BroadcastSessionMachine.apply(BroadcastStatus.CONNECTING, BroadcastEvent.FAIL)
        assertEquals(BroadcastStatus.FAILED, status)
        assertTrue(status.isTerminal)
    }

    @Test
    fun la_fenetre_de_reconnexion_est_bornee() {
        assertTrue(BroadcastSessionMachine.canResume(0))
        assertTrue(BroadcastSessionMachine.canResume(30))
        assertFalse(BroadcastSessionMachine.canResume(31))
        assertFalse(BroadcastSessionMachine.canResume(-1))
    }
}
