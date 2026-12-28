package view;

import javafx.scene.Group;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;
import javafx.scene.transform.Scale;

/**
 * Construit le logo vectoriel AquaElec Management :
 * une goutte d'eau bleu aqua contenant un éclair blanc (eau + électricité).
 */
public final class LogoFactory {

    public static final String CHEMIN_GOUTTE = "M12 2C12 2 5 10 5 14.5C5 18.09 7.91 21 12 21C16.09 21 19 18.09 19 14.5C19 10 12 2 12 2Z";
    public static final String CHEMIN_ECLAIR = "M13.4 7.4L8.7 14.4H11.6L10.6 18.6L15.4 11.6H12.5L13.4 7.4Z";

    private LogoFactory() {
    }

    public static StackPane creerLogo(double taille) {
        SVGPath goutte = new SVGPath();
        goutte.setContent(CHEMIN_GOUTTE);
        goutte.setStyle("-fx-fill: #20A4C7;");

        SVGPath eclair = new SVGPath();
        eclair.setContent(CHEMIN_ECLAIR);
        eclair.setStyle("-fx-fill: #FFFFFF;");

        Group groupe = new Group(goutte, eclair);
        Scale echelle = new Scale(taille / 24.0, taille / 24.0, 12, 12);
        groupe.getTransforms().add(echelle);

        StackPane conteneur = new StackPane(groupe);
        conteneur.setPrefSize(taille, taille);
        conteneur.setMinSize(taille, taille);
        conteneur.setMaxSize(taille, taille);
        conteneur.setMouseTransparent(true);
        return conteneur;
    }

    /**
     * Variante sur fond clair bleuté pour les cartes d'identité.
     */
    public static StackPane creerBadgeLogo(double taille) {
        StackPane fond = new StackPane(creerLogo(taille * 0.72));
        fond.setStyle("-fx-background-color: #E6F5FA; -fx-background-radius: 14;");
        fond.setPrefSize(taille, taille);
        fond.setMinSize(taille, taille);
        fond.setMaxSize(taille, taille);
        return fond;
    }
}
