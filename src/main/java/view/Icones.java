package view;

import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.shape.SVGPath;

import java.util.HashMap;
import java.util.Map;

/**
 * Icônes vectorielles (SVGPath 24x24) dessinées sans police externe ni ressource binaire.
 * La couleur suit automatiquement celle du texte du bouton auquel l'icône est associée.
 */
public final class Icones {

    private static final Map<String, String> CHEMINS = new HashMap<>();

    static {
        CHEMINS.put("dashboard", "M3 13h8V3H3v10zm0 8h8v-6H3v6zm10 0h8V11h-8v10zm0-18v6h8V3h-8z");
        CHEMINS.put("users", "M16 11c1.66 0 2.99-1.34 2.99-3S17.66 5 16 5c-1.66 0-3 1.34-3 3s1.34 3 3 3zm-8 0c1.66 0 2.99-1.34 2.99-3S9.66 5 8 5C6.34 5 5 6.34 5 8s1.34 3 3 3zm0 2c-2.33 0-7 1.17-7 3.5V19h14v-2.5c0-2.33-4.67-3.5-7-3.5zm8 0c-.29 0-.62.02-.97.05 1.16.84 1.97 1.97 1.97 3.45V19h6v-2.5c0-2.33-4.67-3.5-7-3.5z");
        CHEMINS.put("link", "M3.9 12c0-1.71 1.39-3.1 3.1-3.1h4V7H7c-2.76 0-5 2.24-5 5s2.24 5 5 5h4v-1.9H7c-1.71 0-3.1-1.39-3.1-3.1zM8 13h8v-2H8v2zm9-6h-4v1.9h4c1.71 0 3.1 1.39 3.1 3.1s-1.39 3.1-3.1 3.1h-4V17h4c2.76 0 5-2.24 5-5s-2.24-5-5-5z");
        CHEMINS.put("gauge", "M12 4C6.48 4 2 8.48 2 14c0 1.85.5 3.58 1.38 5.07l1.54-.9A6.95 6.95 0 0 1 4 14c0-4.42 3.58-8 8-8s8 3.58 8 8c0 1.42-.39 2.74-1.06 3.88l1.54.9C21.5 17.58 22 15.85 22 14c0-5.52-4.48-10-10-10zm-1 11l4.5-6.5L13 15h-2z");
        CHEMINS.put("invoice", "M6 2h12a1 1 0 0 1 1 1v19l-3-2-3 2-3-2-3 2V3a1 1 0 0 1 1-1zm2 5h8V5H8v2zm0 4h8V9H8v2zm0 4h5v-2H8v2z");
        CHEMINS.put("card", "M20 4H4c-1.11 0-1.99.89-1.99 2L2 18c0 1.11.89 2 2 2h16c1.11 0 2-.89 2-2V6c0-1.11-.89-2-2-2zm0 14H4v-6h16v6zm0-10H4V6h16v2z");
        CHEMINS.put("tag", "M21.41 11.58l-9-9C12.05 2.22 11.55 2 11 2H4c-1.1 0-2 .9-2 2v7c0 .55.22 1.05.59 1.42l9 9c.36.36.86.58 1.41.58.55 0 1.05-.22 1.41-.59l7-7c.37-.36.59-.86.59-1.41 0-.55-.23-1.06-.59-1.42zM5.5 7C4.67 7 4 6.33 4 5.5S4.67 4 5.5 4 7 4.67 7 5.5 6.33 7 5.5 7z");
        CHEMINS.put("chart", "M5 9.2h3V19H5zM10.6 5h2.8v14h-2.8zm5.6 8H19v6h-2.8z");
        CHEMINS.put("info", "M11 7h2v2h-2zm0 4h2v6h-2zm1-9C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 18c-4.41 0-8-3.59-8-8s3.59-8 8-8 8 3.59 8 8-3.59 8-8 8z");
        CHEMINS.put("search", "M15.5 14h-.79l-.28-.27C15.41 12.59 16 11.11 16 9.5 16 5.91 13.09 3 9.5 3S3 5.91 3 9.5 5.91 16 9.5 16c1.61 0 3.09-.59 4.23-1.57l.27.28v.79l5 4.99L20.49 19l-4.99-5zm-6 0C7.01 14 5 11.99 5 9.5S7.01 5 9.5 5 14 7.01 14 9.5 11.99 14 9.5 14z");
        CHEMINS.put("plus", "M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z");
        CHEMINS.put("edit", "M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25zM20.71 7.04c.39-.39.39-1.02 0-1.41l-2.34-2.34a.9959.9959 0 0 0-1.41 0l-1.83 1.83 3.75 3.75 1.83-1.83z");
        CHEMINS.put("trash", "M6 19c0 1.1.9 2 2 2h8c1.1 0 2-.9 2-2V7H6v12zM19 4h-3.5l-1-1h-5l-1 1H5v2h14V4z");
        CHEMINS.put("eye", "M12 4.5C7 4.5 2.73 7.61 1 12c1.73 4.39 6 7.5 11 7.5s9.27-3.11 11-7.5c-1.73-4.39-6-7.5-11-7.5zM12 17c-2.76 0-5-2.24-5-5s2.24-5 5-5 5 2.24 5 5-2.24 5-5 5zm0-8c-1.66 0-3 1.34-3 3s1.34 3 3 3 3-1.34 3-3-1.34-3-3-3z");
        CHEMINS.put("check", "M9 16.17L4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z");
        CHEMINS.put("checkCircle", "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm-2 15l-5-5 1.41-1.41L10 14.17l7.59-7.59L19 8l-9 9z");
        CHEMINS.put("ban", "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zM4 12c0-4.42 3.58-8 8-8 1.85 0 3.55.63 4.9 1.69L5.69 16.9C4.63 15.55 4 13.85 4 12zm8 8c-1.85 0-3.55-.63-4.9-1.69L18.31 7.1C19.37 8.45 20 10.15 20 12c0 4.42-3.58 8-8 8z");
        CHEMINS.put("refresh", "M17.65 6.35C16.2 4.9 14.21 4 12 4c-4.42 0-7.99 3.58-7.99 8s3.57 8 7.99 8c3.73 0 6.84-2.55 7.73-6h-2.08c-.82 2.33-3.04 4-5.65 4-3.31 0-6-2.69-6-6s2.69-6 6-6c1.66 0 3.14.69 4.22 1.78L13 11h7V4l-2.35 2.35z");
        CHEMINS.put("pdf", "M19 9h-4V3H9v6H5l7 7 7-7zM5 18v2h14v-2H5z");
        CHEMINS.put("print", "M19 8H5c-1.66 0-3 1.34-3 3v6h4v4h12v-4h4v-6c0-1.66-1.34-3-3-3zm-3 11H8v-5h8v5zm3-7c-.55 0-1-.45-1-1s.45-1 1-1 1 .45 1 1-.45 1-1 1zm-1-9H6v4h12V3z");
        CHEMINS.put("droplet", "M12 2C12 2 5 10 5 14.5C5 18.09 7.91 21 12 21C16.09 21 19 18.09 19 14.5C19 10 12 2 12 2Z");
        CHEMINS.put("bolt", "M11 21h-1l1-7H7.5c-.58 0-.57-.32-.38-.66.19-.34.05-.08.07-.12C8.48 10.94 10.42 7.54 13 3h1l-1 7h3.5c.49 0 .56.33.47.51l-.07.15C12.96 17.55 11 21 11 21z");
        CHEMINS.put("money", "M11.8 10.9c-2.27-.59-3-1.2-3-2.15 0-1.09 1.01-1.85 2.7-1.85 1.78 0 2.44.85 2.5 2.1h2.21c-.07-1.72-1.12-3.3-3.21-3.81V3h-3v2.16c-1.94.42-3.5 1.68-3.5 3.61 0 2.31 1.91 3.46 4.7 4.13 2.5.6 3 1.48 3 2.41 0 .69-.49 1.79-2.7 1.79-2.06 0-2.87-.92-2.98-2.1h-2.2c.12 2.19 1.76 3.42 3.68 3.83V21h3v-2.15c1.95-.37 3.5-1.5 3.5-3.55 0-2.84-2.43-3.81-4.7-4.4z");
        CHEMINS.put("calendar", "M19 3h-1V1h-2v2H8V1H6v2H5c-1.11 0-1.99.9-1.99 2L3 19c0 1.1.89 2 2 2h14c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2zm0 16H5V8h14v11zM7 10h5v5H7z");
        CHEMINS.put("alert", "M1 21h22L12 2 1 21zm12-3h-2v-2h2v2zm0-4h-2v-4h2v4z");
        CHEMINS.put("close", "M19 6.41L17.59 5 12 10.59 6.41 5 5 6.41 10.59 12 5 17.59 6.41 19 12 13.41 17.59 19 19 17.59 13.41 12z");
        CHEMINS.put("filter", "M10 18h4v-2h-4v2zM3 6v2h18V6H3zm3 7h12v-2H6v2z");
    }

