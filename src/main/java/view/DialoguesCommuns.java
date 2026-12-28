package view;

import enums.ModePaiement;
import enums.StatutFacture;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Window;
import model.Facture;
import model.Paiement;
import service.Fournisseur;
import util.ComboBoxUtil;
import util.FormatUtil;

import java.awt.Desktop;
import java.io.File;
import java.util.Optional;

/**
 * Boîtes de dialogue communes à toute l'application, 100 % en français et stylisées avec le thème AquaElec.
 * Regroupe : alertes, confirmations, aperçu de facture (payer / imprimer / PDF) et paiement intégral confirmé.
 */
public final class DialoguesCommuns {

    private static File dernierDossierExport = new File(System.getProperty("user.home"));

    private DialoguesCommuns() {
    }

    // =========================================================================
    // STYLISATION COMMUNE DES DIALOGUES
    // =========================================================================

    public static void appliquerTheme(Dialog<?> dialogue, Window proprietaire) {
        DialogPane pane = dialogue.getDialogPane();
        String css = DialoguesCommuns.class.getResource("/view/css/style.css").toExternalForm();
        if (!pane.getStylesheets().contains(css)) {
            pane.getStylesheets().add(css);
        }
        if (!pane.getStyleClass().contains("dialog-moderne")) {
            pane.getStyleClass().add("dialog-moderne");
        }
        dialogue.initModality(Modality.APPLICATION_MODAL);
        if (proprietaire != null) {
            dialogue.initOwner(proprietaire);
        }
        dialogue.setResizable(true);
    }

    private static void configurerAlerte(Alert alerte, String titre, String entete, Window proprietaire) {
        alerte.setTitle("AquaElec Management — " + titre);
        alerte.setHeaderText(entete);
        String css = DialoguesCommuns.class.getResource("/view/css/style.css").toExternalForm();
        alerte.getDialogPane().getStylesheets().add(css);
        alerte.getDialogPane().getStyleClass().add("dialog-moderne");
        alerte.setResizable(true);
        if (proprietaire != null) {
            alerte.initOwner(proprietaire);
        } else if (alerte.getOwner() == null) {
            // Aucun parent obligatoire
        }
    }

    public static void information(String titre, String message, Window proprietaire) {
        Alert alerte = new Alert(Alert.AlertType.INFORMATION);
        configurerAlerte(alerte, titre, titre, proprietaire);
        alerte.setContentText(message);
        alerte.showAndWait();
    }

    public static void erreur(String titre, String message, Window proprietaire) {
        Alert alerte = new Alert(Alert.AlertType.ERROR);
        configurerAlerte(alerte, titre, titre, proprietaire);
        alerte.setContentText(message);
        alerte.showAndWait();
    }

    public static void avertissement(String titre, String message, Window proprietaire) {
        Alert alerte = new Alert(Alert.AlertType.WARNING);
        configurerAlerte(alerte, titre, titre, proprietaire);
        alerte.setContentText(message);
        alerte.showAndWait();
    }

    /**
     * Affiche une boîte de confirmation explicite avec boutons « Oui » et « Annuler ».
     */
    public static boolean confirmer(String titre, String message, String libelleBoutonOui, Window proprietaire) {
        Alert alerte = new Alert(Alert.AlertType.CONFIRMATION);
        configurerAlerte(alerte, titre, titre, proprietaire);
        alerte.setContentText(message);
        ButtonType boutonOui = new ButtonType(
                libelleBoutonOui != null && !libelleBoutonOui.isBlank() ? libelleBoutonOui : "Oui",
                ButtonBar.ButtonData.OK_DONE);
        ButtonType boutonNon = new ButtonType("Annuler", ButtonBar.ButtonData.CANCEL_CLOSE);
        alerte.getButtonTypes().setAll(boutonOui, boutonNon);
        alerte.getDialogPane().lookupButton(boutonOui).getStyleClass().add("btn-primary");
        Optional<ButtonType> choix = alerte.showAndWait();
        return choix.isPresent() && choix.get() == boutonOui;
    }

    public static Window fenetreDe(Node noeud) {
        return noeud != null && noeud.getScene() != null ? noeud.getScene().getWindow() : null;
    }

