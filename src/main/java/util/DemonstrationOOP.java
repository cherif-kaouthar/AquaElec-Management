package util;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

import enums.CategorieAbonne;
import enums.ModePaiement;
import enums.StatutFacture;
import enums.TypeService;
import exceptions.ConsommationInvalideException;
import interfaces.Facturable;
import model.Abonne;
import model.AbonneEntreprise;
import model.AbonneParticulier;
import model.Abonnement;
import model.Consommation;
import model.Facture;
import model.Paiement;
import service.Fournisseur;
import service.GestionTarifs;

/**
 * Scénario de démonstration exécutable en console (pur Java, sans JavaFX).
 * Illustre tous les concepts POO exigés et vérifie les 10 scénarios de test de la spécification.
 *
 * Commandes possibles :
 *   java -cp target/classes util.DemonstrationOOP
 * ou depuis Main :
 *   Main --demo
 */
public final class DemonstrationOOP {

    private static int reussites = 0;
    private static int echecs = 0;

    private DemonstrationOOP() {
    }

    public static void main(String[] args) {
        boolean succes;
        try {
            succes = executer();
        } catch (Exception e) {
            System.err.println("Erreur inattendue pendant la démonstration : " + e.getMessage());
            e.printStackTrace();
            succes = false;
        }
        if (!succes) {
            System.exit(1);
        }
    }

