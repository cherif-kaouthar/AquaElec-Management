import enums.CategorieAbonne;
import enums.ModePaiement;
import enums.StatutFacture;
import enums.TypeService;
import exceptions.ConsommationInvalideException;
import model.AbonneEntreprise;
import model.AbonneParticulier;
import model.Abonnement;
import model.Consommation;
import model.Facture;
import model.Paiement;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import service.Fournisseur;
import service.GestionTarifs;

import java.time.LocalDate;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests unitaires de toutes les règles métier et des 10 scénarios de la spécification.
 */
class FournisseurTest {

    private Fournisseur fournisseur;
    private AbonneParticulier ahmed;
    private AbonneEntreprise sarl;
    private Abonnement ahmedEau;
    private Abonnement ahmedElec;
    private Abonnement sarlEau;
    private Abonnement sarlElec;

    @BeforeEach
    void setUp() {
        fournisseur = new Fournisseur();
        ahmed = new AbonneParticulier("Ahmed", "Ali", "12 Rue Exemple", "0550000000", "ahmed@example.com");
        sarl = new AbonneEntreprise("SARL Exemple", "RC-2027-001", "20 Rue Exemple", "0551111111", "contact@exemple.com");
        fournisseur.ajouterAbonne(ahmed);
        fournisseur.ajouterAbonne(sarl);
        ahmedEau = fournisseur.creerAbonnement(ahmed, TypeService.EAU);
        ahmedElec = fournisseur.creerAbonnement(ahmed, TypeService.ELECTRICITE);
        sarlEau = fournisseur.creerAbonnement(sarl, TypeService.EAU);
        sarlElec = fournisseur.creerAbonnement(sarl, TypeService.ELECTRICITE);
    }

    @Test
    @DisplayName("Scénarios 1 & 2 : création particulier et entreprise avec abonnements séparés")
    void scenarios1Et2() {
        assertEquals(2, fournisseur.getAbonnes().size());
        assertEquals(2, fournisseur.getAbonnementsDe(ahmed).size());
        assertEquals(2, fournisseur.getAbonnementsDe(sarl).size());
        assertTrue(ahmedEau.getNumero().matches("ABN-\\d{3,}"));
        assertEquals(ahmed.getAdresse(), ahmedEau.getAdresse(), "L'adresse de l'abonnement est héritée");
        assertEquals("Particulier", ahmed.getTypeAbonne());
        assertEquals("Entreprise", sarl.getTypeAbonne());
        assertNotEquals(ahmedEau.getNumero(), ahmedElec.getNumero());
    }

    @Test
    @DisplayName("Scénarios 3 & 4 + exemples Module 5 : calcul automatique selon service et catégorie")
    void scenarios3Et4EtExemplesTarifs() throws Exception {
        YearMonth periode = YearMonth.of(2027, 1);
        Facture eauP = fournisseur.enregistrerConsommation(ahmedEau, periode, 25);
        Facture elecP = fournisseur.enregistrerConsommation(ahmedElec, periode, 150);
        Facture eauE = fournisseur.enregistrerConsommation(sarlEau, periode, 25);
        Facture elecE = fournisseur.enregistrerConsommation(sarlElec, periode, 150);

        assertEquals(1250.0, eauP.getMontantTotal(), 0.0001);
        assertEquals(1500.0, elecP.getMontantTotal(), 0.0001);
        assertEquals(2000.0, eauE.getMontantTotal(), 0.0001);
        assertEquals(2250.0, elecE.getMontantTotal(), 0.0001);

        assertEquals(StatutFacture.NON_PAYEE, eauP.getStatut());
        assertEquals(1, fournisseur.getFacturesDe(ahmedEau).size());
        assertEquals(1, fournisseur.getFacturesDe(ahmedElec).size());
        assertEquals(4, fournisseur.getFactures().size());
        assertNotEquals(eauP.getNumero(), elecP.getNumero());
        assertEquals("m³", eauP.getUnite());
        assertEquals("kWh", elecP.getUnite());
    }

