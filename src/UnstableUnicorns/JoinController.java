package UnstableUnicorns;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class JoinController {
    private Stage stage;
    private Scene scene;
    private Parent root;

    @FXML
    private TextField ipAddressTextField;
    
    @FXML
    private TextField portTextField;

    @FXML
    private TextField playerNameTextField;
    
    @FXML  // "JOIN" button -> "playerWaiting" scene
    public void join(ActionEvent event) throws Exception {
        String ipAddress = ipAddressTextField.getText();
        int port = Integer.parseInt(portTextField.getText());
        String playerName = playerNameTextField.getText();
        
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/resources/fxml/Player Waiting.fxml"));
        root = loader.load();
        PlayerWaitingController playerWaitingController = loader.getController();

        playerWaitingController.initialize(playerName, ipAddress, port);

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