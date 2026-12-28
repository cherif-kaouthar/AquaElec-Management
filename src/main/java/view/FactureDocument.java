package view;

import enums.CategorieAbonne;
import enums.StatutFacture;
import enums.TypeService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.Border;
import javafx.scene.layout.BorderStroke;
import javafx.scene.layout.BorderStrokeStyle;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.transform.Scale;
import model.Abonne;
import model.AbonneEntreprise;
import model.Facture;
import model.Paiement;
import service.Fournisseur;
import util.FormatUtil;

/**
 * Document de facture conçu en composants JavaFX natifs.
 * Utilisé pour l'aperçu à l'écran, l'impression A4 (PrinterJob) et sert de référence visuelle au PDF.
 */
public class FactureDocument extends VBox {

    public static final double LARGEUR_DOCUMENT = 780;

    private final Facture facture;

    public FactureDocument(Facture facture) {
        if (facture == null) {
            throw new IllegalArgumentException("La facture à afficher est obligatoire.");
        }
        this.facture = facture;
        construireDocument();
    }

    private void construireDocument() {
        getChildren().clear();
        setSpacing(16);
        setPadding(new Insets(38, 42, 32, 42));
        setPrefWidth(LARGEUR_DOCUMENT);
        setMinWidth(LARGEUR_DOCUMENT);
        setMaxWidth(LARGEUR_DOCUMENT);
        setBackground(new Background(new BackgroundFill(Color.WHITE, CornerRadii.EMPTY, Insets.EMPTY)));
        setStyle("-fx-font-family: 'Segoe UI', 'System';");

        // 1. En-tête : logo + identité société à gauche, titre FACTURE à droite
        Abonne abonne = facture.getAbonnement().getAbonne();

        StackPane logo = LogoFactory.creerLogo(56);
        VBox blocSociete = new VBox(3);
        Label nomSociete = texte(Fournisseur.NOM_ENTREPRISE, 22, true, "#167A9B");
        Label slogan = texte(Fournisseur.SLOGAN_ENTREPRISE, 12, false, "#81919B");
        Label adresseSociete = texte(Fournisseur.ADRESSE_ENTREPRISE, 11, false, "#243746");
        Label contactSociete = texte("Tél : " + Fournisseur.TELEPHONE_ENTREPRISE + "  •  " + Fournisseur.EMAIL_ENTREPRISE,
                11, false, "#243746");
        blocSociete.getChildren().addAll(nomSociete, slogan, adresseSociete, contactSociete);

        HBox coteGauche = new HBox(14, logo, blocSociete);
        coteGauche.setAlignment(Pos.CENTER_LEFT);

        VBox blocTitre = new VBox(4);
        blocTitre.setAlignment(Pos.TOP_RIGHT);
        Label titreFacture = texte("FACTURE", 30, true, "#20A4C7");
        Label numero = texte("N° " + facture.getNumero(), 14, true, "#243746");
        Label dateEmission = texte("Date d'émission : " + FormatUtil.formaterDate(facture.getDateEmission()),
                11.5, false, "#243746");
        Label periode = texte("Période : " + FormatUtil.formaterPeriode(facture.getPeriode()),
                11.5, false, "#243746");
        blocTitre.getChildren().addAll(titreFacture, numero, dateEmission, periode);

        HBox entete = new HBox(16, coteGauche, blocTitre);
        entete.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(coteGauche, Priority.ALWAYS);
        coteGauche.setMaxWidth(Double.MAX_VALUE);

        // Bandeau couleur aqua
        Region bandeau = new Region();
        bandeau.setPrefHeight(4);
        bandeau.setMaxWidth(Double.MAX_VALUE);
        bandeau.setStyle("-fx-background-color: linear-gradient(from 0% 0% to 100% 0%, #20A4C7 0%, #39BFA5 100%); -fx-background-radius: 4;");

        // 2. Deux panneaux d'informations : abonné et abonnement
        VBox panneauAbonne = panneau("Informations de l'abonné");
        panneauAbonne.getChildren().addAll(
                ligneInfo(abonne instanceof AbonneEntreprise ? "Raison sociale" : "Nom",
                        abonne instanceof AbonneEntreprise e ? e.getRaisonSociale() : abonne.getNom()),
                abonne instanceof AbonneEntreprise e
                        ? ligneInfo("Registre de commerce", e.getRegistreCommerce())
                        : ligneInfo("Prénom", abonne instanceof model.AbonneParticulier p ? p.getPrenom() : abonne.getInformationSpecifique()),
                ligneInfo("Catégorie", abonne.getCategorieAbonne().getLibelle()),
                ligneInfo("Adresse", abonne.getAdresse()),
                ligneInfo("Téléphone", abonne.getTelephone()),
                ligneInfo("Email", abonne.getEmail())
        );

        VBox panneauAbonnement = panneau("Informations de l'abonnement");
        panneauAbonnement.getChildren().addAll(
                ligneInfo("N° d'abonnement", facture.getAbonnement().getNumero()),
                ligneInfo("Service", facture.getTypeService() != null ? facture.getTypeService().getLibelle() : "—"),
                ligneInfo("Catégorie tarifaire", abonne.getCategorieAbonne() == CategorieAbonne.ENTREPRISE ? "Entreprise" : "Particulier"),
                ligneInfo("Tarif appliqué", FormatUtil.formaterTarifAvecUnite(facture.getTarifApplique(), facture.getTypeService())),
                ligneInfo("Période facturée", FormatUtil.formaterPeriode(facture.getPeriode())),
                ligneInfo("Unité", facture.getUnite())
        );

        HBox panneaux = new HBox(16, panneauAbonne, panneauAbonnement);
        panneauAbonne.setMaxWidth(Double.MAX_VALUE);
        panneauAbonnement.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(panneauAbonne, Priority.ALWAYS);
        HBox.setHgrow(panneauAbonnement, Priority.ALWAYS);

        // 3. Tableau de facturation
        VBox tableau = new VBox(0);
        tableau.setStyle("-fx-border-color: #DCE8EF; -fx-border-radius: 8; -fx-background-radius: 8;");
        tableau.setBackground(new Background(new BackgroundFill(Color.WHITE, new CornerRadii(8), Insets.EMPTY)));

        double[] largeurs = {185, 135, 85, 55, 120, 116}; // somme = 696
        String[] entetes = {"Désignation", "Période", "Quantité", "Unité", "Tarif appliqué", "Montant"};
        Pos[] alignements = {Pos.CENTER_LEFT, Pos.CENTER_LEFT, Pos.CENTER_RIGHT, Pos.CENTER, Pos.CENTER_RIGHT, Pos.CENTER_RIGHT};

        HBox ligneEntete = new HBox();
        ligneEntete.setAlignment(Pos.CENTER_LEFT);
        ligneEntete.setPadding(new Insets(10, 12, 10, 12));
        ligneEntete.setStyle("-fx-background-color: #167A9B; -fx-background-radius: 7 7 0 0;");
        for (int i = 0; i < entetes.length; i++) {
            Label l = texte(entetes[i], 11.5, true, "#FFFFFF");
            l.setAlignment(alignements[i]);
            l.setMinWidth(largeurs[i]);
            l.setPrefWidth(largeurs[i]);
            l.setMaxWidth(largeurs[i]);
            ligneEntete.getChildren().add(l);
        }

        HBox ligneDonnees = new HBox();
        ligneDonnees.setAlignment(Pos.CENTER_LEFT);
        ligneDonnees.setPadding(new Insets(13, 12, 13, 12));
        ligneDonnees.setStyle("-fx-background-color: #FAFDFF; -fx-background-radius: 0 0 7 7; -fx-border-color: #E6EFF4; -fx-border-width: 1 0 0 0;");

        TypeService ts = facture.getTypeService();
        String designation = ts == TypeService.EAU ? "Consommation d'eau" : "Consommation d'électricité";
        String[] valeurs = {
                designation,
                FormatUtil.formaterPeriode(facture.getPeriode()),
                FormatUtil.formaterQuantite(facture.getConsommation().getQuantite()),
                facture.getUnite(),
                FormatUtil.formaterMontant(facture.getTarifApplique()),
                FormatUtil.formaterMontant(facture.getMontantTotal())
        };
        for (int i = 0; i < valeurs.length; i++) {
            Label l = texte(valeurs[i], i == valeurs.length - 1 ? 12 : 11.5,
                    i == valeurs.length - 1, i == valeurs.length - 1 ? "#167A9B" : "#243746");
            l.setAlignment(alignements[i]);
            l.setMinWidth(largeurs[i]);
            l.setPrefWidth(largeurs[i]);
            l.setMaxWidth(largeurs[i]);
            ligneDonnees.getChildren().add(l);
        }
        tableau.getChildren().addAll(ligneEntete, ligneDonnees);

        // 4. Bloc total à droite
        VBox blocTotal = new VBox(8);
        blocTotal.setMaxWidth(Double.MAX_VALUE);
        HBox sousTotal = new HBox();
        Label stLbl = texte("Calcul : " + FormatUtil.formaterQuantite(facture.getConsommation().getQuantite())
                + " " + facture.getUnite() + " × " + FormatUtil.formaterMontantSansDevise(facture.getTarifApplique()) + " DA",
                11.5, false, "#81919B");
        sousTotal.getChildren().add(stLbl);

        HBox carteTotal = new HBox(12);
        carteTotal.setAlignment(Pos.CENTER_RIGHT);
        carteTotal.setPadding(new Insets(14, 18, 14, 18));
        carteTotal.setStyle("-fx-background-color: #E6F5FA; -fx-background-radius: 10; -fx-border-color: transparent transparent transparent #20A4C7; -fx-border-width: 0 0 0 5; -fx-border-radius: 10;");
        Region espaceTotal = new Region();
        HBox.setHgrow(espaceTotal, Priority.ALWAYS);
        Label totalLibelle = texte("Montant total à payer", 14, true, "#243746");
        Label totalValeur = texte(FormatUtil.formaterMontant(facture.getMontantTotal()), 22, true, "#167A9B");
        carteTotal.getChildren().addAll(totalLibelle, espaceTotal, totalValeur);
        blocTotal.getChildren().addAll(sousTotal, carteTotal);

        // 5. Statut de paiement et détails du règlement
        boolean payee = facture.getStatut() == StatutFacture.PAYEE;
        String couleurStatut = payee ? "#2EAD78" : "#E8A23A";
        String fondStatut = payee ? "#E9F8F1" : "#FDF4E3";
        VBox boiteStatut = new VBox(5);
        boiteStatut.setPadding(new Insets(12, 16, 12, 16));
        boiteStatut.setBackground(new Background(new BackgroundFill(Color.web(fondStatut), new CornerRadii(10), Insets.EMPTY)));
        boiteStatut.setBorder(new Border(new BorderStroke(Color.web(couleurStatut), BorderStrokeStyle.SOLID,
                new CornerRadii(10), new javafx.scene.layout.BorderWidths(0, 0, 0, 5))));
        Label lblStatut = texte("Statut de paiement : " + facture.getStatutTexte(), 13.5, true, couleurStatut);
        boiteStatut.getChildren().add(lblStatut);

        if (payee) {
            Paiement p = facture.getPaiement();
            String details;
            if (p != null) {
                details = "Réglée le " + FormatUtil.formaterDate(p.getDatePaiement())
                        + " par " + p.getLibelleMode()
                        + "  •  Montant réglé : " + FormatUtil.formaterMontant(p.getMontant())
                        + "  •  Paiement n° " + p.getId();
            } else {
                details = "Facture réglée intégralement.";
            }
            boiteStatut.getChildren().add(texte(details, 11.5, false, "#243746"));
        } else {
            boiteStatut.getChildren().add(texte(
                    "Paiement intégral uniquement : espèces, carte bancaire ou virement bancaire.",
                    11.5, false, "#243746"));
        }

        // 6. Pied de page
        Separator separateur = new Separator();
        separateur.setStyle("-fx-background-color: #E1ECF2;");
        Label pied1 = texte(Fournisseur.NOM_ENTREPRISE + " — " + Fournisseur.ADRESSE_ENTREPRISE
                + " — Tél : " + Fournisseur.TELEPHONE_ENTREPRISE, 10.5, false, "#81919B");
        pied1.setMaxWidth(Double.MAX_VALUE);
        pied1.setAlignment(Pos.CENTER);
        Label pied2 = texte("Merci de votre confiance. Le tarif appliqué est figé à l'émission de la facture.",
                10.5, false, "#81919B");
        pied2.setMaxWidth(Double.MAX_VALUE);
        pied2.setAlignment(Pos.CENTER);

        getChildren().addAll(entete, bandeau, panneaux, tableau, blocTotal, boiteStatut, separateur, pied1, pied2);
    }

