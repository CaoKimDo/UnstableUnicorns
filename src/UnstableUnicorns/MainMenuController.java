package UnstableUnicorns;

import java.awt.Desktop;
import java.net.URI;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class MainMenuController {
    private Stage stage;
    private Scene scene;
    private Parent root;
    
    @FXML  // "Play" button -> "Play menu" scene
    public void Play(ActionEvent event) throws Exception {
        root = FXMLLoader.load(getClass().getResource("/resources/fxml/Play menu.fxml"));
        scene = new Scene(root);
        
        stage = (Stage)((Node)event.getSource()).getScene().getWindow();
        stage.setScene(scene);
        stage.show();
    }

    @FXML  // "Rules" button -> Open the URL in web browser
    public void Rules(ActionEvent event) throws Exception {
        Desktop.getDesktop().browse(new URI("https://unstablegameswiki.com/index.php?title=Unstable_Unicorns_-_Second_Edition_Rules"));
    }

    @FXML  // "Unstable Unicorns Wiki" button -> Open the URL in web browser
    public void UnstableUnicornsWiki(ActionEvent event) throws Exception {
        Desktop.getDesktop().browse(new URI("https://unstablegameswiki.com/index.php?title=Unstable_Unicorns"));
    }

    @FXML  // "Host a new game" button -> "Host menu" scene
    public void hostANewGame(ActionEvent event) throws Exception {
        root = FXMLLoader.load(getClass().getResource("/resources/fxml/Host menu.fxml"));
        scene = new Scene(root);
        
        stage = (Stage)((Node)event.getSource()).getScene().getWindow();
        stage.setScene(scene);
        stage.show();
    }

    @FXML  // "Join a game" button -> "Join menu" scene
    public void joinAGame(ActionEvent event) throws Exception {
        root = FXMLLoader.load(getClass().getResource("/resources/fxml/Join menu.fxml"));
        scene = new Scene(root);
        
        stage = (Stage)((Node)event.getSource()).getScene().getWindow();
        stage.setScene(scene);
        stage.show();
    }

    @FXML  // "Return" button -> "Main menu" scene
    public void returnMainMenu(ActionEvent event) throws Exception {
        root = FXMLLoader.load(getClass().getResource("/resources/fxml/Main menu.fxml"));
        scene = new Scene(root);
        
        stage = (Stage)((Node)event.getSource()).getScene().getWindow();
        stage.setScene(scene);
        stage.show();
    }
}