    @Test
    @DisplayName("Scénario 5 : paiement intégral en espèces met à jour statut, paiement et revenus")
    void scenario5Paiement() throws Exception {
        Facture facture = fournisseur.enregistrerConsommation(ahmedEau, YearMonth.of(2027, 1), 25);
        double revenuAvant = fournisseur.getStatistiques().getRevenuTotalEncaisse();

        Paiement paiement = fournisseur.enregistrerPaiement(facture, ModePaiement.ESPECES);

        assertEquals(StatutFacture.PAYEE, facture.getStatut());
        assertEquals(paiement, facture.getPaiement());
        assertEquals(1250.0, paiement.getMontant(), 0.0001);
        assertEquals(ModePaiement.ESPECES, paiement.getMode());
        assertEquals(1, fournisseur.getPaiements().size());
        assertEquals(revenuAvant + 1250.0, fournisseur.getStatistiques().getRevenuTotalEncaisse(), 0.0001);
        assertEquals("Espèces", paiement.getLibelleMode());
    }

    @Test
    @DisplayName("Scénario 6 : changement de tarif n'affecte pas les factures existantes")
    void scenario6TarifHistorique() throws Exception {
        Facture ancienne = fournisseur.enregistrerConsommation(ahmedEau, YearMonth.of(2027, 1), 25);
        assertEquals(1250.0, ancienne.getMontantTotal(), 0.0001);

        fournisseur.getGestionTarifs().setTarifEauParticulier(60.0);
        Facture nouvelle = fournisseur.enregistrerConsommation(ahmedEau, YearMonth.of(2027, 2), 25);

        assertEquals(60.0, nouvelle.getTarifApplique(), 0.0001);
        assertEquals(1500.0, nouvelle.getMontantTotal(), 0.0001);
        assertEquals(50.0, ancienne.getTarifApplique(), 0.0001);
        assertEquals(1250.0, ancienne.getMontantTotal(), 0.0001);

        // Les autres tarifs restent inchangés
        assertEquals(80.0, fournisseur.getGestionTarifs().getTarifEauEntreprise(), 0.0001);
        assertEquals(10.0, fournisseur.getGestionTarifs().getTarifElectriciteParticulier(), 0.0001);
    }

    @Test
    @DisplayName("Scénario 7 : consommation nulle, négative, NaN ou infinie rejetée sans facture")
    void scenario7ConsommationInvalide() {
        int facturesInitiales = fournisseur.getFactures().size();
        int consoInitiales = fournisseur.getConsommations().size();
        YearMonth periode = YearMonth.of(2027, 3);

        double[] invalides = {-10.0, -0.01, 0.0, Double.NaN, Double.POSITIVE_INFINITY};
        for (double q : invalides) {
            ConsommationInvalideException ex = assertThrows(ConsommationInvalideException.class,
                    () -> fournisseur.enregistrerConsommation(ahmedEau, periode, q));
            assertNotNull(ex.getMessage());
            assertFalse(ex.getMessage().isBlank());
        }

        // Période nulle invalide également
        assertThrows(ConsommationInvalideException.class,
                () -> fournisseur.enregistrerConsommation(ahmedEau, null, 10));

        // Saisie non numérique
        assertThrows(ConsommationInvalideException.class,
                () -> util.ValidationUtil.analyserQuantiteConsommation("vingt"));
        assertThrows(ConsommationInvalideException.class,
                () -> util.ValidationUtil.analyserQuantiteConsommation(""));

        assertEquals(facturesInitiales, fournisseur.getFactures().size());
        assertEquals(consoInitiales, fournisseur.getConsommations().size());
    }

