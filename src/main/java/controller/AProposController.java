package controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import service.Fournisseur;
import util.DemonstrationOOP;
import util.FormatUtil;
import view.ComposantsUi;
import view.DialoguesCommuns;
import view.Icones;
import view.LogoFactory;

import java.util.function.Consumer;

/**
 * Contrôleur de la page Paramètres / À propos : identité de l'entreprise, état et cycle de vie
 * de la session en mémoire, informations techniques, règles métier et concepts POO.
 */
public class AProposController implements PageControleur {

    @FXML
    private VBox racine;
    @FXML
    private StackPane logoBox;
    @FXML
    private Label lblNomEntreprise;
    @FXML
    private Label lblSloganEntreprise;
    @FXML
    private Label lblCoordonnees;
    @FXML
    private Label lblBandeauAPropos;
    @FXML
    private VBox boiteCompteursSession;
    @FXML
    private Label lblIntegrite;
    @FXML
    private Button btnChargerDemo;
    @FXML
    private Button btnReinitialiser;
    @FXML
    private Button btnVerifierPOO;
    @FXML
    private Button btnAllerDashboard;
    @FXML
    private Button btnAllerFactures;
    @FXML
    private Label lblVersionJava;
    @FXML
    private Label lblVersionJavaFx;
    @FXML
    private Label lblSysteme;

    private Fournisseur fournisseur;
    private Consumer<String> navigateur;
    private boolean initialise = false;

    public AProposController() {
        // Constructeur public sans argument requis par FXMLLoader
    }

    @Override
    public void setFournisseur(Fournisseur fournisseur) {
        this.fournisseur = fournisseur;
    }

    @Override
    public void setNavigateur(Consumer<String> navigateur) {
        this.navigateur = navigateur;
    }

    private void initialiserControles() {
        if (initialise) {
            return;
        }
        initialise = true;

        logoBox.getChildren().setAll(LogoFactory.creerLogo(64));
        lblNomEntreprise.setText(Fournisseur.NOM_ENTREPRISE);
        lblSloganEntreprise.setText(Fournisseur.SLOGAN_ENTREPRISE);
        lblCoordonnees.setText(Fournisseur.ADRESSE_ENTREPRISE + "  •  Tél : "
                + Fournisseur.TELEPHONE_ENTREPRISE + "  •  Email : " + Fournisseur.EMAIL_ENTREPRISE);

        lblVersionJava.setText("Version de Java : " + System.getProperty("java.version")
                + " (" + System.getProperty("java.vendor") + ")");
        String versionFx = System.getProperty("javafx.runtime.version");
        if (versionFx == null) {
            versionFx = System.getProperty("javafx.version", "25.0.5");
        }
        lblVersionJavaFx.setText("Version de JavaFX : " + versionFx);
        lblSysteme.setText("Système : " + System.getProperty("os.name")
                + " (" + System.getProperty("os.arch") + ")  •  FXML et CSS JavaFX");

        Icones.surBouton(btnChargerDemo, "refresh", 15);
        Icones.surBouton(btnReinitialiser, "trash", 15);
        Icones.surBouton(btnVerifierPOO, "checkCircle", 15);
        Icones.surBouton(btnAllerDashboard, "dashboard", 15);
        Icones.surBouton(btnAllerFactures, "invoice", 15);

        ComposantsUi.masquerBanniere(lblBandeauAPropos);
        ComposantsUi.infobulle(btnChargerDemo,
                "Actif uniquement quand la session est vide (aucun abonné, abonnement, facture ou paiement).");
    }

    @Override
    public void rafraichir() {
        if (fournisseur == null) {
            return;
        }
        initialiserControles();

        boiteCompteursSession.getChildren().clear();
        ajouterLigneCompteur("Abonnés enregistrés", fournisseur.getAbonnes().size()
                + " (" + fournisseur.getAbonnesActifs().size() + " actifs)");
        ajouterLigneCompteur("Abonnements enregistrés", fournisseur.getAbonnements().size()
                + " (" + fournisseur.getAbonnementsActifs().size() + " actifs)");
        ajouterLigneCompteur("Consommations relevées", fournisseur.getConsommations().size());
        ajouterLigneCompteur("Factures émises", fournisseur.getFactures().size());
        ajouterLigneCompteur("Paiements encaissés", fournisseur.getPaiements().size()
                + " (" + FormatUtil.formaterMontant(fournisseur.getStatistiques().getRevenuTotalEncaisse()) + ")");

        boolean integriteOk = fournisseur.integriteIdentifiantsValide();
        lblIntegrite.getStyleClass().setAll("badge", integriteOk ? "badge-success" : "badge-danger");
        lblIntegrite.setText(integriteOk ? "Conforme" : "Anomalie détectée");

        boolean sessionVide = fournisseur.estVide();
        btnChargerDemo.setDisable(!sessionVide);
        btnReinitialiser.setDisable(false);
    }

