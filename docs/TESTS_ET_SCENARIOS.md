# Tests, scénarios et vérifications — AquaElec Management

Ce document détaille les 10 scénarios de la spécification, les 28 tests JUnit 5, les 18 contrôles de la démonstration console, les résultats de la vérification automatisée de l'interface JavaFX, l'inventaire des captures et la vérification géométrique des factures PDF.

Toutes les commandes sont exécutées depuis la racine du projet avec :

```powershell
$env:JAVA_HOME='C:\Program Files\Microsoft\jdk-25.0.5.21-hotspot'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$env:PYTHONIOENCODING = 'utf-8'
```

---

## 1. Les 10 scénarios de la spécification (+ bonus)

Chaque scénario est vérifié **au niveau métier** dans `util.DemonstrationOOP` (console pure Java) et/ou `FournisseurTest` (JUnit), et pour les plus importants **au niveau interface** dans `tools/VerificationInterface.java`.

| # | Scénario | Données / action | Résultat attendu et contrôle | Vérifié dans |
| --- | --- | --- | --- | --- |
| 1 | Abonné particulier | `AbonneParticulier("Ahmed", "Ali", "12 Rue Exemple", "0550000000", "ahmed@example.com")` + abonnements Eau et Électricité | 2 abonnements distincts `ABN-001`/`ABN-002`, adresse héritée de l'abonné, `getNomComplet() = "Ahmed Ali"`, `CategorieAbonne.PARTICULIER` | `DemonstrationOOP`, `FournisseurTest.scenarios1Et2`, `VerificationInterface` (jeu de démo) |
| 2 | Abonné entreprise | `AbonneEntreprise("SARL Exemple", "RC-2027-001", "20 Rue Exemple", "0551111111", "contact@exemple.com")` + 2 abonnements | Raison sociale et registre de commerce valides, catégorie `ENTREPRISE`, `nom` synchronisé avec la raison sociale, 2 abonnements distincts | `DemonstrationOOP`, `FournisseurTest.scenarios1Et2`, PDF `exemple-facture-electricite.pdf` |
| 3 | Facture Eau automatique | `25 m³` sur `ahmedEau`, `Janvier 2027`, tarif particulier Eau = 50 DA | `25 × 50 = 1 250,00 DA`, `tarifApplique = 50`, `StatutFacture.NON_PAYEE`, numéro `FAC-2027-…`, unité `m³` | `DemonstrationOOP`, `FournisseurTest.scenarios3Et4EtExemplesTarifs`, `VerificationInterface` (export PDF `FAC-2026-001`) |
| 4 | Facture Électricité automatique | `150 kWh` sur `ahmedElec`, `Janvier 2027`, tarif particulier Élec = 10 DA | `150 × 10 = 1 500,00 DA`, unité `kWh`, facture distincte créée automatiquement | `DemonstrationOOP`, `FournisseurTest.scenarios3Et4EtExemplesTarifs` |
| 5 | Paiement intégral espèces | `enregistrerPaiement(facEau, ESPECES, 03/02/2027)` | `Paiement` créé pour `1 250,00 DA`, facture `PAYEE`, `facture.getPaiement() == p1`, `revenuTotalEncaisse = 1 250,00 DA` | `DemonstrationOOP`, `FournisseurTest.scenario5Paiement`, `VerificationInterface` (dialogue paiement carte bancaire) |
| 6 | Changement de tarif | `setTarifEauParticulier(60.0)` puis `25 m³` en février 2027 | Nouvelle facture `25 × 60 = 1 500,00 DA` ; **ancienne facture inchangée** (`1 250,00 DA`, `tarifApplique = 50`) ; `getTarif(TypeService.EAU, particulier) = 60` | `DemonstrationOOP`, `FournisseurTest.scenario6TarifHistorique`, `VerificationInterface` (55/85/12/18 DA + rétablissement) |
| 7 | Consommation invalide | Quantité `-5`, `0`, `"abc"`, `NaN`, `+∞` | `ConsommationInvalideException` avec les messages exacts `"Cette consommation doit être supérieure à zéro."` et `"La quantité saisie doit être un nombre numérique valide."` ; **aucune facture créée**, aucune corruption | `DemonstrationOOP`, `FournisseurTest.scenario7ConsommationInvalide`, `VerificationInterface` (formulaire Consommations) |
| 8 | Anti-doublon mensuel | Seconde consommation sur `ahmedElec` pour `Janvier 2027` | `ConsommationInvalideException("Une facture existe déjà pour cette période.")`, facture d'origine intacte ; les deux services restent indépendants | `DemonstrationOOP`, `FournisseurTest.scenario8DoublonMensuel`, `VerificationInterface` (formulaire Consommations) |
| 9 | Protection facture payée | `modifierConsommation(facEau, 40)` et `enregistrerPaiement(facEau, CARTE_BANCAIRE)` | `"Impossible de modifier une facture payée."` et `"Cette facture est déjà payée."` ; montant `1 250 DA`, quantité `25` inchangés ; paiement partiel refusé | `DemonstrationOOP`, `FournisseurTest.scenario9ProtectionFacturePayee`, `VerificationInterface` (modification refusée + double paiement refusé) |
| 10 | Désactivation d'un abonné | `desactiverAbonne(ahmed)` puis tentative de souscription et de consommation | Historique conservé (3 factures, 1 paiement) ; `"Abonné inactif : opération impossible."` ; réactivation possible ; suppression physique refusée tant qu'il existe un historique | `DemonstrationOOP`, `FournisseurTest.scenario10DesactivationAbonne`, `VerificationInterface` (avertissement abonné inactif dans le formulaire, `Rachid` dans la démo) |

