import enums.CategorieAbonne;
import enums.ModePaiement;
import enums.TypeService;
import model.AbonneEntreprise;
import model.AbonneParticulier;
import model.Abonnement;
import model.Facture;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import service.FiltreStatistiques;
import service.Fournisseur;
import service.Statistiques;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests des statistiques dynamiques, de leur cohérence et des filtres (année, mois, service, catégorie).
 */
class StatistiquesTest {

    @Test
    @DisplayName("Ensemble vide : aucune erreur, tous les compteurs et montants valent zéro")
    void statistiquesEnsembleVide() {
        Fournisseur f = new Fournisseur();
        Statistiques s = f.getStatistiques();

        assertEquals(0, s.getTotalAbonnes());
        assertEquals(0, s.getTotalParticuliers());
        assertEquals(0, s.getTotalEntreprises());
        assertEquals(0, s.getTotalAbonnesActifs());
        assertEquals(0, s.getTotalAbonnesInactifs());

        assertEquals(0, s.getTotalAbonnements());
        assertEquals(0, s.getTotalAbonnementsEau());
        assertEquals(0, s.getTotalAbonnementsElectricite());
        assertEquals(0, s.getTotalAbonnementsActifs());
        assertEquals(0, s.getTotalAbonnementsInactifs());

        assertEquals(0, s.getTotalFactures());
        assertEquals(0, s.getTotalFacturesPayees());
        assertEquals(0, s.getTotalFacturesNonPayees());
        assertEquals(0.0, s.getMontantTotalFacture(), 0.0001);

        assertEquals(0.0, s.getRevenuTotalEncaisse(), 0.0001);
        assertEquals(0, s.getNombrePaiements());
        for (Double montant : s.getRevenuParModePaiement().values()) {
            assertEquals(0.0, montant, 0.0001);
        }

        assertEquals(0.0, s.getConsommationTotaleEau(), 0.0001);
        assertEquals(0.0, s.getConsommationTotaleElectricite(), 0.0001);
        assertTrue(s.getConsommationMensuelleEau().isEmpty());
        assertTrue(s.getConsommationMensuelleElectricite().isEmpty());
        assertEquals(12, s.getRevenuMensuel(YearMonth.now().getYear()).size());
        assertFalse(s.getAnneesDisponibles().isEmpty());
    }

    @Test
    @DisplayName("Cohérence globale des statistiques sur le jeu de démonstration")
    void statistiquesCoherentesSurDemo() {
        Fournisseur f = new Fournisseur();
        f.chargerDonneesDemonstration();
        Statistiques s = f.getStatistiques();

        assertEquals(f.getAbonnes().size(), s.getTotalAbonnes());
        assertEquals(s.getTotalParticuliers() + s.getTotalEntreprises(), s.getTotalAbonnes());
        assertEquals(s.getTotalAbonnesActifs() + s.getTotalAbonnesInactifs(), s.getTotalAbonnes());
        assertTrue(s.getTotalAbonnesInactifs() >= 1, "Au moins un abonné inactif dans la démo");

        assertEquals(s.getTotalAbonnementsEau() + s.getTotalAbonnementsElectricite(), s.getTotalAbonnements());
        assertEquals(s.getTotalAbonnementsActifs() + s.getTotalAbonnementsInactifs(), s.getTotalAbonnements());

        assertEquals(f.getFactures().size(), s.getTotalFactures());
        assertEquals(s.getTotalFacturesPayees() + s.getTotalFacturesNonPayees(), s.getTotalFactures());

        double sommeFactures = f.getFactures().stream().mapToDouble(Facture::getMontantTotal).sum();
        assertEquals(sommeFactures, s.getMontantTotalFacture(), 0.01);

        double sommePaiements = f.getPaiements().stream().mapToDouble(p -> p.getMontant()).sum();
        assertEquals(sommePaiements, s.getRevenuTotalEncaisse(), 0.01);
        assertEquals(f.getPaiements().size(), s.getNombrePaiements());

        double sommeModes = s.getRevenuParModePaiement().values().stream().mapToDouble(Double::doubleValue).sum();
        assertEquals(s.getRevenuTotalEncaisse(), sommeModes, 0.01);

        // Scénario 6 vérifié sur les factures de démonstration d'Ahmed Eau :
        // M-3 à 50 DA (1250) et M-1 à 60 DA (1800), coexistantes et historiques
        boolean facture1250Presente = f.getFactures().stream().anyMatch(fa -> fa.getMontantTotal() == 1250.0 && fa.getTarifApplique() == 50.0);
        boolean facture1800Presente = f.getFactures().stream().anyMatch(fa -> fa.getMontantTotal() == 1800.0 && fa.getTarifApplique() == 60.0);
        assertTrue(facture1250Presente && facture1800Presente);
        assertEquals(50.0, f.getGestionTarifs().getTarifEauParticulier(), 0.0001);

        assertTrue(f.integriteIdentifiantsValide());

        // Double chargement refusé pour éviter les doublons
        assertThrows(IllegalStateException.class, f::chargerDonneesDemonstration);
    }

