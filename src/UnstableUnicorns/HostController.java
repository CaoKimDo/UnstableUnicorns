package UnstableUnicorns;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class HostController {
    private Stage stage;
    private Scene scene;
    private Parent root;
    
    @FXML
    private TextField serverNameTextField;

    @FXML
    private TextField serverPortTextField;

    @FXML
    private TextField handLimitTextField;

    @FXML
    private TextField hostPlayerNameTextField;

    @FXML  // "Host a new game" button -> "Waiting" scene
    public void host(ActionEvent event) throws Exception {
        String serverName = serverNameTextField.getText();
        int serverPort = Integer.parseInt(serverPortTextField.getText());
        int handLimit = Integer.parseInt(handLimitTextField.getText());
        String hostPlayerName = hostPlayerNameTextField.getText();

        FXMLLoader loader = new FXMLLoader(getClass().getResource("/resources/fxml/Waiting.fxml"));
        root = loader.load();
        WaitingController waitingController = loader.getController();

        waitingController.initialize(serverName, serverPort, handLimit, hostPlayerName);
        
        scene = new Scene(root);
        
        stage = (Stage)((Node)event.getSource()).getScene().getWindow();
        stage.setScene(scene);
        stage.show();
    }
    
    @FXML  // "Return" button -> "Play menu" scene
    public void returnPlayMenu(ActionEvent event) throws Exception {
        root = FXMLLoader.load(getClass().getResource("/resources/fxml/Play menu.fxml"));
        scene = new Scene(root);
        
        stage = (Stage)((Node)event.getSource()).getScene().getWindow();
        stage.setScene(scene);
        stage.show();
    }
}