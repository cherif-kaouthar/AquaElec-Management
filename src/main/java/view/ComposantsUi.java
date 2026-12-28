package view;

import enums.CategorieAbonne;
import enums.StatutFacture;
import enums.TypeService;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import util.FormatUtil;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Fabrique de composants visuels réutilisables (badges, cartes KPI, colonnes de tableaux,
 * états vides, séries de graphiques) garantissant une présentation homogène sur toutes les pages.
 */
public final class ComposantsUi {

    public static final String COULEUR_AQUA = "#20A4C7";
    public static final String COULEUR_BLEU = "#167A9B";
    public static final String COULEUR_VERT_AQUA = "#39BFA5";
    public static final String COULEUR_SUCCES = "#2EAD78";
    public static final String COULEUR_ALERTE = "#E8A23A";
    public static final String COULEUR_ERREUR = "#E45B62";
    public static final String COULEUR_TEXTE = "#243746";
    public static final String COULEUR_GRISE = "#81919B";

    private ComposantsUi() {
    }

    // =========================================================================
    // BADGES
    // =========================================================================

    public static Label badge(String texte, String variante) {
        Label badge = new Label(texte);
        badge.getStyleClass().addAll("badge", "badge-" + variante);
        badge.setMouseTransparent(true);
        return badge;
    }

    public static Label badgeStatutFacture(StatutFacture statut) {
        if (statut == StatutFacture.PAYEE) {
            return badge("Payée", "success");
        }
        return badge("Non payée", "warning");
    }

    public static Label badgeActif(boolean actif) {
        return actif ? badge("Actif", "success") : badge("Inactif", "danger");
    }

    public static Label badgeService(TypeService service) {
        if (service == TypeService.EAU) {
            return badge("Eau", "info");
        }
        if (service == TypeService.ELECTRICITE) {
            return badge("Électricité", "green");
        }
        return badge("—", "neutral");
    }

    public static Label badgeCategorie(CategorieAbonne categorie) {
        if (categorie == CategorieAbonne.PARTICULIER) {
            return badge("Particulier", "info");
        }
        return badge("Entreprise", "neutral");
    }

    // =========================================================================
    // CARTES KPI
    // =========================================================================

    public static VBox creerCarteKpi(String titre, String valeur, String sousTitre,
                                     String couleurAccent, String nomIcone) {
        VBox carte = new VBox(8);
        carte.getStyleClass().add("card");
        carte.getStyleClass().add("kpi-card");
        carte.setPadding(new Insets(14, 16, 14, 16));
        carte.setMaxWidth(Double.MAX_VALUE);
        carte.setMinWidth(150);
        HBox.setHgrow(carte, Priority.ALWAYS);

        Region barreAccent = new Region();
        barreAccent.setPrefHeight(3);
        barreAccent.setMaxWidth(Double.MAX_VALUE);
        barreAccent.setBackground(new Background(new BackgroundFill(
                Color.web(couleurAccent), new CornerRadii(3), Insets.EMPTY)));

        HBox entete = new HBox(8);
        entete.setAlignment(Pos.CENTER_LEFT);
        Label lblTitre = new Label(titre);
        lblTitre.getStyleClass().add("kpi-titre");
        lblTitre.setWrapText(true);
        Region espaceur = new Region();
        HBox.setHgrow(espaceur, Priority.ALWAYS);

        StackPane cercleIcone = new StackPane(Icones.creer(nomIcone, 16, couleurAccent));
        Color fondIcone = Color.web(couleurAccent).deriveColor(1, 1, 1, 0.15);
        cercleIcone.setBackground(new Background(new BackgroundFill(fondIcone, new CornerRadii(9), Insets.EMPTY)));
        cercleIcone.setMinSize(30, 30);
        cercleIcone.setPrefSize(30, 30);
        cercleIcone.setMaxSize(30, 30);

        entete.getChildren().addAll(lblTitre, espaceur, cercleIcone);

        Label lblValeur = new Label(valeur);
        lblValeur.getStyleClass().add("kpi-valeur");
        lblValeur.setStyle("-fx-text-fill: " + couleurAccent + ";");

        Label lblSousTitre = new Label(sousTitre != null ? sousTitre : "");
        lblSousTitre.getStyleClass().add("kpi-sous-titre");
        lblSousTitre.setWrapText(true);

        carte.getChildren().addAll(barreAccent, entete, lblValeur, lblSousTitre);
        return carte;
    }

