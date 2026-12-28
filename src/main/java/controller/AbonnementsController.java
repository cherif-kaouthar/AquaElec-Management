package controller;

import enums.TypeService;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import model.Abonnement;
import service.Fournisseur;
import util.ComboBoxUtil;
import util.FormatUtil;
import view.ComposantsUi;
import view.DialoguesCommuns;
import view.DialoguesFormulaires;
import view.Icones;

import java.util.ArrayList;
import java.util.Arrays;

/**
 * Contrôleur de la page Abonnements : création limitée à 1 Eau + 1 Électricité par abonné,
 * héritage de l'adresse, modification, activation / désactivation, suppression sans historique.
 */
public class AbonnementsController implements PageControleur {

    @FXML
    private VBox racine;
    @FXML
    private Label lblBandeauRetour;
    @FXML
    private Label lblResume;
    @FXML
    private Button btnAjouter;
    @FXML
    private Button btnReinitialiser;
    @FXML
    private TextField tfRecherche;
    @FXML
    private ComboBox<TypeService> cbService;
    @FXML
    private ComboBox<Boolean> cbStatut;
    @FXML
    private TableView<Abonnement> tableAbonnements;

    private Fournisseur fournisseur;
    private boolean initialise = false;

    public AbonnementsController() {
        // Constructeur public sans argument requis par FXMLLoader
    }

    @Override
    public void setFournisseur(Fournisseur fournisseur) {
        this.fournisseur = fournisseur;
    }

