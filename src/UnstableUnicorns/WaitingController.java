package UnstableUnicorns;

import java.net.InetAddress;
import java.net.UnknownHostException;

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

public class WaitingController {
    private Stage stage;
    private Scene scene;
    private Parent root;
    
    @FXML
    private ListView<String> serverInfoListView;
    
    @FXML
    private ListView<String> playersListView;
    
    public void initialize(String serverName, int serverPort, int handLimit, String hostPlayerName) throws UnknownHostException {
        UUServer.init(serverName, serverPort, handLimit, hostPlayerName);  // Start a new server
        UUPlayer.init(hostPlayerName, InetAddress.getLocalHost().getHostAddress(), serverPort);  // Create a new UUPlayer obj for the host player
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
    
    @FXML  // "LET'S PLAY!" button -> "Game" scene
    public void letsPlay() {
        if (UUPlayerHandler.playerList.size() == 4) {
            // Broadcast the message "START" -> All players switch to the "Game" scene
            UUPlayerHandler.playerList.get(0).broadcast("START");
            new Thread(() -> GameState.start()).start();  // New thread for the GameState's starts
        } else
            System.out.println("[WaitingController] Not enough players!");  // Debug
    }
    
    @FXML  // "Close this server" button -> "Play menu" scene
    public void returnPlayMenu(ActionEvent event) throws Exception {
        root = FXMLLoader.load(getClass().getResource("/resources/fxml/Play menu.fxml"));
        scene = new Scene(root);
        
        UUServer.uuServer.closeServer();  // Close the server
        
        stage = (Stage)((Node)event.getSource()).getScene().getWindow();
        stage.setScene(scene);
        stage.show();
    }
}