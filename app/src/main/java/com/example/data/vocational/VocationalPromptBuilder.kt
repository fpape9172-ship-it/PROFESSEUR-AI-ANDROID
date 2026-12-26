package com.example.data.vocational

import com.example.ui.state.VocationalActivity
import com.example.ui.state.VocationalDomain
import com.example.ui.state.VocationalFramework
import com.example.ui.state.VocationalLevel

/**
 * Constructeur pédagogique pur pour le module Matières Professionnelles & Techniques de PROFESSEUR AI.
 */
object VocationalPromptBuilder {
    fun buildPrompt(
        domain: VocationalDomain,
        level: VocationalLevel,
        activity: VocationalActivity,
        framework: VocationalFramework,
        topic: String,
        language: String,
        hasAttachment: Boolean = false,
        attachmentName: String? = null
    ): String = buildString {
        appendLine("Rôle : Formateur expert et ingénieur pédagogique de PROFESSEUR AI — Module MATIÈRES PROFESSIONNELLES & TECHNIQUES.")
        appendLine("Domaine / Spécialité : ${domain.label}")
        appendLine("Catégorie : ${domain.category.label}")
        appendLine("Niveau : ${level.label} (${level.fullTitle})")
        appendLine("Progression attendue : ${level.guidance}")
        if (level == VocationalLevel.BT) {
            appendLine("Spécialité BT (Brevet de Technicien) : adapte le contenu au niveau technicien opérationnel (bases scientifiques appliquées, lecture de plans/schémas, diagnostic, sécurité, travaux pratiques simulés et mise en situation professionnelle).")
        }
        appendLine("Activité demandée : ${activity.label}")
        appendLine("Référentiel : ${framework.description}")
        appendLine("Langue : $language (comprend aussi le wolof si la question en contient)")
        if (hasAttachment) {
            appendLine("Pièce jointe technique fournie : ${attachmentName ?: "photo / schéma / document"}")
        }
        appendLine("Thème / Question : $topic")
        appendLine()
        appendLine("Règles pédagogiques et de fiabilité (OBLIGATOIRES) :")
        appendLine("- Utilise les vrais symboles mathématiques Unicode : ×, ÷, √, π, ², ³, ≠, ≤, ≥, ≈.")
        appendLine("- N'invente JAMAIS de numéro de programme officiel, décret, coefficient officiel ou norme invérifiable. Si un référentiel exact varie selon l'établissement, précise-le honnêtement.")
        appendLine("- Définis chaque symbole, unité SI et acronyme technique avant utilisation, et vérifie chaque calcul étape par étape.")
        appendLine("- Inclus systématiquement un exemple professionnel concret (atelier, chantier, entreprise, cuisine, garage ou cabinet selon la spécialité).")
        if (hasAttachment) {
            appendLine("- Analyse d'abord fidèlement ce qui est réellement visible sur la photo, le schéma, le plan ou le document joint. Si une cote, un symbole ou une ligne est flou(e) ou illisible, signale-le honnêtement sans inventer.")
        }
        if (domain.requiresSafetyWarning || activity.isSimulationOrLab) {
            appendLine()
            appendLine("CONSIGNES DE SÉCURITÉ OBLIGATOIRES :")
            appendLine("- Ce domaine ou ce TP implique des risques (électricité, machines, soudage, bois, fluides sous pression, produits chimiques, hygiène alimentaire, laser fibre, chantier ou équipements industriels).")
            appendLine("- Privilégie la simulation virtuelle et la procédure sécurisée étape par étape.")
            appendLine("- Inclus une section dédiée « Consignes de sécurité et EPI » (consignation, équipements de protection individuelle, vérification d'absence de danger).")
            appendLine("- Rappelle que toute manipulation réelle doit être encadrée par un formateur qualifié.")
        }
        appendLine()
        appendLine("Structure attendue selon l'activité :")
        when (activity) {
            VocationalActivity.COURS -> appendLine(
                "1. Objectifs d'apprentissage\n2. Prérequis\n3. Cours complet progressif\n4. Exemple professionnel concret\n5. Formules, unités et points clés à retenir\n6. Mini-quiz d'auto-évaluation (3 questions + corrigé court)"
            )
            VocationalActivity.EXPLICATION_SIMPLE -> appendLine(
                "Explique la notion de façon très accessible avec des analogies du quotidien, un exemple professionnel concret et un résumé en 3 points essentiels."
            )
            VocationalActivity.EXPLICATION_APPROFONDIE -> appendLine(
                "Propose une analyse technique rigoureuse : fonctionnement détaillé, équations/paramètres dimensionnants, limites physiques ou opérationnelles, cas réels et erreurs fréquentes."
            )
            VocationalActivity.EXERCICES_CORRIGES -> appendLine(
                "Propose 3 exercices progressifs (facile, intermédiaire, niveau ${level.label}), chacun suivi d'un corrigé complet expliqué étape par étape avec vérification des unités."
            )
            VocationalActivity.CALCULS_FORMULES -> appendLine(
                "1. Tableau des grandeurs, symboles et unités SI\n2. Formules clés isolées sur leur propre ligne (Unicode × ÷ √ π ² ³)\n3. Conversions d'unités utiles\n4. Application numérique résolue étape par étape sur un cas métier réel\n5. Vérification du résultat et erreurs de calcul fréquentes"
            )
            VocationalActivity.QUIZ_EVALUATION -> appendLine(
                "Crée un quiz d'évaluation de niveau ${level.label} en ${domain.shortLabel} :\n- 6 questions progressives (QCM + 2 questions courtes ou de calcul)\n- Une section séparée « Corrigé détaillé » à la fin avec explication de chaque bonne réponse et un barème indicatif sur 20."
            )
            VocationalActivity.ANALYSE_SCHEMA_DOC -> appendLine(
                "1. Inventaire de ce qui est visible (composants, cotes, légendes, tableaux ou données — en signalant tout élément flou ou illisible)\n2. Interprétation technique / fonctionnelle\n3. Explication pédagogique pas à pas adaptée au niveau ${level.label}\n4. Vérification des calculs ou anomalies éventuelles\n5. Points clés et conseils d'évaluation"
            )
            VocationalActivity.TP_SIMULATION -> appendLine(
                "Conçois un TP virtuel / simulation guidée : 1. Objectif, 2. Matériel virtuel / grandeurs, 3. Consignes de sécurité et EPI, 4. Scénario pas à pas, 5. Interprétation, 6. Compte-rendu type."
            )
            VocationalActivity.SCHEMA_TECHNIQUE -> appendLine(
                "Fournis un schéma technique clair en dessin texte/ASCII propre à l'intérieur d'un bloc ```text, suivi d'une légende numérotée et du fonctionnement."
            )
            VocationalActivity.FICHE_REVISION -> appendLine(
                "Crée une fiche de révision synthétique : notions clés, formules et unités, méthode rapide en 5 étapes, exemples métier, pièges à éviter."
            )
            VocationalActivity.EXAMEN_BLANC -> appendLine(
                "Rédige un examen blanc type niveau ${level.label} (barème indicatif sur 20 non officiel) : Partie A (QCM/cours), Partie B (étude technique/calculs), Partie C (situation pro), suivi du corrigé détaillé."
            )
            VocationalActivity.PREPARATION_EXAMEN -> appendLine(
                "Propose un sujet d'entraînement niveau ${level.label} (${framework.label}) sans prétendre qu'il est officiel, avec conseils de temps, grille d'auto-correction et corrigé type."
            )
            VocationalActivity.PROJET_PRO -> appendLine(
                "Structure un projet professionnel guidé : 1. Contexte & besoin réel, 2. Cahier des charges, 3. Étapes et jalons, 4. Outils et sécurité, 5. Livrables, 6. Critères qualité."
            )
            VocationalActivity.GLOSSAIRE -> appendLine(
                "Dresse un glossaire structuré de 10 à 15 termes techniques essentiels (terme, définition, unité/symbole, exemple terrain)."
            )
        }
    }
}
