package view;

import enums.CategorieAbonne;
import enums.TypeService;
import exceptions.ConsommationInvalideException;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import model.Abonne;
import model.AbonneEntreprise;
import model.AbonneParticulier;
import model.Abonnement;
import model.Consommation;
import model.Facture;
import service.Fournisseur;
import util.ComboBoxUtil;
import util.FormatUtil;
import util.ValidationUtil;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Optional;

/**
 * Boîtes de dialogue des formulaires métier (ajout/édition d'abonné, d'abonnement,
 * modification d'une consommation impayée, fiches de détails abonné / abonnement).
 * Toutes les erreurs métier remontées par le service sont affichées en français dans un bandeau.
 */
public final class DialoguesFormulaires {

    private DialoguesFormulaires() {
    }

    // =========================================================================
    // FORMULAIRE ABONNÉ (AJOUT / MODIFICATION)
    // =========================================================================

    public static boolean afficherFormulaireAbonne(Fournisseur fournisseur, Abonne aModifier,
                                                   Window proprietaire) {
        boolean edition = aModifier != null;
        boolean categorieInitialeEntreprise = aModifier instanceof AbonneEntreprise
                || (!edition && false);

        Dialog<Boolean> dialogue = new Dialog<>();
        dialogue.setTitle(edition ? "Modifier l'abonné #" + aModifier.getId() : "Nouvel abonné");
        DialoguesCommuns.appliquerTheme(dialogue, proprietaire);

        ButtonType okType = new ButtonType(edition ? "Enregistrer les modifications" : "Enregistrer l'abonné",
                ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelType = new ButtonType("Annuler", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogue.getDialogPane().getButtonTypes().addAll(okType, cancelType);
        Button btnOk = (Button) dialogue.getDialogPane().lookupButton(okType);
        btnOk.getStyleClass().add("btn-primary");

        Label bandeau = ComposantsUi.creerBandeauRetour();

        // Choix de catégorie (radio buttons exclusifs)
        ToggleGroup groupeCategorie = new ToggleGroup();
        RadioButton rbParticulier = new RadioButton("Particulier");
        rbParticulier.setToggleGroup(groupeCategorie);
        rbParticulier.setSelected(!categorieInitialeEntreprise);
        RadioButton rbEntreprise = new RadioButton("Entreprise");
        rbEntreprise.setToggleGroup(groupeCategorie);
        rbEntreprise.setSelected(categorieInitialeEntreprise);
        rbParticulier.setDisable(edition);
        rbEntreprise.setDisable(edition);

        HBox boiteCategorie = new HBox(24, new Label("Catégorie de l'abonné :"), rbParticulier, rbEntreprise);
        boiteCategorie.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        // Champs communs
        TextField tfNom = new TextField();
        tfNom.setPromptText("Ex. : Ahmed");
        TextField tfPrenom = new TextField();
        tfPrenom.setPromptText("Ex. : Ali");
        TextField tfRaisonSociale = new TextField();
        tfRaisonSociale.setPromptText("Ex. : SARL Exemple");
        TextField tfRc = new TextField();
        tfRc.setPromptText("Ex. : RC-2027-001");
        TextField tfAdresse = new TextField();
        tfAdresse.setPromptText("Ex. : 12 Rue Exemple, Alger");
        TextField tfTelephone = new TextField();
        tfTelephone.setPromptText("Ex. : 0550000000");
        TextField tfEmail = new TextField();
        tfEmail.setPromptText("Ex. : contact@exemple.com");

        VBox ligneNom = ligneFormulaire("Nom *", tfNom);
        VBox lignePrenom = ligneFormulaire("Prénom *", tfPrenom);
        VBox ligneRs = ligneFormulaire("Raison sociale *", tfRaisonSociale);
        VBox ligneRc = ligneFormulaire("Registre de commerce (RC) *", tfRc);
        VBox ligneAdresse = ligneFormulaire("Adresse * (héritée par les abonnements)", tfAdresse);
        VBox ligneTel = ligneFormulaire("Téléphone *", tfTelephone);
        VBox ligneEmail = ligneFormulaire("Adresse email *", tfEmail);

        Label lblNoteCategorie = new Label(edition
                ? "La catégorie d'un abonné existant ne peut pas être modifiée."
                : "Choisissez la catégorie pour afficher les champs correspondants.");
        lblNoteCategorie.getStyleClass().add("label-note");

        VBox lignesContainer = new VBox(10, ligneNom, lignePrenom, ligneRs, ligneRc,
                ligneAdresse, ligneTel, ligneEmail);

        Runnable majVisibiliteChamps = () -> {
            boolean entreprise = rbEntreprise.isSelected();
            ligneNom.setVisible(!entreprise);
            ligneNom.setManaged(!entreprise);
            lignePrenom.setVisible(!entreprise);
            lignePrenom.setManaged(!entreprise);
            ligneRs.setVisible(entreprise);
            ligneRs.setManaged(entreprise);
            ligneRc.setVisible(entreprise);
            ligneRc.setManaged(entreprise);
        };
        rbParticulier.setOnAction(e -> majVisibiliteChamps.run());
        rbEntreprise.setOnAction(e -> majVisibiliteChamps.run());

        // Préremplissage en édition
        if (edition) {
            tfAdresse.setText(aModifier.getAdresse());
            tfTelephone.setText(aModifier.getTelephone());
            tfEmail.setText(aModifier.getEmail());
            if (aModifier instanceof AbonneEntreprise e) {
                tfRaisonSociale.setText(e.getRaisonSociale());
                tfRc.setText(e.getRegistreCommerce());
            } else if (aModifier instanceof AbonneParticulier p) {
                tfNom.setText(p.getNom());
                tfPrenom.setText(p.getPrenom());
            }
        }
        majVisibiliteChamps.run();

        VBox contenu = new VBox(12, bandeau, boiteCategorie, lblNoteCategorie, lignesContainer);
        contenu.setPadding(new Insets(6, 10, 6, 10));
        contenu.setPrefWidth(560);
        dialogue.getDialogPane().setContent(contenu);

        btnOk.addEventFilter(ActionEvent.ACTION, event -> {
            event.consume();
            ComposantsUi.masquerBanniere(bandeau);
            try {
                boolean entreprise = rbEntreprise.isSelected();
                if (!edition) {
                    if (entreprise) {
                        AbonneEntreprise nouvel = new AbonneEntreprise(
                                tfRaisonSociale.getText(), tfRc.getText(), tfAdresse.getText(),
                                tfTelephone.getText(), tfEmail.getText());
                        fournisseur.ajouterAbonne(nouvel);
                    } else {
                        AbonneParticulier nouvel = new AbonneParticulier(
                                tfNom.getText(), tfPrenom.getText(), tfAdresse.getText(),
                                tfTelephone.getText(), tfEmail.getText());
                        fournisseur.ajouterAbonne(nouvel);
                    }
                } else {
                    String nomOuRs = entreprise ? tfRaisonSociale.getText() : tfNom.getText();
                    String prenomOuRs = entreprise ? tfRaisonSociale.getText() : tfPrenom.getText();
                    fournisseur.modifierAbonne(aModifier.getId(), nomOuRs, prenomOuRs,
                            tfRc.getText(), tfAdresse.getText(), tfTelephone.getText(), tfEmail.getText());
                }
                dialogue.setResult(Boolean.TRUE);
                dialogue.close();
            } catch (Exception ex) {
                ComposantsUi.afficherBanniere(bandeau, ex.getMessage(), false);
            }
        });

        Optional<Boolean> resultat = dialogue.showAndWait();
        return resultat.orElse(Boolean.FALSE);
    }

    // =========================================================================
    // FORMULAIRE ABONNEMENT (AJOUT / MODIFICATION)
    // =========================================================================

    public static boolean afficherFormulaireAbonnement(Fournisseur fournisseur, Abonnement aModifier,
                                                       Window proprietaire) {
        boolean edition = aModifier != null;
        if (!edition && fournisseur.getAbonnes().isEmpty()) {
            DialoguesCommuns.avertissement("Aucun abonné enregistré",
                    "Veuillez d'abord ajouter un abonné avant de créer un abonnement.", proprietaire);
            return false;
        }

        Dialog<Boolean> dialogue = new Dialog<>();
        dialogue.setTitle(edition ? "Modifier l'abonnement " + aModifier.getNumero() : "Nouvel abonnement");
        DialoguesCommuns.appliquerTheme(dialogue, proprietaire);

        ButtonType okType = new ButtonType(edition ? "Enregistrer les modifications" : "Créer l'abonnement",
                ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelType = new ButtonType("Annuler", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogue.getDialogPane().getButtonTypes().addAll(okType, cancelType);
        Button btnOk = (Button) dialogue.getDialogPane().lookupButton(okType);
        btnOk.getStyleClass().add("btn-primary");

        Label bandeau = ComposantsUi.creerBandeauRetour();

        VBox lignes = new VBox(12);

        ComboBox<Abonne> cbAbonne = new ComboBox<>();
        ComboBox<TypeService> cbService = new ComboBox<>();
        DatePicker dpDate = new DatePicker(LocalDate.now());
        Label lblAdresseHeritee = new Label();
        lblAdresseHeritee.getStyleClass().add("label-note");
        lblAdresseHeritee.setWrapText(true);

        if (!edition) {
            cbAbonne.getItems().addAll(fournisseur.getAbonnes());
            ComboBoxUtil.configurer(cbAbonne, ComboBoxUtil::libelleAbonne);
            if (!cbAbonne.getItems().isEmpty()) {
                // Préférer le premier abonné actif
                Abonne premierActif = cbAbonne.getItems().stream().filter(Abonne::isActif).findFirst().orElse(null);
                cbAbonne.setValue(premierActif != null ? premierActif : cbAbonne.getItems().get(0));
            }
            Runnable majAdresse = () -> lblAdresseHeritee.setText(cbAbonne.getValue() != null
                    ? "Adresse héritée de l'abonné : " + cbAbonne.getValue().getAdresse() : "");
            cbAbonne.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> majAdresse.run());
            majAdresse.run();

            lignes.getChildren().addAll(
                    ligneFormulaire("Abonné *", cbAbonne),
                    lblAdresseHeritee);
        } else {
            Label lblAbonne = new Label(aModifier.getAbonne().getNomComplet()
                    + " (" + aModifier.getAbonne().getTypeAbonne() + ")");
            lblAbonne.setStyle("-fx-font-weight: bold; -fx-text-fill: #243746;");
            Label lblNumero = new Label("Numéro : " + aModifier.getNumero());
            lblNumero.setStyle("-fx-font-weight: bold; -fx-text-fill: #167A9B;");
            Label lblAdresse = new Label("Adresse : " + aModifier.getAdresse());
            lblAdresse.setWrapText(true);
            lignes.getChildren().addAll(lblNumero, lblAbonne, lblAdresse);
        }

        cbService.getItems().addAll(TypeService.values());
        ComboBoxUtil.configurer(cbService, t -> t == null ? "" : t.getLibelle() + " (" + t.getUnite() + ")");

        if (edition) {
            cbService.setValue(aModifier.getTypeService());
            dpDate.setValue(aModifier.getDateCreation());
            boolean historique = aModifier.aDesConsommations()
                    || !fournisseur.getFacturesDe(aModifier).isEmpty();
            cbService.setDisable(historique);
            lignes.getChildren().add(ligneFormulaire("Type de service *", cbService));
            if (historique) {
                Label info = new Label("Le type de service ne peut plus être changé car cet abonnement possède un historique.");
                info.setWrapText(true);
                info.getStyleClass().add("label-note");
                lignes.getChildren().add(info);
            }
        } else {
            cbService.setValue(TypeService.EAU);
            lignes.getChildren().add(ligneFormulaire("Type de service *", cbService));
        }
        lignes.getChildren().add(ligneFormulaire("Date de création *", dpDate));

        VBox encadreRegles = new VBox(4);
        encadreRegles.getStyleClass().add("info-box");
        Label r1 = new Label(!edition
                ? "• Le numéro ABN-xxx est généré automatiquement.\n"
                + "• Maximum 1 abonnement Eau et 1 abonnement Électricité par abonné (même inactif).\n"
                + "• Seul un abonné actif peut obtenir un nouvel abonnement."
                : "• L'adresse de l'abonnement est toujours celle de l'abonné.");
        r1.setWrapText(true);
        r1.getStyleClass().add("label-note");
        encadreRegles.getChildren().add(r1);

        VBox contenu = new VBox(12, bandeau, lignes, encadreRegles);
        contenu.setPadding(new Insets(8, 12, 8, 12));
        contenu.setPrefWidth(580);
        dialogue.getDialogPane().setContent(contenu);

        btnOk.addEventFilter(ActionEvent.ACTION, event -> {
            event.consume();
            ComposantsUi.masquerBanniere(bandeau);
            try {
                if (!edition) {
                    fournisseur.creerAbonnement(cbAbonne.getValue(), cbService.getValue(), dpDate.getValue());
                } else {
                    TypeService typeChoisi = cbService.isDisabled() ? aModifier.getTypeService() : cbService.getValue();
                    fournisseur.modifierAbonnement(aModifier, typeChoisi, dpDate.getValue());
                }
                dialogue.setResult(Boolean.TRUE);
                dialogue.close();
            } catch (Exception ex) {
                ComposantsUi.afficherBanniere(bandeau, ex.getMessage(), false);
            }
        });

        Optional<Boolean> resultat = dialogue.showAndWait();
        return resultat.orElse(Boolean.FALSE);
    }

    // =========================================================================
    // MODIFICATION D'UNE CONSOMMATION IMPAYÉE
    // =========================================================================

    public static Facture afficherModificationConsommation(Consommation consommation,
                                                           Fournisseur fournisseur,
                                                           Window proprietaire) {
        if (consommation == null) {
            return null;
        }
        Facture facture = fournisseur.trouverFactureDe(consommation);
        if (facture == null) {
            DialoguesCommuns.erreur("Modification impossible",
                    "Aucune facture associée à cette consommation.", proprietaire);
            return null;
        }
        if (facture.getStatut() == enums.StatutFacture.PAYEE || facture.getPaiement() != null) {
            DialoguesCommuns.avertissement("Modification refusée",
                    "Impossible de modifier une facture payée.", proprietaire);
            return null;
        }

        Dialog<Facture> dialogue = new Dialog<>();
        dialogue.setTitle("Modifier la consommation — Facture " + facture.getNumero());
        DialoguesCommuns.appliquerTheme(dialogue, proprietaire);

        ButtonType okType = new ButtonType("Enregistrer et recalculer", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelType = new ButtonType("Annuler", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogue.getDialogPane().getButtonTypes().addAll(okType, cancelType);
        Button btnOk = (Button) dialogue.getDialogPane().lookupButton(okType);
        btnOk.getStyleClass().add("btn-primary");

        Label bandeau = ComposantsUi.creerBandeauRetour();

        Label infoFacture = new Label("Facture " + facture.getNumero() + " — "
                + consommation.getAbonnement().getAbonne().getNomComplet()
                + "\nAbonnement " + consommation.getAbonnement().getNumero()
                + " (" + consommation.getTypeService().getLibelle() + ") — Période : "
                + FormatUtil.formaterPeriode(consommation.getPeriode()));
        infoFacture.setWrapText(true);

        Label infoTarif = new Label("Tarif d'origine appliqué (conservé) : "
                + FormatUtil.formaterTarifAvecUnite(facture.getTarifApplique(), consommation.getTypeService()));
        infoTarif.setStyle("-fx-font-weight: bold; -fx-text-fill: #167A9B;");
        infoTarif.setWrapText(true);

        TextField tfQuantite = new TextField(String.valueOf(consommation.getQuantite()).replace('.', ','));
        tfQuantite.setPromptText("Quantité en " + consommation.getUnite());

        Label apercuMontant = new Label();
        apercuMontant.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #20A4C7;");

        Runnable majApercu = () -> {
            try {
                double q = ValidationUtil.analyserQuantiteConsommation(tfQuantite.getText());
                double montant = FormatUtil.calculerMontant(q, facture.getTarifApplique());
                apercuMontant.setText("Nouveau montant : " + FormatUtil.formaterMontant(montant));
                apercuMontant.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #20A4C7;");
            } catch (Exception ex) {
                apercuMontant.setText("Quantité invalide (doit être > 0)");
                apercuMontant.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #E45B62;");
            }
        };
        tfQuantite.textProperty().addListener((obs, o, n) -> majApercu.run());
        majApercu.run();

        Label note = new Label("Le numéro de facture et le tarif d'origine sont conservés. "
                + "Seule une facture non payée peut être modifiée.");
        note.setWrapText(true);
        note.getStyleClass().add("label-note");

        VBox contenu = new VBox(12, bandeau, infoFacture, infoTarif,
                ligneFormulaire("Nouvelle quantité (" + consommation.getUnite() + ") *", tfQuantite),
                apercuMontant, note);
        contenu.setPadding(new Insets(8, 14, 8, 14));
        contenu.setPrefWidth(560);
        dialogue.getDialogPane().setContent(contenu);

        btnOk.addEventFilter(ActionEvent.ACTION, event -> {
            event.consume();
            ComposantsUi.masquerBanniere(bandeau);
            try {
                double nouvelleQuantite = ValidationUtil.analyserQuantiteConsommation(tfQuantite.getText());
                Facture maj = fournisseur.modifierConsommation(consommation, nouvelleQuantite);
                dialogue.setResult(maj);
                dialogue.close();
            } catch (ConsommationInvalideException ex) {
                ComposantsUi.afficherBanniere(bandeau, ex.getMessage(), false);
            } catch (Exception ex) {
                ComposantsUi.afficherBanniere(bandeau, ex.getMessage(), false);
            }
        });

        Optional<Facture> resultat = dialogue.showAndWait();
        return resultat.orElse(null);
    }

    // =========================================================================
    // FICHES DE DÉTAILS ABONNÉ ET ABONNEMENT
    // =========================================================================

    public static void afficherDetailsAbonne(Abonne abonne, Fournisseur fournisseur, Window proprietaire) {
        if (abonne == null) {
            return;
        }
        Dialog<Void> dialogue = new Dialog<>();
        dialogue.setTitle("Détails de l'abonné #" + abonne.getId() + " — " + abonne.getNomComplet());
        DialoguesCommuns.appliquerTheme(dialogue, proprietaire);
        dialoguerBoutonFermer(dialogue);

        VBox fiche = new VBox(6);
        fiche.getStyleClass().add("card");
        fiche.setPadding(new Insets(14));
        fiche.getChildren().addAll(
                ligneDetail("Identifiant", "#" + abonne.getId()),
                ligneDetail("Catégorie", abonne.getTypeAbonne() + " (" + abonne.getCategorieAbonne().getLibelle() + ")"),
                ligneDetail(abonne instanceof AbonneEntreprise ? "Raison sociale" : "Nom",
                        abonne instanceof AbonneEntreprise e ? e.getRaisonSociale() : abonne.getNom()),
                ligneDetail("Prénom / Info", abonne.getInformationSpecifique())
        );
        if (abonne instanceof AbonneEntreprise e) {
            fiche.getChildren().add(ligneDetail("Registre de commerce", e.getRegistreCommerce()));
        }
        fiche.getChildren().addAll(
                ligneDetail("Adresse", abonne.getAdresse()),
                ligneDetail("Téléphone", abonne.getTelephone()),
                ligneDetail("Email", abonne.getEmail()),
                ligneDetail("Statut", abonne.getStatutTexte())
        );

        ArrayList<Abonnement> abonnements = fournisseur.getAbonnementsDe(abonne);
        TableView<Abonnement> tableAbonnements = new TableView<>();
        ComposantsUi.styliserTableau(tableAbonnements, "Aucun abonnement pour cet abonné.");
        tableAbonnements.setPrefHeight(170);
        tableAbonnements.getItems().setAll(abonnements);
        tableAbonnements.getColumns().add(ComposantsUi.colonneTexte("N° abonnement",
                Abonnement::getNumero, 120, "CENTER_LEFT"));
        tableAbonnements.getColumns().add(ComposantsUi.colonneBadge("Service",
                a -> ComposantsUi.badgeService(a.getTypeService()), 130));
        tableAbonnements.getColumns().add(ComposantsUi.colonneTexte("Date de création",
                a -> FormatUtil.formaterDate(a.getDateCreation()), 120, "CENTER"));
        tableAbonnements.getColumns().add(ComposantsUi.colonneBadge("Statut",
                a -> ComposantsUi.badgeActif(a.isActif()), 100));
        tableAbonnements.getColumns().add(ComposantsUi.colonneTexte("Consommations",
                a -> String.valueOf(a.getNombreConsommations()), 110, "CENTER"));

        ArrayList<Facture> factures = fournisseur.getFacturesDe(abonne);
        TableView<Facture> tableFactures = new TableView<>();
        ComposantsUi.styliserTableau(tableFactures, "Aucune facture pour cet abonné.");
        tableFactures.setPrefHeight(200);
        tableFactures.getItems().setAll(factures);
        tableFactures.getColumns().add(ComposantsUi.colonneTexte("N° facture",
                Facture::getNumero, 130, "CENTER_LEFT"));
        tableFactures.getColumns().add(ComposantsUi.colonneTexte("Période",
                f -> FormatUtil.formaterPeriode(f.getPeriode()), 140, "CENTER_LEFT"));
        tableFactures.getColumns().add(ComposantsUi.colonneTexte("Montant",
                f -> FormatUtil.formaterMontant(f.getMontantTotal()), 120, "CENTER_RIGHT"));
        tableFactures.getColumns().add(ComposantsUi.colonneBadge("Statut",
                f -> ComposantsUi.badgeStatutFacture(f.getStatut()), 110));

        Label noteFactures = new Label("Double-cliquez sur une facture pour afficher son aperçu complet.");
        noteFactures.getStyleClass().add("label-note");

        VBox contenu = new VBox(12, fiche,
                new Label("Abonnements (" + abonnements.size() + ")"), tableAbonnements,
                new Label("Factures (" + factures.size() + ")"), tableFactures, noteFactures);
        contenu.setPadding(new Insets(6));
        contenu.setPrefWidth(760);
        ScrollPane scroll = new ScrollPane(contenu);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("clean-scroll");
        scroll.setPrefHeight(640);
        dialogue.getDialogPane().setContent(scroll);
        dialogue.getDialogPane().setPrefWidth(810);

        tableFactures.setRowFactory(tv -> {
            javafx.scene.control.TableRow<Facture> ligne = new javafx.scene.control.TableRow<>();
            ligne.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !ligne.isEmpty()) {
                    Facture f = ligne.getItem();
                    dialogue.close();
                    DialoguesCommuns.afficherDetailsFacture(f, fournisseur, proprietaire, null);
                }
            });
            return ligne;
        });

        dialogue.showAndWait();
    }

    public static void afficherDetailsAbonnement(Abonnement abonnement, Fournisseur fournisseur,
                                                 Window proprietaire) {
        if (abonnement == null) {
            return;
        }
        Dialog<Void> dialogue = new Dialog<>();
        dialogue.setTitle("Détails de l'abonnement " + abonnement.getNumero());
        DialoguesCommuns.appliquerTheme(dialogue, proprietaire);
        dialoguerBoutonFermer(dialogue);

        VBox fiche = new VBox(6);
        fiche.getStyleClass().add("card");
        fiche.setPadding(new Insets(14));
        fiche.getChildren().addAll(
                ligneDetail("Numéro", abonnement.getNumero()),
                ligneDetail("Abonné", abonnement.getAbonne().getNomComplet() + " ("
                        + abonnement.getAbonne().getTypeAbonne() + ")"),
                ligneDetail("Service", abonnement.getTypeService().getLibelle()),
                ligneDetail("Adresse (héritée)", abonnement.getAdresse()),
                ligneDetail("Date de création", FormatUtil.formaterDate(abonnement.getDateCreation())),
                ligneDetail("Statut", abonnement.getStatutTexte()),
                ligneDetail("Nombre de consommations", String.valueOf(abonnement.getNombreConsommations()))
        );

        ArrayList<Consommation> consos = fournisseur.getConsommationsDe(abonnement);
        TableView<Consommation> tableConsos = new TableView<>();
        ComposantsUi.styliserTableau(tableConsos, "Aucune consommation enregistrée sur cet abonnement.");
        tableConsos.setPrefHeight(180);
        tableConsos.getItems().setAll(consos);
        tableConsos.getColumns().add(ComposantsUi.colonneTexte("Période",
                c -> FormatUtil.formaterPeriode(c.getPeriode()), 150, "CENTER_LEFT"));
        tableConsos.getColumns().add(ComposantsUi.colonneTexte("Quantité",
                c -> FormatUtil.formaterQuantiteAvecUnite(c.getQuantite(), c.getTypeService()), 120, "CENTER_RIGHT"));
        tableConsos.getColumns().add(ComposantsUi.colonneTexte("N° facture",
                c -> {
                    Facture f = fournisseur.trouverFactureDe(c);
                    return f != null ? f.getNumero() : "—";
                }, 130, "CENTER"));

        ArrayList<Facture> factures = fournisseur.getFacturesDe(abonnement);
        TableView<Facture> tableFactures = new TableView<>();
        ComposantsUi.styliserTableau(tableFactures, "Aucune facture associée à cet abonnement.");
        tableFactures.setPrefHeight(210);
        tableFactures.getItems().setAll(factures);
        tableFactures.getColumns().add(ComposantsUi.colonneTexte("N° facture",
                Facture::getNumero, 130, "CENTER_LEFT"));
        tableFactures.getColumns().add(ComposantsUi.colonneTexte("Période",
                f -> FormatUtil.formaterPeriode(f.getPeriode()), 140, "CENTER_LEFT"));
        tableFactures.getColumns().add(ComposantsUi.colonneTexte("Tarif appliqué",
                f -> FormatUtil.formaterTarifAvecUnite(f.getTarifApplique(), f.getTypeService()), 140, "CENTER_RIGHT"));
        tableFactures.getColumns().add(ComposantsUi.colonneTexte("Montant",
                f -> FormatUtil.formaterMontant(f.getMontantTotal()), 120, "CENTER_RIGHT"));
        tableFactures.getColumns().add(ComposantsUi.colonneBadge("Statut",
                f -> ComposantsUi.badgeStatutFacture(f.getStatut()), 110));

        Label noteFactures = new Label("Double-cliquez sur une facture pour ouvrir son aperçu (payer / imprimer / PDF).");
        noteFactures.getStyleClass().add("label-note");

        VBox contenu = new VBox(12, fiche,
                new Label("Consommations mensuelles (" + consos.size() + ")"), tableConsos,
                new Label("Factures associées (" + factures.size() + ")"), tableFactures, noteFactures);
        contenu.setPadding(new Insets(6));
        contenu.setPrefWidth(780);
        ScrollPane scroll = new ScrollPane(contenu);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("clean-scroll");
        scroll.setPrefHeight(660);
        dialogue.getDialogPane().setContent(scroll);
        dialogue.getDialogPane().setPrefWidth(830);

        tableFactures.setRowFactory(tv -> {
            javafx.scene.control.TableRow<Facture> ligne = new javafx.scene.control.TableRow<>();
            ligne.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !ligne.isEmpty()) {
                    Facture f = ligne.getItem();
                    dialogue.close();
                    DialoguesCommuns.afficherDetailsFacture(f, fournisseur, proprietaire, null);
                }
            });
            return ligne;
        });