    @Test
    @DisplayName("Filtres précis par année, mois, service et catégorie d'abonné")
    void filtresCombines() throws Exception {
        Fournisseur f = new Fournisseur();

        AbonneParticulier p = new AbonneParticulier("Part", "Un", "Rue 1", "0551112233", "p@p.dz");
        AbonneEntreprise e = new AbonneEntreprise("Ent", "RC-1", "Rue 2", "0554445566", "e@e.dz");
        f.ajouterAbonne(p);
        f.ajouterAbonne(e);

        Abonnement pEau = f.creerAbonnement(p, TypeService.EAU);
        Abonnement pElec = f.creerAbonnement(p, TypeService.ELECTRICITE);
        Abonnement eEau = f.creerAbonnement(e, TypeService.EAU);
        Abonnement eElec = f.creerAbonnement(e, TypeService.ELECTRICITE);

        // Données contrôlées :
        // (1) Mars 2026, P Eau : 10 m³ × 50 = 500 DA -> PAYÉE en mars 2026 (ESPECES)
        Facture f1 = f.enregistrerConsommation(pEau, YearMonth.of(2026, 3), 10, LocalDate.of(2026, 3, 5));
        f.enregistrerPaiement(f1, ModePaiement.ESPECES, LocalDate.of(2026, 3, 10));

        // (2) Mars 2026, E Eau : 20 m³ × 80 = 1600 DA -> NON PAYÉE
        f.enregistrerConsommation(eEau, YearMonth.of(2026, 3), 20, LocalDate.of(2026, 3, 6));

        // (3) Avril 2026, P Elec : 100 kWh × 10 = 1000 DA -> PAYÉE en mai 2026 (CARTE)
        Facture f3 = f.enregistrerConsommation(pElec, YearMonth.of(2026, 4), 100, LocalDate.of(2026, 4, 5));
        f.enregistrerPaiement(f3, ModePaiement.CARTE_BANCAIRE, LocalDate.of(2026, 5, 2));

        // (4) Mars 2027, E Elec : 200 kWh × 15 = 3000 DA -> PAYÉE en mars 2027 (VIREMENT)
        Facture f4 = f.enregistrerConsommation(eElec, YearMonth.of(2027, 3), 200, LocalDate.of(2027, 3, 3));
        f.enregistrerPaiement(f4, ModePaiement.VIREMENT_BANCAIRE, LocalDate.of(2027, 3, 12));

        Statistiques s = f.getStatistiques();

        // Sans filtre
        assertEquals(4, s.getTotalFactures());
        assertEquals(3, s.getTotalFacturesPayees());
        assertEquals(1, s.getTotalFacturesNonPayees());
        assertEquals(500 + 1600 + 1000 + 3000, s.getMontantTotalFacture(), 0.0001);
        assertEquals(500 + 1000 + 3000, s.getRevenuTotalEncaisse(), 0.0001);

        // Filtre année = 2026 : 3 factures, 2 payées
        FiltreStatistiques an2026 = new FiltreStatistiques(2026, null, null, null);
        assertEquals(3, s.getTotalFactures(an2026));
        assertEquals(2, s.getTotalFacturesPayees(an2026));
        assertEquals(500 + 1600 + 1000, s.getMontantTotalFacture(an2026), 0.0001);
        // Revenu encaissé en 2026 (date de paiement) = 500 + 1000 = 1500 (le 3000 est encaissé en 2027)
        assertEquals(1500.0, s.getRevenuTotalEncaisse(an2026), 0.0001);

        // Filtre mois = Mars (3), toutes années : 3 factures (f1, f2, f4)
        FiltreStatistiques mars = new FiltreStatistiques(null, 3, null, null);
        assertEquals(3, s.getTotalFactures(mars));

        // Filtre Mars 2026 + Eau : f1 (payée, 500) et f2 (non payée, 1600)
        FiltreStatistiques mars2026Eau = new FiltreStatistiques(2026, 3, TypeService.EAU, null);
        assertEquals(2, s.getTotalFactures(mars2026Eau));
        assertEquals(1, s.getTotalFacturesPayees(mars2026Eau));
        assertEquals(2100.0, s.getMontantTotalFacture(mars2026Eau), 0.0001);
        assertEquals(30.0, s.getConsommationTotaleEau(mars2026Eau), 0.0001);
        assertEquals(0.0, s.getConsommationTotaleElectricite(mars2026Eau), 0.0001);

        // Filtre catégorie PARTICULIER seul : 1 abonné, 0 inactif
        FiltreStatistiques catP = new FiltreStatistiques(null, null, null, CategorieAbonne.PARTICULIER);
        assertEquals(1, s.getTotalAbonnes(catP));
        assertEquals(1, s.getTotalParticuliers(catP));
        assertEquals(0, s.getTotalEntreprises(catP));
        assertEquals(2, s.getTotalFactures(catP));
        assertEquals(1500.0, s.getRevenuTotalEncaisse(catP), 0.0001);

        // Filtre service ÉLECTRICITÉ + catégorie ENTREPRISE : uniquement f4
        FiltreStatistiques elecEnt = new FiltreStatistiques(null, null, TypeService.ELECTRICITE, CategorieAbonne.ENTREPRISE);
        assertEquals(1, s.getTotalFactures(elecEnt));
        assertEquals(3000.0, s.getMontantTotalFacture(elecEnt), 0.0001);
        assertEquals(200.0, s.getConsommationTotaleElectricite(elecEnt), 0.0001);
        assertEquals(1, s.getNombrePaiements(elecEnt));

        // Revenu par mode sur tout
        Map<ModePaiement, Double> parMode = s.getRevenuParModePaiement();
        assertEquals(500.0, parMode.get(ModePaiement.ESPECES), 0.0001);
        assertEquals(1000.0, parMode.get(ModePaiement.CARTE_BANCAIRE), 0.0001);
        assertEquals(3000.0, parMode.get(ModePaiement.VIREMENT_BANCAIRE), 0.0001);

        // Revenu mensuel par année (2026) : mars (3) = 500, mai (5) = 1000
        Map<Integer, Double> rev2026 = s.getRevenuMensuel(2026);
        assertEquals(500.0, rev2026.get(3), 0.0001);
        assertEquals(1000.0, rev2026.get(5), 0.0001);
        assertEquals(0.0, rev2026.get(4), 0.0001);

        // Consommation mensuelle par année pour l'eau en 2026 : mars = 30, autres = 0
        Map<Integer, Double> eauMens = s.getConsommationMensuelleParAnnee(TypeService.EAU, 2026);
        assertEquals(30.0, eauMens.get(3), 0.0001);
        assertEquals(0.0, eauMens.get(4), 0.0001);

        // Abonnements filtrés
        FiltreStatistiques filtreEau = new FiltreStatistiques(null, null, TypeService.EAU, null);
        assertEquals(2, s.getTotalAbonnements(filtreEau));
        assertEquals(2, s.getTotalAbonnementsEau(filtreEau));
        assertEquals(0, s.getTotalAbonnementsElectricite(filtreEau));
    }
}
