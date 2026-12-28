package service;

import enums.CategorieAbonne;
import enums.ModePaiement;
import enums.StatutFacture;
import enums.TypeService;
import exceptions.ConsommationInvalideException;
import model.Abonne;
import model.AbonneEntreprise;
import model.AbonneParticulier;
import model.Abonnement;
import model.Consommation;
import model.Facture;
import model.Paiement;
import util.FormatUtil;
import util.ValidationUtil;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * Classe centrale de gestion des données et des opérations métier de AquaElec Management.
 *
 * Stocke toutes les données en mémoire dans des ArrayList (aucune base de données, aucun fichier).
 * Garantit l'application des règles métier indépendamment de l'interface graphique.
 *
 * Collections gérées : ArrayList&lt;Abonne&gt;, ArrayList&lt;Abonnement&gt;, ArrayList&lt;Facture&gt;,
 * ArrayList&lt;Paiement&gt;. Les consommations appartiennent à leurs abonnements (composition).
 */
public class Fournisseur {

    public static final String NOM_ENTREPRISE = "AquaElec Management";
    public static final String SLOGAN_ENTREPRISE = "Distribution d'Eau et d'Électricité";
    public static final String ADRESSE_ENTREPRISE = "15 Rue des Hydrauliciens, Alger, Algérie";
    public static final String TELEPHONE_ENTREPRISE = "021 00 00 00";
    public static final String EMAIL_ENTREPRISE = "contact@aquaelec.dz";

    private final ArrayList<Abonne> abonnes;
    private final ArrayList<Abonnement> abonnements;
    private final ArrayList<Facture> factures;
    private final ArrayList<Paiement> paiements;

    private final GestionTarifs gestionTarifs;
    private final Statistiques statistiques;

    public Fournisseur() {
        this(new GestionTarifs());
    }

    public Fournisseur(GestionTarifs gestionTarifs) {
        this.abonnes = new ArrayList<>();
        this.abonnements = new ArrayList<>();
        this.factures = new ArrayList<>();
        this.paiements = new ArrayList<>();
        this.gestionTarifs = gestionTarifs != null ? gestionTarifs : new GestionTarifs();
        this.statistiques = new Statistiques(this);
    }

    // =========================================================================
    // MODULE ABONNÉS
    // =========================================================================

    public Abonne ajouterAbonne(Abonne abonne) {
        if (abonne == null) {
            throw new IllegalArgumentException("L'abonné ne peut pas être nul.");
        }
        abonne.validerDonnees();
        if (trouverAbonneParId(abonne.getId()) != null) {
            throw new IllegalStateException("Un abonné avec cet identifiant existe déjà.");
        }
        abonnes.add(abonne);
        return abonne;
    }

    /**
     * Méthode surchargée pour créer directement un abonné particulier.
     */
    public AbonneParticulier ajouterAbonne(String nom, String prenom, String adresse,
                                           String telephone, String email) {
        AbonneParticulier particulier = new AbonneParticulier(nom, prenom, adresse, telephone, email);
        return (AbonneParticulier) ajouterAbonne(particulier);
    }

    public Abonne modifierAbonne(Abonne nouvellesDonnees) {
        if (nouvellesDonnees == null) {
            throw new IllegalArgumentException("Les données de l'abonné sont obligatoires.");
        }
        return modifierAbonne(nouvellesDonnees.getId(), nouvellesDonnees);
    }

    /**
     * Méthode surchargée : modifie l'abonné identifié par idAbonne avec les données fournies.
     * L'identifiant unique et l'historique de l'abonné sont conservés (atomicité garantie).
     */
    public Abonne modifierAbonne(int idAbonne, Abonne nouvellesDonnees) {
        if (nouvellesDonnees == null) {
            throw new IllegalArgumentException("Les données de l'abonné sont obligatoires.");
        }
        Abonne existant = trouverAbonneParId(idAbonne);
        if (existant == null) {
            throw new IllegalArgumentException("Abonné introuvable.");
        }
        // copierDepuis valide toutes les données AVANT de modifier l'objet stocké
        existant.copierDepuis(nouvellesDonnees);
        return existant;
    }

    /**
     * Méthode surchargée pratique pour les formulaires : construit un porteur temporaire validé
     * puis applique la modification atomique sur l'objet géré identifié par idAbonne.
     */
    public Abonne modifierAbonne(int idAbonne, String nom, String prenomOuRaisonSociale,
                                 String registreCommerce, String adresse,
                                 String telephone, String email) {
        Abonne existant = trouverAbonneParId(idAbonne);
        if (existant == null) {
            throw new IllegalArgumentException("Abonné introuvable.");
        }
        Abonne donnees;
        if (existant instanceof AbonneParticulier) {
            donnees = new AbonneParticulier(nom, prenomOuRaisonSociale, adresse, telephone, email);
        } else if (existant instanceof AbonneEntreprise) {
            donnees = new AbonneEntreprise(prenomOuRaisonSociale, registreCommerce, adresse, telephone, email);
        } else {
            throw new IllegalStateException("Catégorie d'abonné non prise en charge.");
        }
        return modifierAbonne(idAbonne, donnees);
    }

