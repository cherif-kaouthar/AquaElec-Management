package controller;

import enums.StatutFacture;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import model.Abonne;
import model.Facture;
import model.Paiement;
import service.Fournisseur;
import service.FiltreStatistiques;
import service.Statistiques;
import util.FormatUtil;
import view.ComposantsUi;
import view.DialoguesCommuns;
import view.DialoguesFormulaires;
import view.Icones;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Contrôleur du tableau de bord : 10 indicateurs, 4 graphiques dynamiques,
 * état vide avec chargement de démonstration et 3 listes d'activité récente cliquables.
 */
public class DashboardController implements PageControleur {

    @FXML
    private VBox racine;
    @FXML
    private VBox boiteEtatVide;
    @FXML
    private VBox boiteCartesKpi;
    @FXML
    private StackPane conteneurChartEau;
    @FXML
    private StackPane conteneurChartElec;
    @FXML
    private StackPane conteneurChartStatuts;
    @FXML
    private StackPane conteneurChartRevenu;
    @FXML
    private VBox listeDernieresFactures;
    @FXML
    private VBox listeDerniersPaiements;
    @FXML
    private VBox listeDerniersAbonnes;

    private Fournisseur fournisseur;
    private java.util.function.Consumer<String> navigateur;

    private BarChart<String, Number> chartEau;
    private BarChart<String, Number> chartElec;
    private PieChart chartStatuts;
    private LineChart<String, Number> chartRevenu;

    private Label lblVideEau;
    private Label lblVideElec;
    private Label lblVideStatuts;
    private Label lblVideRevenu;

    private boolean graphiquesConstruits = false;

    public DashboardController() {
        // Constructeur public sans argument requis par FXMLLoader
    }

    @Override
    public void setFournisseur(Fournisseur fournisseur) {
        this.fournisseur = fournisseur;
    }

    @Override
    public void setNavigateur(java.util.function.Consumer<String> navigateur) {
        this.navigateur = navigateur;
    }

    private void construireGraphiques() {
        if (graphiquesConstruits) {
            return;
        }
        graphiquesConstruits = true;

        chartEau = new BarChart<>(new javafx.scene.chart.CategoryAxis(), new javafx.scene.chart.NumberAxis());
        chartEau.setAnimated(false);
        chartEau.setLegendVisible(false);
        chartEau.setBarGap(3);

        chartElec = new BarChart<>(new javafx.scene.chart.CategoryAxis(), new javafx.scene.chart.NumberAxis());
        chartElec.setAnimated(false);
        chartElec.setLegendVisible(false);
        chartElec.getStyleClass().add("chart-elec");
        chartElec.setBarGap(3);

        chartStatuts = new PieChart();
        chartStatuts.setAnimated(false);
        chartStatuts.setLegendVisible(true);
        chartStatuts.getStyleClass().add("pie-statuts");
        chartStatuts.setLabelsVisible(true);

        chartRevenu = new LineChart<>(new javafx.scene.chart.CategoryAxis(), new javafx.scene.chart.NumberAxis());
        chartRevenu.setAnimated(false);
        chartRevenu.setLegendVisible(false);

        lblVideEau = ComposantsUi.creerLabelOverlayVide();
        lblVideElec = ComposantsUi.creerLabelOverlayVide();
        lblVideStatuts = ComposantsUi.creerLabelOverlayVide();
        lblVideRevenu = ComposantsUi.creerLabelOverlayVide();

        conteneurChartEau.getChildren().setAll(ComposantsUi.envelopperGraphique(chartEau, lblVideEau));
        conteneurChartElec.getChildren().setAll(ComposantsUi.envelopperGraphique(chartElec, lblVideElec));
        conteneurChartStatuts.getChildren().setAll(ComposantsUi.envelopperGraphique(chartStatuts, lblVideStatuts));
        conteneurChartRevenu.getChildren().setAll(ComposantsUi.envelopperGraphique(chartRevenu, lblVideRevenu));
    }

    @Override
    public void rafraichir() {
        if (fournisseur == null) {
            return;
        }
        construireGraphiques();
        rafraichirCartesKpi();
        rafraichirEtatVide();
        rafraichirGraphiques();
        rafraichirListesRecentes();
    }

