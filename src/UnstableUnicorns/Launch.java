package UnstableUnicorns;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

public class Launch extends Application {
    @SuppressWarnings("unused")
    @Override
    public void start(Stage stage) throws Exception {
        Parent root = FXMLLoader.load(getClass().getResource("/resources/fxml/Main menu.fxml"));
        Scene scene = new Scene(root);
        Image icon = new Image(getClass().getResource("/resources/images/App's icon.png").toString());

        stage.setScene(scene);
        stage.getIcons().add(icon);
        stage.setTitle("Unstable Unicorns");
        stage.setOnCloseRequest(event -> {
            System.exit(0);
        });

        GameController.gameController.stage = stage;  // Save & pass the created stage to GameController
        
        stage.show();
    }
    
    public static void main(String[] args) {
        launch(args);
    }
}