    private void ajouterLigneCompteur(String libelle, Object valeur) {
        Label ligne = new Label("• " + libelle + " : " + valeur);
        ligne.getStyleClass().add("label-note");
        ligne.setWrapText(true);
        boiteCompteursSession.getChildren().add(ligne);
    }

    @FXML
    private void chargerDemonstration() {
        if (fournisseur == null) {
            return;
        }
        if (!fournisseur.estVide()) {
            ComposantsUi.afficherBanniere(lblBandeauAPropos,
                    "Le chargement de démonstration nécessite une session vide. Utilisez d'abord « Réinitialiser la session ».",
                    false);
            return;
        }
        boolean ok = DialoguesCommuns.confirmer(
                "Charger la démonstration",
                "Charger le jeu de données de démonstration ?\n\n"
                        + "Il créera 7 abonnés (particuliers et entreprises), 10 abonnements et des consommations, "
                        + "factures et paiements sur les 3 derniers mois. Le mois courant restera libre pour vos propres saisies.",
                "Oui, charger", fenetre());
        if (!ok) {
            return;
        }
        try {
            fournisseur.chargerDonneesDemonstration();
            rafraichir();
            ComposantsUi.afficherBanniere(lblBandeauAPropos,
                    "Les données de démonstration ont été chargées avec succès. Consultez le tableau de bord !", true);
        } catch (Exception e) {
            ComposantsUi.afficherBanniere(lblBandeauAPropos, e.getMessage(), false);
        }
    }

    @FXML
    private void reinitialiserSession() {
        if (fournisseur == null) {
            return;
        }
        boolean ok = DialoguesCommuns.confirmer(
                "Réinitialiser la session",
                "Voulez-vous vraiment effacer TOUTES les données de la session en mémoire ?\n\n"
                        + "Seront supprimés définitivement : abonnés, abonnements, consommations, factures et paiements.\n"
                        + "Les 4 tarifs seront rétablis à leurs valeurs initiales (50 / 80 / 10 / 15 DA).\n\n"
                        + "Cette action est irréversible (aucune sauvegarde sur disque).",
                "Oui, tout effacer", fenetre());
        if (!ok) {
            return;
        }
        fournisseur.reinitialiserDonnees();
        rafraichir();
        ComposantsUi.afficherBanniere(lblBandeauAPropos,
                "La session a été entièrement réinitialisée. Les tarifs initiaux (50 / 80 / 10 / 15 DA) sont rétablis.", true);
    }

    @FXML
    private void verifierPOO() {
        try {
            boolean succes = DemonstrationOOP.executer();
            if (succes) {
                ComposantsUi.afficherBanniere(lblBandeauAPropos,
                        "Vérification POO et 10 scénarios métier exécutés avec succès (18/18 vérifications réussies). "
                                + "Consultez la console pour le détail ligne par ligne. Votre session est inchangée.", true);
                DialoguesCommuns.information("Vérification POO réussie",
                        "La démonstration POO et les 10 scénarios de la spécification se sont terminés sans erreur.\n"
                                + "Les résultats détaillés ([OK] ...) ont été affichés dans la console.\n\n"
                                + "Vos données de session n'ont pas été modifiées.", fenetre());
            } else {
                ComposantsUi.afficherBanniere(lblBandeauAPropos,
                        "Au moins une vérification a échoué. Consultez la console pour plus de détails.", false);
            }
        } catch (Exception e) {
            ComposantsUi.afficherBanniere(lblBandeauAPropos,
                    "Erreur pendant la démonstration : " + e.getMessage(), false);
        }
    }

    @FXML
    private void allerAuTableauDeBord() {
        if (navigateur != null) {
            navigateur.accept("dashboard");
        }
    }

    @FXML
    private void allerAuxFactures() {
        if (navigateur != null) {
            navigateur.accept("factures");
        }
    }

    private javafx.stage.Window fenetre() {
        return DialoguesCommuns.fenetreDe(racine);
    }
}