    private void rafraichirCartesKpi() {
        Statistiques s = fournisseur.getStatistiques();
        boiteCartesKpi.getChildren().clear();

        List<VBox> cartes = List.of(
                ComposantsUi.creerCarteKpi("Total abonnés", String.valueOf(s.getTotalAbonnes()),
                        s.getTotalParticuliers() + " particuliers • " + s.getTotalEntreprises() + " entreprises",
                        ComposantsUi.COULEUR_AQUA, "users"),
                ComposantsUi.creerCarteKpi("Abonnés actifs", String.valueOf(s.getTotalAbonnesActifs()),
                        s.getTotalAbonnesInactifs() + " inactif(s)",
                        ComposantsUi.COULEUR_SUCCES, "checkCircle"),
                ComposantsUi.creerCarteKpi("Abonnements Eau", String.valueOf(s.getTotalAbonnementsEau()),
                        "sur " + s.getTotalAbonnements() + " abonnements",
                        ComposantsUi.COULEUR_BLEU, "droplet"),
                ComposantsUi.creerCarteKpi("Abonnements Électricité", String.valueOf(s.getTotalAbonnementsElectricite()),
                        s.getTotalAbonnementsActifs() + " abonnements actifs au total",
                        ComposantsUi.COULEUR_VERT_AQUA, "bolt"),
                ComposantsUi.creerCarteKpi("Factures émises", String.valueOf(s.getTotalFactures()),
                        FormatUtil.formaterMontant(s.getMontantTotalFacture()),
                        ComposantsUi.COULEUR_BLEU, "invoice"),
                ComposantsUi.creerCarteKpi("Factures payées", String.valueOf(s.getTotalFacturesPayees()),
                        "factures réglées intégralement",
                        ComposantsUi.COULEUR_SUCCES, "check"),
                ComposantsUi.creerCarteKpi("Factures non payées", String.valueOf(s.getTotalFacturesNonPayees()),
                        "en attente de règlement",
                        ComposantsUi.COULEUR_ALERTE, "alert"),
                ComposantsUi.creerCarteKpi("Revenu encaissé",
                        FormatUtil.formaterMontantSansDevise(s.getRevenuTotalEncaisse()) + " DA",
                        s.getNombrePaiements() + " paiement(s) enregistré(s)",
                        ComposantsUi.COULEUR_SUCCES, "money"),
                ComposantsUi.creerCarteKpi("Consommation Eau",
                        FormatUtil.formaterQuantite(s.getConsommationTotaleEau()) + " m³",
                        "volume total facturé",
                        ComposantsUi.COULEUR_AQUA, "droplet"),
                ComposantsUi.creerCarteKpi("Consommation Électricité",
                        FormatUtil.formaterQuantite(s.getConsommationTotaleElectricite()) + " kWh",
                        "énergie totale facturée",
                        ComposantsUi.COULEUR_VERT_AQUA, "bolt")
        );

        // Grille fluide de 4 colonnes égales (25 %) : aucune carte n'est compressée
        // même à la largeur minimale de fenêtre (1180 px), avec 3 lignes équilibrées.
        GridPane grille = new GridPane();
        grille.setHgap(12);
        grille.setVgap(12);
        for (int i = 0; i < 4; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(25);
            cc.setHgrow(Priority.ALWAYS);
            grille.getColumnConstraints().add(cc);
        }
        for (int i = 0; i < cartes.size(); i++) {
            VBox carte = cartes.get(i);
            carte.setMaxWidth(Double.MAX_VALUE);
            GridPane.setHgrow(carte, Priority.ALWAYS);
            grille.add(carte, i % 4, i / 4);
        }
        boiteCartesKpi.getChildren().add(grille);
    }

