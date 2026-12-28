package controller;

import enums.StatutFacture;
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
import model.Abonne;
import model.Facture;
import service.Fournisseur;
import util.ComboBoxUtil;
import util.FormatUtil;
import view.ComposantsUi;
import view.DialoguesCommuns;
import view.Icones;
import view.ImpressionService;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Contrôleur de la page Factures : recherche multicritère, résumés financiers dynamiques,
 * aperçu détaillé, paiement confirmé, impression et export PDF. Les factures payées sont protégées.
 */
public class FacturesController implements PageControleur {

    @FXML
    private VBox racine;
    @FXML
    private Label lblBandeauRetour;
    @FXML
    private Label lblNbFactures;
    @FXML
    private Label lblMontantTotal;
    @FXML
    private Label lblMontantPaye;
    @FXML
    private Label lblMontantImpaye;
    @FXML
    private TextField tfRecherche;
    @FXML
    private ComboBox<StatutFacture> cbStatut;
    @FXML
    private ComboBox<TypeService> cbService;
    @FXML
    private ComboBox<YearMonth> cbPeriode;
    @FXML
    private ComboBox<Abonne> cbAbonne;
    @FXML
    private Button btnReinitialiser;
    @FXML
    private Button btnPayerEnAttente;
    @FXML
    private Button btnVoirSelection;
    @FXML
    private Button btnPayerSelection;
    @FXML
    private Button btnPdfSelection;
    @FXML
    private Button btnPrintSelection;
    @FXML
    private TableView<Facture> tableFactures;

    private Fournisseur fournisseur;
    private boolean initialise = false;

    public FacturesController() {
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

        Icones.surBouton(btnReinitialiser, "refresh", 14);
        Icones.surBouton(btnPayerEnAttente, "money", 16);
        Icones.surBouton(btnVoirSelection, "eye", 15);
        Icones.surBouton(btnPayerSelection, "money", 15);
        Icones.surBouton(btnPdfSelection, "pdf", 15);
        Icones.surBouton(btnPrintSelection, "print", 15);
        ComposantsUi.masquerBanniere(lblBandeauRetour);

        ComboBoxUtil.configurer(cbStatut, ComboBoxUtil::libelleStatutFacture);
        cbStatut.getItems().setAll(ComboBoxUtil.listeAvecNull(null, StatutFacture.values()));
        cbStatut.setValue(null);

        ComboBoxUtil.configurer(cbService, ComboBoxUtil::libelleTypeService);
        cbService.getItems().setAll(ComboBoxUtil.listeAvecNull(null, TypeService.values()));
        cbService.setValue(null);

        ComboBoxUtil.configurer(cbPeriode, ComboBoxUtil::libellePeriode);
        ComboBoxUtil.configurer(cbAbonne, ComboBoxUtil::libelleAbonne);

        mettreAJourListesDeroulantes();

        tfRecherche.textProperty().addListener((obs, o, n) -> rafraichirTableau());
        cbStatut.valueProperty().addListener((obs, o, n) -> rafraichirTableau());
        cbService.valueProperty().addListener((obs, o, n) -> rafraichirTableau());
        cbPeriode.valueProperty().addListener((obs, o, n) -> rafraichirTableau());
        cbAbonne.valueProperty().addListener((obs, o, n) -> rafraichirTableau());

        ComposantsUi.styliserTableau(tableFactures,
                "Aucune facture ne correspond aux critères.\nLes factures sont créées automatiquement lors de la saisie d'une consommation.");

        tableFactures.getColumns().add(ComposantsUi.colonneTexte("N° facture",
                Facture::getNumero, 112, "CENTER_LEFT"));
        tableFactures.getColumns().add(ComposantsUi.colonneTexte("Abonné",
                f -> f.getAbonnement().getAbonne().getNomComplet(), 135, "CENTER_LEFT"));
        tableFactures.getColumns().add(ComposantsUi.colonneBadge("Service",
                f -> ComposantsUi.badgeService(f.getTypeService()), 95));
        tableFactures.getColumns().add(ComposantsUi.colonneTexte("Période",
                f -> FormatUtil.formaterPeriode(f.getPeriode()), 108, "CENTER_LEFT"));
        tableFactures.getColumns().add(ComposantsUi.colonneTexte("Quantité",
                f -> FormatUtil.formaterQuantite(f.getConsommation().getQuantite()) + " " + f.getUnite(),
                95, "CENTER_RIGHT"));
        tableFactures.getColumns().add(ComposantsUi.colonneTexte("Tarif appliqué",
                f -> FormatUtil.formaterTarifAvecUnite(f.getTarifApplique(), f.getTypeService()),
                118, "CENTER_RIGHT"));
        tableFactures.getColumns().add(ComposantsUi.colonneTexte("Montant",
                f -> FormatUtil.formaterMontant(f.getMontantTotal()), 105, "CENTER_RIGHT"));
        tableFactures.getColumns().add(ComposantsUi.colonneTexte("Émission",
                f -> FormatUtil.formaterDate(f.getDateEmission()), 92, "CENTER"));
        tableFactures.getColumns().add(ComposantsUi.colonneBadge("Statut",
                f -> ComposantsUi.badgeStatutFacture(f.getStatut()), 90));
        tableFactures.getColumns().add(ComposantsUi.colonneActions("Actions", this::creerBoutonsFacture, 155));

        tableFactures.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> majBoutonsSelection(n));

