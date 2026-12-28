package service;

import enums.CategorieAbonne;
import enums.TypeService;

import java.time.LocalDate;
import java.time.YearMonth;

/**
 * Objet de filtrage utilisé par la classe Statistiques.
 * Une valeur null signifie "pas de filtre" sur le critère correspondant.
 *
 * Sémantique des critères :
 * - annee et mois : s'appliquent à la période de consommation/facturation pour les consommations et factures,
 *   et à la date de paiement pour le chiffre d'affaires encaissé ;
 * - typeService : filtre les abonnements, consommations, factures et paiements du service choisi ;
 * - categorieAbonne : filtre également les abonnés par catégorie (particulier / entreprise).
 */
public class FiltreStatistiques {

    private Integer annee;
    private Integer mois;
    private TypeService typeService;
    private CategorieAbonne categorieAbonne;

    public FiltreStatistiques() {
        this(null, null, null, null);
    }

    public FiltreStatistiques(Integer annee, Integer mois, TypeService typeService, CategorieAbonne categorieAbonne) {
        if (mois != null && (mois < 1 || mois > 12)) {
            throw new IllegalArgumentException("Le mois doit être compris entre 1 et 12.");
        }
        this.annee = annee;
        this.mois = mois;
        this.typeService = typeService;
        this.categorieAbonne = categorieAbonne;
    }

    public static FiltreStatistiques sansFiltre() {
        return new FiltreStatistiques();
    }

    public boolean correspondPeriode(YearMonth periode) {
        if (periode == null) {
            return false;
        }
        if (annee != null && periode.getYear() != annee) {
            return false;
        }
        return mois == null || periode.getMonthValue() == mois;
    }

    public boolean correspondDate(LocalDate date) {
        return date != null && correspondPeriode(YearMonth.from(date));
    }

    public Integer getAnnee() {
        return annee;
    }

    public void setAnnee(Integer annee) {
        this.annee = annee;
    }

    public Integer getMois() {
        return mois;
    }

    public void setMois(Integer mois) {
        if (mois != null && (mois < 1 || mois > 12)) {
            throw new IllegalArgumentException("Le mois doit être compris entre 1 et 12.");
        }
        this.mois = mois;
    }

    public TypeService getTypeService() {
        return typeService;
    }

    public void setTypeService(TypeService typeService) {
        this.typeService = typeService;
    }

    public CategorieAbonne getCategorieAbonne() {
        return categorieAbonne;
    }

    public void setCategorieAbonne(CategorieAbonne categorieAbonne) {
        this.categorieAbonne = categorieAbonne;
    }
}
