package controller;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import service.Fournisseur;
import util.FormatUtil;
import view.LogoFactory;

import java.net.URL;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

/**
 * Contrôleur de la fenêtre principale : barre latérale, en-tête dynamique et zone centrale.
 * Charge les FXML des pages à la demande, les met en cache et injecte le même Fournisseur
 * dans chaque contrôleur (aucune donnée partagée de type singleton statique).
 */
public class MainController implements Initializable {

    private record InfoPage(String fichierFxml, String titre, String sousTitre, String icone) {
    }

    private static final Map<String, InfoPage> PAGES = new LinkedHashMap<>();

    static {
        PAGES.put("dashboard", new InfoPage("DashboardView.fxml", "Tableau de bord",
                "Vue d'ensemble de la distribution d'eau et d'électricité", "dashboard"));
        PAGES.put("abonnes", new InfoPage("AbonnesView.fxml", "Abonnés",
                "Gestion des abonnés particuliers et entreprises", "users"));
        PAGES.put("abonnements", new InfoPage("AbonnementsView.fxml", "Abonnements",
                "Abonnements Eau et Électricité — au plus un par service et par abonné", "link"));
        PAGES.put("consommations", new InfoPage("ConsommationsView.fxml", "Consommations",
                "Saisie mensuelle des consommations avec génération automatique de facture", "gauge"));
        PAGES.put("factures", new InfoPage("FacturesView.fxml", "Factures",
                "Facturation automatique, aperçu, paiement, impression et export PDF", "invoice"));
        PAGES.put("paiements", new InfoPage("PaiementsView.fxml", "Paiements",
                "Paiements intégraux en espèces, carte bancaire ou virement bancaire", "card"));
        PAGES.put("tarifs", new InfoPage("TarifsView.fxml", "Tarifs",
                "Tarifs unitaires en DA et règle de conservation des tarifs appliqués", "tag"));
        PAGES.put("statistiques", new InfoPage("StatistiquesView.fxml", "Statistiques",
                "Indicateurs multicritères et graphiques d'analyse dynamique", "chart"));
        PAGES.put("apropos", new InfoPage("AProposView.fxml", "Paramètres / À propos",
                "Informations générales, règles métier, architecture POO et session", "info"));
    }

    @FXML
    private StackPane brandLogoBox;
    @FXML
    private StackPane contentArea;
    @FXML
    private Label lblTitrePage;
    @FXML
    private Label lblSousTitrePage;
    @FXML
    private Label lblDateDuJour;
    @FXML
    private Button btnDashboard;
    @FXML
    private Button btnAbonnes;
    @FXML
    private Button btnAbonnements;
    @FXML
    private Button btnConsommations;
    @FXML
    private Button btnFactures;
    @FXML
    private Button btnPaiements;
    @FXML
    private Button btnTarifs;
    @FXML
    private Button btnStatistiques;
    @FXML
    private Button btnAPropos;

    private Fournisseur fournisseur;
    private String clePageCourante = "dashboard";

    private final Map<String, Parent> pagesChargees = new HashMap<>();
    private final Map<String, PageControleur> controleurs = new HashMap<>();
    private final Map<String, Button> boutonsParCle = new HashMap<>();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        brandLogoBox.getChildren().setAll(LogoFactory.creerLogo(38));
        lblDateDuJour.setText("Aujourd'hui : " + FormatUtil.formaterDate(LocalDate.now()));

        boutonsParCle.put("dashboard", btnDashboard);
        boutonsParCle.put("abonnes", btnAbonnes);
        boutonsParCle.put("abonnements", btnAbonnements);
        boutonsParCle.put("consommations", btnConsommations);
        boutonsParCle.put("factures", btnFactures);
        boutonsParCle.put("paiements", btnPaiements);
        boutonsParCle.put("tarifs", btnTarifs);
        boutonsParCle.put("statistiques", btnStatistiques);
        boutonsParCle.put("apropos", btnAPropos);

        for (Map.Entry<String, Button> entree : boutonsParCle.entrySet()) {
            InfoPage info = PAGES.get(entree.getKey());
            if (info != null) {
                view.Icones.surBouton(entree.getValue(), info.icone(), 17);
            }
        }
    }

    public void setFournisseur(Fournisseur fournisseur) {
        this.fournisseur = fournisseur;
        afficherPage("dashboard");
    }

    public Fournisseur getFournisseur() {
        return fournisseur;
    }

    @FXML
    private void naviguer(ActionEvent event) {
        if (event.getSource() instanceof Node source && source.getUserData() instanceof String cle) {
            afficherPage(cle);
        }
    }

    /**
     * Affiche la page identifiée par sa clé et rafraîchit ses données depuis le Fournisseur.
     */
    public void afficherPage(String cle) {
        if (!PAGES.containsKey(cle)) {
            return;
        }
        if (fournisseur == null) {
            return;
        }

        try {
            InfoPage info = PAGES.get(cle);
            Parent racine = pagesChargees.get(cle);
            PageControleur controleur = controleurs.get(cle);

            if (racine == null || controleur == null) {
                FXMLLoader loader = new FXMLLoader(
                        getClass().getResource("/view/fxml/" + info.fichierFxml()));
                racine = loader.load();
                Object ctrl = loader.getController();
                if (!(ctrl instanceof PageControleur pc)) {
                    throw new IllegalStateException("Le contrôleur de " + cle
                            + " ne respecte pas l'interface PageControleur.");
                }
                controleur = pc;
                controleur.setFournisseur(fournisseur);
                controleur.setNavigateur(this::afficherPage);
                pagesChargees.put(cle, racine);
                controleurs.put(cle, controleur);
            }

            contentArea.getChildren().setAll(racine);
            clePageCourante = cle;
            lblTitrePage.setText(info.titre());
            lblSousTitrePage.setText(info.sousTitre());

            for (Map.Entry<String, Button> entree : boutonsParCle.entrySet()) {
                boolean active = entree.getKey().equals(cle);
                if (active) {
                    if (!entree.getValue().getStyleClass().contains("nav-active")) {
                        entree.getValue().getStyleClass().add("nav-active");
                    }
                } else {
                    entree.getValue().getStyleClass().remove("nav-active");
                }
            }

            controleur.rafraichir();
        } catch (Exception e) {
            e.printStackTrace();
            Label erreur = new Label("Impossible de charger la page « " + cle + " » :\n" + e.getMessage());
            erreur.setWrapText(true);
            erreur.getStyleClass().add("card");
            contentArea.getChildren().setAll(erreur);
        }
    }

    public String getClePageCourante() {
        return clePageCourante;
    }

    public PageControleur getControleur(String cle) {
        return controleurs.get(cle);
    }

    public Parent getVue(String cle) {
        return pagesChargees.get(cle);
    }

    /**
     * Retourne les 9 boutons du menu latéral dans l'ordre d'affichage.
     */
    public List<Button> getBoutonsNavigation() {
        List<Button> liste = new ArrayList<>();
        for (String cle : PAGES.keySet()) {
            liste.add(boutonsParCle.get(cle));
        }
        return liste;
    }
}
