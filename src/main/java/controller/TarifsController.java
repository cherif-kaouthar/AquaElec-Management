package controller;

import enums.CategorieAbonne;
import enums.TypeService;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import model.Facture;
import service.Fournisseur;
import service.GestionTarifs;
import util.FormatUtil;
import util.ValidationUtil;
import view.ComposantsUi;
import view.DialoguesCommuns;
import view.Icones;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/**
 * Contrôleur de la page Tarifs : modification atomique des 4 tarifs, simulation instantanée,
 * retour aux valeurs initiales confirmé et transparence sur le tarifApplique des factures existantes.
 */
public class TarifsController implements PageControleur {

    /** Petite ligne de synthèse des tarifs appliqués sur les factures existantes. */
    public static class LigneTarifHistorique {
        private final String service;
        private final String categorie;
        private final String tarifActuel;
        private final String tarifsUtilises;
        private final String nombreFactures;

        LigneTarifHistorique(String service, String categorie, String tarifActuel,
                             String tarifsUtilises, String nombreFactures) {
            this.service = service;
            this.categorie = categorie;
            this.tarifActuel = tarifActuel;
            this.tarifsUtilises = tarifsUtilises;
            this.nombreFactures = nombreFactures;
        }

        public String getService() {
            return service;
        }

        public String getCategorie() {
            return categorie;
        }

        public String getTarifActuel() {
            return tarifActuel;
        }

        public String getTarifsUtilises() {
            return tarifsUtilises;
        }

        public String getNombreFactures() {
            return nombreFactures;
        }
    }

    @FXML
    private VBox racine;
    @FXML
    private Label lblBandeauTarifs;
    @FXML
    private TextField tfEauParticulier;
    @FXML
    private TextField tfEauEntreprise;
    @FXML
    private TextField tfElectriciteParticulier;
    @FXML
    private TextField tfElectriciteEntreprise;
    @FXML
    private Button btnEnregistrer;
    @FXML
    private Button btnAnnulerChamps;
    @FXML
    private Button btnDefaut;
    @FXML
    private Label lblSimuEauParticulier;
    @FXML
    private Label lblSimuEauEntreprise;
    @FXML
    private Label lblSimuElecParticulier;
    @FXML
    private Label lblSimuElecEntreprise;
    @FXML
    private Label lblHistoriqueTarifs;
    @FXML
    private TableView<LigneTarifHistorique> tableTarifsAppliques;

    private Fournisseur fournisseur;
    private boolean initialise = false;

    public TarifsController() {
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

        Icones.surBouton(btnEnregistrer, "check", 16);
        Icones.surBouton(btnAnnulerChamps, "close", 14);
        Icones.surBouton(btnDefaut, "refresh", 15);
        ComposantsUi.masquerBanniere(lblBandeauTarifs);

        tfEauParticulier.textProperty().addListener((obs, o, n) -> majSimulation());
        tfEauEntreprise.textProperty().addListener((obs, o, n) -> majSimulation());
        tfElectriciteParticulier.textProperty().addListener((obs, o, n) -> majSimulation());
        tfElectriciteEntreprise.textProperty().addListener((obs, o, n) -> majSimulation());

        ComposantsUi.styliserTableau(tableTarifsAppliques, "Aucune facture émise pour le moment.");
        tableTarifsAppliques.getColumns().add(ComposantsUi.colonneTexte("Service",
                LigneTarifHistorique::getService, 120, "CENTER_LEFT"));
        tableTarifsAppliques.getColumns().add(ComposantsUi.colonneTexte("Catégorie",
                LigneTarifHistorique::getCategorie, 110, "CENTER_LEFT"));
        tableTarifsAppliques.getColumns().add(ComposantsUi.colonneTexte("Tarif actuel",
                LigneTarifHistorique::getTarifActuel, 160, "CENTER_LEFT"));
        tableTarifsAppliques.getColumns().add(ComposantsUi.colonneTexte("Tarifs déjà appliqués sur les factures",
                LigneTarifHistorique::getTarifsUtilises, 330, "CENTER_LEFT"));
        tableTarifsAppliques.getColumns().add(ComposantsUi.colonneTexte("Factures émises",
                LigneTarifHistorique::getNombreFactures, 120, "CENTER"));
        tableTarifsAppliques.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    }

