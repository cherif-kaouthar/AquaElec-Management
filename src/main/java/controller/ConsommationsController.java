package controller;

import enums.TypeService;
import exceptions.ConsommationInvalideException;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import model.Abonne;
import model.Abonnement;
import model.Consommation;
import model.Facture;
import service.Fournisseur;
import util.ComboBoxUtil;
import util.FormatUtil;
import util.ValidationUtil;
import view.ComposantsUi;
import view.DialoguesCommuns;
import view.DialoguesFormulaires;
import view.Icones;
import view.PdfExportService;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Contrôleur de la page Consommations : saisie mensuelle avec aperçu du tarif et du montant en direct,
 * génération automatique de la facture, avertissements de doublon/inactivité et historique modifiable
 * uniquement pour les factures non payées.
 */
public class ConsommationsController implements PageControleur {

    @FXML
    private VBox racine;
    @FXML
    private Label lblBandeauSaisie;
    @FXML
    private ComboBox<Abonne> cbAbonne;
    @FXML
    private ComboBox<Abonnement> cbAbonnement;
    @FXML
    private ComboBox<Integer> cbMois;
    @FXML
    private Spinner<Integer> spAnnee;
    @FXML
    private TextField tfQuantite;
    @FXML
    private Label lblUnite;
    @FXML
    private DatePicker dpDateEmission;
    @FXML
    private Label lblTarifApplicable;
    @FXML
    private Label lblApercuMontant;
    @FXML
    private Label lblAlerteSaisie;
    @FXML
    private Button btnEnregistrer;
    @FXML
    private Button btnViderSaisie;
    @FXML
    private Label lblTarifsActuels;
    @FXML
    private Label lblResumeConso;
    @FXML
    private TextField tfRechercheConso;
    @FXML
    private ComboBox<TypeService> cbServiceFiltre;
    @FXML
    private ComboBox<YearMonth> cbPeriodeFiltre;
    @FXML
    private Button btnResetFiltresConso;
    @FXML
    private TableView<Consommation> tableConsommations;

    private Fournisseur fournisseur;
    private boolean initialise = false;

    public ConsommationsController() {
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

        Icones.surBouton(btnEnregistrer, "invoice", 16);
        Icones.surBouton(btnViderSaisie, "close", 14);
        Icones.surBouton(btnResetFiltresConso, "refresh", 14);
        ComposantsUi.masquerBanniere(lblBandeauSaisie);

        // Sélection abonné / abonnement
        ComboBoxUtil.configurer(cbAbonne, ComboBoxUtil::libelleAbonne);
        cbAbonne.getItems().setAll(fournisseur.getAbonnes());
        Abonne premierActif = cbAbonne.getItems().stream().filter(Abonne::isActif).findFirst().orElse(null);
        cbAbonne.setValue(premierActif != null ? premierActif : (cbAbonne.getItems().isEmpty() ? null : cbAbonne.getItems().get(0)));

        ComboBoxUtil.configurer(cbAbonnement, ComboBoxUtil::libelleAbonnement);
        cbAbonne.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> mettreAJourAbonnements(n));
        mettreAJourAbonnements(cbAbonne.getValue());

        // Mois et année
        cbMois.getItems().setAll(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12);
        ComboBoxUtil.configurer(cbMois, m -> m == null ? "" : FormatUtil.NOMS_MOIS_COMPLETS[m - 1]);
        cbMois.setValue(YearMonth.now().getMonthValue());

        spAnnee.setValueFactory(new javafx.scene.control.SpinnerValueFactory.IntegerSpinnerValueFactory(
                1900, 2999, YearMonth.now().getYear(), 1));

        dpDateEmission.setValue(LocalDate.now());

