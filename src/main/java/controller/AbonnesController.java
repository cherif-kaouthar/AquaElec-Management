package controller;

import enums.CategorieAbonne;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import model.Abonne;
import service.Fournisseur;
import util.ComboBoxUtil;
import view.ComposantsUi;
import view.DialoguesCommuns;
import view.DialoguesFormulaires;
import view.Icones;

import java.util.ArrayList;

/**
 * Contrôleur de la page Abonnés : liste filtrable, ajout, modification, fiche de détails,
 * activation / désactivation et suppression protégée contre l'historique.
 */
public class AbonnesController implements PageControleur {

    @FXML
    private VBox racine;
    @FXML
    private javafx.scene.control.Label lblBandeauRetour;
    @FXML
    private javafx.scene.control.Label lblResume;
    @FXML
    private Button btnAjouter;
    @FXML
    private Button btnReinitialiser;
    @FXML
    private TextField tfRecherche;
    @FXML
    private ComboBox<CategorieAbonne> cbCategorie;
    @FXML
    private ComboBox<Boolean> cbStatut;
    @FXML
    private TableView<Abonne> tableAbonnes;

    private Fournisseur fournisseur;
    private boolean initialise = false;

    public AbonnesController() {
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

        ComboBoxUtil.configurer(cbCategorie, ComboBoxUtil::libelleCategorie);
        cbCategorie.getItems().setAll(ComboBoxUtil.listeAvecNull(null, CategorieAbonne.values()));
        cbCategorie.setValue(null);

        ComboBoxUtil.configurer(cbStatut, b -> b == null ? "Tous les statuts" : (b ? "Actifs uniquement" : "Inactifs uniquement"));
        cbStatut.getItems().setAll(ComboBoxUtil.listeAvecNull(null, Boolean.TRUE, Boolean.FALSE));
        cbStatut.setValue(null);

        ComposantsUi.styliserTableau(tableAbonnes,
                "Aucun abonné ne correspond aux critères.\nCliquez sur « Nouvel abonné » ou chargez la démonstration depuis le Tableau de bord.");

        tableAbonnes.getColumns().add(ComposantsUi.colonneTexte("ID",
                a -> "#" + a.getId(), 55, "CENTER"));
        tableAbonnes.getColumns().add(ComposantsUi.colonneTexte("Nom",
                Abonne::getNom, 110, "CENTER_LEFT"));
        tableAbonnes.getColumns().add(ComposantsUi.colonneTexte("Prénom / Raison sociale",
                Abonne::getInformationSpecifique, 130, "CENTER_LEFT"));
        tableAbonnes.getColumns().add(ComposantsUi.colonneBadge("Catégorie",
                a -> ComposantsUi.badgeCategorie(a.getCategorieAbonne()), 105));
        tableAbonnes.getColumns().add(ComposantsUi.colonneTexte("Adresse",
                Abonne::getAdresse, 150, "CENTER_LEFT"));
        tableAbonnes.getColumns().add(ComposantsUi.colonneTexte("Téléphone",
                Abonne::getTelephone, 110, "CENTER_LEFT"));
        tableAbonnes.getColumns().add(ComposantsUi.colonneTexte("Email",
                Abonne::getEmail, 165, "CENTER_LEFT"));
        tableAbonnes.getColumns().add(ComposantsUi.colonneBadge("Statut",
                a -> ComposantsUi.badgeActif(a.isActif()), 90));
        tableAbonnes.getColumns().add(ComposantsUi.colonneActions("Actions", this::creerBoutonsAction, 170));

        tfRecherche.textProperty().addListener((obs, o, n) -> rafraichirTableau());
        cbCategorie.valueProperty().addListener((obs, o, n) -> rafraichirTableau());
        cbStatut.valueProperty().addListener((obs, o, n) -> rafraichirTableau());

        tableAbonnes.setRowFactory(tv -> {
            TableRow<Abonne> ligne = new TableRow<>();
            ligne.setOnMouseClicked(e -> {
                if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2 && !ligne.isEmpty()) {
                    ouvrirDetails(ligne.getItem());
                }
            });
            return ligne;
        });
    }

    private ArrayList<javafx.scene.Node> creerBoutonsAction(Abonne a) {
        Button btnVoir = Icones.boutonIcone("eye", "Voir la fiche de l'abonné", "action-info");
        btnVoir.setOnAction(e -> ouvrirDetails(a));

        Button btnModifier = Icones.boutonIcone("edit", "Modifier l'abonné", "action-edit");
        btnModifier.setOnAction(e -> modifierAbonne(a));

        Button btnEtat = Icones.boutonIcone(a.isActif() ? "ban" : "check",
                a.isActif() ? "Désactiver l'abonné" : "Réactiver l'abonné",
                a.isActif() ? "action-danger" : "action-success");
        btnEtat.setOnAction(e -> basculerStatut(a));

        Button btnSupprimer = Icones.boutonIcone("trash", "Supprimer l'abonné (sans historique)", "action-danger");
        btnSupprimer.setOnAction(e -> supprimerAbonne(a));

        return new ArrayList<>(java.util.Arrays.asList(btnVoir, btnModifier, btnEtat, btnSupprimer));
    }

    @Override
    public void rafraichir() {
        initialiserControles();
        rafraichirTableau();
    }

    private void rafraichirTableau() {
        if (fournisseur == null || tableAbonnes == null || !initialise) {
            return;
        }
        ArrayList<Abonne> resultat = fournisseur.rechercherAbonnes(
                tfRecherche.getText(), cbCategorie.getValue(), cbStatut.getValue());
        tableAbonnes.getItems().setAll(resultat);
        lblResume.setText(resultat.size() + " abonné(s) affiché(s) sur " + fournisseur.getAbonnes().size());
    }

    private Window fenetre() {
        return DialoguesCommuns.fenetreDe(racine);
    }

    private void ouvrirDetails(Abonne abonne) {
        if (abonne != null) {
            DialoguesFormulaires.afficherDetailsAbonne(abonne, fournisseur, fenetre());
            rafraichirTableau();
        }
    }

    @FXML
    private void ajouterAbonne() {
        boolean ok = DialoguesFormulaires.afficherFormulaireAbonne(fournisseur, null, fenetre());
        if (ok) {
            ComposantsUi.afficherBanniere(lblBandeauRetour, "Abonné ajouté avec succès.", true);
            rafraichirTableau();
        }
    }

    private void modifierAbonne(Abonne abonne) {
        boolean ok = DialoguesFormulaires.afficherFormulaireAbonne(fournisseur, abonne, fenetre());
        if (ok) {
            ComposantsUi.afficherBanniere(lblBandeauRetour,
                    "Les informations de l'abonné ont été mises à jour.", true);
            rafraichirTableau();
        }
    }

    private void basculerStatut(Abonne abonne) {
        try {
            if (abonne.isActif()) {
                fournisseur.desactiverAbonne(abonne);
                ComposantsUi.afficherBanniere(lblBandeauRetour,
                        abonne.getNomComplet() + " est désormais inactif. Son historique est conservé.", true);
            } else {
                fournisseur.reactiverAbonne(abonne);
                ComposantsUi.afficherBanniere(lblBandeauRetour,
                        abonne.getNomComplet() + " a été réactivé.", true);
            }
            rafraichirTableau();
        } catch (Exception e) {
            ComposantsUi.afficherBanniere(lblBandeauRetour, e.getMessage(), false);
        }
    }

    private void supprimerAbonne(Abonne abonne) {
        boolean confirme = DialoguesCommuns.confirmer(
                "Confirmer la suppression",
                "Voulez-vous vraiment supprimer définitivement l'abonné « "
                        + abonne.getNomComplet() + " » (ID #" + abonne.getId() + ") ?\n\n"
                        + "Cette action est possible uniquement s'il ne possède aucun abonnement, "
                        + "aucune facture et aucun paiement.",
                "Oui, supprimer", fenetre());
        if (!confirme) {
            return;
        }
        try {
            fournisseur.supprimerAbonne(abonne);
            ComposantsUi.afficherBanniere(lblBandeauRetour,
                    "L'abonné " + abonne.getNomComplet() + " a été supprimé.", true);
        } catch (Exception e) {
            ComposantsUi.afficherBanniere(lblBandeauRetour, e.getMessage(), false);
            DialoguesCommuns.avertissement("Suppression impossible", e.getMessage(), fenetre());
        }
        rafraichirTableau();
    }

    @FXML
    private void reinitialiserFiltres() {
        tfRecherche.clear();
        cbCategorie.setValue(null);
        cbStatut.setValue(null);
        ComposantsUi.masquerBanniere(lblBandeauRetour);
        rafraichirTableau();
    }
}