    private void chargerValeursDansChamps() {
        GestionTarifs t = fournisseur.getGestionTarifs();
        tfEauParticulier.setText(nombrePourChamp(t.getTarifEauParticulier()));
        tfEauEntreprise.setText(nombrePourChamp(t.getTarifEauEntreprise()));
        tfElectriciteParticulier.setText(nombrePourChamp(t.getTarifElectriciteParticulier()));
        tfElectriciteEntreprise.setText(nombrePourChamp(t.getTarifElectriciteEntreprise()));
        majSimulation();
    }

    private String nombrePourChamp(double valeur) {
        return FormatUtil.formaterMontantSansDevise(valeur).replace(" ", "");
    }

    private double lireTarifOuDefaut(TextField champ, double defaut) {
        try {
            return ValidationUtil.analyserTarifPositif(champ.getText());
        } catch (Exception e) {
            return defaut;
        }
    }

    private void majSimulation() {
        if (!initialise || fournisseur == null) {
            return;
        }
        GestionTarifs t = fournisseur.getGestionTarifs();
        double eP = lireTarifOuDefaut(tfEauParticulier, t.getTarifEauParticulier());
        double eE = lireTarifOuDefaut(tfEauEntreprise, t.getTarifEauEntreprise());
        double lP = lireTarifOuDefaut(tfElectriciteParticulier, t.getTarifElectriciteParticulier());
        double lE = lireTarifOuDefaut(tfElectriciteEntreprise, t.getTarifElectriciteEntreprise());

        lblSimuEauParticulier.setText("Particulier : 25 m³ × "
                + FormatUtil.formaterMontant(eP) + " = "
                + FormatUtil.formaterMontant(FormatUtil.calculerMontant(25, eP)));
        lblSimuEauEntreprise.setText("Entreprise : 25 m³ × "
                + FormatUtil.formaterMontant(eE) + " = "
                + FormatUtil.formaterMontant(FormatUtil.calculerMontant(25, eE)));
        lblSimuElecParticulier.setText("Particulier : 150 kWh × "
                + FormatUtil.formaterMontant(lP) + " = "
                + FormatUtil.formaterMontant(FormatUtil.calculerMontant(150, lP)));
        lblSimuElecEntreprise.setText("Entreprise : 150 kWh × "
                + FormatUtil.formaterMontant(lE) + " = "
                + FormatUtil.formaterMontant(FormatUtil.calculerMontant(150, lE)));
    }

    @Override
    public void rafraichir() {
        initialiserControles();
        chargerValeursDansChamps();
        majTableauHistorique();
    }

    private void majTableauHistorique() {
        GestionTarifs t = fournisseur.getGestionTarifs();
        List<LigneTarifHistorique> lignes = new ArrayList<>();
        lignes.add(construireLigne("Eau", "Particulier", TypeService.EAU, CategorieAbonne.PARTICULIER,
                t.getTarifEauParticulier()));
        lignes.add(construireLigne("Eau", "Entreprise", TypeService.EAU, CategorieAbonne.ENTREPRISE,
                t.getTarifEauEntreprise()));
        lignes.add(construireLigne("Électricité", "Particulier", TypeService.ELECTRICITE, CategorieAbonne.PARTICULIER,
                t.getTarifElectriciteParticulier()));
        lignes.add(construireLigne("Électricité", "Entreprise", TypeService.ELECTRICITE, CategorieAbonne.ENTREPRISE,
                t.getTarifElectriciteEntreprise()));
        tableTarifsAppliques.getItems().setAll(lignes);

        long differentes = compterFacturesAvecTarifDifferent();
        lblHistoriqueTarifs.setText(
                fournisseur.getFactures().size() + " facture(s) émise(s) dans la session, dont "
                        + differentes + " dont le tarif appliqué diffère du tarif actuellement en vigueur "
                        + "(elles restent strictement inchangées).");
    }