    private void rafraichirEtatVide() {
        boiteEtatVide.getChildren().clear();
        boolean vide = fournisseur.estVide();
        boiteEtatVide.setVisible(true);
        boiteEtatVide.setManaged(true);

        if (vide) {
            VBox bloc = new VBox(14);
            bloc.getStyleClass().add("empty-box");
            bloc.setPadding(new Insets(20));
            bloc.setAlignment(Pos.CENTER_LEFT);

            Label titre = new Label("Session vide — Prêt à démarrer");
            titre.getStyleClass().add("empty-title");
            Label message = new Label(
                    "Aucune donnée n'est enregistrée en mémoire. Vous pouvez créer manuellement vos abonnés, "
                            + "abonnements et consommations, ou charger un jeu de données de démonstration réaliste "
                            + "(reproduisant notamment les scénarios de test).");
            message.getStyleClass().add("empty-message");
            message.setWrapText(true);

            Button btnDemo = new Button("Charger les données de démonstration");
            btnDemo.getStyleClass().addAll("btn-primary", "btn-toolbar");
            Icones.surBouton(btnDemo, "refresh", 15);
            btnDemo.setOnAction(e -> chargerDemonstration());

            Button btnCreer = new Button("Créer un premier abonné");
            btnCreer.getStyleClass().addAll("btn-outline", "btn-toolbar");
            Icones.surBouton(btnCreer, "plus", 15);
            btnCreer.setOnAction(e -> {
                if (navigateur != null) {
                    navigateur.accept("abonnes");
                }
            });

            HBox boutons = new HBox(12, btnDemo, btnCreer);
            boutons.setAlignment(Pos.CENTER_LEFT);
            bloc.getChildren().addAll(titre, message, boutons);
            boiteEtatVide.getChildren().add(bloc);
        } else {
            // Bouton discret pour recharger la démo après réinitialisation, et rappel mémoire
            HBox bandeauInfo = new HBox(10);
            bandeauInfo.getStyleClass().add("info-box");
            bandeauInfo.setAlignment(Pos.CENTER_LEFT);
            Label info = new Label("Les indicateurs ci-dessous sont calculés en temps réel à partir des données de la session en mémoire.");
            info.getStyleClass().add("label-note");
            Region espace = new Region();
            HBox.setHgrow(espace, Priority.ALWAYS);
            bandeauInfo.getChildren().addAll(info, espace);
            boiteEtatVide.getChildren().add(bandeauInfo);
        }
    }

    private void chargerDemonstration() {
        if (fournisseur == null || !fournisseur.estVide()) {
            return;
        }
        try {
            fournisseur.chargerDonneesDemonstration();
            rafraichir();
        } catch (Exception e) {
            DialoguesCommuns.erreur("Chargement impossible", e.getMessage(),
                    DialoguesCommuns.fenetreDe(racine));
        }
    }

    private void rafraichirGraphiques() {
        Statistiques s = fournisseur.getStatistiques();

        // Eau
        var eauMensuelle = s.getConsommationMensuelleEau(FiltreStatistiques.sansFiltre());
        chartEau.getData().clear();
        XYChart.Series<String, Number> serieEau = ComposantsUi.serieMensuelle("Eau (m³)", eauMensuelle);
        chartEau.getData().add(serieEau);
        lblVideEau.setVisible(eauMensuelle.isEmpty());
        lblVideEau.setText("Aucune consommation d'eau enregistrée.");

        // Électricité
        var elecMensuelle = s.getConsommationMensuelleElectricite(FiltreStatistiques.sansFiltre());
        chartElec.getData().clear();
        chartElec.getData().add(ComposantsUi.serieMensuelle("Électricité (kWh)", elecMensuelle));
        lblVideElec.setVisible(elecMensuelle.isEmpty());
        lblVideElec.setText("Aucune consommation d'électricité enregistrée.");

        // Statuts des factures
        chartStatuts.getData().clear();
        int payees = s.getTotalFacturesPayees();
        int nonPayees = s.getTotalFacturesNonPayees();
        if (payees > 0) {
            chartStatuts.getData().add(new PieChart.Data("Payées (" + payees + ")", payees));
        }
        if (nonPayees > 0) {
            chartStatuts.getData().add(new PieChart.Data("Non payées (" + nonPayees + ")", nonPayees));
        }
        lblVideStatuts.setVisible(payees == 0 && nonPayees == 0);
        lblVideStatuts.setText("Aucune facture émise pour le moment.");

        // Revenu mensuel encaissé
        var revenuMensuel = s.getRevenuMensuel(FiltreStatistiques.sansFiltre());
        chartRevenu.getData().clear();
        chartRevenu.getData().add(ComposantsUi.serieMensuelle("Revenu (DA)", revenuMensuel));
        lblVideRevenu.setVisible(revenuMensuel.isEmpty());
        lblVideRevenu.setText("Aucun paiement encaissé pour le moment.");
    }