        // Listeners aperçu en direct
        cbAbonnement.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> majApercuSaisie());
        cbMois.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> majApercuSaisie());
        spAnnee.valueProperty().addListener((obs, o, n) -> majApercuSaisie());
        spAnnee.getEditor().textProperty().addListener((obs, o, n) -> majApercuSaisie());
        tfQuantite.textProperty().addListener((obs, o, n) -> majApercuSaisie());
        cbAbonne.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> majApercuSaisie());

        // Filtres historique
        ComboBoxUtil.configurer(cbServiceFiltre, ComboBoxUtil::libelleTypeService);
        cbServiceFiltre.getItems().setAll(ComboBoxUtil.listeAvecNull(null, TypeService.values()));
        cbServiceFiltre.setValue(null);

        ComboBoxUtil.configurer(cbPeriodeFiltre, ComboBoxUtil::libellePeriode);
        mettreAJourPeriodesDisponibles();

        tfRechercheConso.textProperty().addListener((obs, o, n) -> rafraichirTableau());
        cbServiceFiltre.valueProperty().addListener((obs, o, n) -> rafraichirTableau());
        cbPeriodeFiltre.valueProperty().addListener((obs, o, n) -> rafraichirTableau());

        // Tableau
        ComposantsUi.styliserTableau(tableConsommations,
                "Aucune consommation enregistrée.\nSaisissez une quantité ci-dessus pour générer automatiquement une facture.");

        tableConsommations.getColumns().add(ComposantsUi.colonneTexte("Période",
                c -> FormatUtil.formaterPeriode(c.getPeriode()), 120, "CENTER_LEFT"));
        tableConsommations.getColumns().add(ComposantsUi.colonneTexte("Abonné",
                c -> c.getAbonnement().getAbonne().getNomComplet(), 145, "CENTER_LEFT"));
        tableConsommations.getColumns().add(ComposantsUi.colonneTexte("N° abonnement",
                c -> c.getAbonnement().getNumero(), 110, "CENTER"));
        tableConsommations.getColumns().add(ComposantsUi.colonneBadge("Service",
                c -> ComposantsUi.badgeService(c.getTypeService()), 100));
        tableConsommations.getColumns().add(ComposantsUi.colonneTexte("Quantité",
                c -> FormatUtil.formaterQuantiteAvecUnite(c.getQuantite(), c.getTypeService()), 105, "CENTER_RIGHT"));
        tableConsommations.getColumns().add(ComposantsUi.colonneTexte("Tarif facturé",
                this::tarifDeLaFacture, 130, "CENTER_RIGHT"));
        tableConsommations.getColumns().add(ComposantsUi.colonneTexte("Facture",
                c -> {
                    Facture f = fournisseur.trouverFactureDe(c);
                    return f != null ? f.getNumero() : "—";
                }, 120, "CENTER"));
        tableConsommations.getColumns().add(ComposantsUi.colonneTexte("Montant",
                this::montantDeLaFacture, 115, "CENTER_RIGHT"));
        tableConsommations.getColumns().add(ComposantsUi.colonneBadge("Statut",
                this::statutDeLaFacture, 95));
        tableConsommations.getColumns().add(ComposantsUi.colonneActions("Actions", this::creerBoutonsConso, 130));

        tableConsommations.setRowFactory(tv -> {
            TableRow<Consommation> ligne = new TableRow<>();
            ligne.setOnMouseClicked(e -> {
                if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2 && !ligne.isEmpty()) {
                    Facture f = fournisseur.trouverFactureDe(ligne.getItem());
                    if (f != null) {
                        DialoguesCommuns.creerDialogueDetailsFacture(
                                f, fournisseur, fenetre(), this::rafraichir).show();
                    }
                }
            });
            return ligne;
        });
    }

    private String tarifDeLaFacture(Consommation c) {
        Facture f = fournisseur.trouverFactureDe(c);
        return f != null ? FormatUtil.formaterTarifAvecUnite(f.getTarifApplique(), f.getTypeService()) : "—";
    }

    private String montantDeLaFacture(Consommation c) {
        Facture f = fournisseur.trouverFactureDe(c);
        return f != null ? FormatUtil.formaterMontant(f.getMontantTotal()) : "—";
    }

    private Label statutDeLaFacture(Consommation c) {
        Facture f = fournisseur.trouverFactureDe(c);
        return f != null ? ComposantsUi.badgeStatutFacture(f.getStatut()) : ComposantsUi.badge("—", "neutral");
    }

    private ArrayList<Node> creerBoutonsConso(Consommation c) {
        Facture f = fournisseur.trouverFactureDe(c);
        boolean payee = f != null && f.isPayee();

        Button btnVoir = Icones.boutonIcone("eye", "Aperçu de la facture", "action-info");
        btnVoir.setOnAction(e -> {
            Facture fac = fournisseur.trouverFactureDe(c);
            if (fac != null) {
                DialoguesCommuns.creerDialogueDetailsFacture(
                        fac, fournisseur, fenetre(), this::rafraichir).show();
            }
        });

        Button btnModifier = Icones.boutonIcone("edit",
                payee ? "Facture payée : modification interdite" : "Modifier la quantité",
                payee ? "action-neutral" : "action-edit");
        btnModifier.setDisable(payee);
        btnModifier.setOnAction(e -> modifierConsommation(c));

        Button btnPdf = Icones.boutonIcone("pdf", "Exporter la facture en PDF", "action-success");
        btnPdf.setOnAction(e -> exporterPdf(c));

        return new ArrayList<>(Arrays.asList(btnVoir, btnModifier, btnPdf));
    }

    private void mettreAJourAbonnements(Abonne abonne) {
        Abonnement ancien = cbAbonnement.getValue();
        List<Abonnement> liste = abonne == null
                ? new ArrayList<>() : fournisseur.getAbonnementsDe(abonne);
        cbAbonnement.getItems().setAll(liste);
        if (ancien != null && liste.contains(ancien)) {
            cbAbonnement.setValue(ancien);
        } else {
            Abonnement premierActif = liste.stream().filter(Abonnement::isActif).findFirst().orElse(null);
            cbAbonnement.setValue(premierActif != null ? premierActif : (liste.isEmpty() ? null : liste.get(0)));
        }
        majApercuSaisie();
    }

    private void mettreAJourPeriodesDisponibles() {
        YearMonth ancienne = cbPeriodeFiltre.getValue();
        List<YearMonth> periodes = fournisseur.getPeriodesConsommationDisponibles();
        cbPeriodeFiltre.getItems().setAll(ComboBoxUtil.listeAvecNull(null, periodes));
        if (ancienne != null && periodes.contains(ancienne)) {
            cbPeriodeFiltre.setValue(ancienne);
        } else {
            cbPeriodeFiltre.setValue(null);
        }
    }

    private YearMonth periodeSaisie() {
        Integer mois = cbMois.getValue();
        Integer annee = lireAnneeSpinner();
        if (mois == null || annee == null || annee < 1900 || annee > 2999) {
            return null;
        }
        return YearMonth.of(annee, mois);
    }

    private Integer lireAnneeSpinner() {
        String texteEditeur = spAnnee.getEditor().getText();
        if (texteEditeur != null && !texteEditeur.trim().isEmpty()) {
            try {
                return Integer.parseInt(texteEditeur.trim());
            } catch (NumberFormatException ignore) {
                // Valeur non numérique : on retourne la valeur actuelle du modèle
            }
        }
        return spAnnee.getValue();
    }

    private void majApercuSaisie() {
        if (!initialise || fournisseur == null) {
            return;
        }
        Abonnement a = cbAbonnement.getValue();
        TypeService service = a != null ? a.getTypeService() : TypeService.EAU;
        lblUnite.setText(service.getUnite());

        if (a == null || a.getAbonne() == null) {
            lblTarifApplicable.setText("Sélectionnez un abonné et un abonnement.");
            lblApercuMontant.setText("Montant estimé : —");
            majAlerteSaisie();
            return;
        }

        double tarif = fournisseur.getGestionTarifs().getTarif(service, a.getAbonne());
        lblTarifApplicable.setText("Tarif applicable : " + FormatUtil.formaterTarifAvecUnite(tarif, service)
                + "  (" + service.getLibelle() + " — " + a.getAbonne().getCategorieAbonne().getLibelle() + ")");

        try {
            double q = ValidationUtil.analyserQuantiteConsommation(tfQuantite.getText());
            lblApercuMontant.setText("Montant estimé : " + FormatUtil.formaterMontant(FormatUtil.calculerMontant(q, tarif)));
        } catch (Exception e) {
            lblApercuMontant.setText("Montant estimé : saisissez une quantité valide (> 0)");
        }

        majAlerteSaisie();
    }

    private void majAlerteSaisie() {
        String message = null;
        Abonnement a = cbAbonnement.getValue();
        YearMonth periode = periodeSaisie();

        if (cbAbonne.getValue() != null && !cbAbonne.getValue().isActif()) {
            message = "Abonné inactif : opération impossible.";
        } else if (a != null && !a.isActif()) {
            message = "Abonnement inactif : opération impossible.";
        } else if (a != null && periode != null) {
            if (periode.getYear() < 1900 || periode.getYear() > 2999) {
                message = "La période de facturation est invalide (année entre 1900 et 2999).";
            } else if (fournisseur.existeFacture(a, periode)) {
                message = "Une facture existe déjà pour cette période (" + FormatUtil.formaterPeriode(periode)
                        + ") sur " + a.getNumero() + ".";
            } else if (a.trouverConsommationParPeriode(periode) != null) {
                message = "Une consommation existe déjà pour cette période.";
            }
        } else if (periode == null) {
            message = "Année invalide : saisissez une année entre 1900 et 2999.";
        }

        lblAlerteSaisie.setVisible(message != null);
        lblAlerteSaisie.setManaged(message != null);
        lblAlerteSaisie.setText(message != null ? "Attention : " + message : "");
        lblAlerteSaisie.setStyle("-fx-text-fill: #C94148; -fx-font-weight: bold;");
    }

    @Override
    public void rafraichir() {
        initialiserControles();

        Abonne abonneSelectionne = cbAbonne.getValue();
        cbAbonne.getItems().setAll(fournisseur.getAbonnes());
        if (abonneSelectionne != null && fournisseur.getAbonnes().contains(abonneSelectionne)) {
            cbAbonne.setValue(abonneSelectionne);
            mettreAJourAbonnements(abonneSelectionne);
        } else if (!cbAbonne.getItems().isEmpty()) {
            Abonne premierActif = cbAbonne.getItems().stream().filter(Abonne::isActif).findFirst()
                    .orElse(cbAbonne.getItems().get(0));
            cbAbonne.setValue(premierActif);
            mettreAJourAbonnements(premierActif);
        } else {
            cbAbonnement.getItems().clear();
            cbAbonnement.setValue(null);
        }

        mettreAJourPeriodesDisponibles();

        lblTarifsActuels.setText(
                "Eau Particulier : " + FormatUtil.formaterTarifAvecUnite(
                        fournisseur.getGestionTarifs().getTarifEauParticulier(), TypeService.EAU) + "\n"
                + "Eau Entreprise : " + FormatUtil.formaterTarifAvecUnite(
                        fournisseur.getGestionTarifs().getTarifEauEntreprise(), TypeService.EAU) + "\n"
                + "Électricité Particulier : " + FormatUtil.formaterTarifAvecUnite(
                        fournisseur.getGestionTarifs().getTarifElectriciteParticulier(), TypeService.ELECTRICITE) + "\n"
                + "Électricité Entreprise : " + FormatUtil.formaterTarifAvecUnite(
                        fournisseur.getGestionTarifs().getTarifElectriciteEntreprise(), TypeService.ELECTRICITE));

        majApercuSaisie();
        rafraichirTableau();
    }

    private void rafraichirTableau() {
        if (fournisseur == null || tableConsommations == null || !initialise) {
            return;
        }
        ArrayList<Consommation> resultat = fournisseur.rechercherConsommations(
                tfRechercheConso.getText(), cbServiceFiltre.getValue(), cbPeriodeFiltre.getValue());
        // Plus récentes périodes en premier
        resultat.sort((a, b) -> b.getPeriode().compareTo(a.getPeriode()));
        tableConsommations.getItems().setAll(resultat);
        lblResumeConso.setText(resultat.size() + " consommation(s) affichée(s) sur "
                + fournisseur.getConsommations().size());
    }

    @FXML
    private void enregistrerConsommation() {
        ComposantsUi.masquerBanniere(lblBandeauSaisie);
        try {
            Abonnement abonnement = cbAbonnement.getValue();
            if (abonnement == null) {
                throw new ConsommationInvalideException("Veuillez sélectionner un abonnement valide.");
            }
            YearMonth periode = periodeSaisie();
            if (periode == null) {
                throw new ConsommationInvalideException("La période de facturation est invalide.");
            }
            double quantite = ValidationUtil.analyserQuantiteConsommation(tfQuantite.getText());
            LocalDate dateEmission = dpDateEmission.getValue();

            Facture facture = fournisseur.enregistrerConsommation(abonnement, periode, quantite, dateEmission);
            ComposantsUi.afficherBanniere(lblBandeauSaisie,
                    "Consommation enregistrée. Facture " + facture.getNumero() + " générée automatiquement : "
                            + FormatUtil.formaterMontant(facture.getMontantTotal()) + ".", true);

            tfQuantite.clear();
            rafraichir();
            DialoguesCommuns.creerDialogueDetailsFacture(
                    facture, fournisseur, fenetre(), this::rafraichir).show();
        } catch (ConsommationInvalideException e) {
            ComposantsUi.afficherBanniere(lblBandeauSaisie, e.getMessage(), false);
        } catch (Exception e) {
            ComposantsUi.afficherBanniere(lblBandeauSaisie,
                    e.getMessage() != null ? e.getMessage() : "Erreur lors de l'enregistrement.", false);
        }
    }

    @FXML
    private void viderQuantite() {
        tfQuantite.clear();
        ComposantsUi.masquerBanniere(lblBandeauSaisie);
        majApercuSaisie();
    }

    private void modifierConsommation(Consommation c) {
        Facture maj = DialoguesFormulaires.afficherModificationConsommation(c, fournisseur, fenetre());
        if (maj != null) {
            ComposantsUi.afficherBanniere(lblBandeauSaisie,
                    "La consommation et la facture " + maj.getNumero() + " ont été recalculées ("
                            + FormatUtil.formaterMontant(maj.getMontantTotal()) + ") avec le tarif d'origine.", true);
            rafraichirTableau();
        }
    }

    private void exporterPdf(Consommation c) {
        Facture f = fournisseur.trouverFactureDe(c);
        if (f != null) {
            DialoguesCommuns.exporterPdfAvecChoix(f, fenetre());
        }
    }

    @FXML
    private void reinitialiserFiltresConso() {
        tfRechercheConso.clear();
        cbServiceFiltre.setValue(null);
        cbPeriodeFiltre.setValue(null);
        rafraichirTableau();
    }

    private Window fenetre() {
        return DialoguesCommuns.fenetreDe(racine);
    }
}
