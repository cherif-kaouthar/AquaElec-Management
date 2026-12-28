package service;

import enums.CategorieAbonne;
import enums.TypeService;
import model.Abonne;
import util.FormatUtil;
import util.ValidationUtil;

/**
 * Gère les quatre tarifs unitaires de facturation (modifiables depuis l'interface).
 * Règle historique : chaque facture stocke son propre tarifApplique ; une modification
 * des tarifs dans cette classe n'affecte jamais les factures déjà émises.
 *
 * Valeurs initiales fictives du projet :
 * - Eau Particulier : 50 DA / m³
 * - Eau Entreprise : 80 DA / m³
 * - Électricité Particulier : 10 DA / kWh
 * - Électricité Entreprise : 15 DA / kWh
 */
public class GestionTarifs {

    public static final double TARIF_DEFAUT_EAU_PARTICULIER = 50.0;
    public static final double TARIF_DEFAUT_EAU_ENTREPRISE = 80.0;
    public static final double TARIF_DEFAUT_ELECTRICITE_PARTICULIER = 10.0;
    public static final double TARIF_DEFAUT_ELECTRICITE_ENTREPRISE = 15.0;

    private double tarifEauParticulier;
    private double tarifEauEntreprise;
    private double tarifElectriciteParticulier;
    private double tarifElectriciteEntreprise;

    public GestionTarifs() {
        this(TARIF_DEFAUT_EAU_PARTICULIER, TARIF_DEFAUT_EAU_ENTREPRISE,
                TARIF_DEFAUT_ELECTRICITE_PARTICULIER, TARIF_DEFAUT_ELECTRICITE_ENTREPRISE);
    }

    public GestionTarifs(double tarifEauParticulier, double tarifEauEntreprise,
                         double tarifElectriciteParticulier, double tarifElectriciteEntreprise) {
        // Validation complète avant affectation pour éviter une mise à jour partielle
        ValidationUtil.verifierTarif(tarifEauParticulier);
        ValidationUtil.verifierTarif(tarifEauEntreprise);
        ValidationUtil.verifierTarif(tarifElectriciteParticulier);
        ValidationUtil.verifierTarif(tarifElectriciteEntreprise);

        this.tarifEauParticulier = FormatUtil.arrondir(tarifEauParticulier);
        this.tarifEauEntreprise = FormatUtil.arrondir(tarifEauEntreprise);
        this.tarifElectriciteParticulier = FormatUtil.arrondir(tarifElectriciteParticulier);
        this.tarifElectriciteEntreprise = FormatUtil.arrondir(tarifElectriciteEntreprise);
    }

    /**
     * Retourne le tarif applicable selon le type de service et la catégorie de l'abonné.
     */
    public double getTarif(TypeService typeService, CategorieAbonne categorie) {
        if (typeService == null || categorie == null) {
            throw new IllegalArgumentException("Le type de service et la catégorie sont obligatoires.");
        }
        if (typeService == TypeService.EAU) {
            return categorie == CategorieAbonne.PARTICULIER ? tarifEauParticulier : tarifEauEntreprise;
        }
        return categorie == CategorieAbonne.PARTICULIER
                ? tarifElectriciteParticulier : tarifElectriciteEntreprise;
    }

    /**
     * Méthode surchargée utilisant le polymorphisme d'Abonne pour connaître sa catégorie.
     */
    public double getTarif(TypeService typeService, Abonne abonne) {
        if (abonne == null) {
            throw new IllegalArgumentException("L'abonné est obligatoire pour déterminer le tarif.");
        }
        return getTarif(typeService, abonne.getCategorieAbonne());
    }

    public void reinitialiserTarifsInitiaux() {
        this.tarifEauParticulier = TARIF_DEFAUT_EAU_PARTICULIER;
        this.tarifEauEntreprise = TARIF_DEFAUT_EAU_ENTREPRISE;
        this.tarifElectriciteParticulier = TARIF_DEFAUT_ELECTRICITE_PARTICULIER;
        this.tarifElectriciteEntreprise = TARIF_DEFAUT_ELECTRICITE_ENTREPRISE;
    }

    public double getTarifEauParticulier() {
        return tarifEauParticulier;
    }

    public void setTarifEauParticulier(double tarifEauParticulier) {
        ValidationUtil.verifierTarif(tarifEauParticulier);
        this.tarifEauParticulier = FormatUtil.arrondir(tarifEauParticulier);
    }

    public double getTarifEauEntreprise() {
        return tarifEauEntreprise;
    }

    public void setTarifEauEntreprise(double tarifEauEntreprise) {
        ValidationUtil.verifierTarif(tarifEauEntreprise);
        this.tarifEauEntreprise = FormatUtil.arrondir(tarifEauEntreprise);
    }

    public double getTarifElectriciteParticulier() {
        return tarifElectriciteParticulier;
    }

    public void setTarifElectriciteParticulier(double tarifElectriciteParticulier) {
        ValidationUtil.verifierTarif(tarifElectriciteParticulier);
        this.tarifElectriciteParticulier = FormatUtil.arrondir(tarifElectriciteParticulier);
    }

    public double getTarifElectriciteEntreprise() {
        return tarifElectriciteEntreprise;
    }

    public void setTarifElectriciteEntreprise(double tarifElectriciteEntreprise) {
        ValidationUtil.verifierTarif(tarifElectriciteEntreprise);
        this.tarifElectriciteEntreprise = FormatUtil.arrondir(tarifElectriciteEntreprise);
    }

    @Override
    public String toString() {
        return "GestionTarifs{Eau Particulier=" + tarifEauParticulier
                + ", Eau Entreprise=" + tarifEauEntreprise
                + ", Électricité Particulier=" + tarifElectriciteParticulier
                + ", Électricité Entreprise=" + tarifElectriciteEntreprise + "}";
    }
}