    public static boolean executer() throws ConsommationInvalideException {
        reussites = 0;
        echecs = 0;

        titre("DÉMONSTRATION POO & SCÉNARIOS MÉTIER — AQUAELEC MANAGEMENT");

        demonstrationConceptsPOO();

        titre("EXÉCUTION DES 10 SCÉNARIOS DE LA SPÉCIFICATION");
        Fournisseur f = new Fournisseur();

        // --- Scénario 1 : Abonné particulier ---
        AbonneParticulier ahmed = new AbonneParticulier(
                "Ahmed", "Ali", "12 Rue Exemple", "0550000000", "ahmed@example.com");
        f.ajouterAbonne(ahmed);
        Abonnement ahmedEau = f.creerAbonnement(ahmed, TypeService.EAU);
        Abonnement ahmedElec = f.creerAbonnement(ahmed, TypeService.ELECTRICITE);
        verifier("Scénario 1 : Abonné particulier créé avec ses 2 abonnements distincts",
                f.getAbonnes().contains(ahmed) && f.getAbonnementsDe(ahmed).size() == 2
                        && ahmedEau.getNumero().startsWith("ABN-")
                        && ahmedEau.getAdresse().equals(ahmed.getAdresse()));

        // --- Scénario 2 : Abonné entreprise ---
        AbonneEntreprise sarl = new AbonneEntreprise(
                "SARL Exemple", "RC-2027-001", "20 Rue Exemple", "0551111111", "contact@exemple.com");
        f.ajouterAbonne(sarl);
        Abonnement sarlEau = f.creerAbonnement(sarl, TypeService.EAU);
        Abonnement sarlElec = f.creerAbonnement(sarl, TypeService.ELECTRICITE);
        verifier("Scénario 2 : Abonné entreprise créé (RC valide) avec ses 2 abonnements",
                sarl.getRegistreCommerce().equals("RC-2027-001") && f.getAbonnementsDe(sarl).size() == 2);

        // --- Scénario 3 : Facture automatique Eau (25 m³ × 50 DA = 1250 DA) ---
        YearMonth janvier2027 = YearMonth.of(2027, 1);
        Facture facEau = f.enregistrerConsommation(ahmedEau, janvier2027, 25, java.time.LocalDate.of(2027, 1, 31));
        verifier("Scénario 3 : Facture d'eau générée automatiquement = 1 250 DA",
                facEau.getMontantTotal() == 1250.0 && facEau.getTarifApplique() == 50.0
                        && facEau.getStatut() == StatutFacture.NON_PAYEE && facEau.getNumero().startsWith("FAC-2027-"));

        // --- Scénario 4 : Facture Électricité (150 kWh × 10 DA = 1500 DA) ---
        Facture facElec = f.enregistrerConsommation(ahmedElec, janvier2027, 150, java.time.LocalDate.of(2027, 1, 31));
        verifier("Scénario 4 : Facture d'électricité générée automatiquement = 1 500 DA",
                facElec.getMontantTotal() == 1500.0 && facElec.getUnite().equals("kWh"));

        // --- Scénario 5 : Paiement intégral en espèces ---
        Paiement p1 = f.enregistrerPaiement(facEau, ModePaiement.ESPECES, java.time.LocalDate.of(2027, 2, 3));
        verifier("Scénario 5 : Paiement créé, facture passée à PAYEE, revenu collecté mis à jour",
                facEau.getStatut() == StatutFacture.PAYEE && facEau.getPaiement().equals(p1)
                        && f.getStatistiques().getRevenuTotalEncaisse() == 1250.0);

        // --- Scénario 6 : Modification de tarif (50 -> 60 DA) ---
        f.getGestionTarifs().setTarifEauParticulier(60.0);
        Facture facEauFev = f.enregistrerConsommation(ahmedEau, janvier2027.plusMonths(1), 25,
                java.time.LocalDate.of(2027, 2, 28));
        verifier("Scénario 6 : Nouvelle facture à 60 DA (1 500 DA), ancienne facture inchangée (1 250 DA, tarif 50)",
                facEauFev.getTarifApplique() == 60.0 && facEauFev.getMontantTotal() == 1500.0
                        && facEau.getMontantTotal() == 1250.0 && facEau.getTarifApplique() == 50.0);

        // --- Scénario 7 : Consommation invalide (négative, nulle, non numérique) ---
        int nbFacturesAvant = f.getFactures().size();
        boolean negatifRejete = false;
        boolean zeroRejete = false;
        boolean texteRejete = false;
        try {
            f.enregistrerConsommation(ahmedEau, janvier2027.plusMonths(2), -5);
        } catch (ConsommationInvalideException e) {
            negatifRejete = true;
            System.out.println("   -> Exception interceptée (négatif) : " + e.getMessage());
        }
        try {
            f.enregistrerConsommation(ahmedEau, janvier2027.plusMonths(2), 0);
        } catch (ConsommationInvalideException e) {
            zeroRejete = true;
            System.out.println("   -> Exception interceptée (zéro) : " + e.getMessage());
        }
        try {
            double q = ValidationUtil.analyserQuantiteConsommation("abc");
            f.enregistrerConsommation(ahmedEau, janvier2027.plusMonths(2), q);
        } catch (ConsommationInvalideException e) {
            texteRejete = true;
            System.out.println("   -> Exception interceptée (non numérique) : " + e.getMessage());
        }
        verifier("Scénario 7 : ConsommationInvalideException levée, aucune facture créée",
                negatifRejete && zeroRejete && texteRejete && f.getFactures().size() == nbFacturesAvant);

        // --- Scénario 8 : Prévention du doublon mensuel ---
        boolean doublonRejete = false;
        try {
            f.enregistrerConsommation(ahmedElec, janvier2027, 200);
        } catch (ConsommationInvalideException e) {
            doublonRejete = true;
            System.out.println("   -> Doublon rejeté : " + e.getMessage());
        }
        verifier("Scénario 8 : Deuxième consommation pour le même mois rejetée, facture intacte",
                doublonRejete && facElec.getMontantTotal() == 1500.0
                        && f.getFacturesDe(ahmedElec).size() == 1);

        // --- Scénario 9 : Protection d'une facture déjà payée ---
        boolean modifPayeeRejetee = false;
        try {
            f.modifierConsommation(facEau.getConsommation(), 40);
        } catch (ConsommationInvalideException e) {
            modifPayeeRejetee = true;
            System.out.println("   -> Modification refusée : " + e.getMessage());
        }
        boolean doublePaiementRejete = false;
        try {
            f.enregistrerPaiement(facEau, ModePaiement.CARTE_BANCAIRE);
        } catch (IllegalStateException e) {
            doublePaiementRejete = true;
        }
        verifier("Scénario 9 : Facture payée protégée contre modification et double paiement",
                modifPayeeRejetee && doublePaiementRejete && facEau.getMontantTotal() == 1250.0
                        && facEau.getConsommation().getQuantite() == 25.0);

        // Bonus : modification d'une consommation IMPAYÉE conserve le tarif d'origine et le numéro
        String numeroAvant = facEauFev.getNumero();
        Facture facModifiee = null;
        try {
            facModifiee = f.modifierConsommation(facEauFev.getConsommation(), 40);
        } catch (ConsommationInvalideException e) {
            System.out.println("Erreur inattendue : " + e.getMessage());
        }
        verifier("Bonus : Édition impayée recalculée avec le tarif d'origine (40 × 60 = 2400) et même n° facture",
                facModifiee != null && facModifiee.getMontantTotal() == 2400.0
                        && facModifiee.getNumero().equals(numeroAvant) && facModifiee.getTarifApplique() == 60.0);

        // Vérification numérotation annuelle (redémarre à 001 en 2028)
        Facture fac2028 = f.enregistrerConsommation(sarlEau, java.time.YearMonth.of(2028, 1), 30,
                java.time.LocalDate.of(2028, 1, 10));
        verifier("Numérotation par année : FAC-2027-xxx puis redémarrage FAC-2028-001",
                fac2028.getNumero().endsWith("-001") && fac2028.getNumero().startsWith("FAC-2028-"));

        // --- Scénario 10 : Désactivation d'un abonné ---
        f.desactiverAbonne(ahmed);
        boolean souscriptionBloquee = false;
        boolean consoBloquee = false;
        try {
            f.creerAbonnement(sarl, TypeService.EAU); // SARL a déjà Eau -> rejet doublon testé à part
        } catch (IllegalStateException e) {
            System.out.println("   -> Doublon abonnement rejeté : " + e.getMessage());
        }
        try {
            f.creerAbonnement(ahmed, TypeService.EAU);
        } catch (IllegalStateException e) {
            souscriptionBloquee = true;
        }
        try {
            f.enregistrerConsommation(ahmedEau, java.time.YearMonth.of(2027, 4), 10);
        } catch (ConsommationInvalideException e) {
            consoBloquee = true;
            System.out.println("   -> Consommation bloquée : " + e.getMessage());
        }
        verifier("Scénario 10 : Abonné inactif visible dans l'historique, nouvelles opérations bloquées",
                !ahmed.isActif() && souscriptionBloquee && consoBloquee
                        && f.getFacturesDe(ahmed).size() == 3 && f.getPaiementsDe(ahmed).size() == 1);

        // Réactivation
        f.reactiverAbonne(ahmed);
        verifier("Bonus : Réactivation de l'abonné autorise à nouveau les opérations",
                ahmed.isActif());

        // Nettoyage des importations inutiles évitées : test d'abonnement inactif direct
        f.desactiverAbonnement(sarlElec);
        boolean consoAbonnementInactif = false;
        try {
            f.enregistrerConsommation(sarlElec, java.time.YearMonth.of(2027, 3), 100);
        } catch (ConsommationInvalideException e) {
            consoAbonnementInactif = true;
        }
        verifier("Règle supplémentaire : Abonnement inactif ne peut pas recevoir de consommation",
                consoAbonnementInactif);

        titre("BILAN DE LA DÉMONSTRATION");
        System.out.println("Tests réussis : " + reussites + " | Échecs : " + echecs);
        System.out.println("Statistiques finales calculées dynamiquement :");
        System.out.println(" - Total abonnés : " + f.getStatistiques().getTotalAbonnes());
        System.out.println(" - Total factures : " + f.getStatistiques().getTotalFactures());
        System.out.println(" - Revenu total encaissé : " + FormatUtil.formaterMontant(f.getStatistiques().getRevenuTotalEncaisse()));

        return echecs == 0;
    }

