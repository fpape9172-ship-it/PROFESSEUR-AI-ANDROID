package com.example

import com.example.data.vocational.VocationalPromptBuilder
import com.example.data.web.WebSearchService
import com.example.ui.state.ReasoningMode
import com.example.ui.state.SubjectMode
import com.example.ui.state.VocationalActivity
import com.example.ui.state.VocationalCategory
import com.example.ui.state.VocationalDomain
import com.example.ui.state.VocationalFramework
import com.example.ui.state.VocationalLevel
import com.example.ui.state.VocationalProgressSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VocationalAndToolsTest {

    @Test
    fun `vocational levels contain all 8 ordered levels including BT`() {
        val levels = VocationalLevel.orderedLevels
        assertEquals(8, levels.size)
        assertTrue(levels.contains(VocationalLevel.BT))
        assertEquals(VocationalLevel.INITIATION, levels.first())
        assertEquals(VocationalLevel.MASTER, levels.last())
    }

    @Test
    fun `all 24 vocational domains include newly requested trades and filter by category and BT`() {
        assertEquals(24, VocationalDomain.entries.size)
        assertTrue(VocationalDomain.entries.contains(VocationalDomain.MENUISERIE_BOIS))
        assertTrue(VocationalDomain.entries.contains(VocationalDomain.SOUDURE_METALLURGIE))
        assertTrue(VocationalDomain.entries.contains(VocationalDomain.COUTURE_STYLISME))
        assertTrue(VocationalDomain.entries.contains(VocationalDomain.HOTELLERIE_RESTAURATION))
        assertTrue(VocationalDomain.ARCHITECTURE_DESSIN.label.contains("calculs professionnels"))
        assertTrue(VocationalDomain.AGRICULTURE_AGRO.label.contains("élevage"))
        assertTrue(VocationalDomain.INFORMATIQUE_IA.label.contains("maintenance"))

        val btDomains = VocationalDomain.domainsForLevel(VocationalLevel.BT)
        assertTrue(btDomains.isNotEmpty())
        assertTrue(btDomains.all { it.supportsBt })
        assertTrue(btDomains.size < VocationalDomain.entries.size)

        val services = VocationalDomain.domainsFor(VocationalLevel.BTS, VocationalCategory.SERVICES_AGRO)
        assertTrue(services.contains(VocationalDomain.COUTURE_STYLISME))
        assertTrue(services.contains(VocationalDomain.HOTELLERIE_RESTAURATION))
        assertTrue(services.contains(VocationalDomain.AGRICULTURE_AGRO))
    }

    @Test
    fun `vocational prompt builder includes safety instructions, units, concrete examples, quiz, and attachment analysis`() {
        val tpPrompt = VocationalPromptBuilder.buildPrompt(
            domain = VocationalDomain.SOUDURE_METALLURGIE,
            level = VocationalLevel.BT,
            activity = VocationalActivity.TP_SIMULATION,
            framework = VocationalFramework.SENEGAL,
            topic = "Soudure à l'arc MMA sur acier doux",
            language = "fr"
        )
        assertTrue(tpPrompt.contains("SÉCURITÉ"))
        assertTrue(tpPrompt.contains("exemple professionnel concret"))
        assertTrue(tpPrompt.contains("×"))

        val calcPrompt = VocationalPromptBuilder.buildPrompt(
            domain = VocationalDomain.ELECTROTECHNIQUE,
            level = VocationalLevel.BTS,
            activity = VocationalActivity.CALCULS_FORMULES,
            framework = VocationalFramework.INTERNATIONAL,
            topic = "Puissance triphasée et cos φ",
            language = "fr"
        )
        assertTrue(calcPrompt.contains("unités SI"))
        assertTrue(calcPrompt.contains("Conversions"))

        val quizPrompt = VocationalPromptBuilder.buildPrompt(
            domain = VocationalDomain.COUTURE_STYLISME,
            level = VocationalLevel.CAP,
            activity = VocationalActivity.QUIZ_EVALUATION,
            framework = VocationalFramework.SENEGAL,
            topic = "Prise de mesures et patron de base",
            language = "fr"
        )
        assertTrue(quizPrompt.contains("6 questions"))
        assertTrue(quizPrompt.contains("Corrigé détaillé"))

        val docPrompt = VocationalPromptBuilder.buildPrompt(
            domain = VocationalDomain.ARCHITECTURE_DESSIN,
            level = VocationalLevel.BEP,
            activity = VocationalActivity.ANALYSE_SCHEMA_DOC,
            framework = VocationalFramework.SENEGAL,
            topic = "Lire les cotes du plan joint",
            language = "fr",
            hasAttachment = true,
            attachmentName = "plan_maison.jpg"
        )
        assertTrue(docPrompt.contains("plan_maison.jpg"))
        assertTrue(docPrompt.contains("flou"))
        assertTrue(VocationalActivity.entries.size == 14)
    }

    @Test
    fun `subject mode PRO_TECH is registered for main chat`() {
        assertEquals(SubjectMode.PRO_TECH, SubjectMode.fromKey("PRO_TECH"))
        assertTrue(SubjectMode.PRO_TECH.systemHint.contains("CAP"))
        assertTrue(SubjectMode.PRO_TECH.systemHint.contains("couture"))
        assertTrue(SubjectMode.PRO_TECH.systemHint.contains("hôtellerie"))
    }

    @Test
    fun `vocational progress snapshot tracks completion counts accurately`() {
        val key = VocationalProgressSnapshot.progressKey(
            VocationalDomain.INFORMATIQUE_IA,
            VocationalLevel.BTS,
            VocationalActivity.COURS
        )
        val snap = VocationalProgressSnapshot(completedKeys = setOf(key))
        assertTrue(snap.isCompleted(VocationalDomain.INFORMATIQUE_IA, VocationalLevel.BTS, VocationalActivity.COURS))
        assertFalse(snap.isCompleted(VocationalDomain.ELECTRONIQUE, VocationalLevel.BTS, VocationalActivity.COURS))
        assertEquals(1, snap.completedCountFor(VocationalDomain.INFORMATIQUE_IA, VocationalLevel.BTS))
        assertEquals(1, snap.totalCompleted)
    }

    @Test
    fun `web search service cleans redirect urls and strips html tags`() {
        val service = WebSearchService()
        val raw = "//duckduckgo.com/l/?uddg=https%3A%2F%2Ffr.wikipedia.org%2Fwiki%2FDakar&rut=abc"
        assertEquals("https://fr.wikipedia.org/wiki/Dakar", service.cleanRedirectUrl(raw))
        assertEquals("Bonjour Dakar & Sénégal", service.stripHtml("<b>Bonjour</b>&nbsp;Dakar &amp; Sénégal"))
    }

    @Test
    fun `reasoning mode fallback works safely`() {
        assertEquals(ReasoningMode.DEEP, ReasoningMode.fromKey("DEEP"))
        assertEquals(ReasoningMode.FAST, ReasoningMode.fromKey("fast"))
        assertEquals(ReasoningMode.BALANCED, ReasoningMode.fromKey("unknown"))
    }
}
