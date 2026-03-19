package UnstableUnicorns;

import javafx.application.Platform;
import javafx.collections.ListChangeListener;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ListView;
import javafx.stage.Stage;

public class PlayerWaitingController {
    private Stage stage;
    private Scene scene;
    private Parent root;
    
    @FXML
    private ListView<String> serverInfoListView;
    
    @FXML
    private ListView<String> playersListView;
    
    public void initialize(String playerName, String ipAddress, int port) {
        UUPlayer.init(playerName, ipAddress, port);  // Create new UUPlayer obj for the player
        setServerInfoListView();  // Set serverInfoListView
        setPlayersListView();  // Set playersListView
    }
    
    public void setServerInfoListView() {
        serverInfoListView.getItems().setAll(UUPlayer.serverInfo);
    }
    
    public void setPlayersListView() {
        playersListView.setItems(UUPlayer.playerNamesList);  // Binding
        
        // Add a listener to observe changes to the playerNamesList
        UUPlayer.playerNamesList.addListener(new ListChangeListener<String>() {
            @Override
            public void onChanged(Change<? extends String> change) {
                Platform.runLater(() -> {
                    playersListView.refresh();
                });
            }
        });
    }
    
    @FXML  // "Leave this server" button -> "Join menu" scene
    public void returnJoinMenu(ActionEvent event) throws Exception {
        root = FXMLLoader.load(getClass().getResource("/resources/fxml/Join menu.fxml"));
        scene = new Scene(root);

        UUPlayer.player.disconnectAndClose();  // Remove the player
        
        stage = (Stage)((Node)event.getSource()).getScene().getWindow();
        stage.setScene(scene);
        stage.show();
    }
}