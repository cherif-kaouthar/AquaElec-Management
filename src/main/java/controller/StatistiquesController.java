package controller;

import enums.CategorieAbonne;
import enums.ModePaiement;
import enums.TypeService;
import javafx.fxml.FXML;
import javafx.geometry.Side;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import service.FiltreStatistiques;
import service.Fournisseur;
import service.Statistiques;
import util.ComboBoxUtil;
import util.FormatUtil;
import view.ComposantsUi;
import view.Icones;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Contrôleur de la page Statistiques : filtres multicritères instantanés (FiltreStatistiques),
 * cartes d'indicateurs calculées par la classe service Statistiques et 5 graphiques dynamiques.
 */
public class StatistiquesController implements PageControleur {

    @FXML
    private VBox racine;
    @FXML
    private ComboBox<Integer> cbAnnee;
    @FXML
    private ComboBox<Integer> cbMois;
    @FXML
    private ComboBox<TypeService> cbService;
    @FXML
    private ComboBox<CategorieAbonne> cbCategorie;
    @FXML
    private Button btnReinitialiser;
    @FXML
    private Label lblResumeFiltre;

    @FXML
    private VBox boiteKpiGeneral;
    @FXML
    private VBox boiteKpiFinancier;

    @FXML
    private StackPane conteneurChartEau;
    @FXML
    private StackPane conteneurChartElec;
    @FXML
    private StackPane conteneurChartRevenu;
    @FXML
    private StackPane conteneurChartStatuts;
    @FXML
    private StackPane conteneurChartModes;
    @FXML
    private Label lblRevenuParMode;
    @FXML
    private Label lblPanierMoyen;

    private Fournisseur fournisseur;
    private boolean initialise = false;
    private boolean miseAJourInterne = false;

    private BarChart<String, Number> chartEau;
    private BarChart<String, Number> chartElec;
    private LineChart<String, Number> chartRevenu;
    private PieChart chartStatuts;
    private PieChart chartModes;

    private Label lblVideEau;
    private Label lblVideElec;
    private Label lblVideRevenu;
    private Label lblVideStatuts;
    private Label lblVideModes;

    public StatistiquesController() {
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

        ComboBoxUtil.configurer(cbAnnee,
                annee -> annee == null ? "Toutes les années" : String.valueOf(annee));
        ComboBoxUtil.configurer(cbMois,
                mois -> mois == null ? "Tous les mois" : FormatUtil.NOMS_MOIS_COMPLETS[mois - 1]);
        ComboBoxUtil.configurer(cbService, ComboBoxUtil::libelleTypeService);
        ComboBoxUtil.configurer(cbCategorie, ComboBoxUtil::libelleCategorie);

        List<Integer> mois = new ArrayList<>();
        for (int m = 1; m <= 12; m++) {
            mois.add(m);
        }
        cbMois.getItems().setAll(ComboBoxUtil.listeAvecNull(null, mois));
        cbService.getItems().setAll(ComboBoxUtil.listeAvecNull((TypeService) null, TypeService.values()));
        cbCategorie.getItems().setAll(
                ComboBoxUtil.listeAvecNull((CategorieAbonne) null, CategorieAbonne.values()));

        cbAnnee.valueProperty().addListener((obs, o, n) -> declencherMiseAJour());
        cbMois.valueProperty().addListener((obs, o, n) -> declencherMiseAJour());
        cbService.valueProperty().addListener((obs, o, n) -> declencherMiseAJour());
        cbCategorie.valueProperty().addListener((obs, o, n) -> declencherMiseAJour());

        construireGraphiques();
    }

