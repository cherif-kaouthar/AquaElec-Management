package util;

import enums.CategorieAbonne;
import enums.ModePaiement;
import enums.StatutFacture;
import enums.TypeService;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;
import javafx.util.StringConverter;
import model.Abonne;
import model.Abonnement;
import model.Facture;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;

/**
 * Fabrique des convertisseurs et cellules personnalisés pour les ComboBox JavaFX.
 * Les méthodes toString() des classes métier servant au débogage, on affiche ici
 * des libellés français lisibles sans modifier les classes du domaine.
 */
public final class ComboBoxUtil {

    private ComboBoxUtil() {
    }

    public static <T> void configurer(ComboBox<T> combo, Function<T, String> formateur) {
        if (combo == null || formateur == null) {
            return;
        }
        combo.setConverter(new StringConverter<>() {
            @Override
            public String toString(T objet) {
                return objet == null ? "" : formateur.apply(objet);
            }

            @Override
            public T fromString(String texte) {
                return null;
            }
        });
        combo.setCellFactory(listView -> new ListCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : formateur.apply(item));
            }
        });
        // Cellule affichée dans le bouton quand l'élément est sélectionné
        combo.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : formateur.apply(item));
            }
        });
    }

    public static String libelleTypeService(TypeService type) {
        return type == null ? "Tous les services" : type.getLibelle();
    }

    public static String libelleCategorie(CategorieAbonne categorie) {
        return categorie == null ? "Toutes les catégories" : categorie.getLibelle();
    }

    public static String libelleStatutFacture(StatutFacture statut) {
        return statut == null ? "Tous les statuts" : statut.getLibelle();
    }

    public static String libelleModePaiement(ModePaiement mode) {
        return mode == null ? "Tous les modes" : mode.getLibelle();
    }

    public static String libellePeriode(YearMonth periode) {
        return periode == null ? "Toutes les périodes" : FormatUtil.formaterPeriode(periode);
    }

    public static String libelleAbonne(Abonne abonne) {
        if (abonne == null) {
            return "Tous les abonnés";
        }
        String etat = abonne.isActif() ? "" : " [Inactif]";
        return "#" + abonne.getId() + " — " + abonne.getNomComplet()
                + " (" + abonne.getTypeAbonne() + ")" + etat;
    }

    public static String libelleAbonnement(Abonnement abonnement) {
        if (abonnement == null) {
            return "Sélectionnez un abonnement";
        }
        return abonnement.getNumero() + " — " + abonnement.getTypeService().getLibelle()
                + (abonnement.isActif() ? "" : " (Inactif)");
    }

    public static String libelleFacture(Facture facture) {
        if (facture == null) {
            return "Sélectionnez une facture";
        }
        return facture.getNumero() + " — " + facture.getAbonnement().getAbonne().getNomComplet()
                + " — " + FormatUtil.formaterMontant(facture.getMontantTotal());
    }

    public static <T> List<T> listeAvecNull(T valeurNulle, Collection<T> elements) {
        List<T> resultat = new ArrayList<>();
        resultat.add(valeurNulle);
        if (elements != null) {
            resultat.addAll(elements);
        }
        return resultat;
    }

    public static <T> List<T> listeAvecNull(T valeurNulle, T... elements) {
        List<T> resultat = new ArrayList<>();
        resultat.add(valeurNulle);
        if (elements != null) {
            resultat.addAll(Arrays.asList(elements));
        }
        return resultat;
    }
}