    // =========================================================================
    // TABLEAUX : COLONNES GÉNÉRIQUES
    // =========================================================================

    public static <S> void styliserTableau(TableView<S> table, String texteVide) {
        table.getStyleClass().add("table-moderne");
        table.setMinWidth(0);
        table.setMaxWidth(Double.MAX_VALUE);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        Label placeholder = new Label(texteVide);
        placeholder.getStyleClass().add("empty-table-label");
        placeholder.setWrapText(true);
        table.setPlaceholder(placeholder);
    }

    public static <S> TableColumn<S, String> colonneTexte(String titre, Function<S, String> extracteur,
                                                          double largeurPref, String alignement) {
        TableColumn<S, String> colonne = new TableColumn<>(titre);
        colonne.setPrefWidth(largeurPref);
        colonne.setCellValueFactory(cd -> {
            S item = cd.getValue();
            return new SimpleStringProperty(item == null ? "" : String.valueOf(extracteur.apply(item)));
        });
        if (alignement != null && !alignement.isBlank()) {
            colonne.setStyle("-fx-alignment: " + alignement + ";");
        }
        colonne.setSortable(true);
        return colonne;
    }

    public static <S, T> TableColumn<S, T> colonneBrute(String titre, Function<S, T> extracteur,
                                                        double largeurPref, String alignement) {
        TableColumn<S, T> colonne = new TableColumn<>(titre);
        colonne.setPrefWidth(largeurPref);
        colonne.setCellValueFactory(cd -> new SimpleObjectProperty<>(extracteur.apply(cd.getValue())));
        if (alignement != null && !alignement.isBlank()) {
            colonne.setStyle("-fx-alignment: " + alignement + ";");
        }
        return colonne;
    }

