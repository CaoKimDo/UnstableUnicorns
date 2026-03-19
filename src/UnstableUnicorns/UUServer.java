package UnstableUnicorns;

import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Arrays;

public class UUServer {
    public static UUServer uuServer;
    
    public ArrayList<String> serverInfo;
    
    private ServerSocket serverSocket;
    private String serverName, hostPlayerName;
    private int numberOfPlayers, handLimit;

    public UUServer(String serverName, int serverPort, int handLimit, String hostPlayerName) {
        try {
            this.serverSocket = new ServerSocket(serverPort);
            this.serverName = serverName;
            this.numberOfPlayers = 4;
            this.handLimit = handLimit;
            this.hostPlayerName = hostPlayerName;

            // Set the server information
            serverInfo = new ArrayList<String>();
            serverInfo.addAll(Arrays.asList(
                "Server name: " + this.serverName,
                "Server address: " + InetAddress.getLocalHost().getHostAddress(),
                "Server port: " + this.serverSocket.getLocalPort(),
                "The number of players: " + this.numberOfPlayers,
                "Maximum number of cards per hand: " + this.handLimit,
                "Game host: " + this.hostPlayerName));
        } catch (Exception e) {
            System.err.println("Error creating server: " + e.getMessage());
        }
    }

    public void startServer() {
        System.out.println("A new UUServer has been created.");  // Debug
        
        try {
            // Keep the server running until the serverSocket is closed
            while (!serverSocket.isClosed()) {
                Socket playerSocket = serverSocket.accept();  // Blocking method
                System.out.println("A new player has connected.");  // Debug

                UUPlayerHandler playerHandler = new UUPlayerHandler(playerSocket);
                
                Thread playerHandlerThread = new Thread(playerHandler);  // Create a new thread for the new player
                playerHandlerThread.start();  // Start the thread
            }
        } catch (Exception e) {}
    }
    
    public void closeServer() {
        try {
            UUPlayerHandler.playerNamesList.clear();  // First, clear the UUPlayerHandler playerNamesList
            
            while (!UUPlayerHandler.playerList.isEmpty())  // Close all player handlers
                UUPlayerHandler.playerList.get(0).disconnectAndClose();
                
            serverSocket.close();  // Close the server socket
            System.out.println("The server is closed.");  // Debug
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    public static void init(String serverName, int serverPort, int handLimit, String hostPlayerName) {
        uuServer = new UUServer(serverName, serverPort, handLimit, hostPlayerName);  // Initialize a new game server
        
        // The server will run on a new thread in order not to freeze game
        Thread serverThread = new Thread(() -> uuServer.startServer());
        serverThread.start();
    }
}