    @Test
    @DisplayName("Scénario 8 : doublon de consommation mensuelle interdit, services indépendants")
    void scenario8DoublonMensuel() throws Exception {
        YearMonth periode = YearMonth.of(2027, 4);
        Facture fac = fournisseur.enregistrerConsommation(ahmedEau, periode, 25);

        ConsommationInvalideException ex = assertThrows(ConsommationInvalideException.class,
                () -> fournisseur.enregistrerConsommation(ahmedEau, periode, 50));
        assertTrue(ex.getMessage().contains("période"));

        // Facture d'origine intacte et unique pour cet abonnement et ce mois
        assertEquals(1250.0, fac.getMontantTotal(), 0.0001);
        assertEquals(1, fournisseur.getFacturesDe(ahmedEau).size());

        // Le même mois sur l'abonnement Électricité reste possible (abonnements indépendants)
        Facture facElec = fournisseur.enregistrerConsommation(ahmedElec, periode, 100);
        assertEquals(1000.0, facElec.getMontantTotal(), 0.0001);
    }

    @Test
    @DisplayName("Scénario 9 : facture payée non modifiable et non payable deux fois, paiement partiel refusé")
    void scenario9ProtectionFacturePayee() throws Exception {
        Facture facture = fournisseur.enregistrerConsommation(ahmedEau, YearMonth.of(2027, 5), 20);
        fournisseur.enregistrerPaiement(facture, ModePaiement.CARTE_BANCAIRE);

        ConsommationInvalideException exModif = assertThrows(ConsommationInvalideException.class,
                () -> fournisseur.modifierConsommation(facture.getConsommation(), 35));
        assertEquals("Impossible de modifier une facture payée.", exModif.getMessage());

        IllegalStateException exDouble = assertThrows(IllegalStateException.class,
                () -> fournisseur.enregistrerPaiement(facture, ModePaiement.ESPECES));
        assertEquals("Cette facture est déjà payée.", exDouble.getMessage());

        assertEquals(1000.0, facture.getMontantTotal(), 0.0001);
        assertEquals(20.0, facture.getConsommation().getQuantite(), 0.0001);
        assertEquals(1, fournisseur.getPaiements().size());

        // Paiement partiel refusé sur une facture impayée
        Facture impayee = fournisseur.enregistrerConsommation(ahmedElec, YearMonth.of(2027, 5), 150);
        assertThrows(IllegalArgumentException.class,
                () -> fournisseur.enregistrerPaiement(impayee, ModePaiement.ESPECES, LocalDate.now(), 500.0));
        assertEquals(StatutFacture.NON_PAYEE, impayee.getStatut());
        assertEquals(1, fournisseur.getPaiements().size());
    }

    @Test
    @DisplayName("Scénario 10 : abonné inactif préservé dans l'historique, opérations bloquées, réactivation")
    void scenario10DesactivationAbonne() throws Exception {
        Facture facture = fournisseur.enregistrerConsommation(ahmedEau, YearMonth.of(2027, 1), 25);
        fournisseur.enregistrerPaiement(facture, ModePaiement.ESPECES);

        fournisseur.desactiverAbonne(ahmed);
        assertFalse(ahmed.isActif());
        assertTrue(fournisseur.getAbonnes().contains(ahmed), "Abonné reste visible");

        // Création nouvel abonnement bloquée (Elec existe déjà, testons sur un nouveau service pour un 2e particulier)
        AbonneParticulier inactif = fournisseur.ajouterAbonne("Test", "Inactif", "1 Rue A", "0559998877", "t@t.dz");
        fournisseur.desactiverAbonne(inactif);
        IllegalStateException e1 = assertThrows(IllegalStateException.class,
                () -> fournisseur.creerAbonnement(inactif, TypeService.EAU));
        assertEquals("Abonné inactif : opération impossible.", e1.getMessage());

        // Nouvelle consommation bloquée (même sur un mois libre)
        ConsommationInvalideException e2 = assertThrows(ConsommationInvalideException.class,
                () -> fournisseur.enregistrerConsommation(ahmedEau, YearMonth.of(2027, 2), 30));
        assertEquals("Abonné inactif : opération impossible.", e2.getMessage());

        // Historique intact et accessible
        assertEquals(1, fournisseur.getFacturesDe(ahmed).size());
        assertEquals(1, fournisseur.getPaiementsDe(ahmed).size());
        assertTrue(facture.isPayee());

        // Réactivation
        fournisseur.reactiverAbonne(ahmed);
        assertTrue(ahmed.isActif());
        Facture apresReact = fournisseur.enregistrerConsommation(ahmedEau, YearMonth.of(2027, 2), 30);
        assertNotNull(apresReact);
    }