    public static <S> TableColumn<S, Label> colonneBadge(String titre, Function<S, Label> extracteur,
                                                         double largeurPref) {
        TableColumn<S, Label> colonne = new TableColumn<>(titre);
        colonne.setPrefWidth(largeurPref);
        colonne.setSortable(false);
        colonne.setStyle("-fx-alignment: CENTER;");
        colonne.setCellValueFactory(cd -> new SimpleObjectProperty<>(
                cd.getValue() == null ? null : extracteur.apply(cd.getValue())));
        colonne.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Label item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                setGraphic(empty ? null : item);
                setAlignment(Pos.CENTER);
            }
        });
        return colonne;
    }

    public static <S> TableColumn<S, S> colonneActions(String titre, Function<S, List<Node>> extracteur,
                                                       double largeurPref) {
        TableColumn<S, S> colonne = new TableColumn<>(titre);
        colonne.setPrefWidth(largeurPref);
        colonne.setMinWidth(largeurPref * 0.85);
        colonne.setSortable(false);
        colonne.setCellValueFactory(cd -> new SimpleObjectProperty<>(cd.getValue()));
        colonne.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(S item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    List<Node> boutons = extracteur.apply(item);
                    HBox boite = new HBox(5, boutons.toArray(new Node[0]));
                    boite.setAlignment(Pos.CENTER);
                    setGraphic(boite);
                    setText(null);
                    setAlignment(Pos.CENTER);
                }
            }
        });
        return colonne;
    }

    public static List<Node> listeNoeuds(Node... noeuds) {
        return new ArrayList<>(Arrays.asList(noeuds));
    }

    public static void infobulle(Node noeud, String texte) {
        if (noeud != null) {
            Tooltip.install(noeud, new Tooltip(texte));
        }
    }

    /**
     * Met à jour un bandeau de retour intégré à une page ou une boîte de dialogue (sans popup bloquante).
     * Si message est vide ou nul, le bandeau est masqué.
     */
    public static void afficherBanniere(Label bandeau, String message, boolean succes) {
        if (bandeau == null) {
            return;
        }
        bandeau.getStyleClass().removeAll("inline-banner-success", "inline-banner-error", "inline-banner-info");
        bandeau.getStyleClass().add(succes ? "inline-banner-success" : "inline-banner-error");
        bandeau.setText(message != null ? message : "");
        boolean visible = message != null && !message.isBlank();
        bandeau.setVisible(visible);
        bandeau.setManaged(visible);
        bandeau.setWrapText(true);
    }

    public static void masquerBanniere(Label bandeau) {
        if (bandeau != null) {
            bandeau.setVisible(false);
            bandeau.setManaged(false);
        }
    }

    public static Label creerBandeauRetour() {
        Label label = new Label();
        label.getStyleClass().add("inline-banner-success");
        label.setVisible(false);
        label.setManaged(false);
        label.setWrapText(true);
        label.setMaxWidth(Double.MAX_VALUE);
        return label;
    }

    // =========================================================================
    // ÉTATS VIDES ET GRAPHIQUES
    // =========================================================================

    public static VBox creerBlocVide(String titre, String message, String nomIcone) {
        VBox bloc = new VBox(10);
        bloc.getStyleClass().add("empty-box");
        bloc.setAlignment(Pos.CENTER);
        bloc.setPadding(new Insets(24));
        if (nomIcone != null) {
            bloc.getChildren().add(Icones.creer(nomIcone, 34, COULEUR_AQUA));
        }
        Label lblTitre = new Label(titre);
        lblTitre.getStyleClass().add("empty-title");
        Label lblMessage = new Label(message);
        lblMessage.getStyleClass().add("empty-message");
        lblMessage.setWrapText(true);
        lblMessage.setMaxWidth(520);
        lblMessage.setAlignment(Pos.CENTER);
        bloc.getChildren().addAll(lblTitre, lblMessage);
        return bloc;
    }

    /**
     * Superpose un message d'état vide au-dessus d'un graphique quand il n'y a aucune donnée.
     */
    public static StackPane envelopperGraphique(Region graphique, Label overlayVide) {
        overlayVide.getStyleClass().add("chart-empty-label");
        overlayVide.setWrapText(true);
        overlayVide.setMaxWidth(320);
        overlayVide.setAlignment(Pos.CENTER);
        overlayVide.setMouseTransparent(true);
        overlayVide.setVisible(false);
        StackPane pile = new StackPane(graphique, overlayVide);
        VBox.setVgrow(pile, Priority.ALWAYS);
        return pile;
    }

    public static Label creerLabelOverlayVide() {
        return new Label("Aucune donnée disponible.\nSaisissez des consommations ou chargez la démonstration.");
    }

    public static XYChart.Series<String, Number> serieMensuelle(String nomSerie, Map<YearMonth, Double> donnees) {
        XYChart.Series<String, Number> serie = new XYChart.Series<>();
        serie.setName(nomSerie);
        if (donnees != null) {
            for (Map.Entry<YearMonth, Double> e : donnees.entrySet()) {
                serie.getData().add(new XYChart.Data<>(FormatUtil.formaterMoisCourt(e.getKey()), e.getValue()));
            }
        }
        return serie;
    }

    public static XYChart.Series<String, Number> serieAnneesMois(String nomSerie, Map<Integer, Double> douzeMois) {
        XYChart.Series<String, Number> serie = new XYChart.Series<>();
        serie.setName(nomSerie);
        if (douzeMois != null) {
            for (Map.Entry<Integer, Double> e : douzeMois.entrySet()) {
                int m = e.getKey();
                if (m >= 1 && m <= 12) {
                    serie.getData().add(new XYChart.Data<>(FormatUtil.NOMS_MOIS_COURTS[m - 1], e.getValue()));
                }
            }
        }
        return serie;
    }
}
