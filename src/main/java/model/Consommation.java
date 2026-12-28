package model;

import enums.TypeService;
import exceptions.ConsommationInvalideException;
import util.ValidationUtil;

import java.time.YearMonth;

/**
 * Représente une consommation mensuelle saisie manuellement pour un abonnement.
 * La quantité et la période sont validées (levée de ConsommationInvalideException).
 */
public class Consommation {

    private static int compteurId = 0;

    private int id;
    private YearMonth periode;
    private double quantite;
    private Abonnement abonnement;

    public Consommation() {
        this.id = genererIdSuivant();
        this.periode = YearMonth.now();
        this.quantite = 0.0;
        this.abonnement = null;
    }

    public Consommation(YearMonth periode, double quantite) throws ConsommationInvalideException {
        this(periode, quantite, null);
    }

    public Consommation(YearMonth periode, double quantite, Abonnement abonnement)
            throws ConsommationInvalideException {
        this.id = genererIdSuivant();
        this.abonnement = abonnement;
        setPeriode(periode);
        setQuantite(quantite);
    }

    private static synchronized int genererIdSuivant() {
        compteurId++;
        return compteurId;
    }

    public int getId() {
        return id;
    }

    public YearMonth getPeriode() {
        return periode;
    }

    public void setPeriode(YearMonth periode) {
        if (periode == null || periode.getYear() < 1900 || periode.getYear() > 2999) {
            throw new IllegalArgumentException("La période de facturation est invalide.");
        }
        this.periode = periode;
    }

    public double getQuantite() {
        return quantite;
    }

    /**
     * Modifie la quantité après validation stricte (> 0).
     *
     * @throws ConsommationInvalideException si la quantité est nulle, négative ou non finie
     */
    public void setQuantite(double quantite) throws ConsommationInvalideException {
        ValidationUtil.analyserQuantiteConsommation(quantite);
        this.quantite = quantite;
    }

    public Abonnement getAbonnement() {
        return abonnement;
    }

    public void setAbonnement(Abonnement abonnement) {
        this.abonnement = abonnement;
    }

    public TypeService getTypeService() {
        return abonnement != null ? abonnement.getTypeService() : null;
    }

    public String getUnite() {
        return getTypeService() != null ? getTypeService().getUnite() : "";
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Consommation autre)) {
            return false;
        }
        return this.id == autre.id;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }

    @Override
    public String toString() {
        return "Consommation{id=" + id + ", periode=" + periode + ", quantite=" + quantite + " " + getUnite() + "}";
    }
}