    private void construireGraphiques() {
        chartEau = new BarChart<>(new CategoryAxis(), new NumberAxis());
        chartEau.setAnimated(false);
        chartEau.setLegendVisible(false);
        chartEau.getYAxis().setLabel("Volume (m³)");
        chartEau.setBarGap(3);

        chartElec = new BarChart<>(new CategoryAxis(), new NumberAxis());
        chartElec.setAnimated(false);
        chartElec.setLegendVisible(false);
        chartElec.getStyleClass().add("chart-elec");
        chartElec.getYAxis().setLabel("Énergie (kWh)");
        chartElec.setBarGap(3);

        chartRevenu = new LineChart<>(new CategoryAxis(), new NumberAxis());
        chartRevenu.setAnimated(false);
        chartRevenu.setLegendVisible(false);
        chartRevenu.getYAxis().setLabel("Montant (DA)");

        chartStatuts = new PieChart();
        chartStatuts.setAnimated(false);
        chartStatuts.setLegendVisible(true);
        chartStatuts.setLegendSide(Side.BOTTOM);
        chartStatuts.setLabelsVisible(true);
        chartStatuts.getStyleClass().add("pie-statuts");

        chartModes = new PieChart();
        chartModes.setAnimated(false);
        chartModes.setLegendVisible(true);
        chartModes.setLegendSide(Side.BOTTOM);
        chartModes.setLabelsVisible(true);

        lblVideEau = ComposantsUi.creerLabelOverlayVide();
        lblVideElec = ComposantsUi.creerLabelOverlayVide();
        lblVideRevenu = ComposantsUi.creerLabelOverlayVide();
        lblVideStatuts = ComposantsUi.creerLabelOverlayVide();
        lblVideModes = ComposantsUi.creerLabelOverlayVide();

        conteneurChartEau.getChildren().setAll(ComposantsUi.envelopperGraphique(chartEau, lblVideEau));
        conteneurChartElec.getChildren().setAll(ComposantsUi.envelopperGraphique(chartElec, lblVideElec));
        conteneurChartRevenu.getChildren().setAll(ComposantsUi.envelopperGraphique(chartRevenu, lblVideRevenu));
        conteneurChartStatuts.getChildren().setAll(ComposantsUi.envelopperGraphique(chartStatuts, lblVideStatuts));
        conteneurChartModes.getChildren().setAll(ComposantsUi.envelopperGraphique(chartModes, lblVideModes));
    }

    private void declencherMiseAJour() {
        if (!initialise || miseAJourInterne || fournisseur == null) {
            return;
        }
        mettreAJourDonnees();
    }

    @Override
    public void rafraichir() {
        if (fournisseur == null) {
            return;
        }
        initialiserControles();

        Integer anneePrecedente = cbAnnee.getValue();
        miseAJourInterne = true;
        try {
            Statistiques s = fournisseur.getStatistiques();
            cbAnnee.getItems().setAll(ComboBoxUtil.listeAvecNull((Integer) null, s.getAnneesDisponibles()));
            if (anneePrecedente != null && cbAnnee.getItems().contains(anneePrecedente)) {
                cbAnnee.setValue(anneePrecedente);
            } else {
                cbAnnee.setValue(null);
            }
        } finally {
            miseAJourInterne = false;
        }
        mettreAJourDonnees();
    }

    public FiltreStatistiques getFiltreCourant() {
        if (!initialise) {
            return FiltreStatistiques.sansFiltre();
        }
        return new FiltreStatistiques(
                cbAnnee.getValue(), cbMois.getValue(), cbService.getValue(), cbCategorie.getValue());
    }

    @FXML
    private void reinitialiserFiltres() {
        miseAJourInterne = true;
        try {
            cbAnnee.setValue(null);
            cbMois.setValue(null);
            cbService.setValue(null);
            cbCategorie.setValue(null);
        } finally {
            miseAJourInterne = false;
        }
        if (fournisseur != null) {
            mettreAJourDonnees();
        }
    }

    private void mettreAJourDonnees() {
        Statistiques s = fournisseur.getStatistiques();
        FiltreStatistiques f = getFiltreCourant();

        lblResumeFiltre.setText(decrireFiltre(f));
        rafraichirCartesKpi(s, f);
        rafraichirGraphiques(s, f);
    }

    private String decrireFiltre(FiltreStatistiques f) {
        StringBuilder sb = new StringBuilder("Sélection active : ");
        sb.append(f.getAnnee() != null ? "Année " + f.getAnnee() : "Toutes les années");
        sb.append("  •  ");
        sb.append(f.getMois() != null ? FormatUtil.NOMS_MOIS_COMPLETS[f.getMois() - 1] : "Tous les mois");
        sb.append("  •  ");
        sb.append(f.getTypeService() != null ? f.getTypeService().getLibelle() : "Eau et Électricité");
        sb.append("  •  ");
        sb.append(f.getCategorieAbonne() != null ? f.getCategorieAbonne().getLibelle() : "Toutes catégories");
        return sb.toString();
    }

