package model;

import enums.TypeService;
import util.ValidationUtil;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Représente un abonnement à un service (Eau ou Électricité) pour un abonné donné.
 * Composition : un Abonnement possède et gère la liste de ses consommations mensuelles.
 */
public class Abonnement {

    public static final String PREFIXE_NUMERO = "ABN-";
    private static int compteurSequence = 0;

    private String numero;
    private TypeService typeService;
    private LocalDate dateCreation;
    private boolean actif;
    private int compteur;
    private Abonne abonne;
    private final ArrayList<Consommation> consommations;

    public Abonnement() {
        this.compteur = genererSequenceSuivante();
        this.numero = String.format(Locale.ROOT, "%s%03d", PREFIXE_NUMERO, this.compteur);
        this.typeService = TypeService.EAU;
        this.dateCreation = LocalDate.now();
        this.actif = true;
        this.consommations = new ArrayList<>();
    }

    public Abonnement(TypeService typeService, Abonne abonne) {
        this(typeService, abonne, LocalDate.now());
    }

    public Abonnement(TypeService typeService, Abonne abonne, LocalDate dateCreation) {
        this();
        setTypeService(typeService);
        setAbonne(abonne);
        setDateCreation(dateCreation);
    }

    private static synchronized int genererSequenceSuivante() {
        compteurSequence++;
        return compteurSequence;
    }

    // --- Gestion de la composition : consommations ---

    /**
     * Associe une consommation à cet abonnement (relation de composition).
     */
    public void ajouterConsommation(Consommation consommation) {
        if (consommation == null) {
            throw new IllegalArgumentException("La consommation ne peut pas être nulle.");
        }
        if (!consommations.contains(consommation)) {
            consommations.add(consommation);
            consommation.setAbonnement(this);
        }
    }

    /**
     * Retourne une vue non modifiable de la liste des consommations de cet abonnement.
     */
    public List<Consommation> getConsommations() {
        return Collections.unmodifiableList(consommations);
    }

    /**
     * Recherche une consommation existante pour une période donnée (null si absente).
     */
    public Consommation trouverConsommationParPeriode(YearMonth periode) {
        if (periode == null) {
            return null;
        }
        for (Consommation c : consommations) {
            if (periode.equals(c.getPeriode())) {
                return c;
            }
        }
        return null;
    }

    public boolean aDesConsommations() {
        return !consommations.isEmpty();
    }

    public int getNombreConsommations() {
        return consommations.size();
    }

    // --- Règles simples de domaine ---

    /**
     * L'adresse de l'abonnement est héritée de l'adresse de l'abonné.
     */
    public String getAdresse() {
        return abonne != null ? abonne.getAdresse() : "";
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

    // --- Getters et Setters ---

    public String getNumero() {
        return numero;
    }

    public TypeService getTypeService() {
        return typeService;
    }

    public void setTypeService(TypeService typeService) {
        if (typeService == null) {
            throw new IllegalArgumentException("Le type de service est obligatoire.");
        }
        this.typeService = typeService;
    }

    public LocalDate getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(LocalDate dateCreation) {
        if (dateCreation == null) {
            throw new IllegalArgumentException("La date de création est obligatoire.");
        }
        this.dateCreation = dateCreation;
    }

    public boolean isActif() {
        return actif;
    }

    public void setActif(boolean actif) {
        this.actif = actif;
    }

    public int getCompteur() {
        return compteur;
    }

    public void setCompteur(int compteur) {
        if (compteur <= 0) {
            throw new IllegalArgumentException("L'identifiant compteur doit être positif.");
        }
        this.compteur = compteur;
    }

    public Abonne getAbonne() {
        return abonne;
    }

    public void setAbonne(Abonne abonne) {
        if (abonne == null) {
            throw new IllegalArgumentException("L'abonné propriétaire est obligatoire.");
        }
        this.abonne = abonne;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Abonnement autre)) {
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
        return "Abonnement{numero='" + numero + "', service=" + typeService.getLibelle()
                + ", abonne='" + (abonne != null ? abonne.getNomComplet() : "non défini")
                + "', actif=" + actif + "}";
    }

    public String toStringCourt() {
        return numero + " — " + typeService.getLibelle() + (actif ? "" : " (Inactif)");
    }
}
