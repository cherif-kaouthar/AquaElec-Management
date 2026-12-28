package controller;

import service.Fournisseur;

import java.util.function.Consumer;

/**
 * Interface commune à tous les contrôleurs de pages chargées par MainController.
 * Évite tout singleton statique : le Fournisseur et le navigateur sont injectés.
 */
public interface PageControleur extends Rafraichissable {

    void setFournisseur(Fournisseur fournisseur);

    /**
     * Permet à une page de demander la navigation vers une autre page (par clé).
     */
    default void setNavigateur(Consumer<String> navigateur) {
        // Facultatif pour les pages qui n'ont pas de boutons de navigation croisée
    }
}