    public void desactiverAbonne(Abonne abonne) {
        desactiverAbonne(abonne != null ? abonne.getId() : -1);
    }

    public void desactiverAbonne(int idAbonne) {
        Abonne abonne = trouverAbonneParId(idAbonne);
        if (abonne == null) {
            throw new IllegalArgumentException("Abonné introuvable.");
        }
        abonne.desactiver();
    }

    public void reactiverAbonne(Abonne abonne) {
        reactiverAbonne(abonne != null ? abonne.getId() : -1);
    }

    public void reactiverAbonne(int idAbonne) {
        Abonne abonne = trouverAbonneParId(idAbonne);
        if (abonne == null) {
            throw new IllegalArgumentException("Abonné introuvable.");
        }
        abonne.reactiver();
    }

    /**
     * Suppression physique autorisée uniquement s'il n'existe aucun historique financier
     * (aucun abonnement, aucune facture, aucun paiement). Sinon, désactivation recommandée.
     */
    public void supprimerAbonne(Abonne abonne) {
        if (abonne == null || trouverAbonneParId(abonne.getId()) == null) {
            throw new IllegalArgumentException("Abonné introuvable.");
        }
        Abonne geree = trouverAbonneParId(abonne.getId());
        if (!getAbonnementsDe(geree).isEmpty() || !getFacturesDe(geree).isEmpty()
                || !getPaiementsDe(geree).isEmpty()) {
            throw new IllegalStateException(
                    "Impossible de supprimer cet abonné car il possède un historique. Veuillez le désactiver.");
        }
        abonnes.remove(geree);
    }

    public ArrayList<Abonne> getAbonnes() {
        return new ArrayList<>(abonnes);
    }

    public ArrayList<Abonne> getAbonnesActifs() {
        ArrayList<Abonne> resultat = new ArrayList<>();
        for (Abonne a : abonnes) {
            if (a.isActif()) {
                resultat.add(a);
            }
        }
        return resultat;
    }

    public Abonne trouverAbonneParId(int id) {
        for (Abonne a : abonnes) {
            if (a.getId() == id) {
                return a;
            }
        }
        return null;
    }

    public ArrayList<Abonne> rechercherAbonnes(String terme, CategorieAbonne categorie, Boolean actif) {
        ArrayList<Abonne> resultat = new ArrayList<>();
        String recherche = terme == null ? "" : terme.trim().toLowerCase();
        for (Abonne a : abonnes) {
            if (categorie != null && a.getCategorieAbonne() != categorie) {
                continue;
            }
            if (actif != null && a.isActif() != actif) {
                continue;
            }
            if (!recherche.isEmpty() && !contientTexteAbonne(a, recherche)) {
                continue;
            }
            resultat.add(a);
        }
        return resultat;
    }

    private boolean contientTexteAbonne(Abonne a, String recherche) {
        return String.valueOf(a.getId()).contains(recherche)
                || a.getNom().toLowerCase().contains(recherche)
                || a.getNomComplet().toLowerCase().contains(recherche)
                || a.getInformationSpecifique().toLowerCase().contains(recherche)
                || a.getEmail().toLowerCase().contains(recherche)
                || a.getTelephone().toLowerCase().contains(recherche)
                || a.getAdresse().toLowerCase().contains(recherche)
                || (a instanceof AbonneEntreprise e && e.getRegistreCommerce().toLowerCase().contains(recherche));
    }

    // =========================================================================
    // MODULE ABONNEMENTS
    // =========================================================================

    public Abonnement creerAbonnement(Abonne abonne, TypeService typeService) {
        return creerAbonnement(abonne, typeService, LocalDate.now());
    }

    public Abonnement creerAbonnement(Abonne abonne, TypeService typeService, LocalDate dateCreation) {
        if (abonne == null || trouverAbonneParId(abonne.getId()) == null) {
            throw new IllegalArgumentException("Veuillez sélectionner un abonné enregistré.");
        }
        Abonne abonneGere = trouverAbonneParId(abonne.getId());
        if (typeService == null) {
            throw new IllegalArgumentException("Veuillez sélectionner un type de service.");
        }
        if (dateCreation == null) {
            throw new IllegalArgumentException("La date de création est obligatoire.");
        }
        if (!abonneGere.isActif()) {
            throw new IllegalStateException("Abonné inactif : opération impossible.");
        }
        if (trouverAbonnement(abonneGere, typeService) != null) {
            throw new IllegalStateException("Un abonnement de ce type existe déjà pour cet abonné.");
        }
        Abonnement nouvel = new Abonnement(typeService, abonneGere, dateCreation);
        abonnements.add(nouvel);
        return nouvel;
    }

