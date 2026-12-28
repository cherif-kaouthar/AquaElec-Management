package model;

import enums.StatutFacture;
import enums.TypeService;
import interfaces.Facturable;
import util.FormatUtil;
import util.ValidationUtil;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Représente une facture générée automatiquement après l'enregistrement d'une consommation.
 * Réalise l'interface Facturable.
 * Stocke le tarif appliqué au moment de l'émission (règle historique immuable).
 */
public class Facture implements Facturable {

    public static final String PREFIXE_FACTURE = "FAC-";

    /** Compteur statique séquentiel par année d'émission : la numérotation recommence chaque année. */
    private static final Map<Integer, Integer> SEQUENCES_PAR_ANNEE = new HashMap<>();

    private String numero;
    private LocalDate dateEmission;
    private YearMonth periode;
    private double tarifApplique;
    private double montantTotal;
    private StatutFacture statut;
    private Abonnement abonnement;
    private Consommation consommation;
    private Paiement paiement;

    public Facture() {
        this.dateEmission = LocalDate.now();
        this.numero = genererNumeroPourAnnee(this.dateEmission.getYear());
        this.periode = YearMonth.from(this.dateEmission);
        this.tarifApplique = 0.0;
        this.montantTotal = 0.0;
        this.statut = StatutFacture.NON_PAYEE;
    }

    public Facture(Abonnement abonnement, Consommation consommation, double tarifApplique) {
        this(abonnement, consommation, tarifApplique, LocalDate.now());
    }

    public Facture(Abonnement abonnement, Consommation consommation, double tarifApplique, LocalDate dateEmission) {
        if (abonnement == null || consommation == null || dateEmission == null) {
            throw new IllegalArgumentException("L'abonnement, la consommation et la date d'émission sont obligatoires.");
        }
        ValidationUtil.verifierTarif(tarifApplique);
        this.dateEmission = dateEmission;
        this.numero = genererNumeroPourAnnee(dateEmission.getYear());
        this.periode = consommation.getPeriode();
        this.abonnement = abonnement;
        this.consommation = consommation;
        this.tarifApplique = tarifApplique;
        this.montantTotal = calculerMontant();
        this.statut = StatutFacture.NON_PAYEE;
        this.paiement = null;
    }

    /**
     * Génère un numéro unique de la forme FAC-2027-001 dont la séquence dépend de l'année.
     */
    public static synchronized String genererNumeroPourAnnee(int annee) {
        int suivant = SEQUENCES_PAR_ANNEE.getOrDefault(annee, 0) + 1;
        SEQUENCES_PAR_ANNEE.put(annee, suivant);
        return String.format(Locale.ROOT, "%s%d-%03d", PREFIXE_FACTURE, annee, suivant);
    }

    /**
     * Implémentation du contrat Facturable : montant = quantité consommée × tarif appliqué stocké.
     * Le calcul utilise BigDecimal avec arrondi à 2 décimales.
     */
    @Override
    public double calculerMontant() {
        double qte = consommation != null ? consommation.getQuantite() : 0.0;
        return FormatUtil.calculerMontant(qte, tarifApplique);
    }

    /**
     * Recalcule le montant après modification d'une consommation impayée, en conservant
     * impérativement le numéro de facture et le tarif d'origine (tarifApplique).
     */
    public void recalculerMontantDepuisConsommation() {
        if (isPayee()) {
            throw new IllegalStateException("Impossible de modifier une facture payée.");
        }
        this.montantTotal = calculerMontant();
    }

    /**
     * Marque la facture comme payée et associe le paiement correspondant (une seule fois).
     */
    public void marquerCommePayee(Paiement paiement) {
        if (paiement == null) {
            throw new IllegalArgumentException("Le paiement ne peut pas être nul.");
        }
        if (statut == StatutFacture.PAYEE || this.paiement != null) {
            throw new IllegalStateException("Cette facture est déjà payée.");
        }
        this.paiement = paiement;
        this.statut = StatutFacture.PAYEE;
    }

    public boolean isPayee() {
        return statut == StatutFacture.PAYEE;
    }

    public TypeService getTypeService() {
        return abonnement != null ? abonnement.getTypeService() : null;
    }

    public String getUnite() {
        TypeService ts = getTypeService();
        return ts != null ? ts.getUnite() : "";
    }

    public String getStatutTexte() {
        return statut != null ? statut.getLibelle() : "";
    }

    // --- Getters (l'état financier n'évolue que par des méthodes métier contrôlées) ---

    public String getNumero() {
        return numero;
    }

    public LocalDate getDateEmission() {
        return dateEmission;
    }

    public YearMonth getPeriode() {
        return periode;
    }

    public double getTarifApplique() {
        return tarifApplique;
    }

    public double getMontantTotal() {
        return montantTotal;
    }

    public StatutFacture getStatut() {
        return statut;
    }

    public Abonnement getAbonnement() {
        return abonnement;
    }

    public Consommation getConsommation() {
        return consommation;
    }

    public Paiement getPaiement() {
        return paiement;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Facture autre)) {
            return false;
        }
        return this.numero != null && this.numero.equals(autre.numero);
    }

    @Override
    public int hashCode() {
        return numero == null ? 0 : numero.hashCode();
    }

    @Override
    public String toString() {
        return "Facture{numero='" + numero + "', periode=" + periode + ", montantTotal=" + montantTotal
                + " DA, statut=" + getStatutTexte() + "}";
    }
}