    private LigneTarifHistorique construireLigne(String service, String categorie,
                                                TypeService typeService, CategorieAbonne cat,
                                                double tarifActuel) {
        TreeSet<Double> distincts = new TreeSet<>();
        int nb = 0;
        for (Facture f : fournisseur.getFactures()) {
            if (f.getTypeService() == typeService
                    && f.getAbonnement().getAbonne().getCategorieAbonne() == cat) {
                nb++;
                distincts.add(f.getTarifApplique());
            }
        }
        StringBuilder sb = new StringBuilder();
        if (distincts.isEmpty()) {
            sb.append("Aucune facture émise");
        } else {
            boolean premier = true;
            for (Double valeur : distincts) {
                if (!premier) {
                    sb.append(", ");
                }
                sb.append(FormatUtil.formaterTarifAvecUnite(valeur, typeService));
                premier = false;
            }
        }
        return new LigneTarifHistorique(service, categorie,
                FormatUtil.formaterTarifAvecUnite(tarifActuel, typeService), sb.toString(),
                String.valueOf(nb));
    }

    private long compterFacturesAvecTarifDifferent() {
        GestionTarifs t = fournisseur.getGestionTarifs();
        int nb = 0;
        for (Facture f : fournisseur.getFactures()) {
            double courant = t.getTarif(f.getTypeService(), f.getAbonnement().getAbonne());
            if (!FormatUtil.montantsEgaux(courant, f.getTarifApplique())) {
                nb++;
            }
        }
        return nb;
    }

    @FXML
    private void enregistrerTarifs() {
        try {
            double eauP = ValidationUtil.analyserTarifPositif(tfEauParticulier.getText());
            double eauE = ValidationUtil.analyserTarifPositif(tfEauEntreprise.getText());
            double elecP = ValidationUtil.analyserTarifPositif(tfElectriciteParticulier.getText());
            double elecE = ValidationUtil.analyserTarifPositif(tfElectriciteEntreprise.getText());

            fournisseur.modifierTarifs(eauP, eauE, elecP, elecE);
            chargerValeursDansChamps();
            majTableauHistorique();
            ComposantsUi.afficherBanniere(lblBandeauTarifs,
                    "Les 4 tarifs ont été mis à jour avec succès. Les factures déjà émises conservent leur tarif d'origine.", true);
        } catch (Exception e) {
            ComposantsUi.afficherBanniere(lblBandeauTarifs, e.getMessage(), false);
        }
    }

    @FXML
    private void annulerSaisieTarifs() {
        chargerValeursDansChamps();
        ComposantsUi.afficherBanniere(lblBandeauTarifs,
                "Les champs ont été rétablis aux valeurs des tarifs actuellement en vigueur.", true);
    }

    @FXML
    private void revenirTarifsDefaut() {
        boolean ok = DialoguesCommuns.confirmer(
                "Rétablir les tarifs initiaux",
                "Voulez-vous rétablir les 4 tarifs par défaut ?\n\n"
                        + "• Eau Particulier : 50 DA / m³\n"
                        + "• Eau Entreprise : 80 DA / m³\n"
                        + "• Électricité Particulier : 10 DA / kWh\n"
                        + "• Électricité Entreprise : 15 DA / kWh\n\n"
                        + "Les factures déjà émises ne seront pas modifiées.",
                "Oui, rétablir", fenetre());
        if (!ok) {
            return;
        }
        fournisseur.modifierTarifs(
                GestionTarifs.TARIF_DEFAUT_EAU_PARTICULIER,
                GestionTarifs.TARIF_DEFAUT_EAU_ENTREPRISE,
                GestionTarifs.TARIF_DEFAUT_ELECTRICITE_PARTICULIER,
                GestionTarifs.TARIF_DEFAUT_ELECTRICITE_ENTREPRISE);
        chargerValeursDansChamps();
        majTableauHistorique();
        ComposantsUi.afficherBanniere(lblBandeauTarifs,
                "Les tarifs initiaux ont été rétablis (50 / 80 / 10 / 15 DA).", true);
    }

    private Window fenetre() {
        return DialoguesCommuns.fenetreDe(racine);
    }
}