    /**
     * Modifie la date de création (et le type de service uniquement si aucun historique n'existe).
     */
    public Abonnement modifierAbonnement(Abonnement abonnement, TypeService nouveauType, LocalDate nouvelleDate) {
        Abonnement gere = abonnement == null ? null : trouverAbonnementParNumero(abonnement.getNumero());
        if (gere == null) {
            throw new IllegalArgumentException("Abonnement introuvable.");
        }
        if (nouveauType == null || nouvelleDate == null) {
            throw new IllegalArgumentException(ValidationUtil.MESSAGE_CHAMPS_OBLIGATOIRES);
        }
        if (nouveauType != gere.getTypeService()) {
            if (gere.aDesConsommations() || !getFacturesDe(gere).isEmpty()) {
                throw new IllegalStateException(
                        "Impossible de changer le service d'un abonnement possédant un historique.");
            }
            if (trouverAbonnement(gere.getAbonne(), nouveauType) != null) {
                throw new IllegalStateException("Un abonnement de ce type existe déjà pour cet abonné.");
            }
            gere.setTypeService(nouveauType);
        }
        gere.setDateCreation(nouvelleDate);
        return gere;
    }

    public void desactiverAbonnement(Abonnement abonnement) {
        Abonnement gere = verifierAbonnementExiste(abonnement);
        gere.desactiver();
    }

    public void reactiverAbonnement(Abonnement abonnement) {
        Abonnement gere = verifierAbonnementExiste(abonnement);
        if (!gere.getAbonne().isActif()) {
            throw new IllegalStateException("Abonné inactif : opération impossible.");
        }
        gere.reactiver();
    }

    /**
     * Suppression physique uniquement si l'abonnement n'a aucune consommation ni facture ni paiement.
     */
    public void supprimerAbonnement(Abonnement abonnement) {
        Abonnement gere = verifierAbonnementExiste(abonnement);
        if (!getConsommationsDe(gere).isEmpty() || !getFacturesDe(gere).isEmpty()) {
            throw new IllegalStateException(
                    "Impossible de supprimer un abonnement ayant un historique. Veuillez le désactiver.");
        }
        abonnements.remove(gere);
    }

    private Abonnement verifierAbonnementExiste(Abonnement abonnement) {
        Abonnement gere = abonnement == null ? null : trouverAbonnementParNumero(abonnement.getNumero());
        if (gere == null) {
            throw new IllegalArgumentException("Abonnement introuvable.");
        }
        return gere;
    }

    public ArrayList<Abonnement> getAbonnements() {
        return new ArrayList<>(abonnements);
    }

    public ArrayList<Abonnement> getAbonnementsActifs() {
        ArrayList<Abonnement> resultat = new ArrayList<>();
        for (Abonnement a : abonnements) {
            if (a.isActif()) {
                resultat.add(a);
            }
        }
        return resultat;
    }

    public ArrayList<Abonnement> getAbonnementsDe(Abonne abonne) {
        ArrayList<Abonnement> resultat = new ArrayList<>();
        if (abonne == null) {
            return resultat;
        }
        for (Abonnement a : abonnements) {
            if (a.getAbonne().equals(abonne)) {
                resultat.add(a);
            }
        }
        return resultat;
    }

    public Abonnement trouverAbonnementParNumero(String numero) {
        if (numero == null) {
            return null;
        }
        for (Abonnement a : abonnements) {
            if (numero.equals(a.getNumero())) {
                return a;
            }
        }
        return null;
    }

    /**
     * Recherche l'abonnement (actif ou inactif) d'un abonné pour un service donné.
     */
    public Abonnement trouverAbonnement(Abonne abonne, TypeService typeService) {
        if (abonne == null || typeService == null) {
            return null;
        }
        for (Abonnement a : abonnements) {
            if (a.getAbonne().equals(abonne) && a.getTypeService() == typeService) {
                return a;
            }
        }
        return null;
    }

    public ArrayList<Abonnement> rechercherAbonnements(String terme, TypeService typeFiltre, Boolean actifFiltre) {
        ArrayList<Abonnement> resultat = new ArrayList<>();
        String recherche = terme == null ? "" : terme.trim().toLowerCase();
        for (Abonnement a : abonnements) {
            if (typeFiltre != null && a.getTypeService() != typeFiltre) {
                continue;
            }
            if (actifFiltre != null && a.isActif() != actifFiltre) {
                continue;
            }
            if (!recherche.isEmpty()
                    && !a.getNumero().toLowerCase().contains(recherche)
                    && !a.getAbonne().getNomComplet().toLowerCase().contains(recherche)
                    && !a.getTypeService().getLibelle().toLowerCase().contains(recherche)
                    && !a.getAdresse().toLowerCase().contains(recherche)) {
                continue;
            }
            resultat.add(a);
        }
        return resultat;
    }

    // =========================================================================
    // MODULE CONSOMMATIONS + GÉNÉRATION AUTOMATIQUE DE FACTURE
    // =========================================================================

