package enums;

/**
 * Catégorie d'un abonné : particulier (personne physique) ou entreprise (société).
 */
public enum CategorieAbonne {
    PARTICULIER("Particulier"),
    ENTREPRISE("Entreprise");

    private final String libelle;

    CategorieAbonne(String libelle) {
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
