package enums;

/**
 * Modes de paiement acceptés pour le règlement intégral d'une facture.
 */
public enum ModePaiement {
    ESPECES("Espèces"),
    CARTE_BANCAIRE("Carte bancaire"),
    VIREMENT_BANCAIRE("Virement bancaire");

    private final String libelle;

    ModePaiement(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }

    @Override
    public String toString() {
        return libelle;
    }
}