    public Facture enregistrerConsommation(Abonnement abonnement, YearMonth periode, double quantite)
            throws ConsommationInvalideException {
        return enregistrerConsommation(abonnement, periode, quantite, LocalDate.now());
    }

    /**
     * Saisie manuelle d'une consommation mensuelle et génération automatique immédiate de la facture.
     * Toutes les validations sont effectuées AVANT toute insertion afin de garantir l'atomicité.
     */
    public Facture enregistrerConsommation(Abonnement abonnement, YearMonth periode, double quantite,
                                           LocalDate dateEmission) throws ConsommationInvalideException {
        Abonnement gere = verifierAbonnementExistePourConsommation(abonnement);
        try {
            ValidationUtil.verifierPeriode(periode);
        } catch (IllegalArgumentException e) {
            throw new ConsommationInvalideException(e.getMessage());
        }
        if (dateEmission == null) {
            throw new ConsommationInvalideException("La date d'émission est obligatoire.");
        }
        if (!gere.getAbonne().isActif()) {
            throw new ConsommationInvalideException("Abonné inactif : opération impossible.");
        }
        if (!gere.isActif()) {
            throw new ConsommationInvalideException("Abonnement inactif : opération impossible.");
        }
        ValidationUtil.analyserQuantiteConsommation(quantite);

        if (existeFacture(gere, periode)) {
            throw new ConsommationInvalideException("Une facture existe déjà pour cette période.");
        }
        if (gere.trouverConsommationParPeriode(periode) != null) {
            throw new ConsommationInvalideException("Une consommation existe déjà pour cette période.");
        }

        double tarifApplicable = gestionTarifs.getTarif(gere.getTypeService(), gere.getAbonne());
        Consommation consommation = new Consommation(periode, quantite, gere);
        gere.ajouterConsommation(consommation);

        Facture facture = new Facture(gere, consommation, tarifApplicable, dateEmission);
        factures.add(facture);
        return facture;
    }

    public Facture modifierConsommation(Consommation consommation, double nouvelleQuantite)
            throws ConsommationInvalideException {
        Consommation geree = trouverConsommationGeree(consommation);
        Facture facture = trouverFactureDe(geree);
        verifierModificationConsommationAutorisee(facture);
        ValidationUtil.analyserQuantiteConsommation(nouvelleQuantite);

        geree.setQuantite(nouvelleQuantite);
        facture.recalculerMontantDepuisConsommation();
        return facture;
    }

    /**
     * Méthode surchargée : modification d'une consommation par son identifiant.
     */
    public Facture modifierConsommation(int idConsommation, double nouvelleQuantite)
            throws ConsommationInvalideException {
        Consommation cible = null;
        for (Consommation c : getConsommations()) {
            if (c.getId() == idConsommation) {
                cible = c;
                break;
            }
        }
        if (cible == null) {
            throw new ConsommationInvalideException("Consommation introuvable.");
        }
        return modifierConsommation(cible, nouvelleQuantite);
    }

    /**
     * Méthode surchargée : modification d'une consommation par abonnement et période.
     */
    public Facture modifierConsommation(Abonnement abonnement, YearMonth periode, double nouvelleQuantite)
            throws ConsommationInvalideException {
        if (abonnement == null || periode == null) {
            throw new ConsommationInvalideException("Veuillez préciser l'abonnement et la période.");
        }
        return modifierConsommation(abonnement.trouverConsommationParPeriode(periode), nouvelleQuantite);
    }

    private Abonnement verifierAbonnementExistePourConsommation(Abonnement abonnement)
            throws ConsommationInvalideException {
        if (abonnement == null || trouverAbonnementParNumero(abonnement.getNumero()) == null) {
            throw new ConsommationInvalideException("Veuillez sélectionner un abonnement valide.");
        }
        return trouverAbonnementParNumero(abonnement.getNumero());
    }

    private Consommation trouverConsommationGeree(Consommation consommation)
            throws ConsommationInvalideException {
        if (consommation == null) {
            throw new ConsommationInvalideException("Consommation introuvable.");
        }
        for (Consommation c : getConsommations()) {
            if (c.equals(consommation)) {
                return c;
            }
        }
        throw new ConsommationInvalideException("Consommation introuvable.");
    }

    private void verifierModificationConsommationAutorisee(Facture facture)
            throws ConsommationInvalideException {
        if (facture == null) {
            throw new ConsommationInvalideException("Aucune facture associée à cette consommation.");
        }
        if (facture.getStatut() == StatutFacture.PAYEE || facture.getPaiement() != null) {
            throw new ConsommationInvalideException("Impossible de modifier une facture payée.");
        }
    }

    public ArrayList<Consommation> getConsommations() {
        ArrayList<Consommation> resultat = new ArrayList<>();
        for (Abonnement a : abonnements) {
            resultat.addAll(a.getConsommations());
        }
        return resultat;
    }

