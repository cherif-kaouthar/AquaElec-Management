package enums;

/**
 * Statut de règlement d'une facture.
 */
public enum StatutFacture {
    PAYEE("Payée"),
    NON_PAYEE("Non payée");

    private final String libelle;

    StatutFacture(String libelle) {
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
