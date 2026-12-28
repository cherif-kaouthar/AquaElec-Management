package util;

import enums.TypeService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Méthodes utilitaires statiques de formatage (dates, périodes, montants en DA, unités)
 * et de calculs monétaires précis via BigDecimal.
 */
public final class FormatUtil {

    /** Devise utilisée dans toute l'application. */
    public static final String DEVISE = "DA";

    /** Noms complets des mois pour les listes déroulantes. */
    public static final String[] NOMS_MOIS_COMPLETS = {
            "Janvier", "Février", "Mars", "Avril", "Mai", "Juin",
            "Juillet", "Août", "Septembre", "Octobre", "Novembre", "Décembre"
    };

    /** Noms abrégés des mois pour les axes des graphiques. */
    public static final String[] NOMS_MOIS_COURTS = {
            "Janv.", "Févr.", "Mars", "Avr.", "Mai", "Juin",
            "Juil.", "Août", "Sept.", "Oct.", "Nov.", "Déc."
    };

    private static final Locale LOCALE_FR = Locale.FRENCH;
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private FormatUtil() {
        // Classe utilitaire : pas d'instanciation
    }

    /**
     * Calcule quantité × tarif avec une précision BigDecimal arrondie à 2 décimales (HALF_UP).
     */
    public static double calculerMontant(double quantite, double tarif) {
        return BigDecimal.valueOf(quantite)
                .multiply(BigDecimal.valueOf(tarif))
                .setScale(2, RoundingMode.HALF_UP)
                .doubleValue();
    }

    public static double arrondir(double valeur) {
        return BigDecimal.valueOf(valeur).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    /**
     * Compare deux montants financiers à 2 décimales près sans erreur d'arrondi binaire double.
     */
    public static boolean montantsEgaux(double a, double b) {
        return BigDecimal.valueOf(a).setScale(2, RoundingMode.HALF_UP)
                .compareTo(BigDecimal.valueOf(b).setScale(2, RoundingMode.HALF_UP)) == 0;
    }

    /**
     * Additionne une suite de montants en BigDecimal puis retourne le total en double.
     */
    public static double sommeMontants(Iterable<Double> montants) {
        BigDecimal total = BigDecimal.ZERO;
        for (Double m : montants) {
            if (m != null) {
                total = total.add(BigDecimal.valueOf(m));
            }
        }
        return total.setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    public static String formaterMontant(double montant) {
        return formaterMontantSansDevise(montant) + " " + DEVISE;
    }

    public static String formaterMontantSansDevise(double montant) {
        NumberFormat nf = NumberFormat.getNumberInstance(LOCALE_FR);
        nf.setMinimumFractionDigits(2);
        nf.setMaximumFractionDigits(2);
        return nettoyerEspaces(nf.format(montant));
    }

    public static String formaterQuantite(double quantite) {
        NumberFormat nf = NumberFormat.getNumberInstance(LOCALE_FR);
        nf.setMinimumFractionDigits(0);
        nf.setMaximumFractionDigits(3);
        return nettoyerEspaces(nf.format(quantite));
    }

    public static String formaterQuantiteAvecUnite(double quantite, TypeService service) {
        String unite = service != null ? service.getUnite() : "";
        return formaterQuantite(quantite) + (unite.isEmpty() ? "" : " " + unite);
    }

    public static String formaterTarifAvecUnite(double tarif, TypeService service) {
        String unite = service != null ? service.getUnite() : "";
        return formaterMontant(tarif) + (unite.isEmpty() ? "" : " / " + unite);
    }

    public static String formaterDate(LocalDate date) {
        return date == null ? "" : date.format(FORMAT_DATE);
    }

    public static String formaterPeriode(YearMonth periode) {
        if (periode == null) {
            return "";
        }
        String mois = NOMS_MOIS_COMPLETS[periode.getMonthValue() - 1];
        return mois + " " + periode.getYear();
    }

    public static String formaterMoisCourt(YearMonth periode) {
        return NOMS_MOIS_COURTS[periode.getMonthValue() - 1] + " " + String.valueOf(periode.getYear()).substring(2);
    }

    /**
     * Remplace les espaces insécables fines (utilisées par défaut par Locale.FRENCH) par des espaces
     * normales, garantissant un rendu propre à l'écran comme dans les polices PDF WinAnsi.
     */
    private static String nettoyerEspaces(String texte) {
        return texte.replace('\u202F', ' ').replace('\u00A0', ' ');
    }

    /**
     * Retourne les symboles décimaux français (virgule décimale).
     */
    public static DecimalFormatSymbols symbolesFrancais() {
        return DecimalFormatSymbols.getInstance(LOCALE_FR);
    }
}
