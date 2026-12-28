package model;

import enums.CategorieAbonne;
import util.ValidationUtil;

/**
 * Abonné de catégorie Entreprise.
 * Hérite de la classe abstraite Abonne et ajoute raisonSociale et registreCommerce.
 */
public class AbonneEntreprise extends Abonne {

    private String raisonSociale;
    private String registreCommerce;

    public AbonneEntreprise() {
        super();
        this.raisonSociale = "";
        this.registreCommerce = "";
    }

    /**
     * Constructeur pratique : le nom commun hérité est synchronisé avec la raison sociale.
     */
    public AbonneEntreprise(String raisonSociale, String registreCommerce,
                            String adresse, String telephone, String email) {
        this(raisonSociale, raisonSociale, registreCommerce, adresse, telephone, email);
    }

    /**
     * Constructeur paramétré complet surchargé.
     */
    public AbonneEntreprise(String nom, String raisonSociale, String registreCommerce,
                            String adresse, String telephone, String email) {
        super(nom, adresse, telephone, email);
        setRaisonSociale(raisonSociale);
        setRegistreCommerce(registreCommerce);
        super.setNom(this.raisonSociale);
    }

    public String getRaisonSociale() {
        return raisonSociale;
    }

    public void setRaisonSociale(String raisonSociale) {
        ValidationUtil.verifierTexteObligatoire(raisonSociale, "La raison sociale est obligatoire.");
        this.raisonSociale = raisonSociale.trim();
        // L'attribut nom hérité reste renseigné et cohérent pour une entreprise
        super.setNom(this.raisonSociale);
    }

    public String getRegistreCommerce() {
        return registreCommerce;
    }

    public void setRegistreCommerce(String registreCommerce) {
        ValidationUtil.verifierTexteObligatoire(registreCommerce,
                "Le registre de commerce est obligatoire pour une entreprise.");
        this.registreCommerce = registreCommerce.trim();
    }

    @Override
    public String getTypeAbonne() {
        return "Entreprise";
    }

    @Override
    public CategorieAbonne getCategorieAbonne() {
        return CategorieAbonne.ENTREPRISE;
    }

    @Override
    public String getInformationSpecifique() {
        return raisonSociale;
    }

    @Override
    public String getNomComplet() {
        return raisonSociale;
    }

    @Override
    public void validerDonnees() {
        super.validerDonnees();
        setRaisonSociale(raisonSociale);
        setRegistreCommerce(registreCommerce);
    }

    @Override
    public void copierDepuis(Abonne autre) {
        if (!(autre instanceof AbonneEntreprise entreprise)) {
            throw new IllegalArgumentException("Impossible de copier les données d'une catégorie différente.");
        }
        entreprise.validerDonnees();
        this.raisonSociale = entreprise.getRaisonSociale();
        this.registreCommerce = entreprise.getRegistreCommerce();
        setAdresse(entreprise.getAdresse());
        setTelephone(entreprise.getTelephone());
        setEmail(entreprise.getEmail());
        super.setNom(this.raisonSociale);
    }

    @Override
    public String toString() {
        return "AbonneEntreprise{id=" + getId() + ", raisonSociale='" + raisonSociale
                + "', registreCommerce='" + registreCommerce + "', actif=" + isActif() + "}";
    }
}
