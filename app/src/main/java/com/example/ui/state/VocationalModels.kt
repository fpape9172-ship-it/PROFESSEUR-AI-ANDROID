package com.example.ui.state

/**
 * Progression ordonnée de la Formation Professionnelle :
 * Initiation -> CAP -> BEP -> BT -> Bac professionnel -> BTS -> Licence professionnelle -> Master
 */
enum class VocationalLevel(
    val label: String,
    val fullTitle: String,
    val guidance: String
) {
    INITIATION(
        label = "Initiation",
        fullTitle = "Initiation & découverte métier",
        guidance = "Vocabulaire accessible, concepts fondamentaux illustrés et premiers réflexes sécurité."
    ),
    CAP(
        label = "CAP",
        fullTitle = "Certificat d'Aptitude Professionnelle",
        guidance = "Gestes techniques essentiels, lecture simple de schémas et pratique professionnelle guidée."
    ),
    BEP(
        label = "BEP",
        fullTitle = "Brevet d'Études Professionnelles",
        guidance = "Bases techniques solides, méthodes d'atelier, contrôle qualité et préparation aux examens."
    ),
    BT(
        label = "BT",
        fullTitle = "Brevet de Technicien",
        guidance = "Maîtrise technique intermédiaire, diagnostic, dimensionnement, TP simulés et projets métiers."
    ),
    BAC_PRO(
        label = "Bac professionnel",
        fullTitle = "Baccalauréat professionnel",
        guidance = "Rigueur d'analyse, résolution de pannes, schémas normalisés et mise en situation professionnelle."
    ),
    BTS(
        label = "BTS",
        fullTitle = "Brevet de Technicien Supérieur",
        guidance = "Conception, maintenance avancée, études de cas techniques et conduite de projets."
    ),
    LICENCE_PRO(
        label = "Licence professionnelle",
        fullTitle = "Licence professionnelle",
        guidance = "Spécialisation opérationnelle, normes qualité, gestion technique et autonomie terrain."
    ),
    MASTER(
        label = "Master",
        fullTitle = "Master et formation continue",
        guidance = "Expertise approfondie, architecture de systèmes, optimisation, veille et pilotage."
    );

    companion object {
        val orderedLevels: List<VocationalLevel> = entries
    }
}

enum class VocationalCategory(val label: String) {
    ALL("Toutes"),
    TECH_IT("Info & Électronique"),
    INDUSTRY_AUTO("Industrie & Atelier"),
    BUILDING("Bâtiment & Plans"),
    BUSINESS("Gestion & Commerce"),
    SERVICES_AGRO("Agro, Mode & Hôtellerie")
}