    // =========================================================================
    // APERÇU DÉTAILLÉ D'UNE FACTURE (PAYER / IMPRIMER / PDF)
    // =========================================================================

    public static void afficherDetailsFacture(Facture facture, Fournisseur fournisseur,
                                              Window proprietaire, Runnable surModification) {
        creerDialogueDetailsFacture(facture, fournisseur, proprietaire, surModification).showAndWait();
    }

    /**
     * Construit le dialogue de détails d'une facture (séparé de showAndWait pour faciliter les tests).
     */
    public static Dialog<Void> creerDialogueDetailsFacture(Facture factureInitiale, Fournisseur fournisseur,
                                                           Window proprietaire, Runnable surModification) {
        Facture factureGeree = fournisseur.trouverFactureParNumero(factureInitiale.getNumero());
        Facture facture = factureGeree != null ? factureGeree : factureInitiale;

        Dialog<Void> dialogue = new Dialog<>();
        dialogue.setTitle("Facture " + facture.getNumero() + " — Aperçu et actions");
        appliquerTheme(dialogue, proprietaire);

        DialogPane pane = dialogue.getDialogPane();
        pane.getButtonTypes().add(new ButtonType("Fermer", ButtonBar.ButtonData.CANCEL_CLOSE));
        pane.setPrefWidth(900);
        pane.setPrefHeight(790);

        Label bandeauRetour = ComposantsUi.creerBandeauRetour();

        // Conteneur de l'aperçu redessiné à chaque rafraîchissement
        VBox conteneurApercu = new VBox();
        conteneurApercu.setAlignment(Pos.CENTER);
        conteneurApercu.setPadding(new Insets(6));
        ScrollPane scroll = new ScrollPane(conteneurApercu);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("clean-scroll");
        scroll.setPannable(true);
        scroll.setPrefViewportHeight(590);

        // Barre d'actions en bas de l'aperçu
        Button btnPayer = new Button("Payer la facture");
        btnPayer.getStyleClass().addAll("btn-success", "btn-toolbar");
        Icones.surBouton(btnPayer, "money", 16);

        Button btnImprimer = new Button("Imprimer");
        btnImprimer.getStyleClass().addAll("btn-primary", "btn-toolbar");
        Icones.surBouton(btnImprimer, "print", 16);

        Button btnPdf = new Button("Exporter en PDF");
        btnPdf.getStyleClass().addAll("btn-outline", "btn-toolbar");
        Icones.surBouton(btnPdf, "pdf", 16);

        Label etatLabel = ComposantsUi.badgeStatutFacture(facture.getStatut());
        Region espaceur = new Region();
        HBox.setHgrow(espaceur, Priority.ALWAYS);

        HBox barreActions = new HBox(10, btnPayer, btnImprimer, btnPdf, espaceur, etatLabel);
        barreActions.setAlignment(Pos.CENTER_LEFT);
        barreActions.setPadding(new Insets(10, 4, 4, 4));

        Runnable actualiserApercu = () -> {
            Facture courante = fournisseur.trouverFactureParNumero(facture.getNumero());
            Facture cible = courante != null ? courante : facture;
            double largeurZone = Math.max(620, scroll.getWidth() - 36);
            conteneurApercu.getChildren().setAll(FactureDocument.creerApercu(cible, largeurZone));
            boolean estPayee = cible.getStatut() == StatutFacture.PAYEE;
            btnPayer.setDisable(estPayee);
            btnPayer.setText(estPayee ? "Facture déjà payée" : "Payer la facture");
            etatLabel.setText(cible.getStatutTexte());
            etatLabel.getStyleClass().removeAll("badge-success", "badge-warning");
            etatLabel.getStyleClass().add(estPayee ? "badge-success" : "badge-warning");
        };

        btnPayer.setOnAction(e -> {
            boolean paye = ouvrirDialoguePaiement(facture, fournisseur, fenetreDe(btnPayer), null);
            if (paye) {
                ComposantsUi.afficherBanniere(bandeauRetour,
                        "Paiement enregistré avec succès. La facture " + facture.getNumero() + " est désormais payée.", true);
                actualiserApercu.run();
                if (surModification != null) {
                    surModification.run();
                }
            }
        });

        btnImprimer.setOnAction(e -> ImpressionService.imprimer(facture, fenetreDe(btnImprimer)));

        btnPdf.setOnAction(e -> exporterPdfAvecChoix(facture, fenetreDe(btnPdf)));

        VBox contenu = new VBox(8, bandeauRetour, scroll, barreActions);
        contenu.setPadding(new Insets(4));
        pane.setContent(contenu);

        dialogue.setOnShowing(e -> actualiserApercu.run());
        return dialogue;
    }

