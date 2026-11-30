package com.streamshere.app

import com.streamshere.app.ui.content.HelpContent
import com.streamshere.app.ui.content.PrivacyContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentTest {

    @Test
    fun chaque_question_a_une_reponse_utile() {
        assertTrue(HelpContent.faq.size >= 8)
        HelpContent.faq.forEach { item ->
            assertTrue("question vide", item.question.isNotBlank())
            assertTrue("réponse courte : ${item.question}", item.answer.length >= 60)
            assertTrue(item.question.trim().endsWith("?"))
        }
    }

    @Test
    fun les_questions_sont_uniques() {
        val questions = HelpContent.faq.map { it.question }
        assertEquals(questions.size, questions.distinct().size)
    }

    @Test
    fun la_politique_couvre_les_sections_obligatoires() {
        val titres = PrivacyContent.sections.map { it.title }
        listOf(
            "Qui est responsable",
            "Quelles données sont traitées",
            "Les seuls échanges réseau",
            "Ce que tu peux supprimer, et comment",
            "Enfants",
            "Tes droits",
            "Modifications"
        ).forEach { assertTrue("section absente : $it", it in titres) }

        PrivacyContent.sections.forEach { section ->
            assertTrue("section sans paragraphe : ${section.title}", section.paragraphs.isNotEmpty())
            section.paragraphs.forEach { assertTrue(it.isNotBlank()) }
        }
        assertTrue(PrivacyContent.summary.length >= 120)
        assertTrue(PrivacyContent.updated.isNotBlank())
    }

    @Test
    fun le_rapport_pre_remplit_version_et_appareil() {
        val body = HelpContent.reportBody(
            versionName = "0.6.3",
            versionCode = 10,
            device = "Google Pixel 7",
            android = "15"
        )
        assertTrue(body.contains("0.6.3 (10)"))
        assertTrue(body.contains("Google Pixel 7"))
        assertTrue(body.contains("Android : 15"))
        assertTrue(body.contains("Ce qui s'est passé"))
    }

    @Test
    fun le_support_a_une_adresse_valide() {
        assertTrue(HelpContent.supportEmail.contains("@"))
        assertTrue(HelpContent.supportEmail.substringAfter("@").contains("."))
    }
}