enum class VocationalDomain(
    val label: String,
    val shortLabel: String,
    val category: VocationalCategory,
    val supportsBt: Boolean,
    val requiresSafetyWarning: Boolean,
    val sampleTopics: List<String>
) {
    ELECTRONIQUE(
        label = "Électronique et technologie",
        shortLabel = "Électronique",
        category = VocationalCategory.TECH_IT,
        supportsBt = true,
        requiresSafetyWarning = true,
        sampleTopics = listOf(
            "Montage pont redresseur et filtrage",
            "Amplificateur opérationnel en mode inverseur",
            "Lecture d'un schéma électronique et choix de composants"
        )
    ),
    ELECTROTECHNIQUE(
        label = "Électricité générale, électrotechnique et électronique",
        shortLabel = "Électricité & Électrotech.",
        category = VocationalCategory.TECH_IT,
        supportsBt = true,
        requiresSafetyWarning = true,
        sampleTopics = listOf(
            "Démarrage direct d'un moteur asynchrone triphasé",
            "Dimensionnement d'un tableau électrique domestique et protections",
            "Calcul de puissance active P, réactive Q, apparente S et cos φ"
        )
    ),
    INFORMATIQUE_IA(
        label = "Informatique, programmation et maintenance informatique",
        shortLabel = "Info & Maintenance",
        category = VocationalCategory.TECH_IT,
        supportsBt = true,
        requiresSafetyWarning = false,
        sampleTopics = listOf(
            "Diagnostic matériel et maintenance préventive d'un PC",
            "Algorithmique, boucles et programmation (Python/Kotlin)",
            "Bases de données relationnelles et requêtes SQL"
        )
    ),
    AUTOMATISME_ROBOTIQUE(
        label = "Automatisme industriel et robotique",
        shortLabel = "Automatisme",
        category = VocationalCategory.INDUSTRY_AUTO,
        supportsBt = true,
        requiresSafetyWarning = true,
        sampleTopics = listOf(
            "Grafcet d'une ligne de tri automatisée",
            "Programmation API (ladder) et capteurs industriels",
            "Chaîne d'énergie et sécurité machine"
        )
    ),
    MECANIQUE_AUTO(
        label = "Mécanique automobile et industrielle",
        shortLabel = "Mécanique",
        category = VocationalCategory.INDUSTRY_AUTO,
        supportsBt = true,
        requiresSafetyWarning = true,
        sampleTopics = listOf(
            "Fonctionnement et diagnostic d'un moteur thermique 4 temps",
            "Système de freinage hydraulique et transmission industrielle",
            "Calcul de couple, puissance mécanique (P = C × ω) et rapport de réduction"
        )
    ),
    GENIE_CIVIL(
        label = "Bâtiment, maçonnerie et génie civil",
        shortLabel = "Bâtiment & Maçonnerie",
        category = VocationalCategory.BUILDING,
        supportsBt = true,
        requiresSafetyWarning = true,
        sampleTopics = listOf(
            "Calcul des dosages de béton, mortier et quantités de briques",
            "Descente de charges simple sur une poutre et fondations",
            "Implantation, nivellement et lecture de plan de maçonnerie"
        )
    ),
    MAINTENANCE_INDUSTRIELLE(
        label = "Maintenance industrielle",
        shortLabel = "Maintenance indus.",
        category = VocationalCategory.INDUSTRY_AUTO,
        supportsBt = true,
        requiresSafetyWarning = true,
        sampleTopics = listOf(
            "Maintenance préventive, corrective et conditionnelle",
            "Méthode AMDEC et indicateurs MTBF / MTTR",
            "Procédure de consignation électrique et mécanique"
        )
    ),
    RESEAUX_TELECOM(
        label = "Réseaux informatiques et télécommunications",
        shortLabel = "Réseaux & Télécom",
        category = VocationalCategory.TECH_IT,
        supportsBt = true,
        requiresSafetyWarning = false,
        sampleTopics = listOf(
            "Découpage en sous-réseaux IPv4 (CIDR) et calculs d'adresses",
            "Modèle OSI et diagnostic réseau (ping, traceroute, DNS)",
            "Configuration VLAN et sécurité de base d'un commutateur"
        )
    ),
    FROID_CLIMATISATION(
        label = "Froid et climatisation",
        shortLabel = "Froid & Clim",
        category = VocationalCategory.BUILDING,
        supportsBt = true,
        requiresSafetyWarning = true,
        sampleTopics = listOf(
            "Cycle frigorifique et rôle des 4 organes principaux",
            "Estimation d'un bilan thermique de pièce en watts et BTU",
            "Bonnes pratiques sur les fluides frigorigènes"
        )
    ),
    COMPTABILITE_GESTION(
        label = "Comptabilité et gestion",
        shortLabel = "Comptabilité",
        category = VocationalCategory.BUSINESS,
        supportsBt = true,
        requiresSafetyWarning = false,
        sampleTopics = listOf(
            "Enregistrement des écritures d'achat, vente et TVA",
            "Élaboration d'un bilan et compte de résultat simple",
            "Calcul du seuil de rentabilité, marge et trésorerie"
        )
    ),
    MENUISERIE_BOIS(
        label = "Menuiserie, ébénisterie et charpente bois",
        shortLabel = "Menuiserie",
        category = VocationalCategory.INDUSTRY_AUTO,
        supportsBt = true,
        requiresSafetyWarning = true,
        sampleTopics = listOf(
            "Débit de planches, calcul de surfaces et optimisation de chutes",
            "Assemblages traditionnels (tenon-mortaise, queue d'aronde)",
            "Lecture d'un plan de meuble et sécurité sur machines à bois"
        )
    ),
    SOUDURE_METALLURGIE(
        label = "Soudure, chaudronnerie et métallurgie",
        shortLabel = "Soudure & Métal.",
        category = VocationalCategory.INDUSTRY_AUTO,
        supportsBt = true,
        requiresSafetyWarning = true,
        sampleTopics = listOf(
            "Comparaison des procédés de soudage MMA (arc), MIG/MAG et TIG",
            "Calculs de développé de tôle, débit et poids d'acier",
            "Symboles normalisés de soudure et EPI anti-arc/fumées"
        )
    ),
    FIBRE_OPTIQUE(
        label = "Fibre optique",
        shortLabel = "Fibre optique",
        category = VocationalCategory.TECH_IT,
        supportsBt = false,
        requiresSafetyWarning = true,
        sampleTopics = listOf(
            "Architecture FTTH (OLT, répartiteur, ONT)",
            "Bilan optique et sources d'atténuation (dB/km)",
            "Précautions de sécurité laser et éclats de fibre"
        )
    ),
    ARCHITECTURE_DESSIN(
        label = "Dessin technique, lecture de plans et calculs professionnels",
        shortLabel = "Dessin & Calculs pro",
        category = VocationalCategory.BUILDING,
        supportsBt = true,
        requiresSafetyWarning = false,
        sampleTopics = listOf(
            "Échelles, cotations, tolérances et vues orthogonales normalisées",
            "Lecture d'un plan architectural, électrique ou mécanique",
            "Calculs professionnels : surfaces, volumes, pentes, pourcentages et conversions SI"
        )
    ),
    COMMERCE_MARKETING(
        label = "Commerce et marketing",
        shortLabel = "Commerce",
        category = VocationalCategory.BUSINESS,
        supportsBt = false,
        requiresSafetyWarning = false,
        sampleTopics = listOf(
            "Plan de marchéage (4P) pour un produit local",
            "Techniques de vente et gestion de la relation client",
            "Calcul de marge commerciale, taux de marque et prix de vente TTC"
        )
    ),
    ENTREPRENEURIAT(
        label = "Entrepreneuriat",
        shortLabel = "Entrepreneuriat",
        category = VocationalCategory.BUSINESS,
        supportsBt = false,
        requiresSafetyWarning = false,
        sampleTopics = listOf(
            "Construire un Business Model Canvas clair",
            "Étude de marché terrain et validation client",
            "Plan de financement, devis professionnel et suivi de trésorerie"
        )
    ),
    AGRICULTURE_AGRO(
        label = "Agriculture, élevage et agroalimentaire",
        shortLabel = "Agri & Élevage",
        category = VocationalCategory.SERVICES_AGRO,
        supportsBt = false,
        requiresSafetyWarning = true,
        sampleTopics = listOf(
            "Irrigation goutte-à-goutte, calcul de débit et gestion de l'eau",
            "Rationnement, hygiène et suivi technique en élevage (volaille/bovins)",
            "Chaîne du froid, transformation et conservation agroalimentaire"
        )
    ),
    COUTURE_STYLISME(
        label = "Couture, stylisme et métiers de l'habillement",
        shortLabel = "Couture & Stylisme",
        category = VocationalCategory.SERVICES_AGRO,
        supportsBt = true,
        requiresSafetyWarning = false,
        sampleTopics = listOf(
            "Prise de mesures, construction d'un patron de base et valeurs de couture",
            "Calcul de métrage de tissu, placement de coupe et coût de revient",
            "Gamme de montage, finitions et choix des textiles adaptés"
        )
    ),
    HOTELLERIE_RESTAURATION(
        label = "Hôtellerie, restauration et tourisme",
        shortLabel = "Hôtellerie & Tourisme",
        category = VocationalCategory.SERVICES_AGRO,
        supportsBt = true,
        requiresSafetyWarning = true,
        sampleTopics = listOf(
            "Hygiène alimentaire HACCP, températures de conservation et sécurité cuisine",
            "Fiche technique recette : calcul du coût matière et prix de vente menu",
            "Accueil client, techniques de service en salle et conception de circuit touristique"
        )
    ),
    TRANSPORT_LOGISTIQUE(
        label = "Transport et logistique",
        shortLabel = "Logistique",
        category = VocationalCategory.BUSINESS,
        supportsBt = false,
        requiresSafetyWarning = true,
        sampleTopics = listOf(
            "Gestion des stocks (FIFO, stock de sécurité, point de commande)",
            "Optimisation de tournées et calculs de coûts de transport",
            "Incoterms essentiels et chaîne documentaire"
        )
    ),
    INFOGRAPHIE_DESIGN(
        label = "Infographie et design",
        shortLabel = "Design",
        category = VocationalCategory.TECH_IT,
        supportsBt = false,
        requiresSafetyWarning = false,
        sampleTopics = listOf(
            "Règles de typographie, contraste et hiérarchie visuelle",
            "Préparation de fichiers print (CMJN) et web (RVB)",
            "Identité visuelle complète d'une marque"
        )
    ),
    ENERGIES_RENOUVELABLES(
        label = "Énergies renouvelables",
        shortLabel = "Énergies renouv.",
        category = VocationalCategory.BUILDING,
        supportsBt = false,
        requiresSafetyWarning = true,
        sampleTopics = listOf(
            "Dimensionnement d'un kit solaire photovoltaïque autonome (Wh, Ah, Wc)",
            "Rôle du régulateur MPPT, batterie et onduleur",
            "Maintenance préventive et sécurité d'un champ solaire"
        )
    ),
    PLOMBERIE_SANITAIRE(
        label = "Plomberie et installations sanitaires",
        shortLabel = "Plomberie",
        category = VocationalCategory.BUILDING,
        supportsBt = false,
        requiresSafetyWarning = true,
        sampleTopics = listOf(
            "Calcul de débit, pression et diamètre d'une canalisation",
            "Schéma d'évacuation eaux usées, pentes et ventilation primaire",
            "Détection de fuites, brasage et sécurité d'intervention"
        )
    ),
    METIERS_LABORATOIRE(
        label = "Métiers de laboratoire",
        shortLabel = "Laboratoire",
        category = VocationalCategory.SERVICES_AGRO,
        supportsBt = false,
        requiresSafetyWarning = true,
        sampleTopics = listOf(
            "Dilution d'une solution (C₁V₁ = C₂V₂) et calculs de concentration",
            "Lecture des pictogrammes de danger chimique",
            "Protocole d'étalonnage et gestion des déchets"
        )
    );

    companion object {
        val btSpecialties: List<VocationalDomain> = entries.filter { it.supportsBt }
        fun domainsFor(
            level: VocationalLevel,
            category: VocationalCategory = VocationalCategory.ALL
        ): List<VocationalDomain> {
            val byLevel = if (level == VocationalLevel.BT) btSpecialties else entries
            return if (category == VocationalCategory.ALL) byLevel
            else byLevel.filter { it.category == category }
        }
        fun domainsForLevel(level: VocationalLevel): List<VocationalDomain> =
            domainsFor(level, VocationalCategory.ALL)
    }
}

