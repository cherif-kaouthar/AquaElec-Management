import javafx.application.Application;

/**
 * Lanceur auxiliaire permettant d'exécuter l'application depuis IntelliJ IDEA
 * par un simple clic sur "Run" sans configurer manuellement --module-path,
 * même lorsque JavaFX est présent sur le classpath (hors module-path).
 */
public class Launcher {
    public static void main(String[] args) {
        Application.launch(Main.class, args);
    }
}
