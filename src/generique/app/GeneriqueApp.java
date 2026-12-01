package generique.app;

import java.io.IOException;
import java.net.URL;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import org.opencv.core.Core;

/**
 * Point d'entrée de l'application : charge la librairie native OpenCV
 * puis ouvre la fenêtre principale décrite dans {@code main.fxml}.
 */
public class GeneriqueApp extends Application {

    private static final String WINDOW_TITLE = "Générique vidéo";
    private static final String MAIN_VIEW = "/generique/ui/main.fxml";
    private static final int WINDOW_WIDTH = 800;
    private static final int WINDOW_HEIGHT = 600;

    @Override
    public void start(Stage primaryStage) {
        try {
            loadOpenCv();
            primaryStage.setScene(new Scene(loadMainView(), WINDOW_WIDTH, WINDOW_HEIGHT));
            primaryStage.setTitle(WINDOW_TITLE);
            primaryStage.show();
        } catch (UnsatisfiedLinkError e) {
            showFatalError("La librairie OpenCV est introuvable.\n"
                    + "Vérifiez que java.library.path contient le dossier de libopencv_java460.so.");
        } catch (IOException e) {
            showFatalError("Impossible de charger l'interface : " + e.getMessage());
        }
    }

    /**
     * Charge la librairie native OpenCV (le .so). Sans elle, la moindre
     * création de Mat ou de VideoCapture plante : on le fait donc avant tout.
     */
    private void loadOpenCv() {
        System.loadLibrary(Core.NATIVE_LIBRARY_NAME);
    }

    private Parent loadMainView() throws IOException {
        URL viewUrl = getClass().getResource(MAIN_VIEW);
        if (viewUrl == null) {
            throw new IOException("fichier " + MAIN_VIEW + " absent");
        }
        return FXMLLoader.load(viewUrl);
    }

    /** Une erreur au démarrage empêche toute utilisation : on prévient puis on quitte. */
    private void showFatalError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setHeaderText("L'application ne peut pas démarrer");
        alert.showAndWait();
        Platform.exit();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
