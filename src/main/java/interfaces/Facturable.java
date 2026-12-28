package interfaces;

/**
 * Contrat de facturation : tout objet facturable doit pouvoir calculer son montant.
 * Réalisée par la classe {@link model.Facture}.
 */
public interface Facturable {

    /**
     * Calcule et retourne le montant de la facture (en DA).
     *
     * @return montant calculé à partir de la consommation et du tarif appliqué
     */
    double calculerMontant();
}
