package com.example.ui.state

import androidx.annotation.StringRes
import com.example.R

enum class SubjectMode(
    val storageKey: String,
    @StringRes val labelRes: Int,
    val systemHint: String
) {
    GENERAL(
        storageKey = "GENERAL",
        labelRes = R.string.mode_general,
        systemHint = "Mode Général : réponds avec pédagogie, clarté et rigueur sur tout sujet autorisé."
    ),
    MATHS(
        storageKey = "MATHS",
        labelRes = R.string.mode_maths,
        systemHint = "Mode Mathématiques : détaille chaque étape de calcul, affiche les formules avec les vrais symboles ×, ÷, √, π, ², ³, ≤, ≥, ≠, ≈, fractions et équations, et vérifie le résultat final."
    ),
    HOMEWORK(
        storageKey = "HOMEWORK",
        labelRes = R.string.mode_devoirs,
        systemHint = "Mode Aide aux devoirs : guide l'élève étape par étape, explique la méthode et donne un mini-rappel de cours clair avant la conclusion."
    ),
    WOLOF(
        storageKey = "WOLOF",
        labelRes = R.string.mode_wolof,
        systemHint = "Mode Français ↔ Wolof : comprends et réponds en wolof naturel et/ou en français clair. Propose des traductions fidèles avec explication des expressions importantes."
    ),
    WRITING(
        storageKey = "WRITING",
        labelRes = R.string.mode_redaction,
        systemHint = "Mode Rédaction & Correction : améliore la grammaire, l'orthographe, le style ou propose un résumé structuré et élégant en français."
    ),
    PRO_TECH(
        storageKey = "PRO_TECH",
        labelRes = R.string.mode_pro_tech,
        systemHint = "Mode Matières Professionnelles & Techniques (CAP, BEP, BT, BTS, Bac Pro, Licence Pro) : couvre informatique/réseaux/maintenance, électricité/électrotechnique/électronique, mécanique auto/industrielle, bâtiment/maçonnerie/plomberie, menuiserie/soudure/métallurgie, comptabilité/gestion/commerce/entrepreneuriat, agriculture/élevage/agroalimentaire, couture/stylisme, hôtellerie/restauration/tourisme, dessin technique et calculs professionnels. Explique progressivement, donne des exemples métier concrets, détaille chaque formule et unité SI (× ÷ √ π ² ³), analyse fidèlement toute photo/schéma/document joint (en signalant ce qui est flou) et rappelle les consignes de sécurité et EPI."
    );

    companion object {
        fun fromKey(key: String?): SubjectMode =
            entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) } ?: GENERAL
    }
}
