import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import controller.MainController;
import controller.StatistiquesController;
import enums.ModePaiement;
import enums.StatutFacture;
import enums.TypeService;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Bounds;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import javafx.util.Duration;
import model.Abonne;
import model.Abonnement;
import model.Consommation;
import model.Facture;
import service.FiltreStatistiques;
import service.Fournisseur;
import service.Statistiques;
import util.FormatUtil;
import view.DialoguesCommuns;
import view.DialoguesFormulaires;
import view.PdfExportService;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Outil de vérification automatisée de l'interface JavaFX :
 *  - chargement réel de MainView.fxml et des 9 pages via les boutons de la barre latérale ;
 *  - parcours utilisateurs réels (saisie avec erreurs et génération automatique de facture,
 *    modification d'une consommation impayée, changement de tarifs et conservation du tarifApplique,
 *    paiement intégral confirmé via les dialogues modaux, double paiement refusé, filtres statistiques) ;
 *  - audit géométrique automatique à 1440x900 et à la taille minimale 1180x760 ;
 *  - captures d'écran PNG dans docs/captures/ et export + contrôle PDF (OpenPDF) dans docs/.
 *
 * Compilation et exécution depuis la racine du projet : voir README.md.
 */
public class VerificationInterface {

    public static void main(String[] args) {
        Application.launch(AppInterface.class, args);
    }

    public static class AppInterface extends Application {

        private final List<String> journal = new ArrayList<>();
        private final List<String> erreurs = new ArrayList<>();
        private final List<Dialog<?>> dialoguesOuverts = new ArrayList<>();
        private final List<Runnable> etapes = new ArrayList<>();

        private Stage stage;
        private Fournisseur fournisseur;
        private MainController controleur;
        private Scene scene;
        private File dossierCaptures;
        private File dossierCapturesCompletes;
        private int indiceEtape = 0;
        private boolean etapeAsynchrone = false;

        @Override
        public void start(Stage primaryStage) {
            stage = primaryStage;
            try {
                dossierCaptures = new File("docs/captures");
                dossierCapturesCompletes = new File("docs/captures/pages-completes");
                dossierCaptures.mkdirs();
                dossierCapturesCompletes.mkdirs();

                fournisseur = new Fournisseur();
                FXMLLoader loader = new FXMLLoader(
                        getClass().getResource("/view/fxml/MainView.fxml"));
                Parent racine = loader.load();
                controleur = loader.getController();

                scene = new Scene(racine, 1440, 900);
                stage.initStyle(StageStyle.UNDECORATED);
                stage.setTitle("AquaElec Management — Vérification automatisée");
                stage.setScene(scene);
                controleur.setFournisseur(fournisseur);
                stage.setWidth(1440);
                stage.setHeight(900);
                stage.setX(0);
                stage.setY(0);
                stage.show();

                preparerEtapes();
                enchainer();
            } catch (Exception e) {
                e.printStackTrace();
                erreurs.add("Erreur fatale au démarrage : " + e);
                terminer();
            }
        }

        // =========================================================================
        // PLANIFICATION DES ÉTAPES DE VÉRIFICATION
        // =========================================================================

