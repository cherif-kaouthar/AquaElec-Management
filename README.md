# AquaElec Management

Application de bureau **JavaFX** de gestion d'une entreprise fictive de distribution d'eau et d'électricité. Elle est développée en Java 25 selon une architecture orientée objet lisible (paquetages métier, service, contrôleurs, vues), **entièrement en mémoire vive** : aucune base de données, aucun fichier de sauvegarde ni aucune persistance sur disque. Toute l'interface est **100 % en français**.

---

## 1. Présentation et fonctionnalités par page

L'application s'ouvre directement sur le **Tableau de bord** (aucun écran de connexion), dans une fenêtre 1440 × 900 maximisée, avec une taille minimale de 1180 × 760. La barre latérale comporte 9 entrées :

| Page | Fonctionnalités |
| --- | --- |
| **Tableau de bord** | 10 cartes KPI (abonnés, abonnements, factures, revenu encaissé, impayés, consommations…) réparties sur une grille 4 colonnes, 4 graphiques JavaFX (aires/barres eau en m³, électricité en kWh, camembert statut des factures, courbe du revenu mensuel en DA) et 3 tableaux d'activité récente. Bouton de chargement du jeu de démonstration en session vide. |
| **Abonnés** | Création/modification de particuliers (nom, prénom) et d'entreprises (raison sociale, registre de commerce), recherche instantanée et filtres par catégorie/statut, fiche détaillée au double-clic (abonnements, consommations, factures), désactivation/réactivation, suppression physique uniquement sans historique. |
| **Abonnements** | Souscription Eau ou Électricité (numéros `ABN-001` séquentiels), au plus **un abonnement par service et par abonné** (y compris inactif), adresse toujours héritée de l'abonné, filtres, modification de la date/du service sans historique, désactivation/réactivation, suppression sans historique, historique des consommations et factures au double-clic. |
| **Consommations** | Formulaire de saisie mensuelle (abonné, abonnement, mois, année, quantité en m³ ou kWh, date d'émission) avec **aperçu en direct du montant** et génération **automatique de la facture** ; ouverture non bloquante de l'aperçu de la nouvelle facture ; modification d'une consommation dont la facture est impayée ; historique filtrable. |
| **Factures** | 4 indicateurs financiers (nombre, total facturé, montant réglé, reste à encaisser), recherche multicritère (texte, statut, service, mois), aperçu complet en fenêtre modale, **paiement intégral confirmé**, **impression** (`PrinterJob`), **export PDF** (OpenPDF). |
| **Paiements** | Rappel de la règle du paiement intégral, encaissement d'une facture en attente, filtres (texte, mode, mois) et totaux par mode de paiement (Espèces, Carte bancaire, Virement bancaire). Aucune modification ni suppression de paiement. |
| **Tarifs** | Édition atomique des 4 tarifs unitaires (Eau/Electricité × Particulier/Entreprise), simulation instantanée sur 25 m³ et 150 kWh, bouton de rétablissement des tarifs initiaux, rappel de l'immutabilité du `tarifApplique` des factures déjà émises. |
| **Statistiques** | Filtres multicritères instantanés (année, mois, service, catégorie), indicateurs calculés dynamiquement, 5 graphiques (barres eau/électricité, courbe revenu mensuel, camemberts statut des factures et répartition du revenu par mode de paiement). |
| **Paramètres / À propos** | Présentation, règles métier, concepts POO, architecture en couches, état de la session et intégrité des identifiants, chargement de la démonstration, réinitialisation complète, bouton « Lancer la démonstration POO (10 scénarios) » (sur une instance isolée). |

---

## 2. Charte graphique

Définie dans `src/main/resources/view/css/style.css` :

| Rôle | Couleur |
| --- | --- |
| Aqua (accent principal) | `#20A4C7` |
| Bleu profond (barre latérale, titres) | `#167A9B` |
| Vert aqua (accent secondaire) | `#39BFA5` |
| Fond clair | `#F4F8FA` |
| Texte sombre | `#243746` |
| Gris secondaire | `#81919B` |
| Succès | `#2EAD78` |
| Avertissement | `#E8A23A` |
| Erreur | `#E45B62` |

---

## 3. Prérequis

- **JDK 25.0.5** (`JAVA_HOME=C:\Program Files\Microsoft\jdk-25.0.5.21-hotspot` sur la machine de développement).
- **Maven 3.9.9** via le wrapper fourni `mvnw.cmd` (téléchargement automatique si nécessaire).
- Dépendances gérées par `pom.xml` : **JavaFX 25.0.5** (`javafx-controls`, `javafx-fxml`, `javafx-swing`), **OpenPDF 1.3.43**, **JUnit 5.11.4**.
- Outils facultatifs de vérification / documentation : Python 3 avec `pymupdf` et `Pillow` (`python tools/verifier_pdfs.py`), **PlantUML 1.2024.8** et Graphviz `dot` pour régénérer les diagrammes UML.

---

## 4. Lancement de l'application

### 4.1 Méthode recommandée : Maven

```powershell
$env:JAVA_HOME='C:\Program Files\Microsoft\jdk-25.0.5.21-hotspot'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
.\mvnw.cmd javafx:run
```

`javafx-maven-plugin` 0.0.8 est configuré avec `<mainClass>Main</mainClass>` et place JavaFX sur le `--module-path`.

### 4.2 Depuis IntelliJ IDEA : classe `Launcher`

Exécuter le `main` de **`Launcher`** (paquetage par défaut) par un simple clic sur « Run », sans configurer `--module-path` :

```java
public class Launcher {
    public static void main(String[] args) {
        Application.launch(Main.class, args);
    }
}
```

**Pourquoi `Launcher` ?** `Main extends javafx.application.Application`. Lorsque le lanceur de la JVM exécute directement une classe qui étend `Application` alors que JavaFX se trouve sur le *classpath* (et non sur le *module-path*), le mécanisme interne `LauncherHelper$FXHelper` intercepte le lancement et échoue (`Error: JavaFX runtime components are missing...` ou erreur de recherche de `main`). `Launcher`, lui, **n'hérite pas de `Application`** : sa méthode `main` appelle explicitement `Application.launch(Main.class, args)`, ce qui contourne cette vérification de la JVM et permet un lancement direct avec `java -cp` ou depuis un IDE.

Lancement manuel équivalent (avec le classpath des dépendances généré par Maven) :

```powershell
.\mvnw.cmd -B -q dependency:build-classpath "-Dmdep.outputFile=target/classpath.txt"
$cp = (Get-Content target/classpath.txt -Raw).Trim()
& "$env:JAVA_HOME\bin\java.exe" -cp "target/classes;$cp" Launcher
```

### 4.3 Lancement portable par double-clic (sans Maven)

Le dossier du projet contient également tout le nécessaire pour un lancement direct :
`Lancer AquaElec Management.cmd`, `AquaElecManagement.jar` et `lib\` (les 10 modules JavaFX 25.0.5 et OpenPDF 1.3.43).
Double-cliquez simplement sur **`Lancer AquaElec Management.cmd`** : aucun Maven ni téléchargement n'est requis, seul le **JDK 25** doit être installé (`javaw.exe`). Le lanceur utilise `%~dp0`, il fonctionne donc quelle que soit la position du dossier.

### 4.4 Crochets de vérification automatisée

`Main` accepte deux crochets sans effet en usage normal :

- `Main --demo` : exécute la démonstration console `util.DemonstrationOOP` puis termine la JVM (`System.exit`). À utiliser avec JavaFX sur le `--module-path`, ou depuis un IDE ; pour une démonstration console **pure Java sans JavaFX**, préférer `java -cp target/classes util.DemonstrationOOP`.
- `AQUAELEC_AUTOCLOSE=true` (variable d'environnement) ou `-Daquaelec.autoclose=true` : ferme la fenêtre et quitte `Platform.exit()` après 2 secondes, pour les tests de lancement non interactifs.

---

## 5. Structure du projet

```
AquaElecManagement/
├── pom.xml                       # Java 25, JavaFX 25.0.5, OpenPDF 1.3.43, JUnit 5.11.4, javafx:run
├── mvnw / mvnw.cmd               # Wrapper Maven 3.9.9
├── src/main/java/
│   ├── Main.java                 # Point d'entrée JavaFX (extends Application)
│   ├── Launcher.java             # Lanceur IDE / classpath
│   ├── model/                    # Abonne (abstraite), AbonneParticulier, AbonneEntreprise,
│   │                             # Abonnement, Consommation, Facture, Paiement       (7 classes)
│   ├── enums/                    # TypeService, CategorieAbonne, ModePaiement, StatutFacture (4)
│   ├── interfaces/               # Facturable                                      (1)
│   ├── exceptions/               # ConsommationInvalideException extends Exception  (1)
│   ├── service/                  # Fournisseur, GestionTarifs, Statistiques,
│   │                             # FiltreStatistiques                               (4)
│   ├── controller/               # MainController, PageControleur, Rafraichissable +
│   │                             # 9 contrôleurs de pages                           (12)
│   ├── view/                     # DialoguesCommuns, DialoguesFormulaires, FactureDocument,
│   │                             # PdfExportService, ImpressionService, ComposantsUi,
│   │                             # Icones, LogoFactory                               (8)
│   └── util/                     # FormatUtil, ValidationUtil, ComboBoxUtil,
│                                 # DemonstrationOOP                                 (4)
├── src/main/resources/view/
│   ├── fxml/                     # MainView.fxml + 9 vues de pages                  (10)
│   └── css/style.css             # Charte graphique complète
├── src/test/java/                # FournisseurTest (16), ModeleOOPTest (9),
│                                 # StatistiquesTest (3) — 28 tests JUnit 5
├── tools/
│   ├── VerificationInterface.java # Vérification automatisée JavaFX + captures + PDF
│   └── verifier_pdfs.py           # Vérification géométrique et textuelle des PDF
└── docs/
    ├── README.md / TESTS_ET_SCENARIOS.md ... (voir ci-dessous)
    ├── uml/                       # 8 sources .puml + 8 diagrammes .png
    ├── captures/                  # 19 captures d'interface + 2 rendus PDF (150 DPI)
    │   └── pages-completes/       # 11 captures pleine hauteur défilante
    ├── exemple-facture.pdf        # Facture Eau (FAC-2026-001, m³)
    ├── exemple-facture-electricite.pdf # Facture Électricité (FAC-2026-004, kWh)
    └── verification-pdf.txt       # Rapport détaillé des 38 contrôles PDF
```

Total : **43 sources Java** dans `src/main/java`, **11 ressources** dans `src/main/resources`, **3 classes de test**, **8 diagrammes UML**, **32 captures PNG** dans `docs/captures/`.

---

## 6. Architecture en couches réelle

| Couche / paquetage | Responsabilité |
| --- | --- |
| `model` | Entités métier POO, invariants et calculs de domaine (`Facture.calculerMontant()`, `marquerCommePayee()`, `recalculerMontantDepuisConsommation()`, `Abonne.validerDonnees()`, `Consommation.setQuantite()`…). |
| `service` | **`Fournisseur`** : unique orchestrateur métier et unique conteneur de données de la session ; **`GestionTarifs`**, **`Statistiques`**, **`FiltreStatistiques`**. Toutes les règles métier sont appliquées ici, indépendamment de l'UI. |
| `controller` | `MainController` charge paresseusement et met en cache les 9 `PageControleur` (`extends Rafraichissable`) et leur injecte **le même `Fournisseur`** (pas de singleton statique de données). Les contrôleurs pilotent les tables, filtres et formulaires. |
| `view` | FXML, CSS, dialogues (`DialoguesCommuns`, `DialoguesFormulaires`), composants graphiques, aperçu de facture (`FactureDocument`), impression (`ImpressionService`) et export PDF (`PdfExportService`). |
| `enums`, `interfaces`, `exceptions`, `util` | Types énumérés, contrat `Facturable`, exception métier vérifiée, formatage `BigDecimal`/français, validations, utilitaires ComboBox et démonstration console. |

Points d'architecture importants (ils sont représentés fidèlement dans le diagramme `03-diagramme-architecture-couches.png`) :

- **Mémoire vive uniquement** : `Fournisseur` possède 4 `ArrayList` privées (`abonnes`, `abonnements`, `factures`, `paiements`) ; les consommations sont **composées** dans `Abonnement.consommations`. Aucun DAO, JDBC, JPA, fichier JSON ou binaire de persistance.
- **Copies défensives** : `getAbonnes()`, `getAbonnements()`, `getFactures()`, `getPaiements()`, `getConsommations()` retournent de nouvelles `ArrayList` ; `Abonnement.getConsommations()` retourne une vue non modifiable. Aucune liste métier n'est mutée depuis l'interface.
- **Passation des actions** : les dialogues de `view` appellent les méthodes métier de `Fournisseur` **après confirmation** de l'utilisateur et interceptent `ConsommationInvalideException` / `IllegalArgumentException` / `IllegalStateException` pour afficher le message français exact ; `FactureDocument` et `PdfExportService` lisent uniquement les constantes d'en-tête de l'entreprise (`Fournisseur.NOM_ENTREPRISE`, `ADRESSE_ENTREPRISE`…).
- **Précision monétaire** : `FormatUtil` effectue les calculs et comparaisons via `BigDecimal` (`RoundingMode.HALF_UP`, 2 décimales) puis formate en français avec espace insécable normalisée et virgule décimale (`82 280,00 DA`).
- **Identifiants uniques** : compteurs `static synchronized` pour `Abonne`, `Abonnement` (`ABN-001`), `Consommation`, `Paiement` ; `Facture` utilise une séquence `static` **par année d'émission** (`FAC-2026-001`, `FAC-2027-001`…). Les compteurs ne sont jamais réinitialisés par `reinitialiserDonnees()`.

---

## 7. Correspondance POO / UML et diagrammes

| Concept POO | Illustration concrète dans le code |
| --- | --- |
| Encapsulation | Attributs `private`, accesseurs contrôlés, validations dans les setters (`Abonne.setEmail`, `Consommation.setQuantite`, `GestionTarifs.setTarif…`) et dans `Fournisseur`. |
| Héritage / classe abstraite | `Abonne` (abstraite) → `AbonneParticulier` (prénom) et `AbonneEntreprise` (raison sociale, registre de commerce) ; `ConsommationInvalideException extends Exception`. |
| Polymorphisme / dispatch dynamique | `getTypeAbonne()`, `getCategorieAbonne()`, `getInformationSpecifique()`, `getNomComplet()`, `validerDonnees()`, `copierDepuis(Abonne)` redéfinis ; parcours polymorphe `ArrayList<Abonne>`. |
| Interface | `Facturable.calculerMontant()` implémentée par `Facture` (référence d'interface utilisée dans `DemonstrationOOP` et `ModeleOOPTest`). |
| Composition / associations | `Abonnement` possède `ArrayList<Consommation>` (cycle de vie lié) ; `Abonne` 1..* `Abonnement`, `Abonnement` 1..* `Facture`, `Facture` 0..1 `Paiement`. |
| Surcharges, `this` / `super` | Constructeurs par défaut, paramétrés et surchargés ; `this(...)` et `super(...)` ; surcharges `ajouterAbonne`, `modifierAbonne`, `modifierConsommation`, `enregistrerPaiement`, `getTarif`. |
| `static` / `final` | Constantes `public static final` (tarifs par défaut 50/80/10/15 DA, préfixes `ABN-`/`FAC-`, devise `DA`), compteurs statiques synchronisés, classes utilitaires `final`. |
| `equals` / `hashCode` / `toString` | Basés sur l'identifiant unique (`Abonne`, `Consommation`, `Paiement`) ou le numéro (`Abonnement`, `Facture`) dans les 6 entités. |

### Diagrammes UML (`docs/uml/`)

| Fichier | Contenu |
| --- | --- |
| [01-diagramme-classes-metier.png](docs/uml/01-diagramme-classes-metier.png) | Classes du modèle, énumérations, `Facturable`, `ConsommationInvalideException`, multiplicités et composition. |
| [02-diagramme-classes-services-controleurs.png](docs/uml/02-diagramme-classes-services-controleurs.png) | `Fournisseur`, `GestionTarifs`, `Statistiques`, `FiltreStatistiques`, `MainController` et contrôleurs de pages. |
| [03-diagramme-architecture-couches.png](docs/uml/03-diagramme-architecture-couches.png) | Architecture en couches réelle (flux d'injection, dialogues, PDF, absence de persistance). |
| [04-diagramme-cas-utilisation.png](docs/uml/04-diagramme-cas-utilisation.png) | Acteur unique et cas d'utilisation par page avec les règles métier clés. |
| [05-sequence-consommation-facture.png](docs/uml/05-sequence-consommation-facture.png) | Saisie d'une consommation → validations → génération automatique de la facture. |
| [06-sequence-paiement-integral.png](docs/uml/06-sequence-paiement-integral.png) | Confirmation, paiement intégral unique, passage à `PAYEE`. |
| [07-sequence-modification-consommation.png](docs/uml/07-sequence-modification-consommation.png) | Modification d'une consommation impayée avec conservation du `tarifApplique` et du numéro. |
| [08-sequence-changement-tarifs.png](docs/uml/08-sequence-changement-tarifs.png) | Mise à jour atomique des 4 tarifs et illustration de l'immutabilité des factures émises. |

Chaque diagramme possède sa source PlantUML `.puml` correspondante (layout Graphviz `dot` par défaut). Régénération :

```powershell
& "$env:JAVA_HOME\bin\java.exe" -jar plantuml.jar -charset UTF-8 -tpng docs/uml/*.puml
```

---

## 8. Règles métier et messages exacts

- **Abonnements** : au plus 1 Eau et 1 Électricité par abonné, même si l'un d'eux est inactif ; l'adresse est héritée dynamiquement de l'abonné (`Abonnement.getAdresse()`).
- **Activité** : un abonné actif et un abonnement actif sont requis pour toute nouvelle consommation ; la désactivation conserve tout l'historique ; seul un abonné/abonnement **sans historique** peut être supprimé physiquement.
- **Consommations** : quantité strictement positive (virgule ou point acceptés), année 1900–2999, **unicité par `(abonnement, période)`** ; une consommation valide crée immédiatement une facture `NON_PAYEE` au tarif du service et de la catégorie.
- **Tarifs initiaux** : Eau Particulier **50 DA/m³**, Eau Entreprise **80 DA/m³**, Électricité Particulier **10 DA/kWh**, Électricité Entreprise **15 DA/kWh**. Chaque facture fige son `tarifApplique` : un changement de tarif n'affecte jamais les factures existantes, y compris lors d'une édition ultérieure d'une consommation impayée.
- **Paiements** : intégraux uniquement (`Espèces`, `Carte bancaire`, `Virement bancaire`), confirmés par dialogue, montant exact, une seule fois ; passage à `PAYEE` ; aucun mode partiel, aucune modification ni suppression.

Messages français exacts levés par la couche `service` / `util` :

| Message exact | Type d'exception |
| --- | --- |
| `Un abonnement de ce type existe déjà pour cet abonné.` | `IllegalStateException` |
| `Abonné inactif : opération impossible.` | `IllegalStateException` / `ConsommationInvalideException` |
| `Abonnement inactif : opération impossible.` | `ConsommationInvalideException` |
| `Impossible de supprimer un abonnement ayant un historique. Veuillez le désactiver.` | `IllegalStateException` |
| `Impossible de supprimer cet abonné car il possède un historique. Veuillez le désactiver.` | `IllegalStateException` |
| `Cette consommation doit être supérieure à zéro.` | `ConsommationInvalideException` |
| `La quantité saisie doit être un nombre numérique valide.` | `ConsommationInvalideException` |
| `Une facture existe déjà pour cette période.` | `ConsommationInvalideException` |
| `Impossible de modifier une facture payée.` | `ConsommationInvalideException` / `IllegalStateException` |
| `Cette facture est déjà payée.` | `IllegalStateException` |

---

## 9. Jeu de données de démonstration

Chargeable depuis le Tableau de bord ou « Paramètres / À propos » (uniquement en session vide), construit exclusivement via les méthodes métier de `Fournisseur` :

- **7 abonnés** : 4 particuliers, 3 entreprises ; **6 actifs**, 1 inactif (`Boumediene Rachid`, abonnement Eau désactivé).
- **10 abonnements** : 6 Eau, 4 Électricité ; 9 actifs, 1 inactif.
- **21 consommations / factures** réparties sur les 3 derniers mois écoulés (`M-3` : 8, `M-2` : 6, `M-1` : 7) ; **le mois courant est volontairement libre** pour tester une saisie immédiate.
- **16 paiements intégraux** ; **montant total facturé 91 420,00 DA**, **revenu encaissé 82 280,00 DA**, **reste à encaisser 9 140,00 DA** (5 factures impayées).
- Cas historiques intentionnels : `Ahmed Ali` Eau `M-3` à **50 DA** (25 m³ = 1 250 DA, payée) coexiste avec `M-1` à **60 DA** (30 m³ = 1 800 DA) ; `Haddad Nadia` Eau `M-1` est **impayée à `tarifApplique = 60 DA`** alors que le tarif courant est revenu à 50 DA (permet de vérifier l'édition d'une consommation impayée au tarif d'origine).

---

## 10. Tests et vérifications automatisées

Toutes les commandes ci-dessous sont exécutées depuis la racine du projet avec `JAVA_HOME` et `bin` dans `PATH`.

### 10.1 Compilation et tests JUnit (28/28)

```powershell
.\mvnw.cmd -B clean test
```

Résultat vérifié : `Tests run: 28, Failures: 0, Errors: 0, Skipped: 0` — `FournisseurTest` (16), `ModeleOOPTest` (9), `StatistiquesTest` (3). Le détail des `@DisplayName` figure dans [docs/TESTS_ET_SCENARIOS.md](docs/TESTS_ET_SCENARIOS.md).

### 10.2 Démonstration POO et scénarios console (18/18)

```powershell
& "$env:JAVA_HOME\bin\java.exe" "-Dstdout.encoding=UTF-8" -cp target/classes util.DemonstrationOOP
```

Résultat vérifié : `Tests réussis : 18 | Échecs : 0`, code retour 0 (4 contrôles POO + 10 scénarios + 4 bonus/règles). Également accessible via le bouton de la page « Paramètres / À propos » ou `Main --demo` (avec JavaFX sur le `--module-path`).

### 10.3 Lancement de l'interface (contrôle de non-régression)

```powershell
$env:AQUAELEC_AUTOCLOSE='true'; .\mvnw.cmd -B javafx:run
$env:AQUAELEC_AUTOCLOSE=$null
$cp = (Get-Content target/classpath.txt -Raw).Trim()
& "$env:JAVA_HOME\bin\java.exe" "-Daquaelec.autoclose=true" "-Dprism.order=sw" -cp "target/classes;$cp" Launcher
```

Les deux voies se terminent avec code retour 0 après ouverture effective de la fenêtre JavaFX.

### 10.4 Vérification automatisée de l'interface (131 `[OK]`, 0 erreur)

```powershell
.\mvnw.cmd -B -q dependency:build-classpath "-Dmdep.outputFile=target/classpath.txt"
$cp = (Get-Content target/classpath.txt -Raw).Trim()
& "$env:JAVA_HOME\bin\javac.exe" -encoding UTF-8 -cp "target/classes;$cp" -d target/smoke-classes tools/VerificationInterface.java
& "$env:JAVA_HOME\bin\java.exe" "-Dprism.order=sw" "-Dstdout.encoding=UTF-8" "-Dstderr.encoding=UTF-8" `
    -cp "target/smoke-classes;target/classes;$cp" VerificationInterface
```

Résultat vérifié : `VERIFICATION INTERFACE : SUCCES`, code retour 0, **131 contrôles `[OK]`**, **0 erreur bloquante**, **24 audits géométriques à 0 remarque** (1440 × 900, taille minimale 1180 × 760 et dialogues), **aucun scroll horizontal**, 30 captures régénérées (19 + 11) et 2 PDF exportés. Journal complet : `target/verification-interface.txt`.

### 10.5 Vérification géométrique et textuelle des factures PDF (38 `[OK]`)

Prérequis Python : `pip install pymupdf Pillow`.

```powershell
python -X utf8 tools/verifier_pdfs.py
```

Résultat vérifié : code retour 0, **38 `[OK]` / 0 échec** sur `docs/exemple-facture.pdf` et `docs/exemple-facture-electricite.pdf` (A4 595 × 842 pt, 1 page, accents français exacts, marges ≥ 30 pt, 0 collision typographique mesurée sur les boîtes d'encre, 38 tracés vectoriels dans les marges, rendus PNG 150 DPI 1240 × 1755 px). Rapport : `docs/verification-pdf.txt`.

---

## 11. Limites et périmètre

- Le stockage est **exclusivement en mémoire vive** (`ArrayList`) : la fermeture de l'application efface définitivement la session ; il n'existe ni sauvegarde automatique, ni import/export de données, ni base de données.
- Les factures PDF exportées et les captures de vérification sont les seuls fichiers produits, à la demande, dans `docs/`.
- Aucune authentification ni gestion multi-utilisateurs : une seule session locale par lancement.
- Le projet privilégie la clarté pédagogique (séparation des paquetages, validations explicites, messages métier en français, tests JUnit et démonstration console reproductibles) plutôt que l'indirection architecturale (pas de DAO, pas d'injection de dépendances externe).
