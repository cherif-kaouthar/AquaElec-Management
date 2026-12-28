package service;

import enums.CategorieAbonne;
import enums.ModePaiement;
import enums.StatutFacture;
import enums.TypeService;
import model.Abonne;
import model.Abonnement;
import model.Consommation;
import model.Facture;
import model.Paiement;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Calcule toutes les statistiques de l'application dynamiquement à partir des données du Fournisseur.
 * Aucune donnée n'est codée en dur : chaque indicateur lit les collections actuelles via la couche service.
 * Gère proprement les ensembles vides (retourne 0 ou des collections vides, jamais d'erreur).
 */
public class Statistiques {

    private final Fournisseur fournisseur;

    public Statistiques(Fournisseur fournisseur) {
        if (fournisseur == null) {
            throw new IllegalArgumentException("Le fournisseur de données est obligatoire.");
        }
        this.fournisseur = fournisseur;
    }

    // =========================================================================
    // STATISTIQUES ABONNÉS
    // =========================================================================

    public int getTotalAbonnes() {
        return getTotalAbonnes(FiltreStatistiques.sansFiltre());
    }

    public int getTotalAbonnes(FiltreStatistiques f) {
        return filtrerAbonnes(f).size();
    }

    public int getTotalParticuliers() {
        return getTotalParticuliers(FiltreStatistiques.sansFiltre());
    }

    public int getTotalParticuliers(FiltreStatistiques f) {
        int nb = 0;
        for (Abonne a : filtrerAbonnes(f)) {
            if (a.getCategorieAbonne() == CategorieAbonne.PARTICULIER) {
                nb++;
            }
        }
        return nb;
    }

    public int getTotalEntreprises() {
        return getTotalEntreprises(FiltreStatistiques.sansFiltre());
    }

    public int getTotalEntreprises(FiltreStatistiques f) {
        int nb = 0;
        for (Abonne a : filtrerAbonnes(f)) {
            if (a.getCategorieAbonne() == CategorieAbonne.ENTREPRISE) {
                nb++;
            }
        }
        return nb;
    }

    public int getTotalAbonnesActifs() {
        return getTotalAbonnesActifs(FiltreStatistiques.sansFiltre());
    }

    public int getTotalAbonnesActifs(FiltreStatistiques f) {
        int nb = 0;
        for (Abonne a : filtrerAbonnes(f)) {
            if (a.isActif()) {
                nb++;
            }
        }
        return nb;
    }

    public int getTotalAbonnesInactifs() {
        return getTotalAbonnesInactifs(FiltreStatistiques.sansFiltre());
    }

    public int getTotalAbonnesInactifs(FiltreStatistiques f) {
        return getTotalAbonnes(f) - getTotalAbonnesActifs(f);
    }

    // =========================================================================
    // STATISTIQUES ABONNEMENTS
    // =========================================================================

    public int getTotalAbonnements() {
        return getTotalAbonnements(FiltreStatistiques.sansFiltre());
    }

    public int getTotalAbonnements(FiltreStatistiques f) {
        return filtrerAbonnements(f).size();
    }

    public int getTotalAbonnementsEau() {
        return getTotalAbonnementsEau(FiltreStatistiques.sansFiltre());
    }

    public int getTotalAbonnementsEau(FiltreStatistiques f) {
        return compterAbonnementsParService(filtrerAbonnements(f), TypeService.EAU);
    }

    public int getTotalAbonnementsElectricite() {
        return getTotalAbonnementsElectricite(FiltreStatistiques.sansFiltre());
    }

    public int getTotalAbonnementsElectricite(FiltreStatistiques f) {
        return compterAbonnementsParService(filtrerAbonnements(f), TypeService.ELECTRICITE);
    }

    public int getTotalAbonnementsActifs() {
        return getTotalAbonnementsActifs(FiltreStatistiques.sansFiltre());
    }

    public int getTotalAbonnementsActifs(FiltreStatistiques f) {
        int nb = 0;
        for (Abonnement a : filtrerAbonnements(f)) {
            if (a.isActif()) {
                nb++;
            }
        }
        return nb;
    }

    public int getTotalAbonnementsInactifs() {
        return getTotalAbonnementsInactifs(FiltreStatistiques.sansFiltre());
    }

    public int getTotalAbonnementsInactifs(FiltreStatistiques f) {
        return getTotalAbonnements(f) - getTotalAbonnementsActifs(f);
    }

    // =========================================================================
    // STATISTIQUES FACTURES
    // =========================================================================

    public int getTotalFactures() {
        return getTotalFactures(FiltreStatistiques.sansFiltre());
    }

    public int getTotalFactures(FiltreStatistiques f) {
        return filtrerFactures(f).size();
    }

    public int getTotalFacturesPayees() {
        return getTotalFacturesPayees(FiltreStatistiques.sansFiltre());
    }

    public int getTotalFacturesPayees(FiltreStatistiques f) {
        int nb = 0;
        for (Facture fac : filtrerFactures(f)) {
            if (fac.getStatut() == StatutFacture.PAYEE) {
                nb++;
            }
        }
        return nb;
    }

    public int getTotalFacturesNonPayees() {
        return getTotalFacturesNonPayees(FiltreStatistiques.sansFiltre());
    }

    public int getTotalFacturesNonPayees(FiltreStatistiques f) {
        return getTotalFactures(f) - getTotalFacturesPayees(f);
    }

    public double getMontantTotalFacture() {
        return getMontantTotalFacture(FiltreStatistiques.sansFiltre());
    }

    public double getMontantTotalFacture(FiltreStatistiques f) {
        BigDecimal total = BigDecimal.ZERO;
        for (Facture fac : filtrerFactures(f)) {
            total = total.add(BigDecimal.valueOf(fac.getMontantTotal()));
        }
        return total.setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    // =========================================================================
    // STATISTIQUES PAIEMENTS
    // =========================================================================

    public double getRevenuTotalEncaisse() {
        return getRevenuTotalEncaisse(FiltreStatistiques.sansFiltre());
    }

    public double getRevenuTotalEncaisse(FiltreStatistiques f) {
        BigDecimal total = BigDecimal.ZERO;
        for (Paiement p : filtrerPaiements(f)) {
            total = total.add(BigDecimal.valueOf(p.getMontant()));
        }
        return total.setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    public int getNombrePaiements() {
        return getNombrePaiements(FiltreStatistiques.sansFiltre());
    }

    public int getNombrePaiements(FiltreStatistiques f) {
        return filtrerPaiements(f).size();
    }

    public Map<ModePaiement, Double> getRevenuParModePaiement() {
        return getRevenuParModePaiement(FiltreStatistiques.sansFiltre());
    }

    public Map<ModePaiement, Double> getRevenuParModePaiement(FiltreStatistiques f) {
        Map<ModePaiement, BigDecimal> accumulateurs = new EnumMap<>(ModePaiement.class);
        for (ModePaiement mode : ModePaiement.values()) {
            accumulateurs.put(mode, BigDecimal.ZERO);
        }
        for (Paiement p : filtrerPaiements(f)) {
            accumulateurs.put(p.getMode(), accumulateurs.get(p.getMode()).add(BigDecimal.valueOf(p.getMontant())));
        }
        Map<ModePaiement, Double> resultat = new LinkedHashMap<>();
        for (ModePaiement mode : ModePaiement.values()) {
            resultat.put(mode, accumulateurs.get(mode).setScale(2, RoundingMode.HALF_UP).doubleValue());
        }
        return resultat;
    }

    // =========================================================================
    // STATISTIQUES CONSOMMATIONS
    // =========================================================================

    public double getConsommationTotaleEau() {
        return getConsommationTotaleEau(FiltreStatistiques.sansFiltre());
    }

    public double getConsommationTotaleEau(FiltreStatistiques f) {
        return sommeConsommationParService(filtrerConsommations(f), TypeService.EAU);
    }

    public double getConsommationTotaleElectricite() {
        return getConsommationTotaleElectricite(FiltreStatistiques.sansFiltre());
    }

    public double getConsommationTotaleElectricite(FiltreStatistiques f) {
        return sommeConsommationParService(filtrerConsommations(f), TypeService.ELECTRICITE);
    }

    /**
     * Consommation mensuelle d'eau (m³) triée chronologiquement.
     */
    public Map<YearMonth, Double> getConsommationMensuelleEau() {
        return getConsommationMensuelleEau(FiltreStatistiques.sansFiltre());
    }

    public Map<YearMonth, Double> getConsommationMensuelleEau(FiltreStatistiques f) {
        return construireConsommationMensuelle(filtrerConsommations(f), TypeService.EAU);
    }

    public Map<YearMonth, Double> getConsommationMensuelleElectricite() {
        return getConsommationMensuelleElectricite(FiltreStatistiques.sansFiltre());
    }

    public Map<YearMonth, Double> getConsommationMensuelleElectricite(FiltreStatistiques f) {
        return construireConsommationMensuelle(filtrerConsommations(f), TypeService.ELECTRICITE);
    }

    /**
     * Retourne les 12 mois (clés 1 à 12) de l'année demandée pour un service (complétés par 0.0 si vides).
     */
    public Map<Integer, Double> getConsommationMensuelleParAnnee(TypeService typeService, int annee) {
        Map<Integer, Double> resultat = initialiserDouzeMois();
        for (Consommation c : fournisseur.getConsommations()) {
            if (c.getTypeService() == typeService && c.getPeriode() != null
                    && c.getPeriode().getYear() == annee) {
                int m = c.getPeriode().getMonthValue();
                resultat.put(m, arrondirQuantite(resultat.get(m) + c.getQuantite()));
            }
        }
        return resultat;
    }

    /**
     * Chiffre d'affaires encaissé mensuellement pour une année donnée (12 mois, 0.0 par défaut).
     * Regroupement par date de paiement.
     */
    public Map<Integer, Double> getRevenuMensuel(int annee) {
        Map<Integer, BigDecimal> totaux = new TreeMap<>();
        for (int m = 1; m <= 12; m++) {
            totaux.put(m, BigDecimal.ZERO);
        }
        for (Paiement p : fournisseur.getPaiements()) {
            if (p.getDatePaiement() != null && p.getDatePaiement().getYear() == annee) {
                int m = p.getDatePaiement().getMonthValue();
                totaux.put(m, totaux.get(m).add(BigDecimal.valueOf(p.getMontant())));
            }
        }
        Map<Integer, Double> resultat = new LinkedHashMap<>();
        for (int m = 1; m <= 12; m++) {
            resultat.put(m, totaux.get(m).setScale(2, RoundingMode.HALF_UP).doubleValue());
        }
        return resultat;
    }

    /**
     * Chiffre d'affaires mensuel (périodes réelles présentes, respectant les filtres).
     */
    public Map<YearMonth, Double> getRevenuMensuel(FiltreStatistiques f) {
        Map<YearMonth, BigDecimal> totaux = new TreeMap<>();
        for (Paiement p : filtrerPaiements(f)) {
            if (p.getDatePaiement() != null) {
                YearMonth ym = YearMonth.from(p.getDatePaiement());
                totaux.merge(ym, BigDecimal.valueOf(p.getMontant()), BigDecimal::add);
            }
        }
        Map<YearMonth, Double> resultat = new TreeMap<>();
        for (Map.Entry<YearMonth, BigDecimal> e : totaux.entrySet()) {
            resultat.put(e.getKey(), e.getValue().setScale(2, RoundingMode.HALF_UP).doubleValue());
        }
        return resultat;
    }

    /**
     * Liste triée (année la plus récente en premier) des années présentes dans les données,
     * incluant toujours l'année courante.
     */
    public List<Integer> getAnneesDisponibles() {
        TreeSet<Integer> annees = new TreeSet<>(Collections.reverseOrder());
        annees.add(YearMonth.now().getYear());
        for (Facture f : fournisseur.getFactures()) {
            if (f.getPeriode() != null) {
                annees.add(f.getPeriode().getYear());
            }
            if (f.getDateEmission() != null) {
                annees.add(f.getDateEmission().getYear());
            }
        }
        for (Paiement p : fournisseur.getPaiements()) {
            if (p.getDatePaiement() != null) {
                annees.add(p.getDatePaiement().getYear());
            }
        }
        for (Consommation c : fournisseur.getConsommations()) {
            if (c.getPeriode() != null) {
                annees.add(c.getPeriode().getYear());
            }
        }
        return new ArrayList<>(annees);
    }

    // =========================================================================
    // MÉTHODES PRIVÉES DE FILTRAGE ET D'AGRÉGATION
    // =========================================================================

    private List<Abonne> filtrerAbonnes(FiltreStatistiques f) {
        List<Abonne> resultat = new ArrayList<>();
        for (Abonne a : fournisseur.getAbonnes()) {
            if (f.getCategorieAbonne() != null && a.getCategorieAbonne() != f.getCategorieAbonne()) {
                continue;
            }
            resultat.add(a);
        }
        return resultat;
    }

    private List<Abonnement> filtrerAbonnements(FiltreStatistiques f) {
        List<Abonnement> resultat = new ArrayList<>();
        for (Abonnement a : fournisseur.getAbonnements()) {
            if (f.getTypeService() != null && a.getTypeService() != f.getTypeService()) {
                continue;
            }
            if (f.getCategorieAbonne() != null
                    && a.getAbonne().getCategorieAbonne() != f.getCategorieAbonne()) {
                continue;
            }
            resultat.add(a);
        }
        return resultat;
    }

    private List<Facture> filtrerFactures(FiltreStatistiques f) {
        List<Facture> resultat = new ArrayList<>();
        for (Facture fac : fournisseur.getFactures()) {
            if (!f.correspondPeriode(fac.getPeriode())) {
                continue;
            }
            if (f.getTypeService() != null && fac.getTypeService() != f.getTypeService()) {
                continue;
            }
            if (f.getCategorieAbonne() != null
                    && fac.getAbonnement().getAbonne().getCategorieAbonne() != f.getCategorieAbonne()) {
                continue;
            }
            resultat.add(fac);
        }
        return resultat;
    }

    private List<Paiement> filtrerPaiements(FiltreStatistiques f) {
        List<Paiement> resultat = new ArrayList<>();
        for (Paiement p : fournisseur.getPaiements()) {
            if (!f.correspondDate(p.getDatePaiement())) {
                continue;
            }
            Facture fac = p.getFacture();
            if (f.getTypeService() != null && fac.getTypeService() != f.getTypeService()) {
                continue;
            }
            if (f.getCategorieAbonne() != null
                    && fac.getAbonnement().getAbonne().getCategorieAbonne() != f.getCategorieAbonne()) {
                continue;
            }
            resultat.add(p);
        }
        return resultat;
    }

    private List<Consommation> filtrerConsommations(FiltreStatistiques f) {
        List<Consommation> resultat = new ArrayList<>();
        for (Consommation c : fournisseur.getConsommations()) {
            if (!f.correspondPeriode(c.getPeriode())) {
                continue;
            }
            if (f.getTypeService() != null && c.getTypeService() != f.getTypeService()) {
                continue;
            }
            if (f.getCategorieAbonne() != null
                    && c.getAbonnement().getAbonne().getCategorieAbonne() != f.getCategorieAbonne()) {
                continue;
            }
            resultat.add(c);
        }
        return resultat;
    }

    private int compterAbonnementsParService(List<Abonnement> abonnements, TypeService service) {
        int nb = 0;
        for (Abonnement a : abonnements) {
            if (a.getTypeService() == service) {
                nb++;
            }
        }
        return nb;
    }

    private double sommeConsommationParService(List<Consommation> consommations, TypeService service) {
        BigDecimal total = BigDecimal.ZERO;
        for (Consommation c : consommations) {
            if (c.getTypeService() == service) {
                total = total.add(BigDecimal.valueOf(c.getQuantite()));
            }
        }
        return arrondirQuantite(total.doubleValue());
    }

    private Map<YearMonth, Double> construireConsommationMensuelle(List<Consommation> consommations,
                                                                 TypeService service) {
        Map<YearMonth, BigDecimal> accumulateurs = new TreeMap<>();
        for (Consommation c : consommations) {
            if (c.getTypeService() == service && c.getPeriode() != null) {
                accumulateurs.merge(c.getPeriode(), BigDecimal.valueOf(c.getQuantite()), BigDecimal::add);
            }
        }
        Map<YearMonth, Double> resultat = new TreeMap<>();
        for (Map.Entry<YearMonth, BigDecimal> e : accumulateurs.entrySet()) {
            resultat.put(e.getKey(), arrondirQuantite(e.getValue().doubleValue()));
        }
        return resultat;
    }

    private Map<Integer, Double> initialiserDouzeMois() {
        Map<Integer, Double> mois = new LinkedHashMap<>();
        for (int m = 1; m <= 12; m++) {
            mois.put(m, 0.0);
        }
        return mois;
    }

    private double arrondirQuantite(double valeur) {
        return BigDecimal.valueOf(valeur).setScale(3, RoundingMode.HALF_UP).doubleValue();
    }
}
