package controller;

/**
 * Contrat commun des pages de l'interface : permet au contrôleur principal
 * de demander à la page affichée de recharger ses données depuis le Fournisseur.
 */
public interface Rafraichissable {

    void rafraichir();
}