    private Icones() {
    }

    public static SVGPath creer(String nom, double taille, String couleurHex) {
        SVGPath path = new SVGPath();
        path.setContent(CHEMINS.getOrDefault(nom, CHEMINS.get("info")));
        double facteur = taille / 24.0;
        path.setScaleX(facteur);
        path.setScaleY(facteur);
        path.setStyle("-fx-fill: " + couleurHex + ";");
        path.setMouseTransparent(true);
        return path;
    }

    /**
     * Ajoute une icône vectorielle au bouton ; sa couleur épouse celle du texte du bouton.
     */
    public static void surBouton(Button bouton, String nomIcone, double taille) {
        SVGPath icone = new SVGPath();
        icone.setContent(CHEMINS.getOrDefault(nomIcone, CHEMINS.get("info")));
        double facteur = taille / 24.0;
        icone.setScaleX(facteur);
        icone.setScaleY(facteur);
        icone.fillProperty().bind(bouton.textFillProperty());
        icone.setMouseTransparent(true);
        bouton.setGraphic(icone);
        bouton.setContentDisplay(ContentDisplay.LEFT);
        bouton.setGraphicTextGap(8);
    }

    public static Button boutonIcone(String nomIcone, String infobulle, String styleClasse) {
        Button b = new Button();
        b.getStyleClass().addAll("btn-action", styleClasse);
        b.setText("");
        SVGPath icone = new SVGPath();
        icone.setContent(CHEMINS.getOrDefault(nomIcone, CHEMINS.get("info")));
        icone.setScaleX(0.62);
        icone.setScaleY(0.62);
        icone.fillProperty().bind(b.textFillProperty());
        icone.setMouseTransparent(true);
        b.setGraphic(icone);
        b.setTooltip(new javafx.scene.control.Tooltip(infobulle));
        b.setAccessibleText(infobulle);
        return b;
    }
}
