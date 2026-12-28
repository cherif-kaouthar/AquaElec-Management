package enums;

/**
 * Type de service fourni par AquaElec Management.
 * Chaque type possède un libellé français et une unité de mesure associée.
 */
public enum TypeService {
    EAU("Eau", "m³"),
    ELECTRICITE("Électricité", "kWh");

    private final String libelle;
    private final String unite;

    TypeService(String libelle, String unite) {
        this.libelle = libelle;
        this.unite = unite;
    }

    public String getLibelle() {
        return libelle;
    }

    public String getUnite() {
        return unite;
    }

    @Override
    public String toString() {
        return libelle;
    }

    /**
     * Retrouve un TypeService à partir de son nom technique (EAU) ou de son libellé français (Eau).
     */
    public static TypeService depuisTexte(String texte) {
        if (texte == null) {
            return null;
        }
        String valeur = texte.trim();
        for (TypeService type : values()) {
            if (type.name().equalsIgnoreCase(valeur) || type.libelle.equalsIgnoreCase(valeur)) {
                return type;
            }
        }
        return null;
    }
}