    // =========================================================================
    // PAIEMENT INTÉGRAL AVEC DOUBLE VÉRIFICATION ET CONFIRMATION
    // =========================================================================

    /**
     * Ouvre le formulaire de paiement puis demande confirmation explicite avant enregistrement.
     *
     * @return true si le paiement a été enregistré, false sinon
     */
    public static boolean ouvrirDialoguePaiement(Facture factureInitiale, Fournisseur fournisseur,
                                                 Window proprietaire, Runnable surSucces) {
        Facture facture = fournisseur.trouverFactureParNumero(factureInitiale.getNumero());
        if (facture == null) {
            erreur("Paiement impossible", "Facture introuvable.", proprietaire);
            return false;
        }
        if (facture.getStatut() == StatutFacture.PAYEE || facture.getPaiement() != null) {
            erreur("Paiement impossible", "Cette facture est déjà payée.", proprietaire);
            return false;
        }

        Dialog<Boolean> dialogue = new Dialog<>();
        dialogue.setTitle("Paiement intégral — " + facture.getNumero());
        appliquerTheme(dialogue, proprietaire);

        ButtonType typeConfirmer = new ButtonType("Confirmer le paiement", ButtonBar.ButtonData.OK_DONE);
        ButtonType typeAnnuler = new ButtonType("Annuler", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogue.getDialogPane().getButtonTypes().addAll(typeConfirmer, typeAnnuler);

        Button btnOk = (Button) dialogue.getDialogPane().lookupButton(typeConfirmer);
        btnOk.getStyleClass().add("btn-primary");

        Label bandeauErreur = ComposantsUi.creerBandeauRetour();

        GridPane grille = new GridPane();
        grille.setHgap(14);
        grille.setVgap(12);
        grille.setPadding(new Insets(12, 14, 12, 14));

        // Récapitulatif de la facture
        VBox recap = new VBox(5);
        recap.getStyleClass().add("card");
        recap.setPadding(new Insets(12, 16, 12, 16));
        Label lblNum = new Label("Facture " + facture.getNumero());
        lblNum.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: #167A9B;");
        Label lblAbonne = new Label("Abonné : " + facture.getAbonnement().getAbonne().getNomComplet()
                + "  •  Abonnement : " + facture.getAbonnement().getNumero());
        lblAbonne.setStyle("-fx-text-fill: #243746;");
        Label lblPeriode = new Label("Période : " + FormatUtil.formaterPeriode(facture.getPeriode())
                + "  •  Service : " + facture.getTypeService().getLibelle());
        lblPeriode.setStyle("-fx-text-fill: #243746;");
        Label lblMontantInfo = new Label("Montant total à régler : "
                + FormatUtil.formaterMontant(facture.getMontantTotal()));
        lblMontantInfo.setStyle("-fx-font-weight: bold; -fx-font-size: 15px; -fx-text-fill: #20A4C7;");
        recap.getChildren().addAll(lblNum, lblAbonne, lblPeriode, lblMontantInfo);
        GridPane.setColumnSpan(recap, 2);
        grille.add(recap, 0, 0);

        ComboBox<ModePaiement> cbMode = new ComboBox<>();
        cbMode.getItems().addAll(ModePaiement.values());
        ComboBoxUtil.configurer(cbMode, ComboBoxUtil::libelleModePaiement);
        cbMode.setValue(ModePaiement.ESPECES);
        cbMode.setMaxWidth(Double.MAX_VALUE);

        DatePicker dpDate = new DatePicker(java.time.LocalDate.now());
        dpDate.setMaxWidth(Double.MAX_VALUE);

        TextField tfMontant = new TextField(FormatUtil.formaterMontant(facture.getMontantTotal()));
        tfMontant.setEditable(false);
        tfMontant.getStyleClass().add("champ-lecture-seule");

        grille.add(new Label("Mode de paiement *"), 0, 1);
        grille.add(cbMode, 1, 1);
        grille.add(new Label("Date de paiement *"), 0, 2);
        grille.add(dpDate, 1, 2);
        grille.add(new Label("Montant à régler"), 0, 3);
        grille.add(tfMontant, 1, 3);

        Label note = new Label("Seul le paiement intégral est accepté. Un paiement enregistré ne peut ni être modifié ni être supprimé.");
        note.setWrapText(true);
        note.getStyleClass().add("label-note");
        GridPane.setColumnSpan(note, 2);
        grille.add(note, 0, 4);

        VBox contenu = new VBox(10, bandeauErreur, grille);
        contenu.setPadding(new Insets(4));
        dialogue.getDialogPane().setContent(contenu);
        dialogue.getDialogPane().setPrefWidth(560);

        btnOk.addEventFilter(ActionEvent.ACTION, event -> {
            event.consume();
            ComposantsUi.masquerBanniere(bandeauErreur);
            ModePaiement mode = cbMode.getValue();
            if (mode == null) {
                ComposantsUi.afficherBanniere(bandeauErreur, "Veuillez sélectionner un mode de paiement.", false);
                return;
            }
            if (dpDate.getValue() == null) {
                ComposantsUi.afficherBanniere(bandeauErreur, "La date de paiement est obligatoire.", false);
                return;
            }
            String messageConfirmation = "Confirmez-vous le paiement intégral de\n\n"
                    + FormatUtil.formaterMontant(facture.getMontantTotal()) + "\n\n"
                    + "pour la facture " + facture.getNumero() + " de "
                    + facture.getAbonnement().getAbonne().getNomComplet() + "\n"
                    + "Mode choisi : " + mode.getLibelle() + "\n"
                    + "Date : " + FormatUtil.formaterDate(dpDate.getValue()) + " ?";
            if (!confirmer("Confirmer le règlement", messageConfirmation, "Oui, encaisser", fenetreDe(btnOk))) {
                return;
            }
            try {
                Paiement p = fournisseur.enregistrerPaiement(facture, mode, dpDate.getValue());
                dialogue.setResult(Boolean.TRUE);
                dialogue.close();
            } catch (Exception ex) {
                ComposantsUi.afficherBanniere(bandeauErreur, ex.getMessage(), false);
            }
        });

        Optional<Boolean> resultat = dialogue.showAndWait();
        boolean reussi = resultat.orElse(Boolean.FALSE);
        if (reussi) {
            information("Paiement enregistré",
                    "Le paiement de " + FormatUtil.formaterMontant(facture.getMontantTotal())
                            + " a été enregistré avec succès.\nLa facture " + facture.getNumero()
                            + " est maintenant marquée comme payée.", proprietaire);
            if (surSucces != null) {
                surSucces.run();
            }
        }
        return reussi;
    }

    /**
     * Permet de choisir une facture non payée dans une liste puis de lancer le paiement confirmé.
     */
    public static void ouvrirSelectionFactureAPayer(Fournisseur fournisseur, Window proprietaire,
                                                     Runnable surSucces) {
        java.util.List<Facture> nonPayees = fournisseur.rechercherFactures(
                null, StatutFacture.NON_PAYEE, null, null);
        if (nonPayees.isEmpty()) {
            information("Aucune facture en attente",
                    "Toutes les factures ont été réglées (ou aucune facture n'a encore été émise).",
                    proprietaire);
            return;
        }

        Dialog<Facture> dialogue = new Dialog<>();
        dialogue.setTitle("Choisir une facture à régler");
        appliquerTheme(dialogue, proprietaire);
        ButtonType okType = new ButtonType("Choisir et payer", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelType = new ButtonType("Annuler", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogue.getDialogPane().getButtonTypes().addAll(okType, cancelType);
        ((Button) dialogue.getDialogPane().lookupButton(okType)).getStyleClass().add("btn-primary");

        ComboBox<Facture> cbFacture = new ComboBox<>();
        cbFacture.getItems().addAll(nonPayees);
        cbFacture.setValue(nonPayees.get(0));
        ComboBoxUtil.configurer(cbFacture, f -> f.getNumero() + " — "
                + f.getAbonnement().getAbonne().getNomComplet() + " — "
                + FormatUtil.formaterPeriode(f.getPeriode()) + " — "
                + FormatUtil.formaterMontant(f.getMontantTotal()));
        cbFacture.setMaxWidth(Double.MAX_VALUE);

        VBox box = new VBox(10, new Label("Sélectionnez la facture impayée à encaisser :"), cbFacture);
        box.setPadding(new Insets(14));
        box.setPrefWidth(680);
        dialogue.getDialogPane().setContent(box);

        Optional<Facture> choisie = dialogue.showAndWait();
        choisie.ifPresent(f -> ouvrirDialoguePaiement(f, fournisseur, proprietaire, surSucces));
    }

    // =========================================================================
    // EXPORT PDF AVEC FILECHOOSER
    // =========================================================================

    public static File exporterPdfAvecChoix(Facture facture, Window proprietaire) {
        if (facture == null) {
            erreur("Export PDF impossible", "Aucune facture sélectionnée.", proprietaire);
            return null;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Exporter la facture " + facture.getNumero() + " en PDF");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Documents PDF (*.pdf)", "*.pdf"));
        chooser.setInitialFileName("facture-" + facture.getNumero() + ".pdf");
        if (dernierDossierExport != null && dernierDossierExport.isDirectory()) {
            chooser.setInitialDirectory(dernierDossierExport);
        }
        File choisi = chooser.showSaveDialog(proprietaire);
        if (choisi == null) {
            return null;
        }
        try {
            File produit = PdfExportService.exporterFacture(facture, choisi);
            if (produit.getParentFile() != null) {
                dernierDossierExport = produit.getParentFile();
            }
            Alert confirmation = new Alert(Alert.AlertType.INFORMATION);
            configurerAlerte(confirmation, "Export PDF réussi", "Facture exportée en PDF", proprietaire);
            confirmation.setContentText("Le fichier a été créé :\n" + produit.getAbsolutePath());
            ButtonType btnOuvrir = new ButtonType("Ouvrir le PDF", ButtonBar.ButtonData.OK_DONE);
            ButtonType btnFermer = new ButtonType("Fermer", ButtonBar.ButtonData.CANCEL_CLOSE);
            confirmation.getButtonTypes().setAll(btnOuvrir, btnFermer);
            Optional<ButtonType> choix = confirmation.showAndWait();
            if (choix.isPresent() && choix.get() == btnOuvrir) {
                ouvrirFichierPdf(produit, proprietaire);
            }
            return produit;
        } catch (Exception e) {
            erreur("Erreur lors de l'export PDF",
                    "Impossible de créer le fichier PDF :\n" + e.getMessage(), proprietaire);
            return null;
        }
    }

    public static void ouvrirFichierPdf(File fichier, Window proprietaire) {
        try {
            if (Desktop.isDesktopSupported() && fichier != null && fichier.exists()) {
                Desktop.getDesktop().open(fichier);
            } else {
                avertissement("Ouverture non prise en charge",
                        "Veuillez ouvrir manuellement le fichier :\n"
                                + (fichier != null ? fichier.getAbsolutePath() : ""), proprietaire);
            }
        } catch (Exception e) {
            avertissement("Ouverture impossible",
                    "Le fichier a bien été créé mais n'a pas pu être ouvert automatiquement :\n"
                            + fichier.getAbsolutePath(), proprietaire);
        }
    }

    public static void configurerBoutonFermeture(Dialog<?> dialogue, String texte) {
        ButtonType type = new ButtonType(texte != null ? texte : "Fermer", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogue.getDialogPane().getButtonTypes().add(type);
        dialogue.getDialogPane().lookupButton(type);
    }

    public static void ajouterInfobulle(Node noeud, String texte) {
        if (noeud != null) {
            Tooltip.install(noeud, new Tooltip(texte));
        }
    }
}