    @Test
    @DisplayName("Abonnement inactif : consommation refusée et doublon de service toujours interdit")
    void abonnementInactifRegles() {
        fournisseur.desactiverAbonnement(ahmedEau);
        assertFalse(ahmedEau.isActif());

        assertThrows(ConsommationInvalideException.class,
                () -> fournisseur.enregistrerConsommation(ahmedEau, YearMonth.of(2027, 6), 12));

        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> fournisseur.creerAbonnement(ahmed, TypeService.EAU));
        assertEquals("Un abonnement de ce type existe déjà pour cet abonné.", e.getMessage());

        fournisseur.reactiverAbonnement(ahmedEau);
        assertTrue(ahmedEau.isActif());
    }

    @Test
    @DisplayName("Suppression physique limitée au cas sans historique (abonné et abonnement)")
    void suppressionReglesCorrectes() throws Exception {
        AbonneParticulier nouveau = fournisseur.ajouterAbonne("Sans", "Historique", "10 Rue Neuve", "0551122334", "sans@hist.dz");
        Abonnement ab = fournisseur.creerAbonnement(nouveau, TypeService.EAU);

        // Suppression abonné avec abonnement mais sans facture : refusée (possède un abonnement)
        assertThrows(IllegalStateException.class, () -> fournisseur.supprimerAbonne(nouveau));

        // Suppression abonnement sans consommation : autorisée
        fournisseur.supprimerAbonnement(ab);
        assertEquals(0, fournisseur.getAbonnementsDe(nouveau).size());
        assertNull(fournisseur.trouverAbonnementParNumero(ab.getNumero()));

        // Suppression abonné maintenant sans rien : autorisée
        fournisseur.supprimerAbonne(nouveau);
        assertNull(fournisseur.trouverAbonneParId(nouveau.getId()));

        // Avec historique : refusée même après désactivation
        fournisseur.enregistrerConsommation(ahmedEau, YearMonth.of(2027, 7), 15);
        fournisseur.desactiverAbonnement(ahmedEau);
        assertThrows(IllegalStateException.class, () -> fournisseur.supprimerAbonnement(ahmedEau));
        fournisseur.desactiverAbonne(ahmed);
        assertThrows(IllegalStateException.class, () -> fournisseur.supprimerAbonne(ahmed));
    }

    @Test
    @DisplayName("Modification d'une consommation impayée : tarif d'origine et numéro conservés")
    void modificationImpayeeTarifOrigine() throws Exception {
        Facture facture = fournisseur.enregistrerConsommation(ahmedEau, YearMonth.of(2027, 8), 20);
        String numeroOriginal = facture.getNumero();

        // Le tarif général change, mais l'édition doit utiliser le tarif APPLIQUÉ de la facture (50)
        fournisseur.getGestionTarifs().setTarifEauParticulier(75.0);
        Facture modifiee = fournisseur.modifierConsommation(facture.getConsommation(), 30);

        assertSame(facture, modifiee);
        assertEquals(30.0, facture.getConsommation().getQuantite(), 0.0001);
        assertEquals(50.0, facture.getTarifApplique(), 0.0001, "Tarif appliqué d'origine conservé");
        assertEquals(1500.0, facture.getMontantTotal(), 0.0001, "30 × 50 = 1500");
        assertEquals(numeroOriginal, facture.getNumero(), "Numéro de facture conservé");

        // Valeur invalide : aucune corruption partielle
        assertThrows(ConsommationInvalideException.class,
                () -> fournisseur.modifierConsommation(facture.getConsommation(), -3));
        assertEquals(30.0, facture.getConsommation().getQuantite(), 0.0001);
        assertEquals(1500.0, facture.getMontantTotal(), 0.0001);
    }

    @Test
    @DisplayName("Numérotation des factures par année (séquence réinitialisée chaque année, sans doublon)")
    void numerotationFacturesParAnnee() throws Exception {
        Facture f1 = fournisseur.enregistrerConsommation(ahmedEau, YearMonth.of(2027, 1), 10, LocalDate.of(2027, 1, 10));
        Facture f2 = fournisseur.enregistrerConsommation(ahmedElec, YearMonth.of(2027, 1), 10, LocalDate.of(2027, 1, 11));
        Facture f3 = fournisseur.enregistrerConsommation(sarlEau, YearMonth.of(2027, 1), 10, LocalDate.of(2027, 1, 12));
        Facture f4 = fournisseur.enregistrerConsommation(sarlElec, YearMonth.of(2028, 1), 10, LocalDate.of(2028, 1, 5));

        assertTrue(f1.getNumero().matches("FAC-2027-\\d{3,}"));
        assertEquals(f1.getNumero().substring(0, f1.getNumero().length() - 3) + "002", f2.getNumero());
        assertEquals(f1.getNumero().substring(0, f1.getNumero().length() - 3) + "003", f3.getNumero());
        assertTrue(f4.getNumero().startsWith("FAC-2028-") && f4.getNumero().endsWith("-001"));
        assertTrue(fournisseur.integriteIdentifiantsValide());
    }

    @Test
    @DisplayName("Validation abonné : email, téléphone, champs requis, registre de commerce")
    void validationChampsAbonne() {
        // Email invalide
        assertThrows(IllegalArgumentException.class,
                () -> fournisseur.ajouterAbonne(new AbonneParticulier("B", "C", "Adr", "0551234567", "email-invalide")));
        // Téléphone invalide (lettres)
        assertThrows(IllegalArgumentException.class,
                () -> fournisseur.ajouterAbonne(new AbonneParticulier("B", "C", "Adr", "abcde12345", "b@mail.com")));
        // Nom vide
        assertThrows(IllegalArgumentException.class,
                () -> fournisseur.ajouterAbonne(new AbonneParticulier("  ", "C", "Adr", "0551234567", "b@mail.com")));
        // Prénom vide sur particulier
        AbonneParticulier sansPrenom = new AbonneParticulier();
        sansPrenom.setNom("Test");
        sansPrenom.setAdresse("Adresse");
        sansPrenom.setTelephone("0551234567");
        sansPrenom.setEmail("ok@mail.com");
        assertThrows(IllegalArgumentException.class, () -> fournisseur.ajouterAbonne(sansPrenom));

        // Entreprise sans registre de commerce
        AbonneEntreprise sansRc = new AbonneEntreprise();
        sansRc.setRaisonSociale("SARL SansRC");
        sansRc.setAdresse("Zone A");
        sansRc.setTelephone("0551234567");
        sansRc.setEmail("rc@mail.com");
        assertThrows(IllegalArgumentException.class, () -> fournisseur.ajouterAbonne(sansRc));

        assertEquals(2, fournisseur.getAbonnes().size(), "Aucun abonné invalide n'a été ajouté");

        // Le téléphone avec espaces ou tirets est accepté
        fournisseur.ajouterAbonne(new AbonneParticulier("Valide", "Tel", "Adr", "0550 12 34 56", "v@mail.dz"));
        assertEquals(3, fournisseur.getAbonnes().size());
    }

    @Test
    @DisplayName("Modification d'un abonné via service et héritage dynamique de l'adresse par l'abonnement")
    void modificationAbonneEtAdresseHeritee() {
        fournisseur.modifierAbonne(ahmed.getId(), "Ahmed", "Ali",
                null, "99 Boulevard Nouveau", "0559876543", "nouveau@email.com");

        assertEquals("99 Boulevard Nouveau", ahmed.getAdresse());
        assertEquals("99 Boulevard Nouveau", ahmedEau.getAdresse(), "Adresse d'abonnement héritée de l'abonné");
        assertEquals("0559876543", ahmed.getTelephone());
        assertEquals("nouveau@email.com", ahmed.getEmail());

        // Modification entreprise via ID (registre commerce et raison sociale)
        fournisseur.modifierAbonne(sarl.getId(), null, "SARL Exemple Renouvelée",
                "RC-2027-999", "21 Rue Exemple", "0551223344", "contact@exemple.com");
        assertEquals("SARL Exemple Renouvelée", sarl.getRaisonSociale());
        assertEquals("RC-2027-999", sarl.getRegistreCommerce());
        assertEquals("SARL Exemple Renouvelée", sarl.getNom(), "Nom hérité synchronisé avec raison sociale");

        // Échec de validation : aucune modification partielle de l'objet
        assertThrows(IllegalArgumentException.class, () ->
                fournisseur.modifierAbonne(ahmed.getId(), "NouveauNom", "Ali",
                        null, "Rue Nouvelle", "0550000000", "email-invalide"));
        assertEquals("Ahmed", ahmed.getNom(), "Atomicité : le nom n'a pas été modifié lors de l'échec");
    }

    @Test
    @DisplayName("Tarifs invalides refusés et mise à jour atomique des 4 tarifs")
    void tarifsValidationAtomique() {
        GestionTarifs t = fournisseur.getGestionTarifs();
        assertThrows(IllegalArgumentException.class, () -> t.setTarifEauParticulier(0));
        assertThrows(IllegalArgumentException.class, () -> t.setTarifEauEntreprise(-5));
        assertThrows(IllegalArgumentException.class, () -> t.setTarifElectriciteParticulier(Double.NaN));

        assertThrows(IllegalArgumentException.class, () -> fournisseur.modifierTarifs(100, 200, 30, -1));
        assertEquals(50.0, t.getTarifEauParticulier(), 0.0001, "Mise à jour atomique : rien n'a changé");
        assertEquals(80.0, t.getTarifEauEntreprise(), 0.0001);
        assertEquals(10.0, t.getTarifElectriciteParticulier(), 0.0001);
        assertEquals(15.0, t.getTarifElectriciteEntreprise(), 0.0001);

        fournisseur.modifierTarifs(55.5, 85, 12, 18);
        assertEquals(55.5, t.getTarif(TypeService.EAU, CategorieAbonne.PARTICULIER), 0.0001);
        assertEquals(85.0, t.getTarif(TypeService.EAU, CategorieAbonne.ENTREPRISE), 0.0001);
        assertEquals(12.0, t.getTarif(TypeService.ELECTRICITE, CategorieAbonne.PARTICULIER), 0.0001);
        assertEquals(18.0, t.getTarif(TypeService.ELECTRICITE, CategorieAbonne.ENTREPRISE), 0.0001);
    }

    @Test
    @DisplayName("Réinitialisation de session : collections vidées et aucun identifiant réutilisé")
    void reinitialisationSansDoublonId() throws Exception {
        int idAhmed = ahmed.getId();
        String numFacture = fournisseur.enregistrerConsommation(ahmedEau, YearMonth.of(2027, 1), 10).getNumero();
        fournisseur.reinitialiserDonnees();

        assertTrue(fournisseur.estVide());
        assertEquals(50.0, fournisseur.getGestionTarifs().getTarifEauParticulier(), 0.0001);

        AbonneParticulier apres = fournisseur.ajouterAbonne("Nouvel", "Abonne", "2 Rue B", "0557776655", "apres@d.dz");
        assertNotEquals(idAhmed, apres.getId(), "Les compteurs continuent à croître, jamais de réutilisation");
        Abonnement sub = fournisseur.creerAbonnement(apres, TypeService.EAU);
        Facture nf = fournisseur.enregistrerConsommation(sub, YearMonth.of(2027, 1), 10);
        assertNotEquals(numFacture, nf.getNumero());
        assertTrue(fournisseur.integriteIdentifiantsValide());
    }
}
