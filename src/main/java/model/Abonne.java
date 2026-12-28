package model;

import enums.CategorieAbonne;
import util.ValidationUtil;

/**
 * Classe abstraite représentant un abonné de AquaElec Management.
 * Factorise les informations communes aux particuliers et aux entreprises (héritage, encapsulation).
 * L'identifiant unique est généré automatiquement par un compteur statique de session.
 */
public abstract class Abonne {

    private static int compteurId = 0;

    private int id;
    private String nom;
    private String adresse;
    private String telephone;
    private String email;
    private boolean actif;

    /**
     * Constructeur par défaut : génère un ID unique et initialise le statut actif.
     */
    public Abonne() {
        this.id = genererIdSuivant();
        this.nom = "";
        this.adresse = "";
        this.telephone = "";
        this.email = "";
        this.actif = true;
    }

    /**
     * Constructeur paramétré principal (constructeur surchargé).
     */
    public Abonne(String nom, String adresse, String telephone, String email) {
        this(nom, adresse, telephone, email, true);
    }

    /**
     * Constructeur paramétré complet surchargé utilisant le mot-clé this.
     */
    public Abonne(String nom, String adresse, String telephone, String email, boolean actif) {
        this();
        setNom(nom);
        setAdresse(adresse);
        setTelephone(telephone);
        setEmail(email);
        setActif(actif);
    }

    /**
     * Génère un identifiant strictement croissant et unique pendant toute la session,
     * même après suppression ou réinitialisation des listes.
     */
    private static synchronized int genererIdSuivant() {
        compteurId++;
        return compteurId;
    }

    public static synchronized int getDernierIdGenere() {
        return compteurId;
    }

    // --- Méthodes abstraites : polymorphisme et dispatch dynamique ---

    /**
     * Retourne le type d'abonné en français ("Particulier" ou "Entreprise").
     */
    public abstract String getTypeAbonne();

    /**
     * Retourne la catégorie sous forme d'énumération typée.
     */
    public abstract CategorieAbonne getCategorieAbonne();

    /**
     * Retourne la donnée spécifique affichée dans la colonne "Prénom / Raison sociale".
     */
    public abstract String getInformationSpecifique();

    /**
     * Copie les données d'un autre abonné de même catégorie dans cet objet (mise à jour encapsulée).
     */
    public abstract void copierDepuis(Abonne autre);

    /**
     * Valide l'ensemble des attributs communs avant enregistrement ou modification.
     * Redéfinie dans les sous-classes (surcharge du comportement / overriding).
     */
    public void validerDonnees() {
        setNom(nom);
        setAdresse(adresse);
        setTelephone(telephone);
        setEmail(email);
    }

    /**
     * Retourne le nom complet affiché dans les listes et documents.
     */
    public String getNomComplet() {
        return nom;
    }

    public String getStatutTexte() {
        return actif ? "Actif" : "Inactif";
    }

    public void desactiver() {
        this.actif = false;
    }

    public void reactiver() {
        this.actif = true;
    }

    /**
     * Copie les attributs communs validés d'un abonné source (appelé par les sous-classes).
     */
    protected void copierChampsCommuns(Abonne autre) {
        if (autre == null) {
            throw new IllegalArgumentException("L'abonné source ne peut pas être null.");
        }
        setNom(autre.getNom());
        setAdresse(autre.getAdresse());
        setTelephone(autre.getTelephone());
        setEmail(autre.getEmail());
    }

    // --- Getters et Setters avec validation (encapsulation) ---

    public int getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        ValidationUtil.verifierTexteObligatoire(nom, "Le nom est obligatoire.");
        this.nom = nom.trim();
    }

    public String getAdresse() {
        return adresse;
    }

    public void setAdresse(String adresse) {
        ValidationUtil.verifierTexteObligatoire(adresse, "L'adresse est obligatoire.");
        this.adresse = adresse.trim();
    }

    public String getTelephone() {
        return telephone;
    }

    public void setTelephone(String telephone) {
        ValidationUtil.verifierTelephone(telephone);
        this.telephone = telephone.trim();
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        ValidationUtil.verifierEmail(email);
        this.email = email.trim();
    }

    public boolean isActif() {
        return actif;
    }

    public void setActif(boolean actif) {
        this.actif = actif;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Abonne autre)) {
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
        return getClass().getSimpleName() + "{id=" + id + ", nom='" + nom + "', categorie='" + getTypeAbonne()
                + "', actif=" + actif + "}";
    }
}