    private void rafraichirListesRecentes() {
        listeDernieresFactures.getChildren().clear();
        listeDerniersPaiements.getChildren().clear();
        listeDerniersAbonnes.getChildren().clear();

        List<Facture> factures = fournisseur.getFactures();
        if (factures.isEmpty()) {
            listeDernieresFactures.getChildren().add(messageListeVide("Aucune facture générée."));
        } else {
            for (int i = factures.size() - 1; i >= 0 && i >= factures.size() - 5; i--) {
                Facture f = factures.get(i);
                HBox ligne = creerLigneActivite(
                        f.getNumero() + " — " + f.getAbonnement().getAbonne().getNomComplet(),
                        FormatUtil.formaterPeriode(f.getPeriode()) + " • " + f.getStatutTexte(),
                        FormatUtil.formaterMontant(f.getMontantTotal()));
                ligne.setOnMouseClicked(e -> DialoguesCommuns.afficherDetailsFacture(
                        f, fournisseur, DialoguesCommuns.fenetreDe(racine), this::rafraichir));
                ligne.getStyleClass().add("ligne-cliquable");
                listeDernieresFactures.getChildren().add(ligne);
            }
        }

        List<Paiement> paiements = fournisseur.getPaiements();
        if (paiements.isEmpty()) {
            listeDerniersPaiements.getChildren().add(messageListeVide("Aucun paiement enregistré."));
        } else {
            for (int i = paiements.size() - 1; i >= 0 && i >= paiements.size() - 5; i--) {
                Paiement p = paiements.get(i);
                HBox ligne = creerLigneActivite(
                        p.getFacture().getNumero() + " — " + p.getLibelleMode(),
                        "Payé le " + FormatUtil.formaterDate(p.getDatePaiement())
                                + " par " + p.getFacture().getAbonnement().getAbonne().getNomComplet(),
                        FormatUtil.formaterMontant(p.getMontant()));
                ligne.setOnMouseClicked(e -> DialoguesCommuns.afficherDetailsFacture(
                        p.getFacture(), fournisseur, DialoguesCommuns.fenetreDe(racine), this::rafraichir));
                ligne.setStyle(ligne.getStyle() + "-fx-cursor: hand;");
                listeDerniersPaiements.getChildren().add(ligne);
            }
        }

        List<Abonne> abonnes = fournisseur.getAbonnes();
        if (abonnes.isEmpty()) {
            listeDerniersAbonnes.getChildren().add(messageListeVide("Aucun abonné enregistré."));
        } else {
            for (int i = abonnes.size() - 1; i >= 0 && i >= abonnes.size() - 5; i--) {
                Abonne a = abonnes.get(i);
                HBox ligne = creerLigneActivite(
                        a.getNomComplet(),
                        "#" + a.getId() + " • " + a.getTypeAbonne() + " • " + a.getStatutTexte(),
                        "");
                ligne.setOnMouseClicked(e -> DialoguesFormulaires.afficherDetailsAbonne(
                        a, fournisseur, DialoguesCommuns.fenetreDe(racine)));
                ligne.setStyle(ligne.getStyle() + "-fx-cursor: hand;");
                listeDerniersAbonnes.getChildren().add(ligne);
            }
        }
    }

    private HBox creerLigneActivite(String principal, String sousTitre, String valeurDroite) {
        VBox textes = new VBox(2);
        Label lblPrincipal = new Label(principal);
        lblPrincipal.getStyleClass().add("activity-main");
        lblPrincipal.setWrapText(true);
        Label lblSous = new Label(sousTitre);
        lblSous.getStyleClass().add("activity-sub");
        lblSous.setWrapText(true);
        textes.getChildren().addAll(lblPrincipal, lblSous);

        HBox ligne = new HBox(8, textes);
        ligne.getStyleClass().add("activity-row");
        HBox.setHgrow(textes, Priority.ALWAYS);
        textes.setMaxWidth(Double.MAX_VALUE);
        ligne.setStyle("-fx-cursor: hand;");

        if (valeurDroite != null && !valeurDroite.isEmpty()) {
            Label lblVal = new Label(valeurDroite);
            lblVal.getStyleClass().add("activity-value");
            lblVal.setWrapText(true);
            ligne.getChildren().add(lblVal);
        }
        return ligne;
    }

    private Label messageListeVide(String texte) {
        Label l = new Label(texte);
        l.getStyleClass().add("label-note");
        l.setPadding(new Insets(12, 4, 12, 4));
        return l;
    }

}