enum class VocationalActivity(
    val label: String,
    val shortLabel: String,
    val preferredReasoning: ReasoningMode,
    val isSimulationOrLab: Boolean = false
) {
    COURS("Cours complet", "Cours", ReasoningMode.BALANCED),
    EXPLICATION_SIMPLE("Explication simple", "Simple", ReasoningMode.FAST),
    EXPLICATION_APPROFONDIE("Explication approfondie", "Approfondi", ReasoningMode.DEEP),
    EXERCICES_CORRIGES("Exercices corrigés", "Exercices", ReasoningMode.BALANCED),
    CALCULS_FORMULES("Calculs, formules & unités", "Calculs & Unités", ReasoningMode.BALANCED),
    QUIZ_EVALUATION("Quiz corrigé d'entraînement", "Quiz", ReasoningMode.FAST),
    ANALYSE_SCHEMA_DOC("Analyse photo, schéma ou doc", "Analyse doc", ReasoningMode.BALANCED),
    TP_SIMULATION("TP virtuel & simulation", "TP & Simul.", ReasoningMode.BALANCED, isSimulationOrLab = true),
    SCHEMA_TECHNIQUE("Schéma technique", "Schéma", ReasoningMode.BALANCED),
    FICHE_REVISION("Fiche de révision", "Révision", ReasoningMode.FAST),
    EXAMEN_BLANC("Examen blanc", "Exam. blanc", ReasoningMode.DEEP),
    PREPARATION_EXAMEN("Sujet de préparation", "Sujet exam.", ReasoningMode.BALANCED),
    PROJET_PRO("Projet professionnel", "Projet pro", ReasoningMode.DEEP),
    GLOSSAIRE("Glossaire technique", "Glossaire", ReasoningMode.FAST);

    companion object {
        val btCoreActivities: List<VocationalActivity> = listOf(
            COURS,
            CALCULS_FORMULES,
            EXERCICES_CORRIGES,
            QUIZ_EVALUATION,
            ANALYSE_SCHEMA_DOC,
            TP_SIMULATION,
            SCHEMA_TECHNIQUE,
            EXAMEN_BLANC,
            PREPARATION_EXAMEN,
            PROJET_PRO
        )
    }
}

