package com.streamshere.app

import com.streamshere.app.billing.Legal
import com.streamshere.app.billing.ReadinessInput
import com.streamshere.app.billing.Shop
import com.streamshere.app.billing.ShopReadiness
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class LegalAndReadinessTest {

    @Test
    fun les_quatre_documents_juridiques_existent_et_portent_du_texte() {
        assertEquals(listOf("cgv", "mentions", "retractation", "confidentialite"), Legal.documents.map { it.id })
        Legal.documents.forEach { document ->
            assertTrue("${document.id} sans section", document.sections.size >= 3)
            assertTrue("${document.id} sans paragraphe", document.body.length > 400)
        }
    }

    @Test
    fun la_cgv_porte_les_clauses_obligatoires() {
        val cgv = Legal.byId("cgv")!!.body
        listOf("TTC", "quatorze jours", "médiateur", "résilier", "SIRET", "L221-28").forEach { clause ->
            assertTrue("clause manquante : $clause", cgv.contains(clause, ignoreCase = true))
        }
    }

    @Test
    fun la_notice_de_retractation_contient_le_formulaire_type() {
        val notice = Legal.byId("retractation")!!.body
        assertTrue(notice.contains("rétractation", ignoreCase = true))
        assertTrue(notice.contains("formulaire", ignoreCase = true))
        assertTrue(notice.contains("remboursement", ignoreCase = true))
    }

    @Test
    fun les_champs_a_remplir_sont_detectes_et_bloquent_l_ouverture() {
        val placeholders = Legal.placeholders()
        assertTrue(placeholders.contains("[SIRET]"))
        assertTrue(placeholders.contains("[EMAIL DE CONTACT]"))
        assertTrue(placeholders.size >= 8)
        assertFalse(Legal.isComplete)

        val items = ShopReadiness.items()
        val legal = items.first { it.id == "legal" }
        assertFalse("les mentions incomplètes ne doivent pas compter comme prêtes", legal.done)
        assertFalse(ShopReadiness.canOpen())
    }

    @Test
    fun la_boutique_ne_peut_ouvrir_qu_avec_toutes_les_conditions_reunies() {
        val partiel = ReadinessInput(legalFilled = true, providerConfigured = true)
        assertFalse(ShopReadiness.canOpen(partiel))
        assertTrue(ShopReadiness.items(partiel).count { it.done } < ShopReadiness.items().size)

        val complet = ReadinessInput(
            legalFilled = true,
            providerConfigured = true,
            authVerification = true,
            persistence = true,
            renewalAndCancellation = true
        )
        assertTrue(ShopReadiness.canOpen(complet))
        assertEquals("7/7", ShopReadiness.progress(complet))
    }

    @Test
    fun une_seule_condition_manquante_suffit_a_bloquer() {
        val presque = ReadinessInput(
            legalFilled = true,
            providerConfigured = true,
            authVerification = true,
            persistence = true,
            renewalAndCancellation = false
        )
        assertFalse(ShopReadiness.canOpen(presque))
    }

    @Test
    fun les_tarifs_de_la_boutique_affichent_la_mention_ttc() {
        Shop.plans().filter { it.id != "free" }.forEach { plan ->
            assertTrue("${plan.id} sans TTC", plan.monthly.contains("TTC"))
            assertTrue("${plan.id} sans TTC annuel", plan.yearly!!.contains("TTC"))
        }
        Shop.creatorTiers().forEach { tier ->
            assertTrue("${tier.id} sans TTC", tier.monthly.contains("TTC"))
        }
    }

    @Test
    fun aucun_secret_de_paiement_n_est_present_dans_le_code_de_l_application() {
        val racine = File("src/main/java")
        assertTrue("sources introuvables depuis ${File(".").absolutePath}", racine.isDirectory)

        val motifs = listOf("sk_live_", "sk_org_live", "sk_test_", "BEGIN PRIVATE KEY", "whsec_")
        val fautifs = racine.walkTopDown()
            .filter { it.isFile && it.extension in setOf("kt", "xml", "json") }
            .mapNotNull { fichier ->
                val texte = fichier.readText()
                motifs.firstOrNull { texte.contains(it) }?.let { "${fichier.path} contient $it" }
            }
            .toList()

        assertTrue("secret trouvé dans les sources : $fautifs", fautifs.isEmpty())
    }
}