        tableFactures.setRowFactory(tv -> {
            TableRow<Facture> ligne = new TableRow<>();
            ligne.setOnMouseClicked(e -> {
                if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2 && !ligne.isEmpty()) {
                    ouvrirApercu(ligne.getItem());
                }
            });
            return ligne;
        });

        majBoutonsSelection(null);
    }

    private ArrayList<Node> creerBoutonsFacture(Facture f) {
        boolean payee = f.getStatut() == StatutFacture.PAYEE;

        Button btnVoir = Icones.boutonIcone("eye", "Aperçu de la facture", "action-info");
        btnVoir.setOnAction(e -> ouvrirApercu(f));

        Button btnPayer = Icones.boutonIcone(payee ? "check" : "money",
                payee ? "Facture déjà payée" : "Payer cette facture",
                payee ? "action-neutral" : "action-success");
        btnPayer.setDisable(payee);
        btnPayer.setOnAction(e -> payerFacture(f));

        Button btnPdf = Icones.boutonIcone("pdf", "Exporter en PDF", "action-success");
        btnPdf.setOnAction(e -> exporterPdf(f));

        Button btnPrint = Icones.boutonIcone("print", "Imprimer la facture", "action-edit");
        btnPrint.setOnAction(e -> ImpressionService.imprimer(f, fenetre()));

        return new ArrayList<>(Arrays.asList(btnVoir, btnPayer, btnPdf, btnPrint));
    }

    private void mettreAJourListesDeroulantes() {
        YearMonth anciennePeriode = cbPeriode.getValue();
        List<YearMonth> periodes = fournisseur.getPeriodesFacturationDisponibles();
        cbPeriode.getItems().setAll(ComboBoxUtil.listeAvecNull(null, periodes));
        cbPeriode.setValue(anciennePeriode != null && periodes.contains(anciennePeriode) ? anciennePeriode : null);

        Abonne ancienAbonne = cbAbonne.getValue();
        List<Abonne> abonnes = fournisseur.getAbonnes();
        cbAbonne.getItems().setAll(ComboBoxUtil.listeAvecNull(null, abonnes));
        cbAbonne.setValue(ancienAbonne != null && abonnes.contains(ancienAbonne) ? ancienAbonne : null);
    }

    @Override
    public void rafraichir() {
        initialiserControles();
        mettreAJourListesDeroulantes();
        rafraichirTableau();
    }

    private void rafraichirTableau() {
        if (fournisseur == null || tableFactures == null || !initialise) {
            return;
        }
        ArrayList<Facture> resultat = fournisseur.rechercherFactures(
                tfRecherche.getText(), cbStatut.getValue(), cbService.getValue(),
                cbPeriode.getValue(), cbAbonne.getValue());
        // Plus récentes en premier (ordre inverse d'émission)
        java.util.Collections.reverse(resultat);
        tableFactures.getItems().setAll(resultat);

        BigDecimal total = BigDecimal.ZERO;
        BigDecimal paye = BigDecimal.ZERO;
        BigDecimal impaye = BigDecimal.ZERO;
        for (Facture f : resultat) {
            BigDecimal m = BigDecimal.valueOf(f.getMontantTotal());
            total = total.add(m);
            if (f.getStatut() == StatutFacture.PAYEE) {
                paye = paye.add(m);
            } else {
                impaye = impaye.add(m);
            }
        }

        lblNbFactures.setText(resultat.size() + " facture(s) sur " + fournisseur.getFactures().size());
        lblMontantTotal.setText(FormatUtil.formaterMontant(total.doubleValue()));
        lblMontantPaye.setText(FormatUtil.formaterMontant(paye.doubleValue()));
        lblMontantImpaye.setText(FormatUtil.formaterMontant(impaye.doubleValue()));

        Facture selection = tableFactures.getSelectionModel().getSelectedItem();
        if (selection == null || !resultat.contains(selection)) {
            if (!resultat.isEmpty()) {
                tableFactures.getSelectionModel().select(0);
            } else {
                majBoutonsSelection(null);
            }
        } else {
            majBoutonsSelection(selection);
        }
    }

    private void majBoutonsSelection(Facture f) {
        btnVoirSelection.setDisable(f == null);
        btnPayerSelection.setDisable(f == null || f.getStatut() == StatutFacture.PAYEE);
        btnPdfSelection.setDisable(f == null);
        btnPrintSelection.setDisable(f == null);
    }

    private Facture selectionneeOuPremiere() {
        Facture f = tableFactures.getSelectionModel().getSelectedItem();
        return f != null ? f : (tableFactures.getItems().isEmpty() ? null : tableFactures.getItems().get(0));
    }

    private void ouvrirApercu(Facture f) {
        if (f != null) {
            DialoguesCommuns.creerDialogueDetailsFacture(
                    f, fournisseur, fenetre(), this::rafraichir).show();
        }
    }

    private void payerFacture(Facture f) {
        if (f == null) {
            return;
        }
        boolean paye = DialoguesCommuns.ouvrirDialoguePaiement(f, fournisseur, fenetre(), this::rafraichir);
        if (paye) {
            ComposantsUi.afficherBanniere(lblBandeauRetour,
                    "Le paiement de la facture " + f.getNumero() + " a été enregistré.", true);
        }
        rafraichirTableau();
    }

    private void exporterPdf(Facture f) {
        java.io.File produit = DialoguesCommuns.exporterPdfAvecChoix(f, fenetre());
        if (produit != null) {
            ComposantsUi.afficherBanniere(lblBandeauRetour,
                    "Facture exportée au format PDF : " + produit.getAbsolutePath(), true);
        }
    }

    private Window fenetre() {
        return DialoguesCommuns.fenetreDe(racine);
    }

    @FXML
    private void payerFactureEnAttente() {
        DialoguesCommuns.ouvrirSelectionFactureAPayer(fournisseur, fenetre(), this::rafraichir);
        rafraichirTableau();
    }

    @FXML
    private void voirFactureSelectionnee() {
        ouvrirApercu(selectionneeOuPremiere());
    }

    @FXML
    private void payerFactureSelectionnee() {
        payerFacture(selectionneeOuPremiere());
    }

    @FXML
    private void pdfFactureSelectionnee() {
        Facture f = selectionneeOuPremiere();
        if (f != null) {
            exporterPdf(f);
        }
    }

    @FXML
    private void imprimerFactureSelectionnee() {
        Facture f = selectionneeOuPremiere();
        if (f != null) {
            ImpressionService.imprimer(f, fenetre());
        }
    }

    @FXML
    private void reinitialiserFiltres() {
        tfRecherche.clear();
        cbStatut.setValue(null);
        cbService.setValue(null);
        cbPeriode.setValue(null);
        cbAbonne.setValue(null);
        ComposantsUi.masquerBanniere(lblBandeauRetour);
        rafraichirTableau();
    }

}