### Scénarios bonus et règles complémentaires

| Cas | Comportement vérifié |
| --- | --- |
| Édition d'une consommation **impayée** | Recalcul avec le `tarifApplique` **d'origine** (ex. `40 × 60 = 2 400,00 DA` alors que le tarif courant est revenu à 50 DA), **même numéro de facture** (`FAC-2026-017` dans l'UI), même `tarifApplique`. Vérifié dans `DemonstrationOOP`, `FournisseurTest.modificationImpayeeTarifOrigine` et `VerificationInterface` (capture `12-modification-consommation.png`). |
| Numérotation annuelle | `FAC-AAAA-NNN` : la séquence redémarre à `001` pour chaque nouvelle **année d'émission** (`FAC-2027-001`, `FAC-2028-001`), sans doublon. Vérifié dans `DemonstrationOOP` et `FournisseurTest.numerotationFacturesParAnnee`. |
| Réactivation | `reactiverAbonne` / `reactiverAbonnement` rendent de nouveau les opérations possibles (sous réserve que l'abonné soit actif pour réactiver un abonnement). |
| Abonnement inactif | `enregistrerConsommation` lève `"Abonnement inactif : opération impossible."` ; un abonnement inactif occupe toujours le créneau de son service (doublon interdit). Vérifié dans `DemonstrationOOP` et `FournisseurTest.abonnementInactifRegles`. |
| Protection de l'historique | `"Impossible de supprimer un abonnement ayant un historique. Veuillez le désactiver."` et `"Impossible de supprimer cet abonné car il possède un historique. Veuillez le désactiver."` ; suppression physique autorisée uniquement sans historique. Vérifié dans `FournisseurTest.suppressionReglesCorrectes`. |
| Validation des champs | Email (regex), téléphone (9–15 chiffres), champs obligatoires, registre de commerce pour les entreprises, tarifs strictement positifs et mise à jour **atomique** des 4 tarifs, période 1900–2999. Vérifié dans `FournisseurTest.validationChampsAbonne` et `FournisseurTest.tarifsValidationAtomique`. |
| Réinitialisation de session | `reinitialiserDonnees()` vide les 4 listes et rétablit 50/80/10/15 DA, **sans jamais réutiliser d'identifiant** (compteurs statiques maintenus). Vérifié dans `FournisseurTest.reinitialisationSansDoublonId`. |

---

## 2. Tableau des 28 tests JUnit 5

Commande : `.\mvnw.cmd -B clean test` → **Tests run: 28, Failures: 0, Errors: 0, Skipped: 0** (`BUILD SUCCESS`).

### `FournisseurTest` — 16 tests

| # | Méthode | `@DisplayName` exact |
| --- | --- | --- |
| 1 | `scenarios1Et2` | Scénarios 1 & 2 : création particulier et entreprise avec abonnements séparés |
| 2 | `scenarios3Et4EtExemplesTarifs` | Scénarios 3 & 4 + exemples Module 5 : calcul automatique selon service et catégorie |
| 3 | `scenario5Paiement` | Scénario 5 : paiement intégral en espèces met à jour statut, paiement et revenus |
| 4 | `scenario6TarifHistorique` | Scénario 6 : changement de tarif n'affecte pas les factures existantes |
| 5 | `scenario7ConsommationInvalide` | Scénario 7 : consommation nulle, négative, NaN ou infinie rejetée sans facture |
| 6 | `scenario8DoublonMensuel` | Scénario 8 : doublon de consommation mensuelle interdit, services indépendants |
| 7 | `scenario9ProtectionFacturePayee` | Scénario 9 : facture payée non modifiable et non payable deux fois, paiement partiel refusé |
| 8 | `scenario10DesactivationAbonne` | Scénario 10 : abonné inactif préservé dans l'historique, opérations bloquées, réactivation |
| 9 | `abonnementInactifRegles` | Abonnement inactif : consommation refusée et doublon de service toujours interdit |
| 10 | `suppressionReglesCorrectes` | Suppression physique limitée au cas sans historique (abonné et abonnement) |
| 11 | `modificationImpayeeTarifOrigine` | Modification d'une consommation impayée : tarif d'origine et numéro conservés |
| 12 | `numerotationFacturesParAnnee` | Numérotation des factures par année (séquence réinitialisée chaque année, sans doublon) |
| 13 | `validationChampsAbonne` | Validation abonné : email, téléphone, champs requis, registre de commerce |
| 14 | `modificationAbonneEtAdresseHeritee` | Modification d'un abonné via service et héritage dynamique de l'adresse par l'abonnement |
| 15 | `tarifsValidationAtomique` | Tarifs invalides refusés et mise à jour atomique des 4 tarifs |
| 16 | `reinitialisationSansDoublonId` | Réinitialisation de session : collections vidées et aucun identifiant réutilisé |

### `ModeleOOPTest` — 9 tests

| # | Méthode | `@DisplayName` exact |
| --- | --- | --- |
| 17 | `testHeritageEtAbstraction` | Héritage, classe abstraite et méthodes abstraites |
| 18 | `testInterfaceFacturable` | Interface Facturable implémentée par Facture |
| 19 | `testExceptionPersonnalisee` | ConsommationInvalideException hérite de Exception |
| 20 | `testEncapsulationAttributsPrives` | Encapsulation : attributs importants privés |
| 21 | `testConstructeurs` | Constructeurs par défaut, paramétrés et surchargés présents |
| 22 | `testPolymorphismeDispatchDynamique` | Polymorphisme et dispatch dynamique sur ArrayList<Abonne> |
| 23 | `testCompositionEtAssociations` | Composition (Abonnement possède ses Consommations), associations et Facturable |
| 24 | `testEqualsHashCodeToString` | equals, hashCode et toString basés sur les identifiants uniques |
| 25 | `testStaticEtFinal` | Constantes final et méthodes statiques utilitaires |

### `StatistiquesTest` — 3 tests

| # | Méthode | `@DisplayName` exact |
| --- | --- | --- |
| 26 | `statistiquesEnsembleVide` | Ensemble vide : aucune erreur, tous les compteurs et montants valent zéro |
| 27 | `statistiquesCoherentesSurDemo` | Cohérence globale des statistiques sur le jeu de démonstration |
| 28 | `filtresCombines` | Filtres précis par année, mois, service et catégorie d'abonné |

---

## 3. Démonstration console `util.DemonstrationOOP` — 18 contrôles

Commande : `& "$env:JAVA_HOME\bin\java.exe" "-Dstdout.encoding=UTF-8" -cp target/classes util.DemonstrationOOP` → **`Tests réussis : 18 | Échecs : 0`**, code retour 0.

**4 contrôles POO** :
1. `POO — equals() basé sur l'identifiant unique`
2. `POO — Constante final GestionTarifs (50.0) et tarif entreprise eau (80.0)`
3. `POO — Encapsulation : setter setEmail rejette un format invalide`
4. `POO — Composition & interface Facturable (calculerMontant via référence Facturable)`

La démonstration affiche également une itération polymorphe sur `ArrayList<Abonne>` (dispatch dynamique de `getTypeAbonne()`, `getCategorieAbonne()`, `getNomComplet()`, `getInformationSpecifique()`).

**10 scénarios de la spécification** :
5. `Scénario 1 : Abonné particulier créé avec ses 2 abonnements distincts`
6. `Scénario 2 : Abonné entreprise créé (RC valide) avec ses 2 abonnements`
7. `Scénario 3 : Facture d'eau générée automatiquement = 1 250 DA`
8. `Scénario 4 : Facture d'électricité générée automatiquement = 1 500 DA`
9. `Scénario 5 : Paiement créé, facture passée à PAYEE, revenu collecté mis à jour`
10. `Scénario 6 : Nouvelle facture à 60 DA (1 500 DA), ancienne facture inchangée (1 250 DA, tarif 50)`
11. `Scénario 7 : ConsommationInvalideException levée, aucune facture créée`
12. `Scénario 8 : Deuxième consommation pour le même mois rejetée, facture intacte`
13. `Scénario 9 : Facture payée protégée contre modification et double paiement`
14. `Scénario 10 : Abonné inactif visible dans l'historique, nouvelles opérations bloquées`

Messages d'exception interceptés et affichés à l'écran pendant le scénario : `"Cette consommation doit être supérieure à zéro."` (négatif et zéro), `"La quantité saisie doit être un nombre numérique valide."`, `"Une facture existe déjà pour cette période."`, `"Impossible de modifier une facture payée."`, `"Un abonnement de ce type existe déjà pour cet abonné."`, `"Abonné inactif : opération impossible."`.

**4 bonus / règles supplémentaires** :
15. `Bonus : Édition impayée recalculée avec le tarif d'origine (40 × 60 = 2400) et même n° facture`
16. `Numérotation par année : FAC-2027-xxx puis redémarrage FAC-2028-001`
17. `Bonus : Réactivation de l'abonné autorise à nouveau les opérations`
18. `Règle supplémentaire : Abonnement inactif ne peut pas recevoir de consommation`

Bilan calculé dynamiquement en fin d'exécution : `Total abonnés : 2`, `Total factures : 4`, `Revenu total encaissé : 1 250,00 DA`.

---

## 4. Vérification automatisée de l'interface (`tools/VerificationInterface.java`)

Commandes :

```powershell
.\mvnw.cmd -B -q dependency:build-classpath "-Dmdep.outputFile=target/classpath.txt"
$cp = (Get-Content target/classpath.txt -Raw).Trim()
& "$env:JAVA_HOME\bin\javac.exe" -encoding UTF-8 -cp "target/classes;$cp" -d target/smoke-classes tools/VerificationInterface.java
& "$env:JAVA_HOME\bin\java.exe" "-Dprism.order=sw" "-Dstdout.encoding=UTF-8" "-Dstderr.encoding=UTF-8" `
    -cp "target/smoke-classes;target/classes;$cp" VerificationInterface
```

Résultat : **`VERIFICATION INTERFACE : SUCCES`**, code retour 0, **131 contrôles `[OK]`**, **0 erreur bloquante**. Journal complet : `target/verification-interface.txt` (310 lignes).

### 4.1 Audit géométrique et ergonomique

- **24 audits de disposition à 0 remarque** : 9 pages à 1440 × 900 + 9 pages à la taille minimale 1180 × 760 + 4 états particuliers (`tableau-de-bord-vide`, `tarifs-modifies`, `consommations-apres-saisie`, `factures-apres-paiement`) + l'aperçu de facture (`apercu-facture`) = 24 contrôles : aucun débordement de contrôle, aucun chevauchement, aucune largeur de ComboBox insuffisante (`≥ 110 × 24 px`), **0 barre de défilement horizontale visible** (`hbarVis=false`) partout.
- Vérification du découpage des `styleClass` séparés par des virgules dans le FXML, chargement complet des 9 FXML et de leurs contrôleurs, navigation par les 9 boutons de la barre latérale.
- Largeur des colonnes des `TableView` comparée à la largeur de la table sur les deux résolutions.

### 4.2 Parcours métier réels dans l'interface

| Vérification | Résultat observé |
| --- | --- |
| Session vide → bouton de chargement de la démo | 7 abonnés, 10 abonnements, 21 factures, 16 paiements ; `Revenu encaissé = 82 280,00 DA` ; intégrité des identifiants valide. |
| Recherche instantanée Abonnés | « Rachid » → 1 ligne ; effacement → 7 lignes. |
| Indicateurs de la page Factures | `21` lignes ; `[91 420,00 DA | 82 280,00 DA | 9 140,00 DA]` conformes. |
| Filtre de statut Factures | `PAYEE` → 16 lignes ; réinitialisation → 21 lignes. |
| Modification consommation impayée | `nadiaEau` M-1 à `tarifApplique = 60 DA` (tarif courant 50) → `40 × 60 = 2 400,00 DA`, numéro `FAC-2026-017` et tarif 60 conservés ; aperçu en direct correct ; modification d'une facture payée refusée avec le message exact, montant inchangé. |
| Tarifs | Tarif nul refusé sans modifier les tarifs en vigueur ; mise à jour `55 / 85 / 12 / 18 DA` ; **toutes les factures émises conservent leur `tarifApplique`** ; simulation `25 m³ × 55 DA` ; bouton de rétablissement → `50 / 80 / 10 / 15 DA`. |
| Saisie d'une consommation | Quantité non numérique → `"La quantité saisie doit être un nombre numérique valide."` ; zéro et négatif → `"Cette consommation doit être supérieure à zéro."` ; doublon de période bloqué ; abonné inactif → avertissement immédiat exact ; aperçu du montant en direct ; enregistrement → exactement **1 facture** `NON_PAYEE` au bon `tarifApplique`, `FAC-AAAA-NNN`, et fenêtre d'aperçu ouverte automatiquement (non bloquante). |
| Paiement intégral | Dialogue de confirmation avec montant exact en lecture seule → `Carte bancaire` → facture `PAYEE`, 1 seul paiement ajouté, bouton « Payer » désactivé, second paiement refusé avec `"Cette facture est déjà payée."` sans créer de paiement supplémentaire. |
| Statistiques filtrées | Sélecteurs cohérents avec `FiltreStatistiques` ; KPI « Total abonnés » = 7 ; résumé des filtres actifs dynamique ; bouton Réinitialiser fonctionnel. |
| Export et aperçu PDF | OpenPDF `PdfTextExtractor` valide `FAC-2026-001` (m³, 1 250 DA, payée espèces) et `FAC-2026-004` (kWh, 7 500 DA, payée carte bancaire) ; en-tête, accents (`Électricité`, `Période`) et statut de paiement présents. |

---

## 5. Inventaire des 30 captures d'interface + 2 rendus PDF

`VerificationInterface` génère **30 captures PNG d'interface** (19 dans `docs/captures/`, 11 dans `docs/captures/pages-completes/`), auxquelles s'ajoutent les **2 rendus PNG 150 DPI** des PDF dans `docs/captures/` (32 fichiers PNG au total).

### `docs/captures/` — 19 captures fenêtre / dialogue (1440 × 900 ou taille du dialogue)

| Fichier | Rôle |
| --- | --- |
| `01-tableau-de-bord-vide.png` | État initial vide : 10 cartes KPI à zéro, graphiques vides, bouton de chargement de la démo. |
| `02-tableau-de-bord-demo.png` | Tableau de bord après chargement du jeu de démonstration (KPI + 4 graphiques + activité récente). |
| `03-abonnes.png` | Table des 7 abonnés, filtres et boutons d'action. |
| `04-abonnements.png` | Table des 10 abonnements avec règle d'unicité par service et adresse héritée. |
| `05-consommations.png` | Formulaire de saisie mensuelle, aperçu du montant et historique des 21 consommations. |
| `06-factures.png` | 4 indicateurs financiers, filtres multicritères et table des 21 factures. |
| `07-paiements.png` | Règle du paiement intégral, totaux par mode et historique des 16 paiements. |
| `08-tarifs.png` | Les 4 tarifs initiaux (50 / 80 / 10 / 15 DA), simulation et protection du `tarifApplique`. |
| `09-statistiques.png` | Filtres multicritères, indicateurs et 5 graphiques JavaFX. |
| `10-apropos.png` | Présentation, architecture, règles métier, concepts POO et gestion de session. |
| `11-apercu-facture.png` | Fenêtre d'aperçu graphique d'une facture (`FactureDocument`). |
| `12-modification-consommation.png` | Dialogue de modification d'une consommation impayée avec tarif d'origine et aperçu en direct. |
| `13-tarifs-modifies.png` | Tarifs modifiés (55 / 85 / 12 / 18 DA) avec simulation instantanée. |
| `14-apercu-auto-apres-saisie.png` | Aperçu ouvert automatiquement après une saisie de consommation valide. |
| `15-dialogue-paiement.png` | Boîte de confirmation du paiement intégral (montant exact, mode choisi). |
| `16-factures-apres-paiement.png` | Factures après encaissement (statut `Payée`, bouton « Payer » désactivé). |
| `17-fiche-abonne-details.png` | Fiche complète d'un abonné (abonnements, consommations, factures). |
| `18-statistiques-filtrees.png` | Statistiques avec filtres actifs et résumé dynamique. |
| `19-fenetre-1180x760.png` | Vérification de la fenêtre à la **taille minimale 1180 × 760**. |

### `docs/captures/pages-completes/` — 11 captures pleine hauteur défilante

Ces captures rendent la totalité du `ScrollPane` (au-delà de la hauteur visible à l'écran) pour contrôler l'ensemble du contenu de chaque page :

`02-tableau-de-bord-demo-complet.png`, `03-abonnes-complet.png`, `04-abonnements-complet.png`, `05-consommations-complet.png`, `06-factures-complet.png`, `07-paiements-complet.png`, `08-tarifs-complet.png`, `09-statistiques-complet.png`, `10-apropos-complet.png`, `14-consommations-apres-saisie-complet.png`, `18-statistiques-filtrees-complet.png`.

### Rendus PNG des factures PDF (150 DPI)

`docs/captures/pdf-facture-eau.png` (1240 × 1755 px, `FAC-2026-001`, m³) et `docs/captures/pdf-facture-electricite.png` (1240 × 1755 px, `FAC-2026-004`, kWh), générés par `tools/verifier_pdfs.py`.

---

## 6. Vérification géométrique et textuelle des factures PDF

Commande : `python -X utf8 tools/verifier_pdfs.py` → code retour 0, **38 `[OK]` / 0 échec** (19 contrôles par facture). Rapport détaillé : `docs/verification-pdf.txt`.

Méthodologie :
1. **Structure** : signature `%PDF-`, **1 seule page A4** (`595,0 × 842,0 pt`), `PyMuPDF` (`pymupdf`).
2. **Texte français exact** : 22 libellés requis sur la facture d'eau et 23 sur la facture d'électricité, accents (`Électricité`, `Période`, `Espèces`, `m³`), numéros `FAC-2026-001` / `FAC-2026-004`, montants (`1 250,00 DA` / `7 500,00 DA`), aucun caractère `U+FFFD`, **53 segments de texte** par page.
3. **Géométrie typographique** : marges de sécurité ≥ 30 pt sur les 4 bords (emprise `x = [48,0 ; 553,0]`, `y = [49,0 ; 561,2]`) ; **0 collision** entre les 53 segments en comparant des **boîtes d'encre réalistes** centrées sur la ligne de base (`haut = origine_y − 0,80 × corps`, `bas = origine_y + 0,20 × corps`) plutôt que les boîtes ascendeur/descendeur de la police, qui se recouvrent naturellement entre lignes adjacentes et produiraient des faux positifs. Les **38 tracés vectoriels** (cadres/filets) sont également contenus dans la feuille (marge ≥ 20 pt).
4. **Analyse de pixels** (`Pillow`, rendu 150 DPI 1240 × 1755 px) : bordure extérieure de 20 px intégralement blanche (0 pixel d'encre), présence d'encre dans l'en-tête, le tableau des consommations et le pied de page, densité d'encre équilibrée **13,59 %** (eau) et **13,76 %** (électricité) dans la plage attendue 1 %–30 %.

En complément, `VerificationInterface` valide le contenu des deux PDF via OpenPDF `PdfTextExtractor` (`docs/exemple-facture.pdf` et `docs/exemple-facture-electricite.pdf`).

---

## 7. Vérification des diagrammes UML

Les 8 sources `.puml` de `docs/uml/` ont été rendues avec **PlantUML 1.2024.8** (`-charset UTF-8 -tpng`, layout Graphviz `dot`) : **8 PNG générés**, **0 erreur de syntaxe**, **0 texte en dehors du cadre**. L'analyse des SVG générés à partir des `textLength` exacts confirme **0 chevauchement de texte sur 928 boîtes de texte** au total :

| Diagramme | Dimensions PNG | Boîtes de texte | Chevauchements |
| --- | --- | --- | --- |
| `01-diagramme-classes-metier.png` | 1525 × 2438 px | 212 | 0 |
| `02-diagramme-classes-services-controleurs.png` | 2003 × 2548 px | 185 | 0 |
| `03-diagramme-architecture-couches.png` | 1479 × 1512 px | 63 | 0 |
| `04-diagramme-cas-utilisation.png` | 685 × 2593 px | 80 | 0 |
| `05-sequence-consommation-facture.png` | 2346 × 1529 px | 105 | 0 |
| `06-sequence-paiement-integral.png` | 1925 × 1655 px | 104 | 0 |
| `07-sequence-modification-consommation.png` | 1650 × 1525 px | 92 | 0 |
| `08-sequence-changement-tarifs.png` | 1743 × 1354 px | 87 | 0 |

---

## 8. Synthèse des résultats vérifiés

| Contrôle | Commande | Résultat |
| --- | --- | --- |
| Compilation + JUnit | `.\mvnw.cmd -B clean test` | **28/28 tests**, 0 échec, code 0 |
| Démonstration POO console | `java -cp target/classes util.DemonstrationOOP` | **18/18 contrôles**, code 0 |
| `Main --demo` (JavaFX module-path) | `java --module-path … -cp target/classes Main --demo` | **18/18 contrôles**, code 0 |
| Lancement Maven | `$env:AQUAELEC_AUTOCLOSE='true'; .\mvnw.cmd -B javafx:run` | `BUILD SUCCESS`, code 0 |
| Lancement `Launcher` | `java "-Daquaelec.autoclose=true" "-Dprism.order=sw" -cp "target/classes;$cp" Launcher` | code 0 |
| Interface JavaFX | `java "-Dprism.order=sw" -cp "target/smoke-classes;target/classes;$cp" VerificationInterface` | **131 `[OK]`, 24 audits 0 remarque, 0 erreur**, code 0 |
| Factures PDF | `python -X utf8 tools/verifier_pdfs.py` | **38 `[OK]`, 0 anomalie**, code 0 |
| Diagrammes UML | `java -jar plantuml.jar -charset UTF-8 -tpng docs/uml/*.puml` | **8/8 PNG**, 0 erreur, 0 chevauchement |