    /**
     * Démontre concrètement l'héritage, l'abstraction, le polymorphisme, les interfaces,
     * l'encapsulation, la composition et les constructeurs surchargés.
     */
    private static void demonstrationConceptsPOO() {
        titre("1. CONCEPTS DE PROGRAMMATION ORIENTÉE OBJET");

        // Constructeurs par défaut, paramétrés, surchargés
        AbonneParticulier parDefaut = new AbonneParticulier();
        parDefaut.setNom("Kaci");
        parDefaut.setPrenom("Sofia");
        parDefaut.setAdresse("9 Rue Didouche");
        parDefaut.setTelephone("0660112233");
        parDefaut.setEmail("sofia.kaci@exemple.dz");

        Abonne particulierParam = new AbonneParticulier("Merabet", "Yacine", "4 Rue Colonne", "0661223344", "yacine@exemple.dz");
        Abonne entrepriseParam = new AbonneEntreprise("SARL Numerix", "RC-99-123", "Lot 12 Oued Smar", "023344556", "info@numerix.dz");

        // Polymorphisme : références de type parent Abonne dans un ArrayList<Abonne>
        ArrayList<Abonne> abonnes = new ArrayList<>();
        abonnes.add(parDefaut);
        abonnes.add(particulierParam);
        abonnes.add(entrepriseParam);

        System.out.println("Itération polymorphe sur ArrayList<Abonne> (dispatch dynamique) :");
        for (Abonne a : abonnes) {
            System.out.println("  - ID " + a.getId() + " | getTypeAbonne() = " + a.getTypeAbonne()
                    + " | getCategorieAbonne() = " + a.getCategorieAbonne()
                    + " | getNomComplet() = " + a.getNomComplet()
                    + " | info spécifique = " + a.getInformationSpecifique());
        }

        // Égalité par identifiant unique (equals / hashCode)
        verifierPOO("equals() basé sur l'identifiant unique",
                particulierParam.equals(abonnes.get(1)) && !particulierParam.equals(entrepriseParam));

        // Interface Facturable et compteur statique / final
        GestionTarifs tarifs = new GestionTarifs();
        verifierPOO("Constante final GestionTarifs (50.0) et tarif entreprise eau (80.0)",
                GestionTarifs.TARIF_DEFAUT_EAU_PARTICULIER == 50.0
                        && tarifs.getTarif(TypeService.EAU, entrepriseParam) == 80.0);

        // Encapsulation : validation refusant un email invalide
        boolean emailInvalideBloque = false;
        try {
            parDefaut.setEmail("adresse-invalide");
        } catch (IllegalArgumentException e) {
            emailInvalideBloque = true;
        }
        verifierPOO("Encapsulation : setter setEmail rejette un format invalide", emailInvalideBloque);

        // Composition Abonnement -> Consommation + réalisation d'interface Facturable
        Fournisseur mini = new Fournisseur();
        mini.ajouterAbonne(particulierParam);
        Abonnement ab = mini.creerAbonnement(particulierParam, TypeService.EAU);
        try {
            Facture fac = mini.enregistrerConsommation(ab, java.time.YearMonth.of(2027, 5), 12.5);
            Facturable contrat = fac; // Référence d'interface vers une implémentation Facture
            List<Consommation> listeComposee = ab.getConsommations();
            verifierPOO("Composition & interface Facturable (calculerMontant via référence Facturable)",
                    listeComposee.size() == 1 && contrat.calculerMontant() == 625.0
                            && ab.aDesConsommations());
        } catch (ConsommationInvalideException e) {
            verifierPOO("Composition & interface Facturable", false);
        }
    }

    private static void verifier(String description, boolean condition) {
        if (condition) {
            reussites++;
            System.out.println("[OK] " + description);
        } else {
            echecs++;
            System.out.println("[ÉCHEC] " + description);
        }
    }

    private static void verifierPOO(String description, boolean condition) {
        verifier("POO — " + description, condition);
    }

    private static void titre(String texte) {
        System.out.println();
        System.out.println("======================================================================");
        System.out.println(texte);
        System.out.println("======================================================================");
    }
}
