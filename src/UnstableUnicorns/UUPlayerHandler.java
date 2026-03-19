package UnstableUnicorns;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.ArrayList;

public class UUPlayerHandler implements Runnable {
    public static ArrayList<UUPlayerHandler> playerList = new ArrayList<UUPlayerHandler>();
    public static ArrayList<String> playerNamesList = new ArrayList<String>();

    public volatile Object receivedObj;
    public volatile String getNote = "";

    private Socket socket;
    private ObjectInputStream objectInputStream;
    private ObjectOutputStream objectOutputStream;
    private String playerName;

    public UUPlayerHandler(Socket socket) {
        try {
            this.socket = socket;
            this.objectOutputStream = new ObjectOutputStream(socket.getOutputStream());
            this.objectInputStream = new ObjectInputStream(socket.getInputStream());
            this.playerName = (String) objectInputStream.readObject();  // Read the player's name from the OIS

            playerNamesList.add(playerName);  // Add the player's name to the list of player's names
            playerList.add(this);  // Add this newly created player to the list of players

            objectOutputStream.writeObject(UUServer.uuServer.serverInfo);  // Send the server info to the new player
            broadcast(new ArrayList<String>(playerNamesList));  // Broadcast the updated playerNamesList
        } catch (Exception e) {
            System.err.println("Error with UUPlayerHandler: " + e.getMessage());
            disconnectAndClose();
        }
    }

    @Override
    public void run() {
        while (socket.isConnected()) {
            try {
                receivedObj = objectInputStream.readObject();
                System.out.println("[Handler] OIS receives: " + receivedObj);  // Debug

                if (receivedObj instanceof CardPackage || receivedObj instanceof Card)
                    broadcast(receivedObj);
                else if (receivedObj instanceof String) {
                    getNote = (String) receivedObj;
                    send(receivedObj);
                } else if (receivedObj instanceof Actions) {
                    int index = ((Actions) receivedObj).index;
                    playerList.get(index).send(receivedObj);
                }
            } catch (Exception e) {
                System.err.println("[Handler] " + playerName + "'s \"run\" has been stopped.");
                disconnectAndClose();
                break;
            }
        }
    }

    // Send an object to all players
    public synchronized void broadcast(Object objToBeSent) {
        for (UUPlayerHandler player : playerList) {
            System.out.print("[Handler - broadcast] - ");  // Debug
            player.send(objToBeSent);
        }
    }
    
    // Send an object to ONLY THIS player
    public synchronized void send(Object objToBeSent) {
        try {
            System.out.println("[Handler - send] Obj to be sent: " + objToBeSent);  // Debug
            objectOutputStream.writeObject(objToBeSent);
            objectOutputStream.flush();
        } catch (Exception e) {
            disconnectAndClose();
        }
    }
    
    // Terminate all of the player's connection to the server 
    public void disconnectAndClose() {
        playerNamesList.remove(playerName);  // First, remove the player's name from the playerNamesList
        playerList.remove(this);  // Then, remove this player
        // Broadcast the updated playerNameList to all players beforce closing the streams & socket
        broadcast(new ArrayList<String>(playerNamesList));
        
        // Close the streams & socket
        try {
            objectOutputStream.close();
            objectInputStream.close();
            socket.close();
            System.out.println("The handler's streams & socket are closed.");  // Debug
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}