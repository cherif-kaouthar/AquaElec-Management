package model;

import enums.ModePaiement;

import java.time.LocalDate;

/**
 * Représente un paiement intégral d'une facture.
 * Un paiement est associé à exactement une facture.
 */
public class Paiement {

    private static int compteurId = 0;

    private int id;
    private LocalDate datePaiement;
    private double montant;
    private ModePaiement mode;
    private Facture facture;

    public Paiement() {
        this.id = genererIdSuivant();
        this.datePaiement = LocalDate.now();
        this.mode = ModePaiement.ESPECES;
        this.montant = 0.0;
        this.facture = null;
    }

    public Paiement(Facture facture, ModePaiement mode) {
        this(facture, mode, LocalDate.now());
    }

    public Paiement(Facture facture, ModePaiement mode, LocalDate datePaiement) {
        this.id = genererIdSuivant();
        setFacture(facture);
        setMode(mode);
        setDatePaiement(datePaiement);
        // Le paiement est toujours intégral : son montant provient de la facture
        this.montant = facture.getMontantTotal();
    }

    public Paiement(LocalDate datePaiement, double montant, ModePaiement mode, Facture facture) {
        this.id = genererIdSuivant();
        setDatePaiement(datePaiement);
        setMontant(montant);
        setMode(mode);
        setFacture(facture);
    }

    private static synchronized int genererIdSuivant() {
        compteurId++;
        return compteurId;
    }

    public int getId() {
        return id;
    }

    public LocalDate getDatePaiement() {
        return datePaiement;
    }

    public void setDatePaiement(LocalDate datePaiement) {
        if (datePaiement == null) {
            throw new IllegalArgumentException("La date de paiement est obligatoire.");
        }
        this.datePaiement = datePaiement;
    }

    public double getMontant() {
        return montant;
    }

    public void setMontant(double montant) {
        if (!Double.isFinite(montant) || montant <= 0) {
            throw new IllegalArgumentException("Le montant du paiement doit être positif.");
        }
        this.montant = montant;
    }

    public ModePaiement getMode() {
        return mode;
    }

    public void setMode(ModePaiement mode) {
        if (mode == null) {
            throw new IllegalArgumentException("Le mode de paiement est obligatoire.");
        }
        this.mode = mode;
    }

    public Facture getFacture() {
        return facture;
    }

    public void setFacture(Facture facture) {
        if (facture == null) {
            throw new IllegalArgumentException("La facture associée au paiement est obligatoire.");
        }
        this.facture = facture;
    }

    public String getLibelleMode() {
        return mode != null ? mode.getLibelle() : "";
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Paiement autre)) {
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
        return "Paiement{id=" + id + ", datePaiement=" + datePaiement
                + ", montant=" + montant + " DA, mode=" + getLibelleMode() + "}";
    }
}