        dialogue.showAndWait();
    }

    // =========================================================================
    // MÉTHODES PRIVÉES UTILITAIRES
    // =========================================================================

    private static VBox ligneFormulaire(String libelle, javafx.scene.Node champ) {
        VBox boite = new VBox(5);
        Label lbl = new Label(libelle);
        lbl.getStyleClass().add("form-label");
        boite.getChildren().add(lbl);
        if (champ instanceof TextField || champ instanceof ComboBox || champ instanceof DatePicker) {
            champ.getStyleClass().add("champ-formulaire");
        }
        HBox.setHgrow(champ, Priority.ALWAYS);
        boite.getChildren().add(champ);
        return boite;
    }

    private static HBox ligneDetail(String libelle, String valeur) {
        HBox ligne = new HBox(12);
        Label lbl = new Label(libelle + " :");
        lbl.getStyleClass().add("form-label");
        lbl.setMinWidth(180);
        lbl.setPrefWidth(180);
        Label val = new Label(valeur != null ? valeur : "");
        val.setWrapText(true);
        val.setStyle("-fx-text-fill: #243746;");
        HBox.setHgrow(val, Priority.ALWAYS);
        ligne.getChildren().addAll(lbl, val);
        return ligne;
    }

    private static void dialoguerBoutonFermer(Dialog<?> dialogue) {
        ButtonType type = new ButtonType("Fermer", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogue.getDialogPane().getButtonTypes().add(type);
    }
}