    private void rafraichirCartesKpi(Statistiques s, FiltreStatistiques f) {
        boiteKpiGeneral.getChildren().clear();
        boiteKpiFinancier.getChildren().clear();

        HBox ligneAbonnes = new HBox(12);
        ligneAbonnes.getChildren().addAll(
                ComposantsUi.creerCarteKpi("Total abonnés", String.valueOf(s.getTotalAbonnes(f)),
                        "selon la catégorie choisie", ComposantsUi.COULEUR_AQUA, "users"),
                ComposantsUi.creerCarteKpi("Particuliers", String.valueOf(s.getTotalParticuliers(f)),
                        s.getTotalEntreprises(f) + " entreprise(s) sur la sélection",
                        ComposantsUi.COULEUR_BLEU, "users"),
                ComposantsUi.creerCarteKpi("Abonnés actifs", String.valueOf(s.getTotalAbonnesActifs(f)),
                        s.getTotalAbonnesInactifs(f) + " inactif(s)",
                        ComposantsUi.COULEUR_SUCCES, "checkCircle"),
                ComposantsUi.creerCarteKpi("Entreprises", String.valueOf(s.getTotalEntreprises(f)),
                        "abonnés de catégorie entreprise",
                        ComposantsUi.COULEUR_VERT_AQUA, "link")
        );

        HBox ligneAbonnements = new HBox(12);
        ligneAbonnements.getChildren().addAll(
                ComposantsUi.creerCarteKpi("Total abonnements", String.valueOf(s.getTotalAbonnements(f)),
                        s.getTotalAbonnementsActifs(f) + " actifs • "
                                + s.getTotalAbonnementsInactifs(f) + " inactifs",
                        ComposantsUi.COULEUR_BLEU, "link"),
                ComposantsUi.creerCarteKpi("Abonnements Eau", String.valueOf(s.getTotalAbonnementsEau(f)),
                        "service de distribution d'eau",
                        ComposantsUi.COULEUR_AQUA, "droplet"),
                ComposantsUi.creerCarteKpi("Abonnements Électricité",
                        String.valueOf(s.getTotalAbonnementsElectricite(f)),
                        "service de distribution d'électricité",
                        ComposantsUi.COULEUR_VERT_AQUA, "bolt"),
                ComposantsUi.creerCarteKpi("Abonnements actifs", String.valueOf(s.getTotalAbonnementsActifs(f)),
                        "abonnements actuellement en service",
                        ComposantsUi.COULEUR_SUCCES, "checkCircle")
        );
        boiteKpiGeneral.getChildren().addAll(ligneAbonnes, ligneAbonnements);

        HBox ligneFactures = new HBox(12);
        ligneFactures.getChildren().addAll(
                ComposantsUi.creerCarteKpi("Factures émises", String.valueOf(s.getTotalFactures(f)),
                        "sur la période filtrée", ComposantsUi.COULEUR_BLEU, "invoice"),
                ComposantsUi.creerCarteKpi("Factures payées", String.valueOf(s.getTotalFacturesPayees(f)),
                        "factures réglées intégralement", ComposantsUi.COULEUR_SUCCES, "check"),
                ComposantsUi.creerCarteKpi("Factures non payées", String.valueOf(s.getTotalFacturesNonPayees(f)),
                        "en attente de règlement", ComposantsUi.COULEUR_ALERTE, "alert"),
                ComposantsUi.creerCarteKpi("Montant facturé",
                        FormatUtil.formaterMontantSansDevise(s.getMontantTotalFacture(f)) + " DA",
                        "total des factures de la sélection",
                        ComposantsUi.COULEUR_BLEU, "money")
        );

        HBox ligneRevenus = new HBox(12);
        ligneRevenus.getChildren().addAll(
                ComposantsUi.creerCarteKpi("Revenu encaissé",
                        FormatUtil.formaterMontantSansDevise(s.getRevenuTotalEncaisse(f)) + " DA",
                        "somme des paiements encaissés",
                        ComposantsUi.COULEUR_SUCCES, "money"),
                ComposantsUi.creerCarteKpi("Paiements enregistrés", String.valueOf(s.getNombrePaiements(f)),
                        "un paiement au maximum par facture",
                        ComposantsUi.COULEUR_AQUA, "card"),
                ComposantsUi.creerCarteKpi("Consommation Eau",
                        FormatUtil.formaterQuantite(s.getConsommationTotaleEau(f)) + " m³",
                        "volume total consommé",
                        ComposantsUi.COULEUR_AQUA, "droplet"),
                ComposantsUi.creerCarteKpi("Consommation Électricité",
                        FormatUtil.formaterQuantite(s.getConsommationTotaleElectricite(f)) + " kWh",
                        "énergie totale consommée",
                        ComposantsUi.COULEUR_VERT_AQUA, "bolt")
        );
        boiteKpiFinancier.getChildren().addAll(ligneFactures, ligneRevenus);
    }