        private void preparerEtapes() {
            // 0. Analyse XML des styleClass séparés par virgule
            etapes.add(() -> {
                try {
                    String xml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                            + "<?import javafx.scene.control.Button?>"
                            + "<Button xmlns=\"http://javafx.com/javafx/25\" text=\"Test\" "
                            + "styleClass=\"btn-primary,btn-toolbar\"/>";
                    Button b = new FXMLLoader().load(
                            new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
                    journal.add("styleClass parsé depuis FXML : " + b.getStyleClass());
                    verifier(b.getStyleClass().contains("btn-primary")
                                    && b.getStyleClass().contains("btn-toolbar")
                                    && !b.getStyleClass().contains("btn-primary,btn-toolbar"),
                            "Les classes CSS séparées par une virgule dans FXML sont bien découpées.");
                } catch (Exception e) {
                    erreurs.add("Exception lors du test styleClass : " + e);
                }
            });

            // 1. État vide du tableau de bord
            etapes.add(() -> {
                verifier(fournisseur.estVide(), "La session démarre vide.");
                verifier("dashboard".equals(controleur.getClePageCourante()),
                        "La page initiale est bien le tableau de bord.");
                Button btnDemo = trouverBoutonParTexte(scene.getRoot(),
                        "Charger les données de démonstration");
                verifier(btnDemo != null,
                        "Le bouton de chargement de démonstration est présent en session vide.");
                capturer(scene.getRoot(), new File(dossierCaptures, "01-tableau-de-bord-vide.png"));
                auditerDisposition(scene.getRoot(), "tableau-de-bord-vide");
            });

            // 2. Chargement de la démo via le vrai bouton du tableau de bord
            etapes.add(() -> {
                Button btnDemo = trouverBoutonParTexte(scene.getRoot(),
                        "Charger les données de démonstration");
                if (btnDemo != null) {
                    btnDemo.fire();
                }
                verifier(!fournisseur.estVide(), "Le bouton de démo a chargé les données.");
                verifier(fournisseur.getAbonnes().size() == 7
                                && fournisseur.getAbonnements().size() == 10
                                && fournisseur.getFactures().size() == 21
                                && fournisseur.getPaiements().size() == 16,
                        "Jeu de démonstration complet : 7 abonnés, 10 abonnements, 21 factures, 16 paiements.");
                verifier(FormatUtil.montantsEgaux(
                                fournisseur.getStatistiques().getRevenuTotalEncaisse(), 82280.0),
                        "Revenu encaissé de démonstration = 82 280,00 DA.");
                verifier(fournisseur.integriteIdentifiantsValide(),
                        "L'intégrité des identifiants uniques est respectée.");
                capturerPageCourante("dashboard", "02-tableau-de-bord-demo.png");
                capturerContenuComplet("dashboard", "02-tableau-de-bord-demo-complet.png");
                auditerDisposition(scene.getRoot(), "tableau-de-bord-demo");
            });

            // 3 à 10. Navigation par les vrais boutons de la barre latérale
            String[][] pages = {
                    {"abonnes", "03-abonnes"},
                    {"abonnements", "04-abonnements"},
                    {"consommations", "05-consommations"},
                    {"factures", "06-factures"},
                    {"paiements", "07-paiements"},
                    {"tarifs", "08-tarifs"},
                    {"statistiques", "09-statistiques"},
                    {"apropos", "10-apropos"}
            };
            for (int i = 0; i < pages.length; i++) {
                final String cle = pages[i][0];
                final String base = pages[i][1];
                final int indexBouton = i + 1;
                etapes.add(() -> {
                    List<Button> boutons = controleur.getBoutonsNavigation();
                    boutons.get(indexBouton).fire();
                    verifier(cle.equals(controleur.getClePageCourante()),
                            "Navigation par bouton latéral vers « " + cle + " ».");
                    verifier(controleur.getVue(cle) != null && controleur.getControleur(cle) != null,
                            "Chargement FXML complet de la page « " + cle
                                    + " » (contrôleur et vue non nuls).");

                    // Vérifications fonctionnelles propres à certaines pages
                    if ("abonnes".equals(cle)) {
                        TableView<?> table = trouverParId(controleur.getVue(cle), "tableAbonnes");
                        TextField tfRecherche = trouverParId(controleur.getVue(cle), "tfRecherche");
                        verifier(table != null && tfRecherche != null,
                                "Contrôles tableAbonnes et tfRecherche présents dans la page Abonnés.");
                        verifier(table.getItems().size() == 7,
                                "La table des abonnés affiche les 7 abonnés de la démo.");
                        tfRecherche.setText("Rachid");
                        verifier(table.getItems().size() == 1,
                                "La recherche instantanée « Rachid » filtre la table à 1 ligne.");
                        tfRecherche.clear();
                        verifier(table.getItems().size() == 7,
                                "L'effacement de la recherche réaffiche les 7 abonnés.");
                    } else if ("factures".equals(cle)) {
                        Label lblTotal = trouverParId(controleur.getVue(cle), "lblMontantTotal");
                        Label lblPaye = trouverParId(controleur.getVue(cle), "lblMontantPaye");
                        Label lblImpaye = trouverParId(controleur.getVue(cle), "lblMontantImpaye");
                        @SuppressWarnings("unchecked")
                        TableView<Facture> tableFac = trouverParId(controleur.getVue(cle), "tableFactures");
                        verifier(tableFac != null && lblTotal != null && lblPaye != null && lblImpaye != null,
                                "Contrôles financiers et tableau présents dans la page Factures.");
                        BigDecimal totalBD = BigDecimal.ZERO, payeBD = BigDecimal.ZERO, impayeBD = BigDecimal.ZERO;
                        for (Facture f : tableFac.getItems()) {
                            BigDecimal m = BigDecimal.valueOf(f.getMontantTotal());
                            totalBD = totalBD.add(m);
                            if (f.isPayee()) {
                                payeBD = payeBD.add(m);
                            } else {
                                impayeBD = impayeBD.add(m);
                            }
                        }
                        String tTotal = lblTotal.getText();
                        String tPaye = lblPaye.getText();
                        String tImpaye = lblImpaye.getText();
                        journal.add("Indicateurs Factures : lignes=" + tableFac.getItems().size()
                                + " affichés=[" + tTotal + " | " + tPaye + " | " + tImpaye + "] attendus=["
                                + FormatUtil.formaterMontant(totalBD.doubleValue()) + " | "
                                + FormatUtil.formaterMontant(payeBD.doubleValue()) + " | "
                                + FormatUtil.formaterMontant(impayeBD.doubleValue()) + "]");
                        verifier(tableFac.getItems().size() == fournisseur.getFactures().size()
                                        && tTotal.equals(FormatUtil.formaterMontant(totalBD.doubleValue()))
                                        && tPaye.equals(FormatUtil.formaterMontant(payeBD.doubleValue()))
                                        && tImpaye.equals(FormatUtil.formaterMontant(impayeBD.doubleValue())),
                                "Les 3 indicateurs financiers de la page Factures correspondent aux factures.");
                        TableView<?> table = tableFac;
                        ComboBox<?> cbStatut = trouverParId(controleur.getVue(cle), "cbStatut");
                        verifier(cbStatut != null, "ComboBox cbStatut présente dans la page Factures.");
                        @SuppressWarnings("unchecked")
                        ComboBox<StatutFacture> cb = (ComboBox<StatutFacture>) cbStatut;
                        cb.setValue(StatutFacture.PAYEE);
                        verifier(table.getItems().size() == 16,
                                "Le filtre de statut « Payée » affiche les 16 factures réglées.");
                        Button btnReset = trouverParId(controleur.getVue(cle), "btnReinitialiser");
                        verifier(btnReset != null, "Bouton Réinitialiser présent dans la page Factures.");
                        btnReset.fire();
                        verifier(table.getItems().size() == 21,
                                "La réinitialisation des filtres réaffiche les 21 factures.");
                    }

                    capturerPageCourante(cle, base + ".png");
                    capturerContenuComplet(cle, base + "-complet.png");
                    if (controleur.getVue(cle) != null) {
                        auditerDisposition(scene.getRoot(), cle);
                    }
                });
            }

            // 11. Aperçu de facture (dialogue non bloquant) + export PDF
            etapes.add(() -> {
                etapeAsynchrone = true;
                List<Facture> facturesEau = fournisseur.rechercherFactures(
                        null, null, TypeService.EAU, null, null);
                Facture facEau = facturesEau.get(0);
                Dialog<Void> dlg = DialoguesCommuns.creerDialogueDetailsFacture(
                        facEau, fournisseur, stage, null);
                dialoguesOuverts.add(dlg);
                dlg.show();

                PauseTransition pause = new PauseTransition(Duration.millis(600));
                pause.setOnFinished(ev -> Platform.runLater(() -> {
                    try {
                        capturer(dlg.getDialogPane(),
                                new File(dossierCaptures, "11-apercu-facture.png"));
                        auditerDisposition(dlg.getDialogPane(), "apercu-facture");
                    } catch (Exception e) {
                        erreurs.add("Erreur capture dialogue : " + e);
                    }
                    try {
                        exporterEtVerifierPdf(facEau,
                                new File("docs/exemple-facture.pdf"), "m³");
                        Facture elecPayee = null;
                        for (Facture f : fournisseur.getFactures()) {
                            if (f.getTypeService() == TypeService.ELECTRICITE && f.isPayee()) {
                                elecPayee = f;
                                break;
                            }
                        }
                        if (elecPayee != null) {
                            exporterEtVerifierPdf(elecPayee,
                                    new File("docs/exemple-facture-electricite.pdf"), "kWh");
                        } else {
                            erreurs.add("Aucune facture d'électricité payée pour l'exemple PDF.");
                        }
                    } catch (Exception e) {
                        erreurs.add("Erreur export/vérification PDF : " + e);
                        e.printStackTrace();
                    }
                    fermerTousLesDialogues();
                    continuerApresPause();
                }));
                pause.play();
            });

            // 12. Modification UI d'une consommation impayée (tarif d'origine 60 DA conservé)
            etapes.add(() -> {
                Facture cible = null;
                for (Facture f : fournisseur.getFactures()) {
                    if (!f.isPayee() && f.getTypeService() == TypeService.EAU
                            && FormatUtil.montantsEgaux(f.getTarifApplique(), 60.0)
                            && FormatUtil.montantsEgaux(fournisseur.getGestionTarifs()
                                    .getTarifEauParticulier(), 50.0)) {
                        cible = f;
                        break;
                    }
                }
                verifier(cible != null,
                        "Présence d'une facture impayée à tarifApplique=60 DA (tarif actuel 50 DA) pour le test UI.");
                if (cible == null) {
                    return;
                }
                final String numeroAvant = cible.getNumero();
                final double montantAvant = cible.getMontantTotal();
                Consommation conso = cible.getConsommation();

                final String[] apercuVu = {null};
                SequenceDialogues seq = new SequenceDialogues()
                        .ajouter("Modifier la consommation — Facture " + numeroAvant, dp -> {
                            TextField tf = trouverPremier(dp, TextField.class);
                            verifier(tf != null, "Le champ de nouvelle quantité est présent dans la boîte de modification.");
                            tf.setText("40");
                            for (Label l : labelsParStyle(dp, "label")) {
                                if (l.getText() != null && l.getText().startsWith("Nouveau montant")) {
                                    apercuVu[0] = l.getText();
                                }
                            }
                            capturer(dp, new File(dossierCaptures, "12-modification-consommation.png"));
                            cliquerBouton(dp, "Enregistrer et recalculer");
                        });
                Facture resultat = executerAvecDialogues(seq,
                        () -> DialoguesFormulaires.afficherModificationConsommation(conso, fournisseur, stage));

                verifier(resultat != null, "La modification de consommation non payée a abouti.");
                verifier(numeroAvant.equals(cible.getNumero()),
                        "Le numéro de facture (" + numeroAvant + ") est conservé après modification.");
                verifier(FormatUtil.montantsEgaux(cible.getTarifApplique(), 60.0),
                        "Le tarif d'origine 60 DA est conservé (pas de réapplication du tarif courant 50 DA).");
                verifier(FormatUtil.montantsEgaux(cible.getMontantTotal(), 2400.0)
                                && FormatUtil.montantsEgaux(cible.getMontantTotal(), montantAvant) == false,
                        "Montant recalculé = 40 × 60 = 2 400,00 DA.");
                verifier(apercuVu[0] != null && apercuVu[0].contains(FormatUtil.formaterMontant(2400.0)),
                        "L'aperçu en direct du dialogue affiche le nouveau montant avec le tarif d'origine.");

                // Refus de modification sur facture déjà payée
                Facture payee = null;
                Consommation consoPayee = null;
                for (Facture f : fournisseur.getFactures()) {
                    if (f.isPayee()) {
                        payee = f;
                        consoPayee = f.getConsommation();
                        break;
                    }
                }
                final double montantPayeeAvant = payee.getMontantTotal();
                final Consommation consoPayeeFinale = consoPayee;
                final String[] messageRefus = {null};
                SequenceDialogues seqRefus = new SequenceDialogues()
                        .ajouter("Modification refusée", dp -> {
                            messageRefus[0] = texteComplet(dp);
                            fermerParBoutonPrincipal(dp);
                        });
                Facture resRefus = executerAvecDialogues(seqRefus,
                        () -> DialoguesFormulaires.afficherModificationConsommation(
                                consoPayeeFinale, fournisseur, stage));
                verifier(resRefus == null && messageRefus[0] != null
                                && messageRefus[0].contains("Impossible de modifier une facture payée."),
                        "La modification d'une facture payée est refusée avec le message exact requis.");
                verifier(FormatUtil.montantsEgaux(payee.getMontantTotal(), montantPayeeAvant),
                        "Le montant de la facture payée est resté inchangé.");
            });

            // 13. Modification des tarifs via la page Tarifs et invariance des factures existantes
            etapes.add(() -> {
                controleur.getBoutonsNavigation().get(6).fire();
                verifier("tarifs".equals(controleur.getClePageCourante()),
                        "Navigation vers la page Tarifs.");
                Parent vue = controleur.getVue("tarifs");

                TextField tfEP = trouverParId(vue, "tfEauParticulier");
                TextField tfEE = trouverParId(vue, "tfEauEntreprise");
                TextField tfLP = trouverParId(vue, "tfElectriciteParticulier");
                TextField tfLE = trouverParId(vue, "tfElectriciteEntreprise");
                Button btnEnregistrer = trouverParId(vue, "btnEnregistrer");
                Label bandeau = trouverParId(vue, "lblBandeauTarifs");

                // Saisie invalide (tarif nul)
                tfEP.setText("0");
                btnEnregistrer.fire();
                verifier(FormatUtil.montantsEgaux(
                                fournisseur.getGestionTarifs().getTarifEauParticulier(), 50.0)
                                && bandeau != null && bandeau.isVisible() && bandeau.getText() != null
                                && !bandeau.getText().isBlank(),
                        "Un tarif nul est refusé avec bannière d'erreur et sans modifier les tarifs en vigueur.");

                // Saisie valide des 4 nouveaux tarifs
                tfEP.setText("55");
                tfEE.setText("85");
                tfLP.setText("12");
                tfLE.setText("18");
                Map<String, Double> tarifsAvant = new HashMap<>();
                for (Facture f : fournisseur.getFactures()) {
                    tarifsAvant.put(f.getNumero(), f.getTarifApplique());
                }
                btnEnregistrer.fire();

                var t = fournisseur.getGestionTarifs();
                verifier(FormatUtil.montantsEgaux(t.getTarifEauParticulier(), 55.0)
                                && FormatUtil.montantsEgaux(t.getTarifEauEntreprise(), 85.0)
                                && FormatUtil.montantsEgaux(t.getTarifElectriciteParticulier(), 12.0)
                                && FormatUtil.montantsEgaux(t.getTarifElectriciteEntreprise(), 18.0),
                        "Les 4 tarifs sont mis à jour via le formulaire (55 / 85 / 12 / 18 DA).");
                boolean tousConserves = true;
                for (Facture f : fournisseur.getFactures()) {
                    Double avant = tarifsAvant.get(f.getNumero());
                    if (avant == null || !FormatUtil.montantsEgaux(avant, f.getTarifApplique())) {
                        tousConserves = false;
                    }
                }
                verifier(tousConserves,
                        "Toutes les factures déjà émises conservent strictement leur tarifApplique d'origine.");
                Label simu = trouverParId(vue, "lblSimuEauParticulier");
                verifier(simu != null && simu.getText().contains(FormatUtil.formaterMontant(25 * 55.0)),
                        "La simulation instantanée reflète le tarif saisi (25 m³ × 55 DA).");

                capturerPageCourante("tarifs", "13-tarifs-modifies.png");
                auditerDisposition(scene.getRoot(), "tarifs-modifies");

                // Retour aux tarifs initiaux via le bouton dédié + confirmation modale
                Button btnDefaut = trouverParId(vue, "btnDefaut");
                SequenceDialogues seqDefaut = new SequenceDialogues()
                        .ajouter("Rétablir les tarifs initiaux", dp -> {
                            verifier(texteComplet(dp).contains("Les factures déjà émises ne seront pas modifiées."),
                                    "Le message de confirmation rappelle l'immutabilité des factures émises.");
                            cliquerBouton(dp, "Oui, rétablir");
                        });
                executerAvecDialogues(seqDefaut, () -> {
                    btnDefaut.fire();
                    return null;
                });
                verifier(FormatUtil.montantsEgaux(t.getTarifEauParticulier(), 50.0)
                                && FormatUtil.montantsEgaux(t.getTarifEauEntreprise(), 80.0)
                                && FormatUtil.montantsEgaux(t.getTarifElectriciteParticulier(), 10.0)
                                && FormatUtil.montantsEgaux(t.getTarifElectriciteEntreprise(), 15.0),
                        "Le bouton de rétablissement confirmé ramène les tarifs à 50 / 80 / 10 / 15 DA.");
            });

            // 14. Saisie de consommation via le formulaire de la page Consommations
            etapes.add(() -> {
                controleur.getBoutonsNavigation().get(3).fire();
                verifier("consommations".equals(controleur.getClePageCourante()),
                        "Navigation vers la page Consommations.");
                Parent vue = controleur.getVue("consommations");

                @SuppressWarnings("unchecked")
                ComboBox<Abonne> cbAbonne = trouverParId(vue, "cbAbonne");
                @SuppressWarnings("unchecked")
                ComboBox<Abonnement> cbAbonnement = trouverParId(vue, "cbAbonnement");
                @SuppressWarnings("unchecked")
                ComboBox<Integer> cbMois = trouverParId(vue, "cbMois");
                @SuppressWarnings("unchecked")
                Spinner<Integer> spAnnee = trouverParId(vue, "spAnnee");
                TextField tfQuantite = trouverParId(vue, "tfQuantite");
                DatePicker dpDate = trouverParId(vue, "dpDateEmission");
                Button btnEnregistrer = trouverParId(vue, "btnEnregistrer");
                Label bandeau = trouverParId(vue, "lblBandeauSaisie");
                Label alerteSaisie = trouverParId(vue, "lblAlerteSaisie");
                Label apercuMontant = trouverParId(vue, "lblApercuMontant");

                YearMonth courant = YearMonth.now();
                // Trouver un abonnement actif d'un abonné actif sans facture au mois courant
                Abonnement cible = null;
                for (Abonnement a : fournisseur.getAbonnements()) {
                    if (a.isActif() && a.getAbonne().isActif()
                            && !fournisseur.existeFacture(a, courant)) {
                        cible = a;
                        break;
                    }
                }
                verifier(cible != null,
                        "Un abonnement actif est disponible pour le mois courant (mois laissé libre par la démo).");
                if (cible == null) {
                    return;
                }

                cbAbonne.setValue(cible.getAbonne());
                cbAbonnement.setValue(cible);
                dpDate.setValue(LocalDate.now());
                cbMois.setValue(courant.getMonthValue());
                spAnnee.getValueFactory().setValue(courant.getYear());
                spAnnee.getEditor().setText(String.valueOf(courant.getYear()));

                int nbFacturesAvant = fournisseur.getFactures().size();

                tfQuantite.setText("abc");
                btnEnregistrer.fire();
                verifier(bandeau.isVisible()
                                && "La quantité saisie doit être un nombre numérique valide."
                                .equals(bandeau.getText())
                                && fournisseur.getFactures().size() == nbFacturesAvant,
                        "Quantité non numérique refusée via le formulaire avec le message exact.");

                tfQuantite.setText("0");
                btnEnregistrer.fire();
                verifier("Cette consommation doit être supérieure à zéro.".equals(bandeau.getText())
                                && fournisseur.getFactures().size() == nbFacturesAvant,
                        "Quantité nulle refusée avec le message exact.");
                tfQuantite.setText("-3");
                btnEnregistrer.fire();
                verifier("Cette consommation doit être supérieure à zéro.".equals(bandeau.getText()),
                        "Quantité négative refusée avec le message exact.");

                // Doublon sur une période déjà facturée
                Facture existante = null;
                for (Facture f : fournisseur.getFactures()) {
                    if (f.getAbonnement() == cible) {
                        existante = f;
                        break;
                    }
                }
                verifier(existante != null, "Une facture antérieure existe pour tester l'anti-doublon.");
                YearMonth periodeExistante = existante.getPeriode();
                cbMois.setValue(Integer.valueOf(periodeExistante.getMonthValue()));
                spAnnee.getValueFactory().setValue(periodeExistante.getYear());
                spAnnee.getEditor().setText(String.valueOf(periodeExistante.getYear()));
                tfQuantite.setText("33");
                btnEnregistrer.fire();
                verifier(bandeau.getText() != null
                                && bandeau.getText().contains("Une facture existe déjà pour cette période.")
                                && fournisseur.getFactures().size() == nbFacturesAvant,
                        "Le doublon de période est bloqué et signalé clairement dans le formulaire.");

                // Sélection d'un abonné inactif (Rachid) : avertissement immédiat et blocage
                Abonne inactif = fournisseur.getAbonnes().stream()
                        .filter(a -> !a.isActif()).findFirst().orElse(null);
                if (inactif != null) {
                    cbAbonne.setValue(inactif);
                    verifier(alerteSaisie.isVisible()
                                    && alerteSaisie.getText() != null
                                    && alerteSaisie.getText().contains("Abonné inactif : opération impossible."),
                            "La sélection d'un abonné inactif affiche un avertissement immédiat exact.");
                    cbAbonne.setValue(cible.getAbonne());
                    cbAbonnement.setValue(cible);
                }

                // Saisie valide au format français (virgule décimale) -> facture automatique
                cbAbonnement.setValue(cible);
                cbMois.setValue(Integer.valueOf(courant.getMonthValue()));
                spAnnee.getValueFactory().setValue(courant.getYear());
                spAnnee.getEditor().setText(String.valueOf(courant.getYear()));
                tfQuantite.setText("12,5");
                double tarifCourant = fournisseur.getGestionTarifs().getTarif(
                        cible.getTypeService(), cible.getAbonne());
                double montantAttendu = FormatUtil.calculerMontant(12.5, tarifCourant);
                verifier(apercuMontant.getText().contains(FormatUtil.formaterMontant(montantAttendu)),
                        "L'aperçu du montant en direct est correct avant validation.");

                btnEnregistrer.fire();

                verifier(bandeau.isVisible() && bandeau.getText() != null
                                && bandeau.getText().contains("générée automatiquement"),
                        "Le bandeau confirme la génération automatique de la facture.");
                verifier(fournisseur.getFactures().size() == nbFacturesAvant + 1,
                        "Exactement une facture supplémentaire a été créée.");

                Facture factureCreee = null;
                for (Facture f : fournisseur.getFactures()) {
                    if (f.getAbonnement() == cible && courant.equals(f.getPeriode())) {
                        factureCreee = f;
                        break;
                    }
                }
                verifier(factureCreee != null
                                && factureCreee.getStatut() == StatutFacture.NON_PAYEE
                                && FormatUtil.montantsEgaux(factureCreee.getTarifApplique(), tarifCourant)
                                && FormatUtil.montantsEgaux(factureCreee.getMontantTotal(), montantAttendu)
                                && factureCreee.getNumero().matches("FAC-" + courant.getYear() + "-\\d{3}"),
                        "La facture générée est NON_PAYEE, au bon tarifApplique, au bon montant et numérotée FAC-AAAA-NNN.");

                Window wApercu = trouverFenetreVisible("Facture "
                        + (factureCreee != null ? factureCreee.getNumero() : ""));
                verifier(wApercu != null,
                        "La fenêtre d'aperçu de la nouvelle facture s'est ouverte automatiquement (non bloquante).");
                if (wApercu != null) {
                    capturer(wApercu.getScene().getRoot(),
                            new File(dossierCaptures, "14-apercu-auto-apres-saisie.png"));
                    ((Stage) wApercu).close();
                }

                capturerContenuComplet("consommations",
                        "14-consommations-apres-saisie-complet.png");
                auditerDisposition(scene.getRoot(), "consommations-apres-saisie");
            });

            // 15. Paiement intégral complet via la page Factures et refus du double paiement
            etapes.add(() -> {
                controleur.getBoutonsNavigation().get(4).fire();
                verifier("factures".equals(controleur.getClePageCourante()),
                        "Navigation vers la page Factures.");
                Parent vue = controleur.getVue("factures");

                Button btnReset = trouverParId(vue, "btnReinitialiser");
                btnReset.fire();

                YearMonth courant = YearMonth.now();
                Facture aPayer = null;
                for (Facture f : fournisseur.getFactures()) {
                    if (!f.isPayee() && courant.equals(f.getPeriode())) {
                        aPayer = f;
                        break;
                    }
                }
                if (aPayer == null) {
                    for (Facture f : fournisseur.getFactures()) {
                        if (!f.isPayee()) {
                            aPayer = f;
                            break;
                        }
                    }
                }
                verifier(aPayer != null, "Une facture non payée est disponible pour le test de règlement.");
                if (aPayer == null) {
                    return;
                }
                final Facture aPayerFinal = aPayer;
                final String numeroCible = aPayer.getNumero();
                final double montantCible = aPayer.getMontantTotal();
                final int nbPaiementsAvant = fournisseur.getPaiements().size();

                @SuppressWarnings("unchecked")
                TableView<Facture> table = trouverParId(vue, "tableFactures");
                table.getSelectionModel().clearSelection();
                table.getSelectionModel().select(aPayer);
                Button btnPayer = trouverParId(vue, "btnPayerSelection");
                verifier(!btnPayer.isDisabled(), "Le bouton « Payer » est actif pour une facture impayée.");

                final boolean[] montantLectureSeuleOk = {false};
                SequenceDialogues seqPaiement = new SequenceDialogues()
                        .ajouter("Paiement intégral — " + numeroCible, dp -> {
                            ComboBox<?> cbMode = trouverPremier(dp, ComboBox.class);
                            if (cbMode != null) {
                                @SuppressWarnings("unchecked")
                                ComboBox<ModePaiement> cb = (ComboBox<ModePaiement>) cbMode;
                                cb.getSelectionModel().select(ModePaiement.CARTE_BANCAIRE);
                            }
                            for (TextField tf : trouverTous(dp, TextField.class)) {
                                if (!tf.isEditable()
                                        && tf.getText().equals(FormatUtil.formaterMontant(montantCible))) {
                                    montantLectureSeuleOk[0] = true;
                                }
                            }
                            capturer(dp, new File(dossierCaptures, "15-dialogue-paiement.png"));
                            cliquerBouton(dp, "Confirmer le paiement");
                        })
                        .ajouter("Confirmer le règlement", dp -> {
                            verifier(texteComplet(dp).contains(FormatUtil.formaterMontant(montantCible)),
                                    "La boîte de confirmation récapitule le montant exact à encaisser.");
                            cliquerBouton(dp, "Oui, encaisser");
                        })
                        .ajouter("Paiement enregistré", dp -> {
                            verifier(texteComplet(dp).contains("marquée comme payée"),
                                    "Le message final confirme le passage au statut Payée.");
                            fermerParBoutonPrincipal(dp);
                        });

                executerAvecDialogues(seqPaiement, () -> {
                    btnPayer.fire();
                    return null;
                });

                verifier(aPayer.isPayee() && aPayer.getStatut() == StatutFacture.PAYEE,
                        "La facture est passée au statut Payée après confirmation du paiement.");
                verifier(aPayer.getPaiement() != null
                                && aPayer.getPaiement().getMode() == ModePaiement.CARTE_BANCAIRE,
                        "Le paiement enregistré porte le mode « Carte bancaire » choisi dans la boîte de dialogue.");
                verifier(FormatUtil.montantsEgaux(aPayer.getPaiement().getMontant(), montantCible),
                        "Le paiement est intégral (montant exact de la facture).");
                verifier(montantLectureSeuleOk[0],
                        "Le montant affiché dans la boîte de paiement est exact et en lecture seule.");
                verifier(fournisseur.getPaiements().size() == nbPaiementsAvant + 1,
                        "Un seul paiement a été ajouté à la liste des paiements.");

                Label bandeau = trouverParId(vue, "lblBandeauRetour");
                verifier(bandeau != null && bandeau.getText() != null
                                && bandeau.getText().contains("a été enregistré"),
                        "Le bandeau de la page Factures confirme l'enregistrement du paiement.");

                btnReset.fire();
                table.getSelectionModel().clearSelection();
                table.getSelectionModel().select(aPayer);
                verifier(btnPayer.isDisabled(),
                        "Le bouton « Payer » devient désactivé pour une facture déjà payée.");
                capturerPageCourante("factures", "16-factures-apres-paiement.png");
                auditerDisposition(scene.getRoot(), "factures-apres-paiement");

                // Double paiement refusé même par appel direct du dialogue de paiement
                final boolean[] resultatDouble = {true};
                SequenceDialogues seqDouble = new SequenceDialogues()
                        .ajouter("Paiement impossible", dp -> {
                            verifier(texteComplet(dp).contains("Cette facture est déjà payée."),
                                    "La tentative de second paiement affiche le message exact requis.");
                            fermerParBoutonPrincipal(dp);
                        });
                executerAvecDialogues(seqDouble, () -> resultatDouble[0] =
                        DialoguesCommuns.ouvrirDialoguePaiement(aPayerFinal, fournisseur, stage, null));
                verifier(!resultatDouble[0]
                                && fournisseur.getPaiements().size() == nbPaiementsAvant + 1,
                        "Le second paiement est refusé sans créer de paiement supplémentaire.");
            });

            // 16. Fiches de détails Abonné / Abonnement (avec désactivation d'un abonné inactif)
            etapes.add(() -> {
                Abonne rachid = fournisseur.getAbonnes().stream()
                        .filter(a -> !a.isActif()).findFirst().orElse(fournisseur.getAbonnes().get(0));
                SequenceDialogues seq = new SequenceDialogues()
                        .ajouter("Détails de l'abonné", dp -> {
                            verifier(dp.getChildrenUnmodifiable().size() > 0, "Fiche abonné non vide.");
                            capturer(dp, new File(dossierCaptures, "17-fiche-abonne-details.png"));
                            fermerParBoutonPrincipal(dp);
                        });
                executerAvecDialogues(seq, () -> {
                    DialoguesFormulaires.afficherDetailsAbonne(rachid, fournisseur, stage);
                    return null;
                });
            });

            // 17. Filtres multicritères Statistiques avec vérification des KPI calculés
            etapes.add(() -> {
                controleur.afficherPage("statistiques");
                Parent vue = controleur.getVue("statistiques");
                StatistiquesController sc = (StatistiquesController) controleur.getControleur("statistiques");

                Label lblResumeAvant = trouverParId(vue, "lblResumeFiltre");
                String resumeAvant = lblResumeAvant != null ? lblResumeAvant.getText() : "";

                YearMonth m1 = YearMonth.now().minusMonths(1);
                @SuppressWarnings("unchecked")
                ComboBox<Integer> cbAnnee = trouverParId(vue, "cbAnnee");
                @SuppressWarnings("unchecked")
                ComboBox<Integer> cbMois = trouverParId(vue, "cbMois");
                @SuppressWarnings("unchecked")
                ComboBox<TypeService> cbService = trouverParId(vue, "cbService");

                cbAnnee.getSelectionModel().select(Integer.valueOf(m1.getYear()));
                cbMois.getSelectionModel().select(Integer.valueOf(m1.getMonthValue()));
                cbService.getSelectionModel().select(TypeService.EAU);

                FiltreStatistiques f = sc.getFiltreCourant();
                verifier(Integer.valueOf(m1.getYear()).equals(f.getAnnee())
                                && Integer.valueOf(m1.getMonthValue()).equals(f.getMois())
                                && f.getTypeService() == TypeService.EAU,
                        "Les sélecteurs de Statistiques produisent un FiltreStatistiques cohérent.");

                Statistiques s = fournisseur.getStatistiques();
                VBox boiteKpiGeneral = trouverParId(vue, "boiteKpiGeneral");
                String premiereValeur = premiereValeurKpi(boiteKpiGeneral);
                verifier(String.valueOf(s.getTotalAbonnes(f)).equals(premiereValeur),
                        "Le KPI « Total abonnés » affiché correspond au calcul filtré de Statistiques ("
                                + premiereValeur + ").");
                String resumeApres = lblResumeAvant != null ? lblResumeAvant.getText() : "";
                verifier(!resumeApres.equals(resumeAvant) && resumeApres.contains("Année " + m1.getYear()),
                        "Le résumé des filtres actifs est mis à jour dynamiquement.");

                capturer(scene.getRoot(), new File(dossierCaptures, "18-statistiques-filtrees.png"));
                capturerContenuComplet("statistiques", "18-statistiques-filtrees-complet.png");
                auditerDisposition(scene.getRoot(), "statistiques-filtrees");

                Button btnReset = trouverParId(vue, "btnReinitialiser");
                btnReset.fire();
                verifier(sc.getFiltreCourant().getAnnee() == null
                                && sc.getFiltreCourant().getMois() == null
                                && sc.getFiltreCourant().getTypeService() == null,
                        "Le bouton Réinitialiser de Statistiques remet tous les filtres à zéro.");
            });

            // 18. Audit géométrique à la taille minimale de fenêtre (1180 × 760)
            etapes.add(() -> {
                etapeAsynchrone = true;
                stage.setWidth(1180);
                stage.setHeight(760);
                PauseTransition p = new PauseTransition(Duration.millis(500));
                p.setOnFinished(ev -> Platform.runLater(() -> {
                    try {
                        journal.add("Fenêtre à la taille minimale : stage=" + (int) stage.getWidth() + "x"
                                + (int) stage.getHeight() + " scene=" + (int) scene.getWidth() + "x"
                                + (int) scene.getHeight());
                        verifier(Math.abs(stage.getWidth() - 1180) < 2
                                        && Math.abs(stage.getHeight() - 760) < 2,
                                "La fenêtre atteint effectivement la taille minimale 1180x760.");
                        for (String cle : List.of("dashboard", "abonnes", "abonnements", "consommations",
                                "factures", "paiements", "tarifs", "statistiques", "apropos")) {
                            controleur.afficherPage(cle);
                            scene.getRoot().applyCss();
                            ((Parent) scene.getRoot()).layout();
                            auditerDisposition(scene.getRoot(), cle + "-1180x760");
                        }
                        capturer(scene.getRoot(), new File(dossierCaptures, "19-fenetre-1180x760.png"));
                    } catch (Exception e) {
                        erreurs.add("Erreur audit 1180x760 : " + e);
                        e.printStackTrace();
                    }
                    stage.setWidth(1440);
                    stage.setHeight(900);
                    continuerApresPause();
                }));
                p.play();
            });
        }

        // =========================================================================
        // OUTILS DE DIALOGUES MODAUX (PILOTAGE PAR LA FILE D'ÉVÉNEMENTS JAVA FX)
        // =========================================================================

        private record EtapeDialogue(String fragmentTitre, Consumer<DialogPane> action) {
        }

        private static class SequenceDialogues {
            private final List<EtapeDialogue> liste = new ArrayList<>();

            SequenceDialogues ajouter(String fragmentTitre, Consumer<DialogPane> action) {
                liste.add(new EtapeDialogue(fragmentTitre, action));
                return this;
            }
        }

        /**
         * Exécute un appel bloquant (showAndWait) sur le thread JavaFX tout en pilotant les boîtes
         * de dialogue via des temporisations qui continuent de s'exécuter dans les boucles imbriquées.
         */
        private <T> T executerAvecDialogues(SequenceDialogues sequence, java.util.function.Supplier<T> appelModal) {
            int[] index = {0};
            boolean[] stop = {false};
            long debut = System.currentTimeMillis();

            Runnable[] scrutation = new Runnable[1];
            scrutation[0] = () -> {
                if (stop[0] || index[0] >= sequence.liste.size()) {
                    return;
                }
                // Ré-armer AVANT l'action : si l'action ouvre une sous-boîte showAndWait imbriquée,
                // les battements suivants continuent de s'exécuter dans la boucle d'événements imbriquée.
                PauseTransition prochain = new PauseTransition(Duration.millis(60));
                prochain.setOnFinished(ev -> {
                    if (!stop[0]) {
                        Platform.runLater(scrutation[0]);
                    }
                });
                prochain.play();

                if (System.currentTimeMillis() - debut > 25000) {
                    stop[0] = true;
                    erreurs.add("Délai dépassé lors du pilotage des dialogues à l'étape « "
                            + sequence.liste.get(index[0]).fragmentTitre() + " ».");
                    fermerToutesLesFenetresDeDialogue();
                    return;
                }

                EtapeDialogue et = sequence.liste.get(index[0]);
                Window w = trouverFenetreVisible(et.fragmentTitre());
                if (w != null && w.isShowing() && w.getScene() != null
                        && w.getScene().getRoot() instanceof DialogPane dp) {
                    index[0]++;
                    try {
                        et.action().accept(dp);
                    } catch (Exception ex) {
                        erreurs.add("Erreur pendant le pilotage du dialogue « " + et.fragmentTitre()
                                + " » : " + ex);
                        ex.printStackTrace();
                        stop[0] = true;
                        fermerToutesLesFenetresDeDialogue();
                    }
                }
            };

            // Programme la première scrutation (via Platform.runLater, hors animation/layout)
            // avant d'entrer dans l'appel modal bloquant showAndWait().
            Platform.runLater(scrutation[0]);
            T resultat = appelModal.get();
            stop[0] = true;

            if (index[0] != sequence.liste.size()) {
                erreurs.add("Séquence de dialogues incomplète (" + index[0] + "/"
                        + sequence.liste.size() + " traitée(s)) pour : "
                        + sequence.liste.stream().map(EtapeDialogue::fragmentTitre)
                        .reduce((a, b) -> a + ", " + b).orElse(""));
            }
            fermerTousLesDialoguesOuvertsRestants();
            return resultat;
        }

        private static void fermerToutesLesFenetresDeDialogue() {
            for (Window w : List.copyOf(Window.getWindows())) {
                if (w.isShowing() && w.getScene() != null
                        && w.getScene().getRoot() instanceof DialogPane) {
                    w.hide();
                }
            }
        }

        private void fermerTousLesDialoguesOuvertsRestants() {
            for (Window w : List.copyOf(Window.getWindows())) {
                if (w.isShowing() && w != stage.getScene().getWindow()
                        && w.getScene() != null
                        && w.getScene().getRoot() instanceof DialogPane) {
                    w.hide();
                }
            }
            fermerTousLesDialogues();
        }

        private static Window trouverFenetreVisible(String fragmentTitre) {
            for (Window w : List.copyOf(Window.getWindows())) {
                if (w.isShowing() && w instanceof Stage st && st.getTitle() != null
                        && st.getTitle().contains(fragmentTitre)
                        && w.getScene() != null
                        && w.getScene().getRoot() instanceof DialogPane) {
                    return w;
                }
            }
            return null;
        }

        private static void cliquerBouton(DialogPane dp, String texteBouton) {
            for (ButtonType bt : dp.getButtonTypes()) {
                if (texteBouton.equals(bt.getText())) {
                    ButtonBase b = (ButtonBase) dp.lookupButton(bt);
                    if (b != null) {
                        b.fire();
                        return;
                    }
                }
            }
            // Repli : chercher parmi les boutons rendus
            for (Button b : trouverTous(dp, Button.class)) {
                if (texteBouton.equals(b.getText())) {
                    b.fire();
                    return;
                }
            }
            throw new IllegalStateException("Bouton introuvable dans la boîte de dialogue : « "
                    + texteBouton + " »");
        }

        private static void fermerParBoutonPrincipal(DialogPane dp) {
            for (ButtonType bt : dp.getButtonTypes()) {
                ButtonBar.ButtonData data = bt.getButtonData();
                if (data == ButtonBar.ButtonData.OK_DONE
                        || data == ButtonBar.ButtonData.CANCEL_CLOSE) {
                    ButtonBase b = (ButtonBase) dp.lookupButton(bt);
                    if (b != null) {
                        b.fire();
                        return;
                    }
                }
            }
            dp.getScene().getWindow().hide();
        }

        private static String texteComplet(Node racine) {
            StringBuilder sb = new StringBuilder();
            if (racine instanceof DialogPane dp && dp.getHeaderText() != null) {
                sb.append(dp.getHeaderText()).append('\n');
            }
            for (Label l : trouverTous(racine, Label.class)) {
                if (l.getText() != null && !l.getText().isBlank()) {
                    sb.append(l.getText()).append('\n');
                }
            }
            return sb.toString();
        }

        private static String premiereValeurKpi(VBox boite) {
            if (boite == null || boite.getChildren().isEmpty()) {
                return null;
            }
            Node ligne = boite.getChildren().get(0);
            if (!(ligne instanceof Parent pLigne) || pLigne.getChildrenUnmodifiable().isEmpty()) {
                return null;
            }
            List<Label> valeurs = labelsParStyle(pLigne.getChildrenUnmodifiable().get(0), "kpi-valeur");
            return valeurs.isEmpty() ? null : valeurs.get(0).getText();
        }

        // =========================================================================
        // PDF
        // =========================================================================

        private void exporterEtVerifierPdf(Facture fac, File fichier, String uniteAttendue) throws Exception {
            File produit = PdfExportService.exporterFacture(fac, fichier);
            verifier(produit.exists() && produit.length() > 1500,
                    "Fichier PDF créé et non vide (" + produit.length() + " octets) : " + produit.getName());
            byte[] entete = new byte[5];
            try (var in = Files.newInputStream(produit.toPath())) {
                int lus = in.read(entete);
                verifier(lus == 5, "5 premiers octets du PDF lus.");
            }
            verifier(new String(entete, StandardCharsets.US_ASCII).equals("%PDF-"),
                    "En-tête binaire %PDF- valide pour " + produit.getName());

            PdfReader reader = new PdfReader(produit.getAbsolutePath());
            try {
                int nbPages = reader.getNumberOfPages();
                verifier(nbPages == 1, "La facture tient sur une seule page A4 (" + nbPages + " page(s)).");
                var taille = reader.getPageSize(1);
                verifier(Math.abs(taille.getWidth() - 595.28) < 2 && Math.abs(taille.getHeight() - 841.89) < 2,
                        String.format(Locale.ROOT,
                                "Format de page A4 exact (%.1f x %.1f pt).", taille.getWidth(), taille.getHeight()));
                String texte = new PdfTextExtractor(reader).getTextFromPage(1);
                verifier(texte.contains(fac.getNumero()),
                        "Le numéro " + fac.getNumero() + " figure dans le PDF.");
                verifier(texte.contains("AquaElec Management"), "Le nom de l'entreprise figure dans le PDF.");
                verifier(texte.contains("FACTURE"), "Le titre FACTURE figure dans le PDF.");
                verifier(texte.contains(uniteAttendue), "L'unité " + uniteAttendue + " figure dans le PDF.");
                verifier(texte.contains("Électricité"),
                        "Les caractères accentués (Électricité) sont lisibles dans le PDF.");
                verifier(texte.contains("Période"), "Le mot accentué Période est lisible dans le PDF.");
                verifier(texte.contains(fac.getStatutTexte()), "Le statut de paiement figure dans le PDF.");
                journal.add("--- Extraction texte PDF " + produit.getName() + " ---\n" + texte.trim());
            } finally {
                reader.close();
            }
        }

        // =========================================================================
        // DÉROULEMENT DU PLAN D'ÉTAPES
        // =========================================================================

        private void continuerApresPause() {
            PauseTransition petitePause = new PauseTransition(Duration.millis(250));
            petitePause.setOnFinished(ev2 -> Platform.runLater(this::enchainer));
            petitePause.play();
        }

        private void enchainer() {
            if (indiceEtape >= etapes.size()) {
                PauseTransition fin = new PauseTransition(Duration.millis(250));
                fin.setOnFinished(e -> terminer());
                fin.play();
                return;
            }
            Runnable action = etapes.get(indiceEtape++);
            etapeAsynchrone = false;
            try {
                action.run();
            } catch (Exception e) {
                erreurs.add("Exception à l'étape " + indiceEtape + " : " + e);
                e.printStackTrace();
            }
            if (!etapeAsynchrone) {
                continuerApresPause();
            }
        }

        private void fermerTousLesDialogues() {
            for (Dialog<?> d : dialoguesOuverts) {
                try {
                    if (d.isShowing()) {
                        d.close();
                    }
                } catch (Exception ignored) {
                }
            }
            dialoguesOuverts.clear();
        }

        private void terminer() {
            fermerTousLesDialogues();
            journal.add("");
            journal.add("Nombre d'erreurs bloquantes : " + erreurs.size());
            for (String err : erreurs) {
                journal.add("[ÉCHEC] " + err);
            }
            journal.add(erreurs.isEmpty() ? "RESULTAT GLOBAL : SUCCÈS COMPLET"
                    : "RESULTAT GLOBAL : ÉCHECS DÉTECTÉS");

            try {
                Path fichierLog = Path.of("target", "verification-interface.txt");
                Files.writeString(fichierLog, String.join("\n", journal), StandardCharsets.UTF_8);
            } catch (Exception e) {
                e.printStackTrace();
            }

            System.out.println(erreurs.isEmpty() ? "VERIFICATION INTERFACE : SUCCES"
                    : "VERIFICATION INTERFACE : " + erreurs.size() + " ERREUR(S)");
            for (String err : erreurs) {
                System.out.println("  ERREUR : " + err);
            }
            try {
                stage.close();
            } catch (Exception ignored) {
            }
            Platform.exit();
            System.exit(erreurs.isEmpty() ? 0 : 1);
        }

        private void verifier(boolean condition, String description) {
            if (condition) {
                journal.add("[OK] " + description);
            } else {
                journal.add("[ÉCHEC] " + description);
                erreurs.add(description);
            }
        }

        private void capturer(Node noeud, File fichier) {
            try {
                noeud.applyCss();
                if (noeud instanceof Parent p) {
                    p.layout();
                }
                SnapshotParameters params = new SnapshotParameters();
                params.setFill(Color.WHITE);
                WritableImage img = noeud.snapshot(params, null);
                int largeur = (int) img.getWidth();
                int hauteur = (int) img.getHeight();
                BufferedImage bi = new BufferedImage(largeur, hauteur, BufferedImage.TYPE_INT_ARGB);
                for (int y = 0; y < hauteur; y++) {
                    for (int x = 0; x < largeur; x++) {
                        bi.setRGB(x, y, img.getPixelReader().getArgb(x, y));
                    }
                }
                ImageIO.write(bi, "png", fichier);
                journal.add("Capture enregistrée : " + fichier.getPath()
                        + " (" + largeur + "x" + hauteur + ")");
            } catch (Exception e) {
                erreurs.add("Erreur de capture " + fichier.getName() + " : " + e.getMessage());
                e.printStackTrace();
            }
        }

        private void capturerPageCourante(String cle, String nomFichier) {
            capturer(scene.getRoot(), new File(dossierCaptures, nomFichier));
        }

        private void capturerContenuComplet(String cle, String nomFichier) {
            Parent vue = controleur.getVue(cle);
            if (vue instanceof ScrollPane sp && sp.getContent() != null) {
                capturer(sp.getContent(), new File(dossierCapturesCompletes, nomFichier));
            }
        }

        // =========================================================================
        // AUDIT GÉOMÉTRIQUE AUTOMATIQUE DE LA DISPOSITION
        // =========================================================================

        private void auditerDisposition(Node racine, String contexte) {
            racine.applyCss();
            if (racine instanceof Parent pr) {
                pr.layout();
            }
            List<String> remarques = new ArrayList<>();
            verifierScrollHorizontal(racine, contexte, remarques);
            auditerNoeud(racine, contexte, remarques);
            journal.add("Audit disposition [" + contexte + "] : " + remarques.size() + " remarque(s).");
            for (String r : remarques) {
                journal.add("   - " + r);
            }
            verifier(remarques.isEmpty(), "Audit géométrique sans anomalie pour « " + contexte + " ».");
        }

        private void verifierScrollHorizontal(Node noeud, String contexte, List<String> remarques) {
            if (noeud instanceof ScrollPane sp && sp.getStyleClass().contains("page-scroll")
                    && sp.getContent() != null) {
                boolean hbarVisible = false;
                boolean vbarVisible = false;
                for (Node enfant : enfantsComplets(sp)) {
                    if (enfant instanceof ScrollBar sb) {
                        if (sb.getOrientation() == Orientation.HORIZONTAL) {
                            hbarVisible = sb.isVisible();
                        } else {
                            vbarVisible = sb.isVisible();
                        }
                    }
                }
                double largViewport = sp.getViewportBounds().getWidth();
                double largContenu = sp.getContent().getLayoutBounds().getWidth();
                journal.add(String.format(Locale.ROOT,
                        "   [Scroll] %s viewport=%.1fx%.1f contenu=%.1fx%.1f hbarVis=%b vbarVis=%b",
                        contexte, largViewport, sp.getViewportBounds().getHeight(),
                        largContenu, sp.getContent().getLayoutBounds().getHeight(),
                        hbarVisible, vbarVisible));
                if (hbarVisible || (sp.getHbarPolicy() != ScrollPane.ScrollBarPolicy.NEVER
                        && largContenu > largViewport + 1.5)) {
                    remarques.add(String.format(Locale.ROOT,
                            "Défilement horizontal actif dans %s : contenu %.1f px > viewport %.1f px",
                            contexte, largContenu, largViewport));
                }
            }
            for (Node enfant : enfantsComplets(noeud)) {
                verifierScrollHorizontal(enfant, contexte, remarques);
            }
        }

        private static List<Node> enfantsComplets(Node noeud) {
            List<Node> liste = new ArrayList<>();
            if (noeud instanceof Parent p) {
                for (Node e : p.getChildrenUnmodifiable()) {
                    if (!liste.contains(e)) {
                        liste.add(e);
                    }
                }
            }
            // Le contenu d'un ScrollPane / TitledPane n'est pas dans getChildrenUnmodifiable()
            if (noeud instanceof ScrollPane sp && sp.getContent() != null
                    && !liste.contains(sp.getContent())) {
                liste.add(sp.getContent());
            }
            if (noeud instanceof javafx.scene.control.TitledPane tp && tp.getContent() != null
                    && !liste.contains(tp.getContent())) {
                liste.add(tp.getContent());
            }
            if (noeud instanceof Control c && c.getSkin() != null
                    && c.getSkin().getNode() instanceof Parent peau) {
                for (Node enfantPeau : peau.getChildrenUnmodifiable()) {
                    if (!liste.contains(enfantPeau)) {
                        liste.add(enfantPeau);
                    }
                }
            }
            return liste;
        }

        private void auditerNoeud(Node noeud, String contexte, List<String> remarques) {
            if (!noeud.isVisible()) {
                return;
            }

            if (noeud instanceof Label lbl) {
                String txt = lbl.getText();
                boolean dansTable = estDansTable(noeud);
                if (txt != null && !txt.isBlank() && !lbl.isWrapText() && !dansTable) {
                    double pref = lbl.prefWidth(-1);
                    double reel = lbl.getWidth();
                    if (reel > 0 && reel < pref - 6) {
                        remarques.add("Label potentiellement tronqué (" + (int) reel + " px au lieu de "
                                + (int) pref + " px) : « "
                                + (txt.length() > 70 ? txt.substring(0, 70) + "..." : txt)
                                + " » classes=" + lbl.getStyleClass());
                    }
                }
            }
            if (noeud instanceof Button btn) {
                double pref = btn.prefWidth(-1);
                double reel = btn.getWidth();
                boolean dansTable = estDansTable(noeud);
                double tolerance = dansTable ? 2 : 4;
                if (reel > 0 && reel < pref - tolerance) {
                    remarques.add("Bouton compressé (" + (int) reel + " px au lieu de " + (int) pref
                            + " px)" + (dansTable ? " [en cellule]" : "") + " : « " + btn.getText() + " »");
                }
            }
            if (noeud instanceof ComboBox<?> cb && cb.getWidth() > 0 && !estDansTable(noeud)) {
                // NB : sous JavaFX 25, pour une ComboBox avec maxWidth=Double.MAX_VALUE,
                // cb.prefWidth(-1) renvoie la largeur de layout courante (et non la largeur
                // naturelle du contenu). On vérifie donc une largeur/hauteur minimale utile.
                if (cb.getWidth() < 110 || cb.getHeight() < 24) {
                    remarques.add("ComboBox trop réduite (" + (int) cb.getWidth() + "x"
                            + (int) cb.getHeight() + " px), id=" + cb.getId()
                            + ", valeur=" + cb.getValue());
                }
            }

            // Chevauchement de frères dans les conteneurs linéaires / grille / flot
            if (noeud instanceof HBox || noeud instanceof VBox || noeud instanceof GridPane
                    || noeud instanceof FlowPane) {
                if (!(noeud instanceof javafx.scene.control.IndexedCell<?>)) {
                    List<Region> regionsVisibles = new ArrayList<>();
                    for (Node enfant : ((Parent) noeud).getChildrenUnmodifiable()) {
                        if (enfant instanceof Region r && r.isVisible() && r.isManaged()
                                && r.getOpacity() > 0.05) {
                            boolean espaceurVide = r.getBackground() == null
                                    || r.getBackground().getFills().isEmpty();
                            if (!(espaceurVide && r.getStyleClass().isEmpty())) {
                                regionsVisibles.add(r);
                            }
                        }
                    }
                    for (int i = 0; i < regionsVisibles.size(); i++) {
                        for (int j = i + 1; j < regionsVisibles.size(); j++) {
                            Region a = regionsVisibles.get(i);
                            Region b = regionsVisibles.get(j);
                            Bounds ba = a.localToScene(a.getBoundsInLocal());
                            Bounds bb = b.localToScene(b.getBoundsInLocal());
                            double ix = Math.min(ba.getMaxX(), bb.getMaxX()) - Math.max(ba.getMinX(), bb.getMinX());
                            double iy = Math.min(ba.getMaxY(), bb.getMaxY()) - Math.max(ba.getMinY(), bb.getMinY());
                            if (ix > 4 && iy > 4) {
                                remarques.add("Chevauchement de conteneurs frères : "
                                        + decrireCourt(a) + " et " + decrireCourt(b));
                            }
                        }
                    }
                }
            }

            if (noeud instanceof VBox vbox) {
                for (Node enfant : vbox.getChildrenUnmodifiable()) {
                    if (enfant instanceof Region r && r.isVisible() && r.isManaged()) {
                        double minH = r.minHeight(r.getWidth());
                        if (r.getHeight() > 0 && minH > 0 && r.getHeight() < minH - 4) {
                            remarques.add("Hauteur sous le minimum dans VBox : " + decrireCourt(r)
                                    + " hauteur=" + (int) r.getHeight() + " min=" + (int) minH);
                        }
                    }
                }
            }

            if (noeud instanceof TableView<?> tv) {
                double somme = 0;
                for (var col : tv.getColumns()) {
                    somme += col.getWidth();
                }
                journal.add("   [Tableau] " + contexte + " largeur=" + (int) tv.getWidth()
                        + " sommeColonnes=" + (int) somme
                        + " lignes=" + tv.getItems().size());
                if (tv.getWidth() > 0 && somme > tv.getWidth() + 6) {
                    remarques.add("Colonnes de tableau dépassant la largeur visible ("
                            + (int) somme + " px > " + (int) tv.getWidth() + " px).");
                }
            }

            for (Node enfant : enfantsComplets(noeud)) {
                auditerNoeud(enfant, contexte, remarques);
            }
        }

        private static boolean estDansTable(Node n) {
            Node c = n.getParent();
            while (c != null) {
                if (c instanceof javafx.scene.control.TableCell<?, ?>) {
                    return true;
                }
                c = c.getParent();
            }
            return false;
        }

        private static String decrireCourt(Region r) {
            String texte = r instanceof Label l ? l.getText()
                    : r instanceof Button b ? b.getText() : r.getClass().getSimpleName();
            if (texte == null) {
                texte = r.getClass().getSimpleName();
            }
            if (texte.length() > 40) {
                texte = texte.substring(0, 40) + "...";
            }
            return "'" + texte + "' (" + r.getStyleClass() + ")";
        }

        // =========================================================================
        // RECHERCHE DANS L'ARBRE DE SCÈNE
        // =========================================================================

        private static <T> T trouverParId(Node racine, String id) {
            if (racine == null) {
                return null;
            }
            racine.applyCss();
            return trouverParIdRec(racine, id);
        }

        @SuppressWarnings("unchecked")
        private static <T> T trouverParIdRec(Node racine, String id) {
            if (racine == null) {
                return null;
            }
            if (id.equals(racine.getId())) {
                return (T) racine;
            }
            for (Node e : enfantsComplets(racine)) {
                T trouve = trouverParIdRec(e, id);
                if (trouve != null) {
                    return trouve;
                }
            }
            return null;
        }

        private static <T extends Node> T trouverPremier(Node racine, Class<T> type) {
            List<T> tous = trouverTous(racine, type);
            return tous.isEmpty() ? null : tous.get(0);
        }

        private static <T extends Node> List<T> trouverTous(Node racine, Class<T> type) {
            if (racine != null) {
                racine.applyCss();
            }
            return trouverTousRec(racine, type);
        }

        private static <T extends Node> List<T> trouverTousRec(Node racine, Class<T> type) {
            List<T> liste = new ArrayList<>();
            if (racine == null) {
                return liste;
            }
            if (type.isInstance(racine)) {
                liste.add(type.cast(racine));
            }
            for (Node e : enfantsComplets(racine)) {
                liste.addAll(trouverTousRec(e, type));
            }
            return liste;
        }

        private static List<Label> labelsParStyle(Node racine, String style) {
            List<Label> liste = new ArrayList<>();
            for (Label l : trouverTous(racine, Label.class)) {
                if (l.getStyleClass().contains(style)) {
                    liste.add(l);
                }
            }
            return liste;
        }

        private static Button trouverBoutonParTexte(Node racine, String texteExact) {
            for (Button b : trouverTous(racine, Button.class)) {
                if (texteExact.equals(b.getText())) {
                    return b;
                }
            }
            return null;
        }
    }
}