enum class VocationalFramework(val label: String, val description: String) {
    SENEGAL(
        label = "Sénégal",
        description = "Adapté au contexte technique et professionnel du Sénégal (sans inventer de programme officiel)."
    ),
    INTERNATIONAL(
        label = "International",
        description = "Aligné sur les bonnes pratiques techniques et normes professionnelles internationales."
    )
}

data class VocationalProgressSnapshot(
    val completedKeys: Set<String> = emptySet(),
    val lastDomainName: String? = null,
    val lastLevelName: String? = null,
    val lastUpdatedAtMs: Long = 0L
) {
    fun isCompleted(domain: VocationalDomain, level: VocationalLevel, activity: VocationalActivity): Boolean =
        progressKey(domain, level, activity) in completedKeys

    fun completedCountFor(domain: VocationalDomain, level: VocationalLevel): Int {
        val prefix = "${domain.name}|${level.name}|"
        return completedKeys.count { it.startsWith(prefix) }
    }

    fun completedCountForLevel(level: VocationalLevel): Int {
        val segment = "|${level.name}|"
        return completedKeys.count { segment in it }
    }

    fun completedCountForDomain(domain: VocationalDomain): Int {
        val prefix = "${domain.name}|"
        return completedKeys.count { it.startsWith(prefix) }
    }

    val totalCompleted: Int
        get() = completedKeys.size

    companion object {
        fun progressKey(
            domain: VocationalDomain,
            level: VocationalLevel,
            activity: VocationalActivity
        ): String = "${domain.name}|${level.name}|${activity.name}"
    }
}
