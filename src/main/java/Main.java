import controller.MainController;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.util.Duration;
import service.Fournisseur;

/**
 * Point d'entrée principal de l'application JavaFX AquaElec Management.
 * Crée l'unique instance de Fournisseur pour la session et la partage avec les contrôleurs.
 */
public class Main extends Application {

    public static final String TITRE_APPLICATION = "AquaElec Management";

    @Override
    public void start(Stage stage) throws Exception {
        Fournisseur fournisseur = new Fournisseur();

        FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/fxml/MainView.fxml"));
        Parent racine = loader.load();
        MainController controleurPrincipal = loader.getController();

        Scene scene = new Scene(racine, 1440, 900);
        controleurPrincipal.setFournisseur(fournisseur);

        stage.setTitle(TITRE_APPLICATION);
        stage.setScene(scene);
        stage.setMinWidth(1180);
        stage.setMinHeight(760);
        stage.setMaximized(true);
        stage.show();

        // Crochets optionnels de vérification automatisée (sans effet en utilisation normale)
        boolean autoclose = Boolean.getBoolean("aquaelec.autoclose")
                || "true".equalsIgnoreCase(System.getenv("AQUAELEC_AUTOCLOSE"));
        if (autoclose) {
            PauseTransition pause = new PauseTransition(Duration.seconds(2));
            pause.setOnFinished(e -> {
                stage.close();
                Platform.exit();
            });
            pause.play();
        }
    }

    public static void main(String[] args) {
        for (String arg : args) {
            if ("--demo".equalsIgnoreCase(arg)) {
                try {
                    boolean ok = util.DemonstrationOOP.executer();
                    // System.exit explicite : charger Main (qui hérite d'Application) initialise
                    // des threads JavaFX non démons qui empêcheraient sinon l'arrêt de la JVM.
                    System.exit(ok ? 0 : 1);
                } catch (Exception e) {
                    System.err.println("Erreur pendant la démonstration : " + e.getMessage());
                    System.exit(1);
                }
                return;
            }
        }
        launch(args);
    }
}