    private void rafraichirGraphiques(Statistiques s, FiltreStatistiques f) {
        Map<YearMonth, Double> eau = s.getConsommationMensuelleEau(f);
        chartEau.getData().clear();
        chartEau.getData().add(ComposantsUi.serieMensuelle("Eau (m³)", eau));
        lblVideEau.setVisible(eau.isEmpty());

        Map<YearMonth, Double> elec = s.getConsommationMensuelleElectricite(f);
        chartElec.getData().clear();
        chartElec.getData().add(ComposantsUi.serieMensuelle("Électricité (kWh)", elec));
        lblVideElec.setVisible(elec.isEmpty());

        Map<YearMonth, Double> revenu = s.getRevenuMensuel(f);
        chartRevenu.getData().clear();
        XYChart.Series<String, Number> serieRevenu = ComposantsUi.serieMensuelle("Revenu (DA)", revenu);
        chartRevenu.getData().add(serieRevenu);
        lblVideRevenu.setVisible(revenu.isEmpty());

        chartStatuts.getData().clear();
        int payees = s.getTotalFacturesPayees(f);
        int nonPayees = s.getTotalFacturesNonPayees(f);
        if (payees > 0) {
            chartStatuts.getData().add(new PieChart.Data("Payées (" + payees + ")", payees));
        }
        if (nonPayees > 0) {
            chartStatuts.getData().add(new PieChart.Data("Non payées (" + nonPayees + ")", nonPayees));
        }
        lblVideStatuts.setVisible(payees == 0 && nonPayees == 0);

        Map<ModePaiement, Double> parMode = s.getRevenuParModePaiement(f);
        chartModes.getData().clear();
        StringBuilder detailModes = new StringBuilder();
        boolean premier = true;
        double totalModes = 0;
        for (Map.Entry<ModePaiement, Double> e : parMode.entrySet()) {
            totalModes += e.getValue();
        }
        for (Map.Entry<ModePaiement, Double> e : parMode.entrySet()) {
            ModePaiement mode = e.getKey();
            double montant = e.getValue();
            if (montant > 0) {
                chartModes.getData().add(new PieChart.Data(mode.getLibelle(), montant));
            }
            if (!premier) {
                detailModes.append("   •   ");
            }
            detailModes.append(mode.getLibelle()).append(" : ").append(FormatUtil.formaterMontant(montant));
            if (totalModes > 0) {
                long part = Math.round((montant * 100.0) / totalModes);
                detailModes.append(" (").append(part).append(" %)");
            }
            premier = false;
        }
        lblVideModes.setVisible(totalModes <= 0);
        lblVideModes.setText("Aucun paiement encaissé sur la sélection.");
        lblRevenuParMode.setText(detailModes.toString());

        int nbFactures = s.getTotalFactures(f);
        int nbPaiements = s.getNombrePaiements(f);
        String panierFacture = nbFactures > 0
                ? FormatUtil.formaterMontant(s.getMontantTotalFacture(f) / nbFactures) : "—";
        String panierPaiement = nbPaiements > 0
                ? FormatUtil.formaterMontant(s.getRevenuTotalEncaisse(f) / nbPaiements) : "—";
        lblPanierMoyen.setText("Montant moyen d'une facture de la sélection : " + panierFacture
                + "   •   Montant moyen d'un paiement encaissé : " + panierPaiement);
    }
}
