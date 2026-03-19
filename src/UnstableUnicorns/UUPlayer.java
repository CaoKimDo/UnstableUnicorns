package UnstableUnicorns;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public class UUPlayer {
    public static UUPlayer player;
    public static ArrayList<String> serverInfo;
    public static ObservableList<String> playerNamesList = FXCollections.observableArrayList();

    // Ideal to CardPackage (stable & hand are ConcurrentHashMap, the rest are volatile)
    public volatile String note;
    public volatile ArrayList<Card> discardPile, deck, nursery;
    public ConcurrentHashMap<Integer, ArrayList<Card>> stable = new ConcurrentHashMap<Integer, ArrayList<Card>>();
    public ConcurrentHashMap<Integer, ArrayList<Card>> hand = new ConcurrentHashMap<Integer, ArrayList<Card>>();
    public volatile int basicCanEnterStable = -1;  // Queen Bee Unicorn card's effect
    
    public volatile boolean endTurn = false, mayPlayTwo = false;  // Rhinocorn & Double Dutch cards' BOT effect
    public volatile boolean blackKnightUnicorn = false, cantPlayNeighGinormous = false;  // Black Knight Unicorn & Ginormouse Unicorn cards' effect
    public volatile boolean takeAnotherTurn = false;  // Change of Luck card's effect
    // Downgrade cards' effect
    public volatile boolean barbedWire = false, unicornCardsAreBasic = false, cantPlayUpgrade = false, pandas = false, cantPlayNeighSlowdown = false, tinyStable = false;
    public volatile boolean cantBeNeighd = false;  // "Yay" Upgrade card's effect

    public volatile String receivedMessage;
    
    private String playerName;  // public so the player's GameController can read
    private Socket socket;
    private ObjectInputStream objectInputStream;
    private ObjectOutputStream objectOutputStream;
    private int handLimit;
    
    @SuppressWarnings("unchecked")
    public UUPlayer(String playerName, String address, int port) {
        try {
            this.socket = new Socket(address, port);
            this.playerName = playerName;
            this.objectOutputStream = new ObjectOutputStream(socket.getOutputStream());
            this.objectInputStream = new ObjectInputStream(socket.getInputStream());

            // Notify all players of your connection by sending your name
            objectOutputStream.writeObject(this.playerName);
            // Get the server info sent via UUPlayerHandler when a new player joins
            serverInfo = (ArrayList<String>) objectInputStream.readObject();
            handLimit = Integer.parseInt(serverInfo.get(4).split(": ")[1]);  // Set the handLimit from the received serverInfo
        } catch (UnknownHostException e) {
            System.err.println("Error: The address " + address + " could not be found.");
            disconnectAndClose();
        } catch (IOException e) {
            System.err.println("I/O Error: " + e.getMessage());
            disconnectAndClose();
        } catch (ClassNotFoundException e) {
            System.err.println("Error: Server sent invalid data (Class of a serialized object cannot be found).");
            disconnectAndClose();
        }
        
        for (int i = 0; i < 4; ++i) {
            stable.put(i, new ArrayList<Card>());
            hand.put(i, new ArrayList<Card>());
        }
    }

    public String getName() {
        return playerName;
    }
    
    public int getTotalColors() {
        ArrayList<String> colors = new ArrayList<String>();

        for (Card card : hand.get(GameController.gameController.playerIndex))
            if (!colors.contains(card.getCornerColor()))
                colors.add(card.getCornerColor());

        return colors.size();
    }
    
    @SuppressWarnings("unchecked")
    public void listenForUpdate() {
        while (socket.isConnected()) {
            try {
                Object receivedObj = objectInputStream.readObject();  // Read the received object (Blocking command)
                
                if (receivedObj instanceof ArrayList)  // If the object is a playerNamesList
                    Platform.runLater(() -> {
                        playerNamesList.setAll((ArrayList<String>) receivedObj);
                    });
                else if (receivedObj instanceof Card)
                    Platform.runLater(() -> {
                        GameController.gameController.largeView1((Card) receivedObj);
                    });
                else if (receivedObj instanceof CardPackage) {
                    CardPackage cp = (CardPackage) receivedObj;
                    System.out.println("[UUPlayer] Received CardPackage & load: " + cp);  // Debug

                    unpack(cp);  // Unpack the received CardPackage first
                    
                    Platform.runLater(() -> {
                        GameController.gameController.setThreePiles();
                        GameController.gameController.setStableGridPanes();
                        GameController.gameController.setHandGridPanes();
                    });
                    
                    if (note.equalsIgnoreCase("Get a Baby Unicorn card")) {
                        System.out.println("[UUPlayer] Select a Baby Unicorn card");  // Debug
                        
                        Platform.runLater(() -> {
                            GameController.gameController.getABabyUnicorn();
                        });

                        send(getTotalColors());  // Send getTotalColors value to GameState
                    }
                } else if (receivedObj instanceof String) {
                    String command = (String) receivedObj;
                    
                    if (command.equals("START")) {
                        System.out.println("START!");  // Debug

                        Platform.runLater(() -> {
                            try {
                                GameController.gameController.start();
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                        });
                    } else if (command.equals("BOT_TARGETING")) {
                        System.out.println("--- Beginning of Turn (Targeting) ---");  // Debug

                        new Thread(() -> {
                            BOT.getBeginningCards();
                        }).start();
                    } else if (command.equals("BOT_EXECUTE")) {
                        System.out.println("--- Beginning of Turn (Execute links) ---");  // Debug

                        new Thread(() -> {
                            BOT.execute();
                        }).start();
                    } else if (command.equals("DRAW")) {
                        System.out.println("--- Draw ---");  // Debug

                        hand.get(GameController.gameController.playerIndex).add(deck.remove(0));

                        Platform.runLater(() -> {
                            GameController.gameController.setInfoGroup("Draw phase is completed!");
                        });

                        send(new CardPackage("DRAW_END"));
                    } else if (command.equals("ACTION")) {
                        System.out.println("--- Action ---");  // Debug

                        Platform.runLater(() -> {
                            GameController.gameController.setInfoGroup("Action phase: Play (Yes) or Draw (No)?");
                        });

                        while (GameController.gameController.yesno == null) {}
                        if (GameController.gameController.yesno == true) {
                            Platform.runLater(() -> {
                                GameController.gameController.setInfoGroup("Action phase: Play");
                            });
                            
                            new Thread(() -> {  // New thread for the action PLAY with while loop
                                loop:
                                while (true) {  // To make sure that the selected card can be played (The card's requirement is fulfilled)
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("View the card in your hand that you want to play & click Target");
                                    });

                                    while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                                    Card selectedCard = GameController.gameController.selectedCard;

                                    // First, remove the card from the player's hand
                                    UUPlayer.player.hand.get(GameController.gameController.playerIndex).remove(selectedCard);
                                    send(selectedCard);  // Set all players's largeImageView1 to show the card

                                    receivedMessage = "";
                                    send(new CardPackage("A_CARD_IS_PLAYED"));  // Broadcast update (The card has been removed from a player's hand & play)
                                    while (!receivedMessage.equals("A_CARD_IS_PLAYED")) {}

                                    if (!selectedCard.getType().equals("Magic") && !selectedCard.getType().equals("Instant")) {
                                        // If the played card is an Upgrade card & the player's stable has "Broken Stable" -> That card CANNOT BE PLAYED
                                        if (selectedCard.getType().equals("Upgrade") && cantPlayUpgrade) {
                                            UUPlayer.player.hand.get(GameController.gameController.playerIndex).add(selectedCard);  // Add the card back to the player's hand
                                            
                                            send(new CardPackage("CANT_PLAY_THE_CARD"));  // Broadcast update (The card has been added back to the player's hand)
                                            while (!receivedMessage.equals("CANT_PLAY_THE_CARD")) {}
                                            
                                            Platform.runLater(() -> {
                                                GameController.gameController.setInfoGroup("You cannot play Upgrade cards because \"Broken Stable\" is in your stable.");
                                            });

                                            GameController.gameController.closeInfoGroup();
                                            
                                            continue loop;
                                        }
                                        
                                        Platform.runLater(() -> {
                                            GameController.gameController.setInfoGroup("Which stable do you want to add the card? (Click on the PLAYER'S NAME)");
                                        });
                                
                                        while (GameController.gameController.targetedPlayer == -1) {}  // Waiting for respond
                                        int targetedIndex = GameController.gameController.targetedPlayer;
                                        
                                        send(new Actions(selectedCard, targetedIndex, "isPlayed", 0));
                                    } else  // If the played card is of type Magic or Instant
                                        send(new Actions(selectedCard, GameController.gameController.playerIndex, "isPlayed", 0));
                                        
                                    while (!receivedMessage.equals("PLEASE_PLAY_ANOTHER_CARD") && !receivedMessage.equals(Integer.toString(0))) {}
                                    if (receivedMessage.equals(Integer.toString(0))) {
                                        if (mayPlayTwo) {
                                            GameController.gameController.closeInfoGroup();
                                            Platform.runLater(() -> {
                                                GameController.gameController.setInfoGroup("Do you want to play 1 more card? (Because you had \"Double Dutch\" in your stable at the Beginning of your turn)");
                                            });

                                            while (GameController.gameController.yesno == null) {}
                                            mayPlayTwo = false;  // Reset mayPlayTwo (If "Yes", the while loop will repeat 1 more time)

                                            if (GameController.gameController.yesno == false)  // If "No"
                                                break;  // Break the while loop because the player doesn't want to play 1 more card
                                        } else
                                            break;  // Break the while loop because a valid card was played successfully
                                    } else
                                        UUPlayer.player.hand.get(GameController.gameController.playerIndex).add(selectedCard);  // Add the card back to the player's hand
                                        
                                    GameController.gameController.closeInfoGroup();
                                }

                                Platform.runLater(() -> {
                                    GameController.gameController.setInfoGroup("Action phase is completed!");
                                });
                                
                                GameController.gameController.closeInfoGroup();
                                
                                if (takeAnotherTurn) {
                                    takeAnotherTurn = false;  // Reset the Change of Luck card's effect because the card has already been played
                                    send(new CardPackage("TAKE_ANOTHER_TURN"));
                                } else
                                    send(new CardPackage("ACTION_END"));
                            }).start();
                        } else {
                            Platform.runLater(() -> {
                                GameController.gameController.setInfoGroup("Action phase: Draw");
                                
                            });
                            
                            hand.get(GameController.gameController.playerIndex).add(deck.remove(0));

                            Platform.runLater(() -> {
                                GameController.gameController.setInfoGroup("Action phase is completed!");
                            });

                            GameController.gameController.closeInfoGroup();

                            send(new CardPackage("ACTION_END"));
                        }
                    } else if (command.equals("EOT")) {
                        System.out.println("--- End of Turn ---");  // Debug

                        new Thread(() -> {
                            while (hand.get(GameController.gameController.playerIndex).size() > handLimit) {
                                Platform.runLater(() -> {
                                    GameController.gameController.setInfoGroup("Your hand exceeds the maximum number of cards per hand.");
                                });
                                
                                receivedMessage = "";
                                send(new Actions(null, GameController.gameController.playerIndex, "Discard", 0));
                                while (!receivedMessage.equals(Integer.toString(0))) {}
                            }
    
                            Platform.runLater(() -> {
                                GameController.gameController.setInfoGroup("End of Turn phase is completed!");
                            });
    
                            GameController.gameController.closeInfoGroup();
    
                            send(new CardPackage("EOT_END"));
                        }).start();
                    } else
                        receivedMessage = command;
                } else if (receivedObj instanceof Actions) {
                    Actions action = (Actions) receivedObj;

                    new Thread(() -> {
                        HandleActions actionsHandler = new HandleActions();
                        actionsHandler.handle(action.card, action.index, action.action, action.actionId);
                    }).start();
                } else if (receivedObj instanceof int) {
                    int winningCode = (int) receivedObj;

                    if (winningCode == -2)
                        Platform.runLater(() -> {
                            GameController.gameController.setInfoGroup("EVERYONE LOSES: Two or more players tie for the most Unicorns and the most letters.");
                        });
                    else
                        Platform.runLater(() -> {
                            GameController.gameController.setInfoGroup("Congratulations! \"" + playerNamesList.get(winningCode) + "\" is the winner!");
                        });
                }
            } catch (Exception e) {
                System.err.println("[UUPlayer] listenForUpdate is stopped.");  // Debug
                disconnectAndClose();
                break;
            }
        }
    }

    public synchronized void unpack(CardPackage cp) {
        note = new String(cp.note);
        nursery = new ArrayList<Card>(cp.nursery);
        deck = new ArrayList<Card>(cp.deck);
        discardPile = new ArrayList<Card>(cp.discardPile);
        stable = new ConcurrentHashMap<Integer, ArrayList<Card>>(cp.stable);
        hand = new ConcurrentHashMap<Integer, ArrayList<Card>>(cp.hand);
        basicCanEnterStable = cp.basicCanEnterStable;
        System.out.println("[UUPlayer - Unpack] note / nursery.size(): " + note + " / " + nursery.size());  // Debug
        System.out.println("[UUPlayer - Unpack] stables: " + stable.get(0) + " " + stable.get(1) + " " + stable.get(2) + " " + stable.get(3));  // Debug
        System.out.println("[UUPlayer - Unpack] hands: " + hand.get(0) + " " + hand.get(1) + " " + hand.get(2) + " " + hand.get(3));  // Debug
    }

    public synchronized void send(Object objToBeSent) {
        try {
            System.out.println("[UUPLayer] Obj to be sent: " + objToBeSent);  // Debug
            objectOutputStream.writeObject(objToBeSent);
            objectOutputStream.flush();
        } catch (Exception e) {
            System.err.println("[UUPlayer] Send error");
            disconnectAndClose();
        }
    }

    // Close all of the player's connection & stream to the server 
    public void disconnectAndClose() {
        try {
            // Clear serverInfo & playerNamesList
            serverInfo.clear();
            Platform.runLater(() -> {
                playerNamesList.clear();
            });

            // Close the streams & socket
            objectOutputStream.close();
            objectInputStream.close();
            socket.close();
            System.out.println("[UUPlayer] Player's socket & streams have been closed!");  // Debug
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void init(String playerName, String address, int port) {
        player = new UUPlayer(playerName, address, port);  // Initialize a new player
        
        // The listenForUpdate method will keep running on a new thread
        Thread listenForObjThread = new Thread(() -> player.listenForUpdate());
        listenForObjThread.start();
    }
}