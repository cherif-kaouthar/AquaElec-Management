package controller;

import enums.ModePaiement;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import model.Paiement;
import service.Fournisseur;
import util.ComboBoxUtil;
import util.FormatUtil;
import view.ComposantsUi;
import view.DialoguesCommuns;
import view.Icones;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TreeSet;

/**
 * Contrôleur de la page Paiements : consultation filtrée de l'historique des règlements,
 * statistiques par mode de paiement, accès au paiement confirmé et aperçu de la facture réglée.
 * Conformément aux règles métier, aucune modification ni suppression de paiement n'est proposée.
 */
public class PaiementsController implements PageControleur {

    @FXML
    private VBox racine;
    @FXML
    private HBox boiteKpiPaiements;
    @FXML
    private Label lblBandeauRetour;
    @FXML
    private Button btnPayerFacture;
    @FXML
    private Button btnReinitialiser;
    @FXML
    private Label lblResumePaiements;
    @FXML
    private TextField tfRecherche;
    @FXML
    private ComboBox<ModePaiement> cbMode;
    @FXML
    private ComboBox<YearMonth> cbMoisPaiement;
    @FXML
    private TableView<Paiement> tablePaiements;

    private Fournisseur fournisseur;
    private boolean initialise = false;

    public PaiementsController() {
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

        Icones.surBouton(btnPayerFacture, "money", 16);
        Icones.surBouton(btnReinitialiser, "refresh", 14);
        ComposantsUi.masquerBanniere(lblBandeauRetour);

        ComboBoxUtil.configurer(cbMode, ComboBoxUtil::libelleModePaiement);
        cbMode.getItems().setAll(ComboBoxUtil.listeAvecNull(null, ModePaiement.values()));
        cbMode.setValue(null);

        ComboBoxUtil.configurer(cbMoisPaiement, mois -> mois == null
                ? "Tous les mois de paiement" : FormatUtil.formaterPeriode(mois));

        mettreAJourMoisPaiement();

        tfRecherche.textProperty().addListener((obs, o, n) -> rafraichirTableauEtKpis());
        cbMode.valueProperty().addListener((obs, o, n) -> rafraichirTableauEtKpis());
        cbMoisPaiement.valueProperty().addListener((obs, o, n) -> rafraichirTableauEtKpis());

        ComposantsUi.styliserTableau(tablePaiements,
                "Aucun paiement enregistré pour ces critères.\nUtilisez le bouton « Encaisser une facture en attente » pour régler une facture.");

        tablePaiements.getColumns().add(ComposantsUi.colonneTexte("N° paiement",
                p -> "PAY-" + String.format(java.util.Locale.ROOT, "%03d", p.getId()), 95, "CENTER"));
        tablePaiements.getColumns().add(ComposantsUi.colonneTexte("N° facture",
                p -> p.getFacture().getNumero(), 125, "CENTER_LEFT"));
        tablePaiements.getColumns().add(ComposantsUi.colonneTexte("Abonné",
                p -> p.getFacture().getAbonnement().getAbonne().getNomComplet(), 165, "CENTER_LEFT"));
        tablePaiements.getColumns().add(ComposantsUi.colonneBadge("Service",
                p -> ComposantsUi.badgeService(p.getFacture().getTypeService()), 105));
        tablePaiements.getColumns().add(ComposantsUi.colonneTexte("Date de paiement",
                p -> FormatUtil.formaterDate(p.getDatePaiement()), 120, "CENTER"));
        tablePaiements.getColumns().add(ComposantsUi.colonneTexte("Mode de paiement",
                Paiement::getLibelleMode, 140, "CENTER_LEFT"));
        tablePaiements.getColumns().add(ComposantsUi.colonneTexte("Montant réglé",
                p -> FormatUtil.formaterMontant(p.getMontant()), 130, "CENTER_RIGHT"));
        tablePaiements.getColumns().add(ComposantsUi.colonneBadge("Facture",
                p -> ComposantsUi.badgeStatutFacture(p.getFacture().getStatut()), 95));
        tablePaiements.getColumns().add(ComposantsUi.colonneActions("Facture", this::creerBoutonsPaiement, 90));

        tablePaiements.setRowFactory(tv -> {
            TableRow<Paiement> ligne = new TableRow<>();
            ligne.setOnMouseClicked(e -> {
                if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2 && !ligne.isEmpty()) {
                    ouvrirFacture(ligne.getItem());
                }
            });
            return ligne;
        });
    }

    private ArrayList<Node> creerBoutonsPaiement(Paiement p) {
        Button btnVoir = Icones.boutonIcone("eye", "Consulter la facture réglée", "action-info");
        btnVoir.setOnAction(e -> ouvrirFacture(p));
        return new ArrayList<>(Collections.singletonList(btnVoir));
    }

    private void ouvrirFacture(Paiement p) {
        if (p != null && p.getFacture() != null) {
            DialoguesCommuns.creerDialogueDetailsFacture(
                    p.getFacture(), fournisseur, fenetre(), this::rafraichir).show();
        }
    }

    private void mettreAJourMoisPaiement() {
        YearMonth ancien = cbMoisPaiement.getValue();
        TreeSet<YearMonth> ensemble = new TreeSet<>(Collections.reverseOrder());
        for (Paiement p : fournisseur.getPaiements()) {
            if (p.getDatePaiement() != null) {
                ensemble.add(YearMonth.from(p.getDatePaiement()));
            }
        }
        List<YearMonth> mois = new ArrayList<>(ensemble);
        cbMoisPaiement.getItems().setAll(ComboBoxUtil.listeAvecNull(null, mois));
        cbMoisPaiement.setValue(ancien != null && mois.contains(ancien) ? ancien : null);
    }

    @Override
    public void rafraichir() {
        initialiserControles();
        mettreAJourMoisPaiement();
        rafraichirTableauEtKpis();
    }

    private void rafraichirTableauEtKpis() {
        if (fournisseur == null || tablePaiements == null || !initialise) {
            return;
        }
        ArrayList<Paiement> resultat = fournisseur.rechercherPaiements(
                tfRecherche.getText(), cbMode.getValue(), cbMoisPaiement.getValue());
        Collections.reverse(resultat);
        tablePaiements.getItems().setAll(resultat);

        BigDecimal total = BigDecimal.ZERO;
        BigDecimal especes = BigDecimal.ZERO;
        BigDecimal carte = BigDecimal.ZERO;
        BigDecimal virement = BigDecimal.ZERO;

        for (Paiement p : resultat) {
            BigDecimal montant = BigDecimal.valueOf(p.getMontant());
            total = total.add(montant);
            if (p.getMode() == ModePaiement.ESPECES) {
                especes = especes.add(montant);
            } else if (p.getMode() == ModePaiement.CARTE_BANCAIRE) {
                carte = carte.add(montant);
            } else if (p.getMode() == ModePaiement.VIREMENT_BANCAIRE) {
                virement = virement.add(montant);
            }
        }

        boiteKpiPaiements.getChildren().setAll(
                ComposantsUi.creerCarteKpi("Total encaissé (filtré)",
                        FormatUtil.formaterMontant(total.doubleValue()),
                        resultat.size() + " paiement(s) affiché(s)",
                        ComposantsUi.COULEUR_SUCCES, "money"),
                ComposantsUi.creerCarteKpi("Espèces",
                        FormatUtil.formaterMontantSansDevise(especes.doubleValue()) + " DA",
                        compteurMode(resultat, ModePaiement.ESPECES) + " règlement(s)",
                        ComposantsUi.COULEUR_AQUA, "money"),
                ComposantsUi.creerCarteKpi("Carte bancaire",
                        FormatUtil.formaterMontantSansDevise(carte.doubleValue()) + " DA",
                        compteurMode(resultat, ModePaiement.CARTE_BANCAIRE) + " règlement(s)",
                        ComposantsUi.COULEUR_BLEU, "card"),
                ComposantsUi.creerCarteKpi("Virement bancaire",
                        FormatUtil.formaterMontantSansDevise(virement.doubleValue()) + " DA",
                        compteurMode(resultat, ModePaiement.VIREMENT_BANCAIRE) + " règlement(s)",
                        ComposantsUi.COULEUR_VERT_AQUA, "card")
        );

        lblResumePaiements.setText(resultat.size() + " paiement(s) sur "
                + fournisseur.getPaiements().size() + " • Total : "
                + FormatUtil.formaterMontant(total.doubleValue()));
    }

    private long compteurMode(List<Paiement> liste, ModePaiement mode) {
        return liste.stream().filter(p -> p.getMode() == mode).count();
    }

    @FXML
    private void payerUneFacture() {
        DialoguesCommuns.ouvrirSelectionFactureAPayer(fournisseur, fenetre(), this::rafraichir);
        rafraichir();
    }

    @FXML
    private void reinitialiserFiltres() {
        tfRecherche.clear();
        cbMode.setValue(null);
        cbMoisPaiement.setValue(null);
        ComposantsUi.masquerBanniere(lblBandeauRetour);
        rafraichirTableauEtKpis();
    }

    private Window fenetre() {
        return DialoguesCommuns.fenetreDe(racine);
    }
}
