package util;

import exceptions.ConsommationInvalideException;

import java.time.YearMonth;

/**
 * Méthodes utilitaires statiques de validation (pur Java, sans dépendance JavaFX).
 * Sépare la validation technique de l'interface graphique et de la couche service.
 */
public final class ValidationUtil {

    public static final String MESSAGE_CHAMPS_OBLIGATOIRES = "Veuillez remplir tous les champs obligatoires.";
    public static final String MESSAGE_CONSOMMATION_POSITIVE = "Cette consommation doit être supérieure à zéro.";

    private static final String REGEX_EMAIL = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
    private static final String REGEX_TELEPHONE = "^\\+?[0-9]{9,15}$";

    private ValidationUtil() {
        // Classe utilitaire : pas d'instanciation
    }

    public static boolean estTexteRenseigne(String valeur) {
        return valeur != null && !valeur.trim().isEmpty();
    }

    public static void verifierTexteObligatoire(String valeur, String messageErreur) {
        if (!estTexteRenseigne(valeur)) {
            throw new IllegalArgumentException(messageErreur);
        }
    }

    public static void verifierEmail(String email) {
        verifierTexteObligatoire(email, "L'adresse email est obligatoire.");
        if (!email.trim().matches(REGEX_EMAIL)) {
            throw new IllegalArgumentException("Le format de l'email est invalide (exemple : nom@domaine.com).");
        }
    }

    public static void verifierTelephone(String telephone) {
        verifierTexteObligatoire(telephone, "Le numéro de téléphone est obligatoire.");
        String normalise = telephone.trim().replace(" ", "").replace(".", "").replace("-", "");
        if (!normalise.matches(REGEX_TELEPHONE)) {
            throw new IllegalArgumentException("Le numéro de téléphone est invalide (9 à 15 chiffres, préfixe + facultatif).");
        }
    }

    public static void verifierTarif(double tarif) {
        if (!Double.isFinite(tarif) || tarif <= 0) {
            throw new IllegalArgumentException("Le tarif doit être un nombre positif.");
        }
    }

    public static void verifierPeriode(YearMonth periode) {
        if (periode == null || periode.getYear() < 1900 || periode.getYear() > 2999) {
            throw new IllegalArgumentException("La période de facturation est invalide.");
        }
    }

    /**
     * Analyse une quantité saisie sous forme de texte (accepte la virgule ou le point décimal).
     *
     * @throws ConsommationInvalideException si la saisie n'est pas un nombre strictement positif
     */
    public static double analyserQuantiteConsommation(String saisie) throws ConsommationInvalideException {
        if (!estTexteRenseigne(saisie)) {
            throw new ConsommationInvalideException(MESSAGE_CHAMPS_OBLIGATOIRES);
        }
        double valeur;
        try {
            valeur = Double.parseDouble(saisie.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new ConsommationInvalideException("La quantité saisie doit être un nombre numérique valide.", e);
        }
        return analyserQuantiteConsommation(valeur);
    }

    /**
     * Valide une quantité numérique.
     *
     * @throws ConsommationInvalideException si la quantité est nulle, négative ou non finie
     */
    public static double analyserQuantiteConsommation(double valeur) throws ConsommationInvalideException {
        if (!Double.isFinite(valeur) || valeur <= 0) {
            throw new ConsommationInvalideException(MESSAGE_CONSOMMATION_POSITIVE);
        }
        return valeur;
    }

    /**
     * Analyse un nombre décimal positif pour les tarifs (accepte virgule ou point).
     */
    public static double analyserTarifPositif(String saisie) {
        if (!estTexteRenseigne(saisie)) {
            throw new IllegalArgumentException(MESSAGE_CHAMPS_OBLIGATOIRES);
        }
        double valeur;
        try {
            valeur = Double.parseDouble(saisie.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Le tarif doit être un nombre positif.");
        }
        verifierTarif(valeur);
        return FormatUtil.arrondir(valeur);
    }
}