    /**
     * Crée une enveloppe mise à l'échelle pour afficher le document dans une boîte de dialogue.
     */
    public static Node creerApercu(Facture facture, double largeurDisponible) {
        FactureDocument doc = new FactureDocument(facture);
        doc.applyCss();
        doc.resize(LARGEUR_DOCUMENT, doc.computePrefHeight(LARGEUR_DOCUMENT));
        doc.layout();
        double hauteur = Math.max(560, doc.getHeight());
        doc.resize(LARGEUR_DOCUMENT, hauteur);
        double echelle = Math.min(1.0, Math.max(0.35, largeurDisponible / LARGEUR_DOCUMENT));

        Group groupe = new Group(doc);
        groupe.getTransforms().add(new Scale(echelle, echelle, 0, 0));

        StackPane enveloppe = new StackPane(groupe);
        enveloppe.setPrefSize(LARGEUR_DOCUMENT * echelle + 20, hauteur * echelle + 20);
        enveloppe.setStyle("-fx-background-color: #EAF1F5; -fx-background-radius: 10;");
        enveloppe.setPadding(new Insets(10));
        return enveloppe;
    }

    private static VBox panneau(String titre) {
        VBox panneau = new VBox(5);
        panneau.setPadding(new Insets(12, 14, 12, 14));
        panneau.setBackground(new Background(new BackgroundFill(Color.web("#F4F8FA"), new CornerRadii(10), Insets.EMPTY)));
        panneau.setBorder(new Border(new BorderStroke(Color.web("#E1EDF3"), BorderStrokeStyle.SOLID,
                new CornerRadii(10), new javafx.scene.layout.BorderWidths(1))));
        panneau.getChildren().add(texte(titre, 12, true, "#167A9B"));
        return panneau;
    }

    private static HBox ligneInfo(String libelle, String valeur) {
        HBox ligne = new HBox(6);
        ligne.setAlignment(Pos.TOP_LEFT);
        Label lbl = texte(libelle + " :", 11, true, "#5D6E78");
        lbl.setMinWidth(118);
        lbl.setPrefWidth(118);
        lbl.setMaxWidth(118);
        lbl.setWrapText(true);
        Label val = texte(valeur != null ? valeur : "", 11, false, "#243746");
        val.setWrapText(true);
        val.setMaxWidth(180);
        HBox.setHgrow(val, Priority.ALWAYS);
        ligne.getChildren().addAll(lbl, val);
        return ligne;
    }

    private static Label texte(String contenu, double taille, boolean gras, String couleurHex) {
        Label label = new Label(contenu);
        label.setFont(javafx.scene.text.Font.font("Segoe UI",
                gras ? javafx.scene.text.FontWeight.BOLD : javafx.scene.text.FontWeight.NORMAL, taille));
        label.setTextFill(Color.web(couleurHex));
        return label;
    }
}