    private void initialiserControles() {
        if (initialise) {
            return;
        }
        initialise = true;

        Icones.surBouton(btnAjouter, "plus", 16);
        Icones.surBouton(btnReinitialiser, "refresh", 15);
        ComposantsUi.masquerBanniere(lblBandeauRetour);

        ComboBoxUtil.configurer(cbService, ComboBoxUtil::libelleTypeService);
        cbService.getItems().setAll(ComboBoxUtil.listeAvecNull(null, TypeService.values()));
        cbService.setValue(null);

        ComboBoxUtil.configurer(cbStatut, b -> b == null ? "Tous les statuts" : (b ? "Actifs uniquement" : "Inactifs uniquement"));
        cbStatut.getItems().setAll(ComboBoxUtil.listeAvecNull(null, Boolean.TRUE, Boolean.FALSE));
        cbStatut.setValue(null);

        ComposantsUi.styliserTableau(tableAbonnements,
                "Aucun abonnement ne correspond aux critères.\nCréez un abonnement pour un abonné actif.");

        tableAbonnements.getColumns().add(ComposantsUi.colonneTexte("N° abonnement",
                Abonnement::getNumero, 115, "CENTER_LEFT"));
        tableAbonnements.getColumns().add(ComposantsUi.colonneTexte("Abonné",
                a -> a.getAbonne().getNomComplet(), 145, "CENTER_LEFT"));
        tableAbonnements.getColumns().add(ComposantsUi.colonneBadge("Catégorie",
                a -> ComposantsUi.badgeCategorie(a.getAbonne().getCategorieAbonne()), 100));
        tableAbonnements.getColumns().add(ComposantsUi.colonneBadge("Service",
                a -> ComposantsUi.badgeService(a.getTypeService()), 105));
        tableAbonnements.getColumns().add(ComposantsUi.colonneTexte("Adresse (héritée)",
                Abonnement::getAdresse, 165, "CENTER_LEFT"));
        tableAbonnements.getColumns().add(ComposantsUi.colonneTexte("Création",
                a -> FormatUtil.formaterDate(a.getDateCreation()), 100, "CENTER"));
        tableAbonnements.getColumns().add(ComposantsUi.colonneTexte("Consommations",
                a -> String.valueOf(a.getNombreConsommations()), 110, "CENTER"));
        tableAbonnements.getColumns().add(ComposantsUi.colonneBadge("Statut",
                a -> ComposantsUi.badgeActif(a.isActif()), 85));
        tableAbonnements.getColumns().add(ComposantsUi.colonneActions("Actions", this::creerBoutonsAction, 175));

        tfRecherche.textProperty().addListener((obs, o, n) -> rafraichirTableau());
        cbService.valueProperty().addListener((obs, o, n) -> rafraichirTableau());
        cbStatut.valueProperty().addListener((obs, o, n) -> rafraichirTableau());

        tableAbonnements.setRowFactory(tv -> {
            TableRow<Abonnement> ligne = new TableRow<>();
            ligne.setOnMouseClicked(e -> {
                if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2 && !ligne.isEmpty()) {
                    ouvrirDetails(ligne.getItem());
                }
            });
            return ligne;
        });
    }

    private ArrayList<Node> creerBoutonsAction(Abonnement a) {
        Button btnVoir = Icones.boutonIcone("eye", "Voir l'historique de l'abonnement", "action-info");
        btnVoir.setOnAction(e -> ouvrirDetails(a));

        Button btnModifier = Icones.boutonIcone("edit", "Modifier l'abonnement", "action-edit");
        btnModifier.setOnAction(e -> modifierAbonnement(a));

        Button btnEtat = Icones.boutonIcone(a.isActif() ? "ban" : "check",
                a.isActif() ? "Désactiver l'abonnement" : "Réactiver l'abonnement",
                a.isActif() ? "action-danger" : "action-success");
        btnEtat.setOnAction(e -> basculerStatut(a));

        Button btnSupprimer = Icones.boutonIcone("trash", "Supprimer (uniquement sans historique)", "action-danger");
        btnSupprimer.setOnAction(e -> supprimerAbonnement(a));

        return new ArrayList<>(Arrays.asList(btnVoir, btnModifier, btnEtat, btnSupprimer));
    }

    @Override
    public void rafraichir() {
        initialiserControles();
        rafraichirTableau();
    }

    private void rafraichirTableau() {
        if (fournisseur == null || tableAbonnements == null || !initialise) {
            return;
        }
        ArrayList<Abonnement> resultat = fournisseur.rechercherAbonnements(
                tfRecherche.getText(), cbService.getValue(), cbStatut.getValue());
        tableAbonnements.getItems().setAll(resultat);
        lblResume.setText(resultat.size() + " abonnement(s) affiché(s) sur " + fournisseur.getAbonnements().size());
    }

    private Window fenetre() {
        return DialoguesCommuns.fenetreDe(racine);
    }

    private void ouvrirDetails(Abonnement abonnement) {
        if (abonnement != null) {
            DialoguesFormulaires.afficherDetailsAbonnement(abonnement, fournisseur, fenetre());
            rafraichirTableau();
        }
    }

    @FXML
    private void ajouterAbonnement() {
        boolean ok = DialoguesFormulaires.afficherFormulaireAbonnement(fournisseur, null, fenetre());
        if (ok) {
            ComposantsUi.afficherBanniere(lblBandeauRetour, "Abonnement créé avec succès.", true);
            rafraichirTableau();
        }
    }

    private void modifierAbonnement(Abonnement abonnement) {
        boolean ok = DialoguesFormulaires.afficherFormulaireAbonnement(fournisseur, abonnement, fenetre());
        if (ok) {
            ComposantsUi.afficherBanniere(lblBandeauRetour,
                    "L'abonnement " + abonnement.getNumero() + " a été mis à jour.", true);
            rafraichirTableau();
        }
    }

    private void basculerStatut(Abonnement abonnement) {
        try {
            if (abonnement.isActif()) {
                fournisseur.desactiverAbonnement(abonnement);
                ComposantsUi.afficherBanniere(lblBandeauRetour,
                        "L'abonnement " + abonnement.getNumero() + " est désactivé. "
                                + "Il conserve son type de service et son historique.", true);
            } else {
                fournisseur.reactiverAbonnement(abonnement);
                ComposantsUi.afficherBanniere(lblBandeauRetour,
                        "L'abonnement " + abonnement.getNumero() + " a été réactivé.", true);
            }
            rafraichirTableau();
        } catch (Exception e) {
            ComposantsUi.afficherBanniere(lblBandeauRetour, e.getMessage(), false);
        }
    }

    private void supprimerAbonnement(Abonnement abonnement) {
        boolean confirme = DialoguesCommuns.confirmer(
                "Confirmer la suppression",
                "Supprimer définitivement l'abonnement " + abonnement.getNumero() + " ("
                        + abonnement.getTypeService().getLibelle() + ") de "
                        + abonnement.getAbonne().getNomComplet() + " ?\n\n"
                        + "La suppression est refusée dès qu'une consommation ou une facture existe.",
                "Oui, supprimer", fenetre());
        if (!confirme) {
            return;
        }
        try {
            fournisseur.supprimerAbonnement(abonnement);
            ComposantsUi.afficherBanniere(lblBandeauRetour,
                    "L'abonnement " + abonnement.getNumero() + " a été supprimé.", true);
        } catch (Exception e) {
            ComposantsUi.afficherBanniere(lblBandeauRetour, e.getMessage(), false);
            DialoguesCommuns.avertissement("Suppression impossible", e.getMessage(), fenetre());
        }
        rafraichirTableau();
    }

    @FXML
    private void reinitialiserFiltres() {
        tfRecherche.clear();
        cbService.setValue(null);
        cbStatut.setValue(null);
        ComposantsUi.masquerBanniere(lblBandeauRetour);
        rafraichirTableau();
    }
}