    public ArrayList<Consommation> getConsommationsDe(Abonnement abonnement) {
        if (abonnement == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(abonnement.getConsommations());
    }

    public ArrayList<Consommation> rechercherConsommations(String terme, TypeService service, YearMonth periode) {
        ArrayList<Consommation> resultat = new ArrayList<>();
        String recherche = terme == null ? "" : terme.trim().toLowerCase();
        for (Consommation c : getConsommations()) {
            if (service != null && c.getTypeService() != service) {
                continue;
            }
            if (periode != null && !periode.equals(c.getPeriode())) {
                continue;
            }
            Abonnement a = c.getAbonnement();
            if (!recherche.isEmpty()
                    && !String.valueOf(c.getId()).contains(recherche)
                    && !a.getNumero().toLowerCase().contains(recherche)
                    && !a.getAbonne().getNomComplet().toLowerCase().contains(recherche)) {
                continue;
            }
            resultat.add(c);
        }
        return resultat;
    }

    // =========================================================================
    // MODULE FACTURES
    // =========================================================================

    public boolean existeFacture(Abonnement abonnement, YearMonth periode) {
        return trouverFactureParPeriode(abonnement, periode) != null;
    }

    public Facture trouverFactureParPeriode(Abonnement abonnement, YearMonth periode) {
        if (abonnement == null || periode == null) {
            return null;
        }
        for (Facture f : factures) {
            if (f.getAbonnement().getNumero().equals(abonnement.getNumero())
                    && periode.equals(f.getPeriode())) {
                return f;
            }
        }
        return null;
    }

    public Facture trouverFactureDe(Consommation consommation) {
        if (consommation == null) {
            return null;
        }
        for (Facture f : factures) {
            if (f.getConsommation().equals(consommation)) {
                return f;
            }
        }
        return null;
    }

    public Facture trouverFactureParNumero(String numero) {
        if (numero == null) {
            return null;
        }
        for (Facture f : factures) {
            if (numero.equalsIgnoreCase(f.getNumero())) {
                return f;
            }
        }
        return null;
    }

    public ArrayList<Facture> getFactures() {
        return new ArrayList<>(factures);
    }

    public ArrayList<Facture> getFacturesDe(Abonnement abonnement) {
        ArrayList<Facture> resultat = new ArrayList<>();
        if (abonnement == null) {
            return resultat;
        }
        for (Facture f : factures) {
            if (f.getAbonnement().getNumero().equals(abonnement.getNumero())) {
                resultat.add(f);
            }
        }
        return resultat;
    }

    public ArrayList<Facture> getFacturesDe(Abonne abonne) {
        ArrayList<Facture> resultat = new ArrayList<>();
        if (abonne == null) {
            return resultat;
        }
        for (Facture f : factures) {
            if (f.getAbonnement().getAbonne().equals(abonne)) {
                resultat.add(f);
            }
        }
        return resultat;
    }

    public ArrayList<Facture> rechercherFactures(String terme, StatutFacture statut,
                                                TypeService service, YearMonth mois) {
        return rechercherFactures(terme, statut, service, mois, null);
    }

    public ArrayList<Facture> rechercherFactures(String terme, StatutFacture statut,
                                                TypeService service, YearMonth mois, Abonne abonne) {
        ArrayList<Facture> resultat = new ArrayList<>();
        String recherche = terme == null ? "" : terme.trim().toLowerCase();
        for (Facture f : factures) {
            if (statut != null && f.getStatut() != statut) {
                continue;
            }
            if (service != null && f.getTypeService() != service) {
                continue;
            }
            if (mois != null && !mois.equals(f.getPeriode())) {
                continue;
            }
            if (abonne != null && !f.getAbonnement().getAbonne().equals(abonne)) {
                continue;
            }
            if (!recherche.isEmpty()
                    && !f.getNumero().toLowerCase().contains(recherche)
                    && !f.getAbonnement().getNumero().toLowerCase().contains(recherche)
                    && !f.getAbonnement().getAbonne().getNomComplet().toLowerCase().contains(recherche)) {
                continue;
            }
            resultat.add(f);
        }
        return resultat;
    }

    // =========================================================================
    // MODULE PAIEMENTS
    // =========================================================================

    public Paiement enregistrerPaiement(Facture facture, ModePaiement mode) {
        return enregistrerPaiement(facture, mode, LocalDate.now());
    }

    public Paiement enregistrerPaiement(Facture facture, ModePaiement mode, LocalDate datePaiement) {
        double montant = facture != null ? facture.getMontantTotal() : 0.0;
        return enregistrerPaiement(facture, mode, datePaiement, montant);
    }

    /**
     * Enregistre un paiement intégral (seul mode de règlement accepté).
     * Vérifie : facture existante, non déjà payée, un seul paiement par facture, montant exact.
     */
    public Paiement enregistrerPaiement(Facture facture, ModePaiement mode,
                                       LocalDate datePaiement, double montantSaisi) {
        if (facture == null || trouverFactureParNumero(facture.getNumero()) == null) {
            throw new IllegalArgumentException("Veuillez sélectionner une facture valide.");
        }
        Facture factureGeree = trouverFactureParNumero(facture.getNumero());
        if (mode == null) {
            throw new IllegalArgumentException("Veuillez sélectionner un mode de paiement.");
        }
        if (datePaiement == null) {
            throw new IllegalArgumentException("La date de paiement est obligatoire.");
        }
        if (factureGeree.getStatut() == StatutFacture.PAYEE
                || factureGeree.getPaiement() != null
                || getPaiementDe(factureGeree) != null) {
            throw new IllegalStateException("Cette facture est déjà payée.");
        }
        if (!FormatUtil.montantsEgaux(montantSaisi, factureGeree.getMontantTotal())) {
            throw new IllegalArgumentException(
                    "Le paiement doit correspondre au montant total de la facture (paiement partiel non autorisé).");
        }

        Paiement paiement = new Paiement(factureGeree, mode, datePaiement);
        factureGeree.marquerCommePayee(paiement);
        paiements.add(paiement);
        return paiement;
    }

    public ArrayList<Paiement> getPaiements() {
        return new ArrayList<>(paiements);
    }

    public Paiement getPaiementDe(Facture facture) {
        if (facture == null) {
            return null;
        }
        for (Paiement p : paiements) {
            if (p.getFacture().getNumero().equals(facture.getNumero())) {
                return p;
            }
        }
        return null;
    }

    public ArrayList<Paiement> getPaiementsDe(Abonne abonne) {
        ArrayList<Paiement> resultat = new ArrayList<>();
        if (abonne == null) {
            return resultat;
        }
        for (Paiement p : paiements) {
            if (p.getFacture().getAbonnement().getAbonne().equals(abonne)) {
                resultat.add(p);
            }
        }
        return resultat;
    }

    public ArrayList<Paiement> rechercherPaiements(String terme, ModePaiement mode, YearMonth mois) {
        ArrayList<Paiement> resultat = new ArrayList<>();
        String recherche = terme == null ? "" : terme.trim().toLowerCase();
        for (Paiement p : paiements) {
            if (mode != null && p.getMode() != mode) {
                continue;
            }
            if (mois != null && (p.getDatePaiement() == null || !mois.equals(YearMonth.from(p.getDatePaiement())))) {
                continue;
            }
            Facture f = p.getFacture();
            if (!recherche.isEmpty()
                    && !String.valueOf(p.getId()).contains(recherche)
                    && !f.getNumero().toLowerCase().contains(recherche)
                    && !f.getAbonnement().getAbonne().getNomComplet().toLowerCase().contains(recherche)
                    && !p.getLibelleMode().toLowerCase().contains(recherche)) {
                continue;
            }
            resultat.add(p);
        }
        return resultat;
    }

    // =========================================================================
    // TARIFS, STATISTIQUES, DÉMONSTRATION ET CYCLE DE SESSION
    // =========================================================================

    public GestionTarifs getGestionTarifs() {
        return gestionTarifs;
    }

    public Statistiques getStatistiques() {
        return statistiques;
    }

    /**
     * Modifie les 4 tarifs de façon atomique après validation complète.
     */
    public void modifierTarifs(double eauParticulier, double eauEntreprise,
                               double electriciteParticulier, double electriciteEntreprise) {
        GestionTarifs valides = new GestionTarifs(eauParticulier, eauEntreprise,
                electriciteParticulier, electriciteEntreprise);
        gestionTarifs.setTarifEauParticulier(valides.getTarifEauParticulier());
        gestionTarifs.setTarifEauEntreprise(valides.getTarifEauEntreprise());
        gestionTarifs.setTarifElectriciteParticulier(valides.getTarifElectriciteParticulier());
        gestionTarifs.setTarifElectriciteEntreprise(valides.getTarifElectriciteEntreprise());
    }

    public boolean estVide() {
        return abonnes.isEmpty() && abonnements.isEmpty() && factures.isEmpty() && paiements.isEmpty();
    }

    /**
     * Réinitialise les collections et les tarifs pour une nouvelle session de travail.
     * Les compteurs statiques continuent de croître afin qu'aucun identifiant ne soit réutilisé.
     */
    public void reinitialiserDonnees() {
        abonnes.clear();
        abonnements.clear();
        factures.clear();
        paiements.clear();
        gestionTarifs.reinitialiserTarifsInitiaux();
    }

    /**
     * Charge un jeu de données réaliste construit exclusivement via les méthodes métier
     * (respect de toutes les règles). Reproduit notamment les scénarios 1 à 6 et 10,
     * et conserve le mois courant libre pour permettre une saisie immédiate en démonstration.
     */
    public void chargerDonneesDemonstration() {
        if (!estVide()) {
            throw new IllegalStateException(
                    "Le chargement de démonstration nécessite une session vide (ou une réinitialisation préalable).");
        }

        // Scénario 1 : Abonné particulier (données exactes de la spécification)
        AbonneParticulier ahmed = new AbonneParticulier(
                "Ahmed", "Ali", "12 Rue Exemple", "0550000000", "ahmed@example.com");
        ajouterAbonne(ahmed);
        Abonnement ahmedEau = creerAbonnement(ahmed, TypeService.EAU);
        Abonnement ahmedElec = creerAbonnement(ahmed, TypeService.ELECTRICITE);

        // Scénario 2 : Abonné entreprise
        AbonneEntreprise sarl = new AbonneEntreprise(
                "SARL Exemple", "RC-2027-001", "20 Rue Exemple", "0551111111", "contact@exemple.com");
        ajouterAbonne(sarl);
        Abonnement sarlEau = creerAbonnement(sarl, TypeService.EAU);
        Abonnement sarlElec = creerAbonnement(sarl, TypeService.ELECTRICITE);

        // Abonnés supplémentaires pour des statistiques riches
        AbonneParticulier karim = ajouterAbonne("Benali", "Karim", "5 Rue des Frères",
                "0552222222", "karim.benali@email.dz");
        Abonnement karimEau = creerAbonnement(karim, TypeService.EAU);

        AbonneParticulier nadia = ajouterAbonne("Haddad", "Nadia", "18 Avenue Didouche",
                "0553333333", "nadia.haddad@email.dz");
        Abonnement nadiaEau = creerAbonnement(nadia, TypeService.EAU);
        Abonnement nadiaElec = creerAbonnement(nadia, TypeService.ELECTRICITE);

        AbonneEntreprise bati = new AbonneEntreprise("EURL BatiPro", "RC-2026-452",
                "Zone Industrielle Oued Smar", "021445566", "contact@batipro.dz");
        ajouterAbonne(bati);
        Abonnement batiElec = creerAbonnement(bati, TypeService.ELECTRICITE);

        AbonneEntreprise oasis = new AbonneEntreprise("SPA Oasis Distribution", "RC-2025-118",
                "7 Rue Didouche Mourad", "021778899", "info@oasis.dz");
        ajouterAbonne(oasis);
        Abonnement oasisEau = creerAbonnement(oasis, TypeService.EAU);

        AbonneParticulier rachid = ajouterAbonne("Boumediene", "Rachid", "3 Rue Khelifa",
                "0554444444", "rachid.b@email.dz");
        Abonnement rachidEau = creerAbonnement(rachid, TypeService.EAU);

        YearMonth moisCourant = YearMonth.now();
        YearMonth m1 = moisCourant.minusMonths(1);
        YearMonth m2 = moisCourant.minusMonths(2);
        YearMonth m3 = moisCourant.minusMonths(3);

        try {
            // --- Mois M-3 (tarifs initiaux 50 / 80 / 10 / 15) ---
            Facture fAhmedEauM3 = enregistrerConsommation(ahmedEau, m3, 25,
                    m3.atDay(5)); // Scénario 3 : 25 m³ × 50 = 1250 DA
            Facture fAhmedElecM3 = enregistrerConsommation(ahmedElec, m3, 150,
                    m3.atDay(5)); // Scénario 4 : 150 kWh × 10 = 1500 DA (reste impayée)
            enregistrerConsommation(sarlEau, m3, 40, m3.atDay(6));
            enregistrerConsommation(sarlElec, m3, 500, m3.atDay(6));
            enregistrerConsommation(karimEau, m3, 18, m3.atDay(7));
            enregistrerConsommation(nadiaEau, m3, 22, m3.atDay(7));
            enregistrerConsommation(nadiaElec, m3, 120, m3.atDay(8));
            Facture fRachidM3 = enregistrerConsommation(rachidEau, m3, 15, m3.atDay(9));

            payerSilencieux(fAhmedEauM3, ModePaiement.ESPECES, m3.atDay(10)); // Scénario 5 : paiement espèces
            payerPremiereFactureDe(sarlEau, m3, ModePaiement.VIREMENT_BANCAIRE);
            payerPremiereFactureDe(sarlElec, m3, ModePaiement.CARTE_BANCAIRE);
            payerPremiereFactureDe(karimEau, m3, ModePaiement.ESPECES);
            payerPremiereFactureDe(nadiaEau, m3, ModePaiement.CARTE_BANCAIRE);
            payerSilencieux(fRachidM3, ModePaiement.ESPECES, m3.atDay(11));

            // --- Mois M-2 ---
            enregistrerConsommation(ahmedEau, m2, 28, m2.atDay(5)); // impayée
            Facture fAhmedElecM2 = enregistrerConsommation(ahmedElec, m2, 165, m2.atDay(5));
            enregistrerConsommation(sarlEau, m2, 52, m2.atDay(6));
            enregistrerConsommation(sarlElec, m2, 620, m2.atDay(6));
            enregistrerConsommation(karimEau, m2, 20, m2.atDay(7));
            enregistrerConsommation(oasisEau, m2, 300, m2.atDay(8));

            payerSilencieux(fAhmedElecM2, ModePaiement.ESPECES, m2.atDay(12));
            payerPremiereFactureDe(sarlEau, m2, ModePaiement.VIREMENT_BANCAIRE);
            payerPremiereFactureDe(sarlElec, m2, ModePaiement.CARTE_BANCAIRE);
            payerPremiereFactureDe(karimEau, m2, ModePaiement.ESPECES);
            payerPremiereFactureDe(oasisEau, m2, ModePaiement.VIREMENT_BANCAIRE);

            // --- Scénario 6 : modification temporaire du tarif Eau Particulier 50 -> 60 DA ---
            gestionTarifs.setTarifEauParticulier(60.0);

            Facture fAhmedEauM1 = enregistrerConsommation(ahmedEau, m1, 30, m1.atDay(4));
            // 30 m³ × 60 DA = 1800 DA (nouveau tarif), la facture M-3 reste à 1250 DA !
            enregistrerConsommation(karimEau, m1, 19, m1.atDay(5)); // 19 × 60 = 1140 DA
            enregistrerConsommation(nadiaEau, m1, 24, m1.atDay(6)); // 24 × 60 = 1440 DA
            enregistrerConsommation(ahmedElec, m1, 158, m1.atDay(6));
            enregistrerConsommation(sarlEau, m1, 45, m1.atDay(7)); // impayée
            enregistrerConsommation(sarlElec, m1, 580, m1.atDay(7));
            enregistrerConsommation(batiElec, m1, 950, m1.atDay(8));

            payerSilencieux(fAhmedEauM1, ModePaiement.CARTE_BANCAIRE, m1.atDay(12));
            payerPremiereFactureDe(karimEau, m1, ModePaiement.ESPECES);
            payerPremiereFactureDe(ahmedElec, m1, ModePaiement.CARTE_BANCAIRE);
            payerPremiereFactureDe(sarlElec, m1, ModePaiement.VIREMENT_BANCAIRE);
            payerPremiereFactureDe(batiElec, m1, ModePaiement.CARTE_BANCAIRE);

            // Retour aux valeurs tarifaires d'exemple initiales (les factures M-1 gardent 60 DA stocké)
            gestionTarifs.setTarifEauParticulier(GestionTarifs.TARIF_DEFAUT_EAU_PARTICULIER);

            // --- Scénario 10 : désactivation d'un abonné (historique préservé) ---
            desactiverAbonnement(rachidEau);
            desactiverAbonne(rachid);
        } catch (ConsommationInvalideException e) {
            throw new IllegalStateException("Erreur inattendue lors du chargement de démonstration : "
                    + e.getMessage(), e);
        }
    }

    private void payerSilencieux(Facture facture, ModePaiement mode, LocalDate date) {
        enregistrerPaiement(facture, mode, date);
    }

    private void payerPremiereFactureDe(Abonnement abonnement, YearMonth periode, ModePaiement mode) {
        Facture f = trouverFactureParPeriode(abonnement, periode);
        if (f != null && f.getStatut() == StatutFacture.NON_PAYEE) {
            enregistrerPaiement(f, mode, periode.atDay(15));
        }
    }

    /**
     * Retourne les périodes distinctes (YearMonth) présentes dans les factures, triées de la plus récente à la plus ancienne.
     */
    public List<YearMonth> getPeriodesFacturationDisponibles() {
        List<YearMonth> periodes = new ArrayList<>();
        for (Facture f : factures) {
            if (f.getPeriode() != null && !periodes.contains(f.getPeriode())) {
                periodes.add(f.getPeriode());
            }
        }
        periodes.sort((a, b) -> b.compareTo(a));
        return periodes;
    }

    public List<YearMonth> getPeriodesConsommationDisponibles() {
        List<YearMonth> periodes = new ArrayList<>();
        for (Consommation c : getConsommations()) {
            if (c.getPeriode() != null && !periodes.contains(c.getPeriode())) {
                periodes.add(c.getPeriode());
            }
        }
        periodes.sort((a, b) -> b.compareTo(a));
        return periodes;
    }

    /**
     * Vérifie qu'aucun doublon d'identifiant de facture ou d'abonné n'existe (contrôle d'intégrité session).
     */
    public boolean integriteIdentifiantsValide() {
        for (int i = 0; i < abonnes.size(); i++) {
            for (int j = i + 1; j < abonnes.size(); j++) {
                if (abonnes.get(i).getId() == abonnes.get(j).getId()) {
                    return false;
                }
            }
        }
        for (int i = 0; i < factures.size(); i++) {
            for (int j = i + 1; j < factures.size(); j++) {
                if (factures.get(i).getNumero().equals(factures.get(j).getNumero())) {
                    return false;
                }
            }
        }
        return true;
    }
}
