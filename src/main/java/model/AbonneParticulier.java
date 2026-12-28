package model;

import enums.CategorieAbonne;
import util.ValidationUtil;

/**
 * Abonné de catégorie Particulier (personne physique).
 * Hérite de la classe abstraite Abonne et ajoute l'attribut prenom.
 */
public class AbonneParticulier extends Abonne {

    private String prenom;

    public AbonneParticulier() {
        super();
        this.prenom = "";
    }

    public AbonneParticulier(String nom, String prenom, String adresse, String telephone, String email) {
        this(nom, prenom, adresse, telephone, email, true);
    }

    public AbonneParticulier(String nom, String prenom, String adresse, String telephone,
                             String email, boolean actif) {
        super(nom, adresse, telephone, email, actif);
        setPrenom(prenom);
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        ValidationUtil.verifierTexteObligatoire(prenom, "Le prénom est obligatoire.");
        this.prenom = prenom.trim();
    }

    @Override
    public String getTypeAbonne() {
        return "Particulier";
    }

    @Override
    public CategorieAbonne getCategorieAbonne() {
        return CategorieAbonne.PARTICULIER;
    }

    @Override
    public String getInformationSpecifique() {
        return prenom;
    }

    @Override
    public String getNomComplet() {
        return getNom() + " " + prenom;
    }

    @Override
    public void validerDonnees() {
        super.validerDonnees();
        setPrenom(prenom);
    }

    @Override
    public void copierDepuis(Abonne autre) {
        if (!(autre instanceof AbonneParticulier particulier)) {
            throw new IllegalArgumentException("Impossible de copier les données d'une catégorie différente.");
        }
        particulier.validerDonnees();
        copierChampsCommuns(particulier);
        this.prenom = particulier.getPrenom();
    }

    @Override
    public String toString() {
        return "AbonneParticulier{id=" + getId() + ", nom='" + getNom() + "', prenom='" + prenom
                + "', email='" + getEmail() + "', actif=" + isActif() + "}";
    }
}
