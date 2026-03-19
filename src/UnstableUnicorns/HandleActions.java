package UnstableUnicorns;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Set;

import javafx.application.Platform;

/* CHECK Kittencorn cards' effect (NOT IMPLEMENTED YET)
There is a better way to avoid "ConcurrentModificationException" when using for loop to iterate through cards, that is to use Iterator. */
public class HandleActions {
    // For Magical Unicorn card actions
    private static final Set<Integer> ableToDesOrSac = Set.of(301, 302, 304, 305, 306, 307, 308, 309, 311, 313, 315, 316, 317, 318, 319, 320, 321, 322, 323, 324, 325, 327, 328, 329);
    private static final Set<Integer> Flyers = Set.of(303, 310, 312, 314, 326);  // These 5 cards are defined as "Flyers"
    //private static final Set<Integer> onlyAffectCurrentPlayer = Set.of(304, 306, 307, 309, 310, 312, 313, 314, 315, 317, 318, 320, 321, 323, 325, 326, 327, 328, 329, 330);
    
    private void removeFromStable(int index, Card card) {
        // Doing like this to avoid concurrence
        Card removedCard = card;

        for (Card stableCard : UUPlayer.player.stable.get(index))
            if (stableCard.getId() == card.getId()) {
                removedCard = stableCard;
                break;
            }
            
        UUPlayer.player.stable.get(index).remove(removedCard);  // Remove the card from the player's stable

        // Boardcast the update
        UUPlayer.player.send(new CardPackage("CARD_REMOVED_FROM_STABLE"));
        while (!UUPlayer.player.receivedMessage.equals("CARD_REMOVED_FROM_STABLE")) {}

        // Barbed Wire Downgrade card's effect
        if (removedCard.getType().contains("Unicorn") && UUPlayer.player.barbedWire) {
            UUPlayer.player.send(new Actions(null, index, "Discard", 100));
            while (!UUPlayer.player.receivedMessage.equals(Integer.toString(100))) {}
        }
    }
    
    private void addToStable(int index, Card card) {
        UUPlayer.player.stable.get(index).add(card);  // Add the card to the player's stable

        // Broadcast the update
        UUPlayer.player.send(new CardPackage("CARD_ADDED_TO_STABLE"));
        while (!UUPlayer.player.receivedMessage.equals("CARD_ADDED_TO_STABLE")) {}

        // Barbed Wire Downgrade card's effect
        if (card.getType().contains("Unicorn") && UUPlayer.player.barbedWire) {
            UUPlayer.player.send(new Actions(null, index, "Discard", 101));
            while (!UUPlayer.player.receivedMessage.equals(Integer.toString(101))) {}
        }

        // Tiny Stable Downgrade card's effect (From here down)
        if (!UUPlayer.player.tinyStable || UUPlayer.player.pandas)
            return;
            
        int unicorns = 0;

        for (Card stableCard : UUPlayer.player.stable.get(GameController.gameController.playerIndex))
            if (stableCard.getType().contains("Unicorn")) {
                ++unicorns;

                if (stableCard.getId() == 309)
                    ++unicorns;
            }

        while (unicorns > 5) {
            UUPlayer.player.receivedMessage = "";
            UUPlayer.player.send(new Actions(null, GameController.gameController.playerIndex, "Sacrifice", 102));
            while (!UUPlayer.player.receivedMessage.equals(Integer.toString(102))) {}
            --unicorns;
        }
    }

    private boolean blackKnightUnicornEffect(int index, Card card) {
        Platform.runLater(() -> {
            GameController.gameController.setInfoGroup("A Unicorn card in your Stable would be destroyed, do you want to SACRIFICE this card instead?");
        });

        while (GameController.gameController.yesno == null) {}
        if (GameController.gameController.yesno == true) {  // If the player decides to sacrificed this card instead
            UUPlayer.player.send(new Actions(card, index, "isSacrificed", 103));
            while (!UUPlayer.player.receivedMessage.equals(Integer.toString(103))) {}

            GameController.gameController.closeInfoGroup();
            return true;
        } else {  // If not
            GameController.gameController.closeInfoGroup();
            return false;
        }
    }

    public void handle(Card card, int index, String action, int actionId) {
        /* Different effect links have different actionIds. First increase the received actionId by 1 for the new effect link that will be added if has.
        Doing like this will avoid concurrence & manage effect links better. */
        ++actionId;

        switch (action) {
            case "isSacrificed":  // Fall through
            case "isDestroyed":
                // Black Knight Unicorn card's effect
                if (card.getType().contains("Unicorn") && action.equals("isDestroyed")) {
                    // First, check if the player's stable has the Black Knight Unicorn card
                    boolean hasBlackKnight = false;

                    for (Card stableCard : UUPlayer.player.stable.get(index))
                        if (stableCard.getId() == 304) {
                            hasBlackKnight = true;
                            break;
                        }

                    if (hasBlackKnight && !UUPlayer.player.unicornCardsAreBasic) {  // If yes & NO BLINDING LIGHT DOWNGRADE CARD in the player's stable
                        boolean blackKnightUsage = blackKnightUnicornEffect(index, card);

                        if (blackKnightUsage)
                            break;  // The player decided to sacrifice the Black Knight Unicorn card instead of letting the Unicorn card being destroyed
                    }
                }
                
                switch (card.getType()) {
                    case "Baby Unicorn":  // Remove the card from the player's stable & add it to the NURSERY
                        UUPlayer.player.send(new Actions(card, index, "leave", actionId));
                        while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}

                        UUPlayer.player.nursery.add(card);

                        break;
                    case "Basic Unicorn":  // Fall through
                    case "Downgrade":  // Fall through
                    case "Upgrade":  // Remove the card from the player's stable & add it to the discard pile
                        UUPlayer.player.send(new Actions(card, index, "leave", actionId));
                        while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}

                        UUPlayer.player.discardPile.add(card);

                        break;
                    case "Magical Unicorn":
                        // Remove the card from the player's stable & add it to the discard pile (If there is Blinding Light Downgrade card, all effects are disregarded)
                        if (ableToDesOrSac.contains(card.getId()) || UUPlayer.player.unicornCardsAreBasic) {
                            UUPlayer.player.send(new Actions(card, index, "leave", actionId));
                            while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}

                            UUPlayer.player.discardPile.add(card);

                            break;
                        }

                        // Remove the card from the player's stable & add it to the the player's hand (If NO BLINDING LIGHT)
                        if (Flyers.contains(card.getId()) && !UUPlayer.player.unicornCardsAreBasic) {
                            UUPlayer.player.send(new Actions(card, index, "leave", actionId));
                            while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}

                            UUPlayer.player.hand.get(index).add(card);
                            
                            break;
                        }

                        switch (card.getId()) {
                            case 325:  // "Stabby the Unicorn"
                                // First, check if other players' stable contains a DESTROYABLE Unicorn card
                                ArrayList<Integer> destroyablePlayers = new ArrayList<Integer>();

                                for (int i = 0; i < 4; ++i) {
                                    ArrayList<Card> destroyableUnicornCards = new ArrayList<Card>();

                                    if (i != index) {
                                        for (Card stableCard : UUPlayer.player.stable.get(i)) {
                                            // If in the stable contains either "Pandanomium" or "Rainbow Aura" -> NOT Destroyable
                                            if (stableCard.getId() == 505 || stableCard.getId() == 605) {
                                                destroyableUnicornCards.clear();
                                                break;
                                            } else if (stableCard.getType().contains("Unicorn") && !stableCard.isLocked())
                                                destroyableUnicornCards.add(card);
                                        }

                                        if (!destroyableUnicornCards.isEmpty())
                                            destroyablePlayers.add(i);
                                    }
                                }
                                
                                // Then to the optional effect (... you may DESTROY a Unicorn card.)
                                GameController.gameController.closeInfoGroup();
                                if (!destroyablePlayers.isEmpty()) {  // If the destroyablePlayers list ISN'T EMPTY
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Do you want to DESTROY a Unicorn card?");
                                    });
                                        
                                    while (GameController.gameController.yesno == null) {}  // Waiting for respond
                                    if (GameController.gameController.yesno == true)  // If "Yes"
                                        loop:
                                        while (true) {  // Loop until a valid player & card has been selected
                                            // Announce
                                            Platform.runLater(() -> {
                                                GameController.gameController.setInfoGroup("Which player? (Click on their name)");
                                            });
                                            
                                            while (GameController.gameController.targetedPlayer == -1) {}  // Waiting for respond
                                            int destroyedIndex = GameController.gameController.targetedPlayer;

                                            if (destroyablePlayers.contains(destroyedIndex))  // If the player is in the list
                                                while (true) {
                                                    // Announce
                                                    Platform.runLater(() -> {
                                                        GameController.gameController.setInfoGroup("View the Unicorn card in the selected player's stable that you want to destroy & click Target");
                                                    });

                                                    while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                                                    Card destroyedCard = GameController.gameController.selectedCard;

                                                    if (destroyedCard.getType().contains("Unicorn") && !destroyedCard.isLocked()) {  // If the chosen card is VALID
                                                        UUPlayer.player.receivedMessage = "";
                                                        UUPlayer.player.send(new Actions(destroyedCard, destroyedIndex, "isDestroyed", actionId));
                                                        while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}

                                                        break loop;  // Break the labeled while loop
                                                    } else {  // If the chosen card is INVALID, repeat from destroyed player selection
                                                        // Announce
                                                        Platform.runLater(() -> {
                                                            GameController.gameController.setInfoGroup("Cannot DESTROY this Unicorn card!");
                                                        });

                                                        break;
                                                    }
                                                }
                                            else  // If not, again
                                                // Announce
                                                Platform.runLater(() -> {
                                                    GameController.gameController.setInfoGroup("Please select another player!");
                                                });

                                            GameController.gameController.closeInfoGroup();
                                        }
                                } else  // If the list is empty
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Impossible action. The optional effect is DISREGARDED.");
                                    });

                                GameController.gameController.closeInfoGroup();
                                break;  // Exit the switch case
                            case 330:  // "Unicorn Phoenix"
                                Boolean check = null;
                                GameController.gameController.closeInfoGroup();
                                if (UUPlayer.player.hand.get(index).size() > 0) {
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Do you want to DISCARD a card INSTEAD of SACRIFICE/DESTROY this card?");
                                    });
                                    
                                    while (GameController.gameController.yesno == null) {}  // Waiting for respond
                                    if (GameController.gameController.yesno == true) {  // If "Yes"
                                        // Effects
                                        UUPlayer.player.send(new Actions(null, index, "Discard", actionId));
                                        while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}

                                        check = true;
                                    } else
                                        check = false;
                                }

                                if (check != true) {
                                    if (check == null)
                                        Platform.runLater(() -> {
                                            GameController.gameController.setInfoGroup("Impossible action. Unicorn Phoenix is SACRIFICED/DESTROYED.");
                                        });
                                        
                                    // Remove the card from the player's stable & add it to the discard pile
                                    UUPlayer.player.send(new Actions(card, index, "leave", actionId));
                                    while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}
                                    
                                    UUPlayer.player.discardPile.add(card);
                                }
                                
                                break;
                            default:
                                break;
                        }

                        break;
                    default:
                        break;
                }

                break;  // The action has been completed, break
            case "isDiscarded":
                // Doing like this to avoid concurrence
                Card discardedCard = card;
                
                for (Card handCard : UUPlayer.player.hand.get(index))
                    if (handCard.getId() == card.getId()) {
                        discardedCard = handCard;
                        break;
                    }

                UUPlayer.player.hand.get(index).remove(discardedCard);  // Remove the card from the player's hand
                UUPlayer.player.discardPile.add(card);  // Add the card to the discard pile
                
                break;  // The action has been completed, break
            case "isPlayed":
                switch (card.getType()) {
                    case "Basic Unicorn":  // Fall through
                    case "Magical Unicorn":  // Fall through
                    case "Downgrade":  // Fall through
                    case "Upgrade":
                        UUPlayer.player.send(new Actions(card, index, "enter", actionId));
                        while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}

                        break;
                    case "Magic":
                        switch (card.getId()) {
                            case 401:  // "Back Kick"
                                ArrayList<Integer> returnablePlayers = new ArrayList<Integer>();
                                
                                for (int i = 0; i < 4; ++i)
                                    if (i != index && UUPlayer.player.stable.get(i).size() > 0)
                                        returnablePlayers.add(i);
                                
                                GameController.gameController.closeInfoGroup();
                                if (!returnablePlayers.isEmpty()) {
                                    while (true) {  // Loop until a valid player & card has been selected
                                        // Announce
                                        Platform.runLater(() -> {
                                            GameController.gameController.setInfoGroup("Select a player to return a card to their hand. (Click on their name)");
                                        });

                                        while (GameController.gameController.targetedPlayer == - 1) {}
                                        int returnedIndex = GameController.gameController.targetedPlayer;

                                        if (returnablePlayers.contains(returnedIndex)) {
                                            // Announcement
                                            Platform.runLater(() -> {
                                                GameController.gameController.setInfoGroup("View the card in the selected player's stable that you want to return to their hand & click Target");
                                            });
                
                                            while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                                            Card returnedCard = GameController.gameController.selectedCard;
            
                                            // Effects
                                            UUPlayer.player.send(new Actions(returnedCard, returnedIndex, "leave", actionId));
                                            while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}
                                            if (returnedCard.getType().equals("Baby Unicorn"))
                                                UUPlayer.player.nursery.add(returnedCard);
                                            else
                                                UUPlayer.player.hand.get(returnedIndex).add(returnedCard);

                                            UUPlayer.player.send(new CardPackage("HAND_UPDATE"));  // Broadcast the updated hand
                                            while (!UUPlayer.player.receivedMessage.equals("HAND_UPDATE")) {}

                                            UUPlayer.player.send(new Actions(null, returnedIndex, "Discard", actionId + 1));
                                            while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId + 1))) {}

                                            break;  // Break the while loop
                                        } else
                                            // Announcement
                                            Platform.runLater(() -> {
                                                GameController.gameController.setInfoGroup("Please select another player");
                                            });

                                        GameController.gameController.closeInfoGroup();
                                    }

                                    GameController.gameController.closeInfoGroup();

                                    UUPlayer.player.discardPile.add(card);  // Move the card to the discard pile
                                    break;
                                } else {  // If no valid targets available, the player will have to play another card
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Back Kick cannot be played: No valid targets available.");
                                    });
                                    GameController.gameController.closeInfoGroup();

                                    UUPlayer.player.send(new CardPackage("PLEASE_PLAY_ANOTHER_CARD"));
                                    return;
                                }
                            case 402:  // "Blatant Thievery"
                                GameController.gameController.closeInfoGroup();
                                // Announce
                                Platform.runLater(() -> {
                                    GameController.gameController.setInfoGroup("Choose a player to look at their hand (click on their name), choose the card that you want & click Target");
                                });
                                
                                while (GameController.gameController.targetedPlayer == -1) {}  // Waiting for respond
                                int pulledIndex = GameController.gameController.targetedPlayer;

                                if (!UUPlayer.player.hand.get(pulledIndex).isEmpty())  // If the selected player's hand ISN'T EMPTY
                                    while (true) {
                                        // Open the cardsGridPane
                                        Platform.runLater(() -> {
                                            GameController.gameController.setCardsGridPane(UUPlayer.player.hand.get(pulledIndex));
                                            GameController.gameController.toggleCardsGridPane();
                                        });
                                        
                                        while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                                        Card pulledCard = GameController.gameController.selectedCard;
                                        
                                        if (!pulledCard.isLocked()) {  // If the chosen card is VALID
                                            // Close the cardsGridPane
                                            Platform.runLater(() -> {
                                                GameController.gameController.toggleCardsGridPane();
                                            });

                                            // Effects
                                            UUPlayer.player.hand.get(pulledIndex).remove(pulledCard);
                                            UUPlayer.player.hand.get(index).add(pulledCard);
                                            
                                            break;  // Break the while loop
                                        } else // If the chosen card is INVALID, repeat
                                            // Close the cardsGridPane
                                            Platform.runLater(() -> {
                                                GameController.gameController.toggleCardsGridPane();
                                            });
                                        
                                        GameController.gameController.closeInfoGroup();
                                    }
                                else // If not
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("The selected player's hand is empty.");
                                    });
                                    
                                GameController.gameController.closeInfoGroup();

                                UUPlayer.player.discardPile.add(card);  // Move the card to the discard pile
                                break;
                            case 403:  // "Change of Luck"
                                // DRAW 2 cards (DRAW as much as possible)
                                for (int i = 1; i <= 2; ++i)
                                    if (!UUPlayer.player.deck.isEmpty())
                                        UUPlayer.player.hand.get(index).add(UUPlayer.player.deck.remove(0));

                                UUPlayer.player.send(new CardPackage("HAND_UPDATE"));  // Broadcast the updated hand
                                while (!UUPlayer.player.receivedMessage.equals("HAND_UPDATE")) {}
                                
                                // DISCARD 3 card (DISCARD as much as possible)
                                for (int i = 1; i <= 3; ++i)
                                    if (!UUPlayer.player.hand.get(index).isEmpty()) {
                                        UUPlayer.player.receivedMessage = "";
                                        UUPlayer.player.send(new Actions(null, index, "Discard", actionId));
                                        while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}
                                    }

                                UUPlayer.player.takeAnotherTurn = true;  // This allows the player to take another new turn

                                UUPlayer.player.discardPile.add(card);  // Move the card to the discard pile
                                break;
                            case 404:  // "Glitter Tornado"
                                if (!UUPlayer.player.stable.get(index).isEmpty()) {
                                    for (int i = 0; i < 4; ++i)
                                        if (!UUPlayer.player.stable.get(index).isEmpty()) {
                                            int sacrificedIndex = (GameController.gameController.playerIndex + i) % 4;
                                            
                                            // Announcement
                                            Platform.runLater(() -> {
                                                GameController.gameController.setInfoGroup("Choose the card in " + UUPlayer.playerNamesList.get(sacrificedIndex) + "'s stable that you want to return to their hand & click Target");
                                            });
                
                                            while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                                            Card returnedCard = GameController.gameController.selectedCard;
            
                                            // Effects
                                            UUPlayer.player.receivedMessage = "";
                                            UUPlayer.player.send(new Actions(returnedCard, sacrificedIndex, "leave", actionId));
                                            while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}
                                            if (returnedCard.getType().equals("Baby Unicorn"))
                                                UUPlayer.player.nursery.add(returnedCard);
                                            else
                                                UUPlayer.player.hand.get(sacrificedIndex).add(returnedCard);

                                            GameController.gameController.closeInfoGroup();
                                        }
                                        
                                    UUPlayer.player.discardPile.add(card);  // Move the card to the discard pile
                                    break;
                                } else {
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Glitter Tornado cannot be played: No legimate target in your stable.");
                                    });
                                    GameController.gameController.closeInfoGroup();

                                    UUPlayer.player.send(new CardPackage("PLEASE_PLAY_ANOTHER_CARD"));
                                    return;
                                }
                            case 405:  // "Good Deal"
                                // DRAW 3 cards (DRAW as much as possible)
                                for (int i = 1; i <= 3; ++i)
                                    if (!UUPlayer.player.deck.isEmpty())
                                        UUPlayer.player.hand.get(index).add(UUPlayer.player.deck.remove(0));

                                UUPlayer.player.send(new CardPackage("HAND_UPDATE"));  // Broadcast the updated hand
                                while (!UUPlayer.player.receivedMessage.equals("HAND_UPDATE")) {}
                                
                                // DISCARD a card (DISCARD as much as possible)
                                UUPlayer.player.send(new Actions(null, index, "Discard", actionId));
                                while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}

                                UUPlayer.player.discardPile.add(card);  // Move the card to the discard pile
                                break;
                            case 406:  // "Kiss of Life"
                                int totalUnicornCards = 0, basicUnicornCards = 0;
                                boolean isValid = false;

                                // Count Unicorn cards in the discardPile
                                if (!UUPlayer.player.discardPile.isEmpty())
                                    for (Card discardPileCard : UUPlayer.player.discardPile)
                                        if (discardPileCard.getType().contains("Unicorn")) {
                                            ++totalUnicornCards;

                                            if (discardPileCard.getType().equals("Basic Unicorn"))
                                                ++basicUnicornCards;
                                        }
                                        
                                // If the available Unicorn cards are all Basic Unicorn cards, but they cannot enter your stable
                                if (totalUnicornCards == basicUnicornCards && UUPlayer.player.basicCanEnterStable != -1 && UUPlayer.player.basicCanEnterStable != index)
                                    isValid = false;
                                else if (totalUnicornCards > 0)
                                    isValid = true;
                                    
                                if (isValid) {
                                    Platform.runLater(() -> {
                                        GameController.gameController.setCardsGridPane(UUPlayer.player.discardPile);
                                    });
                                    
                                    while (true) {
                                        // Open the cardsGridPane
                                        Platform.runLater(() -> {
                                            GameController.gameController.toggleCardsGridPane();
                                        });
                                        
                                        while (GameController.gameController.targetClick == null) {}
                                        Card broughtCard = GameController.gameController.selectedCard;
                                        
                                        if (broughtCard.getType().contains("Unicorn")) {
                                            // Close the cardsGridPane
                                            Platform.runLater(() -> {
                                                GameController.gameController.toggleCardsGridPane();
                                            });

                                            // Effects
                                            UUPlayer.player.deck.remove(broughtCard);  // Remove the selected card from the discard pile
                                            UUPlayer.player.send(new CardPackage("DISCARD_PILE_CARD_REMOVED"));
                                            while (!UUPlayer.player.receivedMessage.equals("DISCARD_PILE_CARD_REMOVED")) {}
                                            
                                            UUPlayer.player.send(new Actions(broughtCard, index, "enter", actionId));  // Add it to the player's stable
                                            while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}
                                            
                                            break;  // Break the while loop
                                        } else
                                            // Close the cardsGridPane
                                            Platform.runLater(() -> {
                                                GameController.gameController.toggleCardsGridPane();
                                            });
                                            
                                        GameController.gameController.closeInfoGroup();
                                    }
                                } else {  // If it there is no Unicorn card in the discard pile or can enter the player's stable
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Kiss of Life cannot be played: No Unicorn card in the discard pile or can enter your stable.");
                                    });
                                    GameController.gameController.closeInfoGroup();

                                    UUPlayer.player.send(new CardPackage("PLEASE_PLAY_ANOTHER_CARD"));
                                    return;
                                }

                                UUPlayer.player.discardPile.add(card);  // Move the card to the discard pile
                                break;
                            case 407:  // "Mystical Vortex"
                                for (int i = 0; i < 4; ++i) {
                                    int trueIndex = (GameController.gameController.playerIndex + i) % 4;
                                    UUPlayer.player.receivedMessage = "";
                                    UUPlayer.player.send(new Actions(null, trueIndex, "Discard", actionId));
                                    while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}
                                }
                                
                                UUPlayer.player.discardPile.add(card);  // Move the card to the discard pile
                                UUPlayer.player.deck.addAll(UUPlayer.player.discardPile);  // Move all cards from discardPile to deck
                                UUPlayer.player.discardPile.clear();  // Clear the discard pile after moving cards
                                
                                Collections.shuffle(UUPlayer.player.deck);  // Shuffle the deck

                                GameController.gameController.closeInfoGroup();
                                break;
                            case 408:  // "Re-Target"
                                ArrayList<Integer> movablePlayers = new ArrayList<Integer>();

                                for (int i = 0; i < 4; ++i)
                                    for (Card stableCard : UUPlayer.player.stable.get(i))
                                        if (stableCard.getType().equals("Upgrade") || stableCard.getType().equals("Downgrade"))
                                            movablePlayers.add(i);
                                
                                if (!movablePlayers.isEmpty()) {
                                    GameController.gameController.closeInfoGroup();

                                    loop:
                                    while (true) {
                                        // Announce
                                        Platform.runLater(() -> {
                                            GameController.gameController.setInfoGroup("Select the player whose Stable contains the Upgrade or Downgrade card you want to move. (Click on their name)");
                                        });

                                        while (GameController.gameController.targetedPlayer == -1) {}
                                        int movedIndex = GameController.gameController.targetedPlayer;
                                        
                                        if (movablePlayers.contains(movedIndex))  // If the selected player is in the list
                                            while (true) {
                                                // Announce
                                                Platform.runLater(() -> {
                                                    GameController.gameController.setInfoGroup("View the Upgrade or Downgrade card in the selected player's stable that you want to move & click Target");
                                                });

                                                while (GameController.gameController.targetClick == null) {}
                                                Card movedCard = GameController.gameController.selectedCard;

                                                // If the chosen card is VALID
                                                if ((movedCard.getType().equals("Upgrade") || movedCard.getType().equals("Downgrade")) && !movedCard.isLocked()) {
                                                    UUPlayer.player.send(new Actions(movedCard, movedIndex, "leave", actionId));  // Remove the card from the selected player's stable
                                                    while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}

                                                    GameController.gameController.closeInfoGroup();
                                                    // Announce
                                                    Platform.runLater(() -> {
                                                        GameController.gameController.setInfoGroup("Choose ANOTHER player (It means NOT INCLUDING YOU & the previously selected player) to move the card to. (Click on their name)");
                                                    });
                                                    
                                                    while (GameController.gameController.targetedPlayer == -1) {}
                                                    int movedToIndex = GameController.gameController.targetedPlayer;

                                                    if (movedToIndex != index && movedToIndex != movedIndex) {
                                                        // Effect
                                                        UUPlayer.player.send(new Actions(movedCard, movedToIndex, "enter", actionId + 1));  // Add the card to the selected player's stable
                                                        while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId + 1))) {}
                                                        
                                                        break loop;  // Break the outer labeled while loop
                                                    }
                                                } else  // If the chosen card is INVALID, repeat
                                                    // Announce
                                                    Platform.runLater(() -> {
                                                        GameController.gameController.setInfoGroup("Please choose another card!");
                                                    });
                                                
                                                GameController.gameController.closeInfoGroup();
                                            }
                                        else  // If the selected player IS NOT in the list
                                            // Announce
                                            Platform.runLater(() -> {
                                                GameController.gameController.setInfoGroup("Please select another player.");
                                            });

                                        GameController.gameController.closeInfoGroup();
                                    }

                                    GameController.gameController.closeInfoGroup();

                                    UUPlayer.player.discardPile.add(card);  // Move the card to the discard pile
                                    break;
                                } else {
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Re-Target cannot be played: No valid Upgrade or Downgrade card in any Stable to target.");
                                    });
                                    GameController.gameController.closeInfoGroup();

                                    UUPlayer.player.send(new CardPackage("PLEASE_PLAY_ANOTHER_CARD"));
                                    return;
                                }
                            case 409:  // "Reset Button"
                                ArrayList<Integer> sacrificablePlayers = new ArrayList<Integer>();

                                for (int i = 0; i < 4; ++i)
                                    for (Card stableCard : UUPlayer.player.stable.get((GameController.gameController.playerIndex + i) % 4))
                                        if (stableCard.getType().equals("Upgrade") || stableCard.getType().equals("Downgrade")) {
                                            sacrificablePlayers.add((GameController.gameController.playerIndex + i) % 4);
                                            break;
                                        }

                                if (sacrificablePlayers.contains(index)) {
                                    for (int playerIndex : sacrificablePlayers) {
                                        // Doing like this to avoid concurrence
                                        ArrayList<Card> upgradeDowngradeCards = new ArrayList<Card>();

                                        for (Card stableCard : UUPlayer.player.stable.get(playerIndex))
                                            if (stableCard.getType().equals("Upgrade") || stableCard.getType().equals("Downgrade"))
                                                upgradeDowngradeCards.add(stableCard);
                                                
                                        for (Card udCard : upgradeDowngradeCards) {
                                            // Effect
                                            UUPlayer.player.receivedMessage = "";
                                            UUPlayer.player.send(new Actions(udCard, playerIndex, "isSacrificed", actionId));  // Add the card to the selected player's stable
                                            while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}
                                        }
                                    }

                                    UUPlayer.player.discardPile.add(card);  // Move the card to the discard pile
                                    UUPlayer.player.deck.addAll(UUPlayer.player.discardPile);  // Move all cards from discardPile to deck
                                    UUPlayer.player.discardPile.clear();  // Clear the discard pile after moving cards
                                    
                                    Collections.shuffle(UUPlayer.player.deck);  // Shuffle the deck
                                    
                                    break;
                                } else {
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Reset Button cannot be played: No valid Upgrade or Downgrade card in your Stable to target.");
                                    });
                                    GameController.gameController.closeInfoGroup();

                                    UUPlayer.player.send(new CardPackage("PLEASE_PLAY_ANOTHER_CARD"));
                                    return;
                                }
                            case 410:  // "Shake Up"
                                // Add the card, the player's hand, and the discard pile to the deck
                                UUPlayer.player.deck.add(card);  // Add Shake Up card itself to the deck
                                UUPlayer.player.deck.addAll(UUPlayer.player.hand.get(index));  // Add the player's hand to the deck
                                UUPlayer.player.hand.get(index).clear();
                                UUPlayer.player.deck.addAll(UUPlayer.player.discardPile);  // Add the discard pile to the deck
                                UUPlayer.player.discardPile.clear();
                                
                                Collections.shuffle(UUPlayer.player.deck);  // Shuffle the deck

                                // Draw 5 cards from the shuffled deck
                                for (int i = 1; i <= 5; ++i)
                                    if (!UUPlayer.player.deck.isEmpty())
                                        UUPlayer.player.hand.get(index).add(UUPlayer.player.deck.remove(0));

                                break;
                            case 411:  // "Targeted Destruction"
                                // First, check if other players' stable contains a DESTROYABLE Upgrade card & the player's stable contains a SACRIFICABLE Downgrade card
                                ArrayList<Integer> destroyablePlayers = new ArrayList<Integer>();
                                ArrayList<Card> sacrificableDowngradeCards = new ArrayList<Card>();

                                for (int i = 0; i < 4; ++i) {
                                    ArrayList<Card> destroyableUpgradeCards = new ArrayList<Card>();

                                    if (i != index) {
                                        for (Card stableCard : UUPlayer.player.stable.get(i))
                                            if (stableCard.getType().equals("Upgrade") && !stableCard.isLocked())
                                                destroyableUpgradeCards.add(stableCard);

                                        if (!destroyableUpgradeCards.isEmpty())
                                            destroyablePlayers.add(i);
                                    }
                                }
                                
                                for (Card stableCard : UUPlayer.player.stable.get(index))
                                    if (stableCard.getType().equals("Downgrade") && !stableCard.isLocked())
                                        sacrificableDowngradeCards.add(stableCard);

                                boolean firstAction = false;
                                GameController.gameController.closeInfoGroup();
                                if (!destroyablePlayers.isEmpty()) {
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Do you want to DESTROY an Upgrade card?");
                                    });
                                    
                                    while (GameController.gameController.yesno == null) {}  // Waiting for respond
                                    if (GameController.gameController.yesno == true)  // If "Yes"
                                        loop:
                                        while (true) {  // Loop until a valid player & card has been selected
                                            // Announce
                                            Platform.runLater(() -> {
                                                GameController.gameController.setInfoGroup("DESTROY an Upgrade card from which player? (Click on their name)");
                                            });
                                            
                                            while (GameController.gameController.targetedPlayer == -1) {}  // Waiting for respond
                                            int destroyedIndex = GameController.gameController.targetedPlayer;

                                            if (destroyablePlayers.contains(destroyedIndex))  // If the player is in the list
                                                while (true) {
                                                    // Announce
                                                    Platform.runLater(() -> {
                                                        GameController.gameController.setInfoGroup("View the Upgrade card in the selected player's stable that you want to destroy & click Target");
                                                    });
                        
                                                    while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                                                    Card destroyedCard = GameController.gameController.selectedCard;

                                                    if (destroyedCard.getType().equals("Upgrade") && !destroyedCard.isLocked()) {  // If the chosen card is VALID
                                                        // Effects
                                                        UUPlayer.player.send(new Actions(destroyedCard, destroyedIndex, "isDestroyed", actionId));
                                                        while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}

                                                        firstAction = true;
                                                        break loop;
                                                    } else {  // If the chosen card is INVALID, repeat from destroyed player selection
                                                        // Announce
                                                        Platform.runLater(() -> {
                                                            GameController.gameController.setInfoGroup("Cannot DESTROY this card!");
                                                        });
                
                                                        break;
                                                    }
                                                }
                                            else  // If not, again
                                                // Announce
                                                Platform.runLater(() -> {
                                                    GameController.gameController.setInfoGroup("Please select another player!");
                                                });
                
                                            GameController.gameController.closeInfoGroup();
                                        }
                                }
                                // --------------------------- This is for the second Action ---------------------------
                                GameController.gameController.closeInfoGroup();
                                if (!firstAction && !sacrificableDowngradeCards.isEmpty()) {
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Do you want to SACRIFICE a Downgrade card?");
                                    });
                                        
                                    while (GameController.gameController.yesno == null) {}  // Waiting for respond
                                    if (GameController.gameController.yesno == true)  // If "Yes"
                                        while (true) {  // Loop until a valid card has been selected
                                            // Announce
                                            Platform.runLater(() -> {
                                                GameController.gameController.setInfoGroup("View the Downgrade card in your stable that you want to sacrifice & click Target");
                                            });
                
                                            while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                                            Card sacrificedCard = GameController.gameController.selectedCard;
                                            
                                            if (sacrificedCard.getType().equals("Downgrade") && !sacrificedCard.isLocked()) {  // If the chosen card is VALID
                                                // Effects
                                                UUPlayer.player.send(new Actions(sacrificedCard, index, "isSacrificed", actionId));
                                                while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}
                                                
                                                break;
                                            } else  // If the chosen card is INVALID
                                                // Announce
                                                Platform.runLater(() -> {
                                                    GameController.gameController.setInfoGroup("Cannot SACRIFICE this card. Please select another card!");
                                                });
                                            
                                            GameController.gameController.closeInfoGroup();
                                        }
                                }

                                // If the conditions were not met
                                if (destroyablePlayers.isEmpty() && sacrificableDowngradeCards.isEmpty()) {
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Targeted Destruction cannot be played: No valid target.");
                                    });
                                    GameController.gameController.closeInfoGroup();

                                    UUPlayer.player.send(new CardPackage("PLEASE_PLAY_ANOTHER_CARD"));
                                    return;
                                }

                                GameController.gameController.closeInfoGroup();
                                
                                UUPlayer.player.discardPile.add(card);  // Move the card to the discard pile
                                break;
                            case 412:  // - NOT IMPLEMENTED + Check effects (Related to Kittencorn) "Two-For-One"

                                UUPlayer.player.discardPile.add(card);  // Move the card to the discard pile
                                break;
                            case 413:  // "Unfair Bargain"
                                // Announce
                                Platform.runLater(() -> {
                                    GameController.gameController.setInfoGroup("Which player do you want to trade hands with? (Click on their name)");
                                });

                                while (GameController.gameController.targetedPlayer == -1) {}
                                int tradedIndex = GameController.gameController.targetedPlayer;

                                // Trade hands
                                ArrayList<Card> tradedHand = new ArrayList<Card>(UUPlayer.player.hand.get(index));
                                UUPlayer.player.hand.get(index).clear();
                                UUPlayer.player.hand.get(index).addAll(UUPlayer.player.hand.get(tradedIndex));
                                UUPlayer.player.hand.get(tradedIndex).clear();
                                UUPlayer.player.hand.get(tradedIndex).addAll(tradedHand);

                                GameController.gameController.closeInfoGroup();

                                UUPlayer.player.discardPile.add(card);  // Move the card to the discard pile
                                break;
                            case 414:  // - Check effects (Related to Kittencorn) "Unicorn Poison"
                                // First, check if other players' stable contains a DESTROYABLE Unicorn card
                                ArrayList<Integer> destroyablePlayers414 = new ArrayList<Integer>();

                                for (int i = 0; i < 4; ++i) {
                                    ArrayList<Card> destroyableUnicornCards = new ArrayList<Card>();

                                    if (i != GameController.gameController.playerIndex) {
                                        for (Card stableCard : UUPlayer.player.stable.get(i)) {
                                            // If in the stable contains either "Pandanomium" or "Rainbow Aura" -> NOT Destroyable
                                            if (stableCard.getId() == 505 || stableCard.getId() == 605) {
                                                destroyableUnicornCards.clear();
                                                break;
                                            } else if (stableCard.getType().contains("Unicorn") && !stableCard.isLocked())
                                                destroyableUnicornCards.add(stableCard);
                                        }

                                        if (!destroyableUnicornCards.isEmpty())
                                            destroyablePlayers414.add(i);
                                    }
                                }
                                
                                GameController.gameController.closeInfoGroup();
                                if (!destroyablePlayers414.isEmpty())  // If the destroyablePlayers list ISN'T EMPTY
                                    loop:
                                    while (true) {  // Loop until a valid player & card has been selected
                                        // Announce
                                        Platform.runLater(() -> {
                                            GameController.gameController.setInfoGroup("Select a player to DESTROY a Unicorn card. (Click on their name)");
                                        });
                                        
                                        while (GameController.gameController.targetedPlayer == -1) {}  // Waiting for respond
                                        int destroyedIndex = GameController.gameController.targetedPlayer;

                                        if (destroyablePlayers414.contains(destroyedIndex))  // If the player is in the list
                                            while (true) {
                                                // Announce
                                                Platform.runLater(() -> {
                                                    GameController.gameController.setInfoGroup("View the Unicorn card in the selected player's stable that you want to destroy & click Target");
                                                });

                                                while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                                                Card destroyedCard = GameController.gameController.selectedCard;

                                                if (destroyedCard.getType().contains("Unicorn") && destroyedCard.getId() != 313) {  // If the chosen card is VALID
                                                    UUPlayer.player.send(new Actions(destroyedCard, destroyedIndex, "isDestroyed", actionId));
                                                    while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}
                                                    
                                                    break loop;
                                                } else {  // If the chosen card is INVALID, repeat from destroyed player selection
                                                    // Announce
                                                    Platform.runLater(() -> {
                                                        GameController.gameController.setInfoGroup("Cannot DESTROY this card!");
                                                    });

                                                    break;
                                                }
                                            }
                                        else  // If not, again
                                            // Announce
                                            Platform.runLater(() -> {
                                                GameController.gameController.setInfoGroup("Please select another player!");
                                            });

                                        GameController.gameController.closeInfoGroup();
                                    }
                                else {
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Unicorn Poison cannot be played: No valid target.");
                                    });
                                    GameController.gameController.closeInfoGroup();

                                    UUPlayer.player.send(new CardPackage("PLEASE_PLAY_ANOTHER_CARD"));
                                    return;
                                }
                                
                                GameController.gameController.closeInfoGroup();
                                
                                UUPlayer.player.discardPile.add(card);  // Move the card to the discard pile
                                break;
                            case 415:  // - Check effects (related to Queen Bee) "Unicorn Swap"
                                // First, check if the player's stable has a MOVABLE Unicorn card & other players' stable contains a STEALABLE Unicorn card
                                ArrayList<Card> movableUnicornCards = new ArrayList<Card>();
                                ArrayList<Integer> stealablePlayers = new ArrayList<Integer>();

                                for (Card stableCard : UUPlayer.player.stable.get(index)) {
                                    // If in the stable contains "Pandanomium" -> NOT Movable
                                    if (stableCard.getId() == 505) {
                                        movableUnicornCards.clear();
                                        break;
                                    } else if (stableCard.getType().contains("Unicorn") && !stableCard.isLocked())
                                        movableUnicornCards.add(stableCard);
                                }

                                for (int i = 0; i < 4; ++i) {
                                    ArrayList<Card> stealableUnicornCards = new ArrayList<Card>();

                                    if (i != GameController.gameController.playerIndex) {
                                        for (Card stableCard : UUPlayer.player.stable.get(i)) {
                                            // If in the stable contains "Pandanomium" -> NOT Stealable
                                            if (stableCard.getId() == 505) {
                                                stealableUnicornCards.clear();
                                                break;
                                            } else if (stableCard.getType().contains("Unicorn") && !stableCard.isLocked())
                                                stealableUnicornCards.add(stableCard);
                                        }

                                        if (!stealableUnicornCards.isEmpty())
                                            stealablePlayers.add(i);
                                    }
                                }

                                if (!movableUnicornCards.isEmpty())
                                    loop:
                                    while (true) {
                                        // Announce
                                        Platform.runLater(() -> {
                                            GameController.gameController.setInfoGroup("View the Unicorn card in your stable that you want to move & click Target");
                                        });
            
                                        while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                                        Card movedUnicornCard = GameController.gameController.selectedCard;

                                        if (movableUnicornCards.contains(movedUnicornCard)) {  // If the chosen Unicorn card is in the list
                                            // Remove the selected Unicorn card from the player's stable
                                            UUPlayer.player.send(new Actions(movedUnicornCard, index, "leave", actionId));
                                            while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}

                                            while (true) {  // Loop until a valid player & card has been selected
                                                // Announce
                                                Platform.runLater(() -> {
                                                    GameController.gameController.setInfoGroup("MOVE the selected Unicorn card to & STEAL a Unicorn card from which player? (Click on their name)");
                                                });
                                                
                                                while (GameController.gameController.targetedPlayer == -1) {}  // Waiting for respond
                                                int movedStolenIndex = GameController.gameController.targetedPlayer;
                                                
                                                if (stealablePlayers.contains(movedStolenIndex)) {  // If the selected player is in the list
                                                    // Move the Unicorn card to this player's stable
                                                    UUPlayer.player.send(new Actions(movedUnicornCard, movedStolenIndex, "enter", actionId + 1));
                                                    while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId + 1))) {}
                                                    
                                                    while (true) {
                                                        // Announce
                                                        Platform.runLater(() -> {
                                                            GameController.gameController.setInfoGroup("View the Unicorn card in the selected player's stable that you want to steal & click Target");
                                                        });
                            
                                                        while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                                                        Card stolenUnicornCard = GameController.gameController.selectedCard;
                                                        
                                                        if (!stolenUnicornCard.isLocked()) {
                                                            // The selected Unicorn card leave the selected player's stable
                                                            UUPlayer.player.send(new Actions(stolenUnicornCard, movedStolenIndex, "leave", actionId + 2));
                                                            while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId + 2))) {}

                                                            // The selected Unicorn card enter this player's stable
                                                            UUPlayer.player.send(new Actions(stolenUnicornCard, index, "enter", actionId + 3));
                                                            while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId + 3))) {}
                                                            
                                                            break loop;  // Break the most outer labeled while loop
                                                        } else {  // If the chosen card is INVALID, repeat
                                                            // Announce
                                                            Platform.runLater(() -> {
                                                                GameController.gameController.setInfoGroup("Cannot STEAL this Unicorn card. Please select another card!");
                                                            });
                            
                                                            break;
                                                        }
                                                    }
                                                } else  // If not, again
                                                    // Announce
                                                    Platform.runLater(() -> {
                                                        GameController.gameController.setInfoGroup("Please select another player.");
                                                    });
                    
                                                GameController.gameController.closeInfoGroup();
                                            }
                                        } else  // If not, chose another Unicorn card
                                            // Announce
                                            Platform.runLater(() -> {
                                                GameController.gameController.setInfoGroup("Cannot MOVE this Unicorn card. Please select another card!");
                                            });
                                            
                                        GameController.gameController.closeInfoGroup();
                                    }
                                else {
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Unicorn Swap cannot be played: No valid target.");
                                    });
                                    GameController.gameController.closeInfoGroup();

                                    UUPlayer.player.send(new CardPackage("PLEASE_PLAY_ANOTHER_CARD"));
                                    return;
                                }

                                GameController.gameController.closeInfoGroup();

                                UUPlayer.player.discardPile.add(card);  // Move the card to the discard pile
                                break;
                            default:
                                break;
                        }
                        
                        break;
                    case "Instant":
                        UUPlayer.player.send(new CardPackage("PLEASE_PLAY_ANOTHER_CARD"));
                        return;
                    default:
                        break;
                }
                
                break;
            case "enter":
                addToStable(index, card);

                // Effects
                switch (card.getType()) {
                    case "Magical Unicorn":
                        // Blinding Light Downgrade card's effect
                        if (UUPlayer.player.unicornCardsAreBasic)
                            break;

                        switch (card.getId()) {
                            case 301:  // "Alluring Narwhal"
                                // First, check if other players' stable contains a STEALABLE Upgrade card
                                ArrayList<Integer> stealablePlayers = new ArrayList<Integer>();

                                for (int i = 0; i < 4; ++i) {
                                    ArrayList<Card> stealableUnicornCards = new ArrayList<Card>();

                                    if (i != index) {
                                        for (Card stableCard : UUPlayer.player.stable.get(i))
                                            if (stableCard.getType().equals("Upgrade") && !stableCard.isLocked())
                                                stealableUnicornCards.add(stableCard);

                                        if (!stealableUnicornCards.isEmpty())
                                            stealablePlayers.add(i);
                                    }
                                }

                                GameController.gameController.closeInfoGroup();
                                if (!stealablePlayers.isEmpty()) {
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Do you want to STEAL an Upgrade card?");
                                    });
                                    
                                    while (GameController.gameController.yesno == null) {}  // Waiting for respond
                                    if (GameController.gameController.yesno == true)  // If "Yes"
                                        loop:
                                        while (true) {
                                            // Announce
                                            Platform.runLater(() -> {
                                                GameController.gameController.setInfoGroup("STEAL an Upgrade card from which player? (Click on their name)");
                                            });
                                            
                                            while (GameController.gameController.targetedPlayer == -1) {}  // Waiting for respond
                                            int stolenIndex = GameController.gameController.targetedPlayer;

                                            if (stealablePlayers.contains(stolenIndex))
                                                while (true) {
                                                    // Announce
                                                    Platform.runLater(() -> {
                                                        GameController.gameController.setInfoGroup("View the Upgrade card in the selected player's stable that you want to steal & click Target");
                                                    });
                        
                                                    while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                                                    Card stolenCard = GameController.gameController.selectedCard;
                                                    
                                                    if (stolenCard.getType().equals("Upgrade") && !stolenCard.isLocked()) {
                                                        // Effects
                                                        UUPlayer.player.send(new Actions(stolenCard, stolenIndex, "leave", actionId));
                                                        while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}
                                                        
                                                        UUPlayer.player.send(new Actions(stolenCard, index, "enter", actionId + 1));
                                                        while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId + 1))) {}

                                                        break loop;
                                                    } else {  // If the chosen card is INVALID, repeat
                                                        // Announce
                                                        Platform.runLater(() -> {
                                                            GameController.gameController.setInfoGroup("Cannot STEAL this card. Please select another card!");
                                                        });
                        
                                                        break;
                                                    }
                                                }
                                            else  // If not, again
                                                // Announce
                                                Platform.runLater(() -> {
                                                    GameController.gameController.setInfoGroup("Please select another player!");
                                                });

                                            GameController.gameController.closeInfoGroup();
                                        }
                                } else
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Impossible action. Alluring Narwhal effect is DISREGARDED.");
                                    });
                                    
                                GameController.gameController.closeInfoGroup();
                                break;
                            case 302:  // "Americorn"
                                // First, check if other players' hand contains a PULLABLE card
                                ArrayList<Integer> pullablePlayers = new ArrayList<Integer>();

                                for (int i = 0; i < 4; ++i)
                                    if (i != index)
                                        for (Card handCard : UUPlayer.player.hand.get(i))
                                            if (!handCard.isLocked()) {
                                                pullablePlayers.add(i);
                                                break;
                                            }
                                            
                                GameController.gameController.closeInfoGroup();
                                if (!pullablePlayers.isEmpty()) {
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Do you want to pull a card at random from another player's hand?");
                                    });
                                    
                                    while (GameController.gameController.yesno == null) {}  // Waiting for respond
                                    if (GameController.gameController.yesno == true)  // If "Yes"
                                        loop:
                                        while (true) {  // Loop until a valid player & card has been selected
                                            // Announce
                                            Platform.runLater(() -> {
                                                GameController.gameController.setInfoGroup("Pull a card at random from which player? (Click on their name)");
                                            });
                                            
                                            while (GameController.gameController.targetedPlayer == -1) {}  // Waiting for respond
                                            int pulledIndex = GameController.gameController.targetedPlayer;

                                            if (pullablePlayers.contains(pulledIndex))
                                                while (true) {
                                                    // Announce
                                                    Platform.runLater(() -> {
                                                        GameController.gameController.setInfoGroup("Click their \"View hand\" button, select the card that you want to pull & click Target.");
                                                    });

                                                    while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                                                    Card pulledCard = GameController.gameController.selectedCard;

                                                    if (!pulledCard.isLocked()) {  // If the chosen card is VALID
                                                        // Effects
                                                        UUPlayer.player.hand.get(pulledIndex).remove(pulledCard);
                                                        UUPlayer.player.hand.get(index).add(pulledCard);
                                                        
                                                        break loop;
                                                    } else {  // If the chosen card is INVALID, repeat from pulled player selection
                                                        // Announce
                                                        Platform.runLater(() -> {
                                                            GameController.gameController.setInfoGroup("Cannot PULL this card!");
                                                        });
                
                                                        break;
                                                    }
                                                }
                                            else  // If not, again
                                                // Announce
                                                Platform.runLater(() -> {
                                                    GameController.gameController.setInfoGroup("Please select another player!");
                                                });
                                                
                                            GameController.gameController.closeInfoGroup();
                                        }
                                } else
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Impossible action. Americon effect is DISREGARDED.");
                                    });
                                    
                                GameController.gameController.closeInfoGroup();
                                break;
                            case 303:  // "Annoying Flying Unicorn"
                                GameController.gameController.closeInfoGroup();
                                // Announce
                                Platform.runLater(() -> {
                                    GameController.gameController.setInfoGroup("Do you want to force another player to DISCARD a card?");
                                });
                                
                                while (GameController.gameController.yesno == null) {}  // Waiting for respond
                                if (GameController.gameController.yesno == true) {
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Force which player to DISCARD a card? (Click on their name)");
                                    });
                                    
                                    while (GameController.gameController.targetedPlayer == -1) {}  // Waiting for respond
                                    int playerDiscardingIndex = GameController.gameController.targetedPlayer;

                                    // Effects
                                    UUPlayer.player.send(new Actions(null, playerDiscardingIndex, "Discard", actionId));
                                    while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}
                                }
                                
                                GameController.gameController.closeInfoGroup();
                                break;
                            case 304:  // "Black Knight Unicorn"
                                UUPlayer.player.blackKnightUnicorn = true;  // Add the continuous effect to the player
                                break;
                            case 305:  // "Chainsaw Unicorn"
                                // First, check if other players' stable contains a DESTROYABLE Upgrade card & the player's stable contains a SACRIFICABLE Downgrade card
                                ArrayList<Integer> destroyablePlayers = new ArrayList<Integer>();
                                ArrayList<Card> sacrificableDowngradeCards = new ArrayList<Card>();

                                for (int i = 0; i < 4; ++i) {
                                    ArrayList<Card> destroyableUpgradeCards = new ArrayList<Card>();

                                    if (i != index) {
                                        for (Card stableCard : UUPlayer.player.stable.get(i))
                                            if (stableCard.getType().equals("Upgrade") && !stableCard.isLocked())
                                                destroyableUpgradeCards.add(stableCard);

                                        if (!destroyableUpgradeCards.isEmpty())
                                            destroyablePlayers.add(i);
                                    }
                                }
                                
                                for (Card stableCard : UUPlayer.player.stable.get(index))
                                    if (stableCard.getType().equals("Downgrade") && !stableCard.isLocked())
                                        sacrificableDowngradeCards.add(stableCard);

                                boolean firstAction = false;
                                GameController.gameController.closeInfoGroup();
                                if (!destroyablePlayers.isEmpty()) {
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Do you want to DESTROY an Upgrade card?");
                                    });
                                    
                                    while (GameController.gameController.yesno == null) {}  // Waiting for respond
                                    if (GameController.gameController.yesno == true)  // If "Yes"
                                        loop:
                                        while (true) {  // Loop until a valid player & card has been selected
                                            // Announce
                                            Platform.runLater(() -> {
                                                GameController.gameController.setInfoGroup("DESTROY an Upgrade card from which player? (Click on their name)");
                                            });
                                            
                                            while (GameController.gameController.targetedPlayer == -1) {}  // Waiting for respond
                                            int destroyedIndex = GameController.gameController.targetedPlayer;

                                            if (destroyablePlayers.contains(destroyedIndex))  // If the player is in the list
                                                while (true) {
                                                    // Announce
                                                    Platform.runLater(() -> {
                                                        GameController.gameController.setInfoGroup("View the Upgrade card in the selected player's stable that you want to destroy & click Target");
                                                    });
                        
                                                    while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                                                    Card destroyedCard = GameController.gameController.selectedCard;

                                                    if (destroyedCard.getType().equals("Upgrade") && !destroyedCard.isLocked()) {  // If the chosen card is VALID
                                                        // Effects
                                                        UUPlayer.player.send(new Actions(destroyedCard, destroyedIndex, "isDestroyed", actionId));
                                                        while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}

                                                        firstAction = true;
                                                        break loop;
                                                    } else {  // If the chosen card is INVALID, repeat from destroyed player selection
                                                        // Announce
                                                        Platform.runLater(() -> {
                                                            GameController.gameController.setInfoGroup("Cannot DESTROY this card!");
                                                        });
                
                                                        break;
                                                    }
                                                }
                                            else  // If not, again
                                                // Announce
                                                Platform.runLater(() -> {
                                                    GameController.gameController.setInfoGroup("Please select another player!");
                                                });
                
                                            GameController.gameController.closeInfoGroup();
                                        }
                                }
                                // --------------------------- This is for the second Action ---------------------------
                                GameController.gameController.closeInfoGroup();
                                if (!firstAction && !sacrificableDowngradeCards.isEmpty()) {
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Do you want to SACRIFICE a Downgrade card?");
                                    });
                                        
                                    while (GameController.gameController.yesno == null) {}  // Waiting for respond
                                    if (GameController.gameController.yesno == true)  // If "Yes"
                                        while (true) {  // Loop until a valid card has been selected
                                            // Announce
                                            Platform.runLater(() -> {
                                                GameController.gameController.setInfoGroup("View the Downgrade card in your stable that you want to sacrifice & click Target");
                                            });
                
                                            while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                                            Card sacrificedCard = GameController.gameController.selectedCard;
                                            
                                            if (sacrificedCard.getType().equals("Downgrade") && !sacrificedCard.isLocked()) {  // If the chosen card is VALID
                                                // Effects
                                                UUPlayer.player.send(new Actions(sacrificedCard, index, "isSacrificed", actionId));
                                                while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}
                                                
                                                break;
                                            } else  // If the chosen card is INVALID
                                                // Announce
                                                Platform.runLater(() -> {
                                                    GameController.gameController.setInfoGroup("Cannot SACRIFICE this card. Please select another card!");
                                                });
                                            
                                            GameController.gameController.closeInfoGroup();
                                        }
                                }

                                // If the conditions were not met
                                if (destroyablePlayers.isEmpty() && sacrificableDowngradeCards.isEmpty())
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Impossible action. Chainsaw Unicorn effect is DISREGARDED.");
                                    });
                                
                                GameController.gameController.closeInfoGroup();
                                break;
                            case 306:  // "Classy Narwhal"
                                boolean deckIsValid = false;
                                // Make sure there is an Upgrade card in the deck to be taken
                                if (!UUPlayer.player.deck.isEmpty())
                                    for (Card deckCard : UUPlayer.player.deck)
                                        if (deckCard.getType().equals("Upgrade")) {
                                            deckIsValid = true;
                                            break;
                                        }
                                
                                GameController.gameController.closeInfoGroup();
                                if (deckIsValid) {
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Do you want to search the deck for an Upgrade card and add it to your hand, then shuffle the deck?");
                                    });
                                    
                                    while (GameController.gameController.yesno == null) {}  // Waiting for respond
                                    if (GameController.gameController.yesno == true) {
                                        Platform.runLater(() -> {
                                            GameController.gameController.setCardsGridPane(UUPlayer.player.deck);
                                        });

                                        while (true) {
                                            // Open the cardsGridPane
                                            Platform.runLater(() -> {
                                                GameController.gameController.toggleCardsGridPane();
                                            });
                                            
                                            while (GameController.gameController.targetClick == null) {}
                                            
                                            if (GameController.gameController.selectedCard.getType().equals("Upgrade")) {
                                                // Close the cardsGridPane
                                                Platform.runLater(() -> {
                                                    GameController.gameController.toggleCardsGridPane();
                                                });

                                                // Effects
                                                UUPlayer.player.deck.remove(GameController.gameController.selectedCard);  // Remove the selected card from the deck
                                                UUPlayer.player.hand.get(index).add(GameController.gameController.selectedCard);  // Add it to the player's hand
                                                
                                                Collections.shuffle(UUPlayer.player.deck);  // Shuffle the deck

                                                break;  // Break the while loop
                                            } else
                                                // Close the cardsGridPane
                                                Platform.runLater(() -> {
                                                    GameController.gameController.toggleCardsGridPane();
                                                });
                                                
                                            GameController.gameController.closeInfoGroup();
                                        }
                                    }
                                } else
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("No valid target. Classy Narwhal effect is DISREGARDED.");
                                    });
                                
                                GameController.gameController.closeInfoGroup();
                                break;
                            case 307:  // "Dark Angel Unicorn"
                                // First, check if the player's stable contains a SACRIFICABLE Unicorn card
                                ArrayList<Card> sacrificableUnicornCards = new ArrayList<Card>();
                                
                                for (Card stableCard : UUPlayer.player.stable.get(index)) {
                                    // If in the stable contains either "Pandanomium" -> NOT Sacrificable
                                    if (stableCard.getId() == 505) {
                                        sacrificableUnicornCards.clear();
                                        break;
                                    } else if (stableCard.getType().contains("Unicorn") && !stableCard.isLocked())
                                        sacrificableUnicornCards.add(stableCard);
                                }

                                int totalUnicornCards = 0, basicUnicornCards = 0;
                                boolean isValid = false;

                                // Count Unicorn cards in the discardPile
                                if (!UUPlayer.player.discardPile.isEmpty())
                                    for (Card discardPileCard : UUPlayer.player.discardPile)
                                        if (discardPileCard.getType().contains("Unicorn")) {
                                            ++totalUnicornCards;

                                            if (discardPileCard.getType().equals("Basic Unicorn"))
                                                ++basicUnicornCards;
                                        }
                                        
                                // If the available Unicorn cards are all Basic Unicorn cards, but they cannot enter your stable
                                if (totalUnicornCards == basicUnicornCards && UUPlayer.player.basicCanEnterStable != -1 && UUPlayer.player.basicCanEnterStable != index)
                                    isValid = false;
                                else if (totalUnicornCards > 0)
                                    isValid = true;

                                GameController.gameController.closeInfoGroup();
                                if (!sacrificableUnicornCards.isEmpty()) {
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Do you want to SACRIFICE a Unicorn card, then bring a Unicorn card from the discard pile into your Stable?");
                                    });
                                    
                                    while (GameController.gameController.yesno == null) {}  // Waiting for respond
                                    if (GameController.gameController.yesno == true) {
                                        // SACRIFICE a Unicorn card
                                        while (true) {  // Loop until a valid card has been selected
                                            // Announce
                                            Platform.runLater(() -> {
                                                GameController.gameController.setInfoGroup("View the Unicorn card in your stable that you want to sacrifice & click Target");
                                            });
                
                                            while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                                            Card sacrificedCard = GameController.gameController.selectedCard;
                                            
                                            if (sacrificedCard.getType().contains("Unicorn") && !sacrificedCard.isLocked()) {  // If the chosen card is VALID
                                                UUPlayer.player.send(new Actions(sacrificedCard, index, "isSacrificed", actionId));
                                                while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}
                                                
                                                GameController.gameController.closeInfoGroup();
                                                break;  // Break the while loop
                                            } else  // If the chosen card is INVALID
                                                // Announce
                                                Platform.runLater(() -> {
                                                    GameController.gameController.setInfoGroup("Cannot SACRIFICE this card. Please select another card!");
                                                });
                                            
                                            GameController.gameController.closeInfoGroup();
                                        }

                                        // Resolve the effects
                                        if (isValid) {
                                            Platform.runLater(() -> {
                                                GameController.gameController.setCardsGridPane(UUPlayer.player.discardPile);
                                            });
                                            
                                            while (true) {
                                                // Open the cardsGridPane
                                                Platform.runLater(() -> {
                                                    GameController.gameController.toggleCardsGridPane();
                                                });
                                                
                                                while (GameController.gameController.targetClick == null) {}
                                                Card broughtCard = GameController.gameController.selectedCard;
                                                
                                                if (broughtCard.getType().contains("Unicorn")) {
                                                    // Close the cardsGridPane
                                                    Platform.runLater(() -> {
                                                        GameController.gameController.toggleCardsGridPane();
                                                    });

                                                    // Effects
                                                    UUPlayer.player.discardPile.remove(broughtCard);  // Remove the selected card from the discard pile
                                                    UUPlayer.player.send(new CardPackage("DISCARD_PILE_CARD_REMOVED"));
                                                    while (!UUPlayer.player.receivedMessage.equals("DISCARD_PILE_CARD_REMOVED")) {}
                                                    
                                                    UUPlayer.player.send(new Actions(broughtCard, index, "enter", actionId + 1));  // Add it to the player's stable
                                                    while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId + 1))) {}
                                                    
                                                    break;  // Break the while loop
                                                } else
                                                    // Close the cardsGridPane
                                                    Platform.runLater(() -> {
                                                        GameController.gameController.toggleCardsGridPane();
                                                    });
                                                    
                                                GameController.gameController.closeInfoGroup();
                                            }
                                        }
                                    }
                                } else
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Impossible action. Dark Angel Unicorn effect is DISREGARDED.");
                                    });
                                    
                                GameController.gameController.closeInfoGroup();
                                break;
                            case 308:  // "Extremely Destructive Unicorn"
                                // Announce
                                Platform.runLater(() -> {
                                    GameController.gameController.setInfoGroup("Each player (including you) must SACRIFICE a Unicorn card.");
                                });

                                // Effects
                                for (int i = 0; i < 4; ++i) {
                                    int trueIndex = (GameController.gameController.playerIndex + i) % 4;
                                    UUPlayer.player.receivedMessage = "";
                                    UUPlayer.player.send(new Actions(null, trueIndex, "Sacrifice", actionId));
                                    while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}
                                }
                                
                                GameController.gameController.closeInfoGroup();
                                break;
                            case 309:  // "Ginormous Unicorn"
                                UUPlayer.player.cantPlayNeighGinormous = true;  // Add the continuous effect to the player
                                break;
                            case 310:  // "Greedy Flying Unicorn"
                                if (!UUPlayer.player.deck.isEmpty())
                                    UUPlayer.player.hand.get(index).add(UUPlayer.player.deck.remove(0));

                                break;
                            case 311:  // "Llamacorn"
                                // Announce
                                Platform.runLater(() -> {
                                    GameController.gameController.setInfoGroup("Each player (including you) must DISCARD a card.");
                                });

                                // Effects
                                for (int i = 0; i < 4; ++i) {
                                    int trueIndex = (GameController.gameController.playerIndex + i) % 4;
                                    UUPlayer.player.receivedMessage = "";
                                    UUPlayer.player.send(new Actions(null, trueIndex, "Discard", actionId));
                                    while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}
                                }
                                
                                GameController.gameController.closeInfoGroup();
                                break;
                            case 312:  // "Magical Flying Unicorn"
                                boolean discardPileIsValid312 = false;
                                // Make sure there is a Magic card in the discard pile to be taken
                                if (!UUPlayer.player.discardPile.isEmpty())
                                    for (Card discardPileCard : UUPlayer.player.discardPile)
                                        if (discardPileCard.getType().equals("Magic")) {
                                            discardPileIsValid312 = true;
                                            break;
                                        }
                                        
                                GameController.gameController.closeInfoGroup();
                                if (discardPileIsValid312) {
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Do you want to add a Magic card from the discard pile to your hand?");
                                    });

                                    while (GameController.gameController.yesno == null) {}
                                    if (GameController.gameController.yesno == true) {
                                        Platform.runLater(() -> {
                                            GameController.gameController.setCardsGridPane(UUPlayer.player.discardPile);
                                        });
                                        
                                        while (true) {
                                            // Open the cardsGridPane
                                            Platform.runLater(() -> {
                                                GameController.gameController.toggleCardsGridPane();
                                            });
                                            
                                            while (GameController.gameController.targetClick == null) {}
                                            Card selectedCard = GameController.gameController.selectedCard;
                                            
                                            if (selectedCard.getType().equals("Magic")) {
                                                // Close the cardsGridPane
                                                Platform.runLater(() -> {
                                                    GameController.gameController.toggleCardsGridPane();
                                                });

                                                // Effects
                                                UUPlayer.player.discardPile.remove(selectedCard);  // Remove the selected card from the discard pile
                                                UUPlayer.player.hand.get(index).add(selectedCard);
                                                
                                                break;  // Break the while loop
                                            } else
                                                // Close the cardsGridPane
                                                Platform.runLater(() -> {
                                                    GameController.gameController.toggleCardsGridPane();
                                                });
                                                
                                            GameController.gameController.closeInfoGroup();
                                        }
                                    }
                                } else  // If no Magic card was found
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Impossible action. Magical Flying Unicorn effect is DISREGARDED.");
                                    });
                                
                                GameController.gameController.closeInfoGroup();
                                break;
                            case 313:  // "Magical Kittencorn"
                                break;
                            case 314:  // "Majestic Flying Unicorn"
                                boolean discardPileIsValid314 = false;

                                // Make sure there is a Unicorn card in the discard pile to be taken
                                if (!UUPlayer.player.discardPile.isEmpty())
                                    for (Card discardPileCard : UUPlayer.player.discardPile)
                                        if (discardPileCard.getType().contains("Unicorn")) {
                                            discardPileIsValid314 = true;
                                            break;
                                        }
                                        
                                GameController.gameController.closeInfoGroup();
                                if (discardPileIsValid314) {
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Do you want to add a Unicorn card from the discard pile to your hand?");
                                    });

                                    while (GameController.gameController.yesno == null) {}
                                    if (GameController.gameController.yesno == true) {
                                        Platform.runLater(() -> {
                                            GameController.gameController.setCardsGridPane(UUPlayer.player.discardPile);
                                        });
                                        
                                        while (true) {
                                            // Open the cardsGridPane
                                            Platform.runLater(() -> {
                                                GameController.gameController.toggleCardsGridPane();
                                            });
                                            
                                            while (GameController.gameController.targetClick == null) {}
                                            Card selectedCard = GameController.gameController.selectedCard;
                                            
                                            if (selectedCard.getType().contains("Unicorn")) {
                                                // Close the cardsGridPane
                                                Platform.runLater(() -> {
                                                    GameController.gameController.toggleCardsGridPane();
                                                });

                                                // Effects
                                                UUPlayer.player.discardPile.remove(selectedCard);  // Remove the selected card from the discard pile
                                                UUPlayer.player.hand.get(index).add(selectedCard);
                                                
                                                break;  // Break the while loop
                                            } else
                                                // Close the cardsGridPane
                                                Platform.runLater(() -> {
                                                    GameController.gameController.toggleCardsGridPane();
                                                });
                                                
                                            GameController.gameController.closeInfoGroup();
                                        }
                                    }
                                } else  // If no Unicorn card was found
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Impossible action. Majestic Flying Unicorn effect is DISREGARDED.");
                                    });
                                
                                GameController.gameController.closeInfoGroup();
                                break;
                            case 315:  // "Mother Goose Unicorn"
                                GameController.gameController.closeInfoGroup();
                                if (UUPlayer.player.nursery.size() > 0) {
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Do you want to bring a Baby Unicorn from the nursery into your Stable?");
                                    });
                                    
                                    while (GameController.gameController.yesno == null) {}
                                    if (GameController.gameController.yesno == true) {
                                        // Open the cardsGridPane
                                        Platform.runLater(() -> {
                                            GameController.gameController.setCardsGridPane(UUPlayer.player.nursery);
                                            GameController.gameController.toggleCardsGridPane();
                                        });
                                            
                                        while (GameController.gameController.targetClick == null) {}
                                        Card selectedCard = GameController.gameController.selectedCard;
                                        
                                        // Close the cardsGridPane
                                        Platform.runLater(() -> {
                                            GameController.gameController.toggleCardsGridPane();
                                        });
                                        
                                        // Effects
                                        UUPlayer.player.nursery.remove(selectedCard);  // Remove the selected Baby Unicorn card from the nursery
                                        UUPlayer.player.stable.get(index).add(selectedCard);  // Add it to the player's stable
                                    }
                                } else  // If the nursery is empty
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Impossible action. Mother Goose Unicorn effect is DISREGARDED.");
                                    });
                                
                                GameController.gameController.closeInfoGroup();
                                break;
                            case 316:  // "Mermaid Unicorn"
                                GameController.gameController.closeInfoGroup();
                                Platform.runLater(() -> {
                                    GameController.gameController.setInfoGroup("Select ANOTHER player to return a card to their hand. (Click on their name)");
                                });
                                    
                                while (GameController.gameController.targetedPlayer == -1) {}  // Waiting for respond
                                int returnedIndex = GameController.gameController.targetedPlayer;

                                // If there is at least 1 card in the selected stable
                                if (UUPlayer.player.stable.get(returnedIndex).size() > 0) {
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("View the card in the selected player's stable that you want to return to their hand & click Target");
                                    });
        
                                    while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                                    Card returnedCard = GameController.gameController.selectedCard;
    
                                    // Effects
                                    UUPlayer.player.send(new Actions(returnedCard, returnedIndex, "leave", actionId));
                                    while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}

                                    if (returnedCard.getType().equals("Baby Unicorn"))
                                        UUPlayer.player.nursery.add(returnedCard);
                                    else
                                        UUPlayer.player.hand.get(returnedIndex).add(returnedCard);
                                }
                                
                                GameController.gameController.closeInfoGroup();
                                break;
                            case 317:  // "Narwhal Torpedo"
                                // Doing like this to avoid concurrence
                                ArrayList<Card> downgradeCards = new ArrayList<Card>();

                                for (Card stableCard : UUPlayer.player.stable.get(index))
                                    if (stableCard.getType().equals("Downgrade") && !stableCard.isLocked())
                                        downgradeCards.add(stableCard);

                                // Effects (Doing like this to avoid concurrence)
                                for (Card dCard : downgradeCards) {
                                    UUPlayer.player.receivedMessage = "";
                                    UUPlayer.player.send(new Actions(dCard, index, "isSacrificed", actionId));
                                    while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}
                                }

                                break;
                            case 318:  // "Necromancer Unicorn"
                                int discardableUnicornCards = 0;

                                for (Card handCard : UUPlayer.player.hand.get(index))
                                    if (handCard.getType().contains("Unicorn") && !handCard.isLocked())
                                        ++discardableUnicornCards;

                                int totalUnicornCards318 = 0, basicUnicornCards318 = 0;
                                boolean isValid318 = false;

                                // Count Unicorn cards in the discardPile
                                if (!UUPlayer.player.discardPile.isEmpty())
                                    for (Card discardPileCard : UUPlayer.player.discardPile)
                                        if (discardPileCard.getType().contains("Unicorn")) {
                                            ++totalUnicornCards318;

                                            if (discardPileCard.getType().equals("Basic Unicorn"))
                                                ++basicUnicornCards318;
                                        }
                                        
                                // If the available Unicorn cards are all Basic Unicorn cards, but they cannot enter your stable
                                if (totalUnicornCards318 == basicUnicornCards318 && UUPlayer.player.basicCanEnterStable != -1 && UUPlayer.player.basicCanEnterStable != index)
                                    isValid318 = false;
                                else if (totalUnicornCards318 > 0)
                                    isValid318 = true;
                                        
                                GameController.gameController.closeInfoGroup();
                                if (discardableUnicornCards > 1) {  // If there are >= 2 Unicorn cards that can be DISCARDED
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Do you want to DISCARD 2 Unicorn cards, then bring a Unicorn card from the discard pile into your Stable?");
                                    });
                                    
                                    while (GameController.gameController.yesno == null) {}  // Waiting for respond
                                    if (GameController.gameController.yesno == true) {  // If "Yes"
                                        // DISCARD 2 Unicorn cards
                                        for (int i = 1; i <= 2; ++i) {
                                            int discardedIndex = i;
                                            while (true) {  // Loop until a valid card has been selected
                                                // Announce
                                                Platform.runLater(() -> {
                                                    GameController.gameController.setInfoGroup("View the Unicorn card No. " + discardedIndex + " that you want to discard & click Target");
                                                });
                
                                                while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                                                Card discardedCard318 = GameController.gameController.selectedCard;
                                                
                                                if (discardedCard318.getType().contains("Unicorn") && !discardedCard318.isLocked()) {
                                                    UUPlayer.player.receivedMessage = "";
                                                    UUPlayer.player.send(new Actions(discardedCard318, index, "isDiscarded", actionId));
                                                    while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}
                                                    
                                                    GameController.gameController.closeInfoGroup();
                                                    break;  // Break the while loop
                                                } else// If the chosen card is INVALID
                                                    // Announce
                                                    Platform.runLater(() -> {
                                                        GameController.gameController.setInfoGroup("Cannot DISCARD this card. Please select another card!");
                                                    });

                                                GameController.gameController.closeInfoGroup();
                                            }
                                        }
                                        
                                        // Resolve the effects
                                        if (isValid318) {
                                            Platform.runLater(() -> {
                                                GameController.gameController.setCardsGridPane(UUPlayer.player.discardPile);
                                            });
                                            
                                            while (true) {
                                                // Open the cardsGridPane
                                                Platform.runLater(() -> {
                                                    GameController.gameController.toggleCardsGridPane();
                                                });
                                                
                                                while (GameController.gameController.targetClick == null) {}
                                                Card broughtCard = GameController.gameController.selectedCard;
                                                
                                                if (broughtCard.getType().contains("Unicorn")) {
                                                    // Close the cardsGridPane
                                                    Platform.runLater(() -> {
                                                        GameController.gameController.toggleCardsGridPane();
                                                    });

                                                    // Effects
                                                    UUPlayer.player.discardPile.remove(broughtCard);  // Remove the selected card from the discard pile
                                                    UUPlayer.player.send(new CardPackage("DISCARD_PILE_CARD_REMOVED"));
                                                    while (!UUPlayer.player.receivedMessage.equals("DISCARD_PILE_CARD_REMOVED")) {}
                                                    
                                                    UUPlayer.player.send(new Actions(broughtCard, index, "enter", actionId + 1));  // Add it to the player's stable
                                                    while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId + 1))) {}
                                                    
                                                    break;  // Break the while loop
                                                } else
                                                    // Close the cardsGridPane
                                                    Platform.runLater(() -> {
                                                        GameController.gameController.toggleCardsGridPane();
                                                    });
                                                    
                                                GameController.gameController.closeInfoGroup();
                                            }
                                        }
                                    }
                                } else  // If 2 Unicorn cards were not found in your hand / could not be discarded from your hand
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Impossible action. Necromancer Unicorn effect is DISREGARDED.");
                                    });
                                    
                                GameController.gameController.closeInfoGroup();
                                break;
                            case 319:  // "Queen Bee Unicorn"
                                UUPlayer.player.basicCanEnterStable = index;  // Add the continuous effect to the player
                                break;
                            case 320:  // "Rainbow Unicorn"
                                int basicUnicornCards320 = 0;
                                boolean bringable = false;

                                // Count Basic Unicorn cards in the player's hand
                                if (!UUPlayer.player.hand.get(index).isEmpty())
                                    for (Card handCard : UUPlayer.player.hand.get(index))
                                        if (handCard.getType().equals("Basic Unicorn") && !handCard.isLocked())
                                            ++basicUnicornCards320;
                                        
                                // If Basic Unicorn cards cannot enter your stable
                                if (basicUnicornCards320 > 0 && (UUPlayer.player.basicCanEnterStable == -1 || UUPlayer.player.basicCanEnterStable == index))
                                    bringable = true;
                                    
                                GameController.gameController.closeInfoGroup();
                                if (bringable) {
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Do you want to bring a Basic Unicorn card from your hand into your Stable?");
                                    });

                                    while (GameController.gameController.yesno == null) {}
                                    if (GameController.gameController.yesno = true)  // If "Yes"
                                        while (true) {  // Loop until a valid card has been selected
                                            // Announce
                                            Platform.runLater(() -> {
                                                GameController.gameController.setInfoGroup("View the Basic Unicorn card in your hand that you want to be brought into your stable & click Target");
                                            });
            
                                            while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                                            Card broughtBasicUnicornCard = GameController.gameController.selectedCard;
                                            
                                            if (broughtBasicUnicornCard.getType().equals("Basic Unicorn") && !broughtBasicUnicornCard.isLocked()) {
                                                // Effects
                                                UUPlayer.player.hand.get(index).remove(broughtBasicUnicornCard);  // Remove the card from the player's hand

                                                UUPlayer.player.send(new Actions(broughtBasicUnicornCard, index, "enter", actionId));
                                                while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}
                                                
                                                break;  // Break the while loop
                                            } else
                                                // Announce (If the selected card is INVALID)
                                                Platform.runLater(() -> {
                                                    GameController.gameController.setInfoGroup("This card cannot be brought into your stable. Please select another card!");
                                                });

                                            GameController.gameController.closeInfoGroup();
                                        }
                                } else  // If there is no Basic Unicorn card in the player's hand or Basic Unicorn cards cannot enter the player's stable
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Impossible action. Rainbow Unicorn effect is DISREGARDED.");
                                    });
                                    
                                GameController.gameController.closeInfoGroup();
                                break;
                            case 321:  // "Rhinocorn"
                                break;
                            case 322:  // "Seductive Unicorn"
                                // First, check if other players' stable contains a STEALABLE Unicorn card
                                ArrayList<Integer> stealablePlayers322 = new ArrayList<Integer>();
                                boolean discardable = false;

                                for (int i = 0; i < 4; ++i) {
                                    ArrayList<Card> stealableUnicornCards = new ArrayList<Card>();

                                    if (i != index) {
                                        for (Card stableCard : UUPlayer.player.stable.get(i)) {
                                            // If in the stable contains either "Pandanomium" -> NOT Stealable
                                            if (stableCard.getId() == 505) {
                                                stealableUnicornCards.clear();
                                                break;
                                            } else if (stableCard.getType().contains("Unicorn") && !stableCard.isLocked())
                                                stealableUnicornCards.add(stableCard);
                                        }

                                        if (!stealableUnicornCards.isEmpty())
                                            stealablePlayers322.add(i);
                                    }
                                }
                                
                                // Doing like this to avoid concurrence
                                for (Card handCard : UUPlayer.player.hand.get(index))
                                    if (!handCard.isLocked()) {
                                        discardable = true;
                                        break;
                                    }
                                    
                                GameController.gameController.closeInfoGroup();
                                if (discardable) {
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Do you want to DISCARD a card, then STEAL a Unicorn card?");
                                    });
                                
                                    while (GameController.gameController.yesno == null) {}  // Waiting for respond
                                    if (GameController.gameController.yesno == true) {  // If "Yes"
                                        // DISCARD a card
                                        while (true) {  // Loop until a valid card has been selected
                                            GameController.gameController.closeInfoGroup();
                                            // Announce
                                            Platform.runLater(() -> {
                                                GameController.gameController.setInfoGroup("View the card in your hand that you want to discard & click Target");
                                            });

                                            while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                                            Card discardedCard322 = GameController.gameController.selectedCard;

                                            if (!discardedCard322.isLocked()) {
                                                UUPlayer.player.send(new Actions(discardedCard322, index, "isDiscarded", actionId));
                                                while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}

                                                break;  // Break the while loop
                                            } else  // If the selected card is INVALID
                                                // Announce
                                                Platform.runLater(() -> {
                                                    GameController.gameController.setInfoGroup("Cannot DISCARD this card. Please select another card!");
                                                });

                                            GameController.gameController.closeInfoGroup();
                                        }

                                        // STEAL a Unicorn card
                                        GameController.gameController.closeInfoGroup();
                                        if (!stealablePlayers322.isEmpty())
                                            loop:
                                            while (true) {  // Loop until a valid player & card has been selected
                                                // Announce
                                                Platform.runLater(() -> {
                                                    GameController.gameController.setInfoGroup("STEAL a Unicorn card from which player? (Click on their name)");
                                                });
                                                
                                                while (GameController.gameController.targetedPlayer == -1) {}  // Waiting for respond
                                                int stolenIndex = GameController.gameController.targetedPlayer;
                                                
                                                if (stealablePlayers322.contains(stolenIndex))
                                                    while (true) {
                                                        // Announce
                                                        Platform.runLater(() -> {
                                                            GameController.gameController.setInfoGroup("View the Unicorn card in the selected player's stable that you want to steal & click Target");
                                                        });
                            
                                                        while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                                                        Card stolenCard = GameController.gameController.selectedCard;
                                                        
                                                        if (!stolenCard.isLocked() && (stolenCard.getType().equals("Baby Unicorn") || stolenCard.getType().equals("Magical Unicorn") ||
                                                        (stolenCard.getType().equals("Basic Unicorn") && (UUPlayer.player.basicCanEnterStable == -1 || UUPlayer.player.basicCanEnterStable  == index)))) {
                                                            // Effects
                                                            UUPlayer.player.send(new Actions(stolenCard, stolenIndex, "leave", actionId + 1));
                                                            while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId + 1))) {}
                                                            
                                                            UUPlayer.player.send(new Actions(stolenCard, index, "enter", actionId + 2));
                                                            while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId + 2))) {}
                                                            
                                                            break loop;  // Break the outer labeled while loop
                                                        } else {  // If the chosen card is INVALID
                                                            // Announce
                                                            Platform.runLater(() -> {
                                                                GameController.gameController.setInfoGroup("Cannot STEAL this Unicorn card.");
                                                            });
                            
                                                            break;  // Break the inner while loop, repeat from player selection
                                                        }
                                                    }
                                                else  // If not, again
                                                    // Announce
                                                    Platform.runLater(() -> {
                                                        GameController.gameController.setInfoGroup("Please select another player!");
                                                    });
                    
                                                GameController.gameController.closeInfoGroup();
                                            }
                                    }
                                } else  // If no DISCARDABLE card was found
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Impossible action. Seductive Unicor effect is DISREGARDED.");
                                    });
                                    
                                GameController.gameController.closeInfoGroup();
                                break;
                            case 323:  // "Shabby the Narwhal"
                                boolean deckIsValid323 = false;
                                // Make sure there is an Downgrade card in the deck to be taken
                                if (!UUPlayer.player.deck.isEmpty())
                                    for (Card deckCard : UUPlayer.player.deck)
                                        if (deckCard.getType().equals("Downgrade")) {
                                            deckIsValid323 = true;
                                            break;
                                        }
                                
                                GameController.gameController.closeInfoGroup();
                                if (deckIsValid323) {
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Do you want to search the deck for a Downgrade card and add it to your hand, then shuffle the deck?");
                                    });
                                    
                                    while (GameController.gameController.yesno == null) {}  // Waiting for respond
                                    if (GameController.gameController.yesno == true) {
                                        Platform.runLater(() -> {
                                            GameController.gameController.setCardsGridPane(UUPlayer.player.deck);
                                        });

                                        while (true) {
                                            // Open the cardsGridPane
                                            Platform.runLater(() -> {
                                                GameController.gameController.toggleCardsGridPane();
                                            });
                                            
                                            while (GameController.gameController.targetClick == null) {}
                                            
                                            if (GameController.gameController.selectedCard.getType().equals("Downgrade")) {
                                                // Close the cardsGridPane
                                                Platform.runLater(() -> {
                                                    GameController.gameController.toggleCardsGridPane();
                                                });

                                                // Effects
                                                UUPlayer.player.deck.remove(GameController.gameController.selectedCard);  // Remove the selected card from the deck
                                                UUPlayer.player.hand.get(index).add(GameController.gameController.selectedCard);  // Add it to the player's hand
                                                
                                                Collections.shuffle(UUPlayer.player.deck);  // Shuffle the deck

                                                break;  // Break the while loop
                                            } else
                                                // Close the cardsGridPane
                                                Platform.runLater(() -> {
                                                    GameController.gameController.toggleCardsGridPane();
                                                });
                                                
                                            GameController.gameController.closeInfoGroup();
                                        }
                                    }
                                } else
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("No valid target. Shabby the Narwhal effect is DISREGARDED.");
                                    });
                                
                                GameController.gameController.closeInfoGroup();
                                break;
                            case 324:  // "Shark With a Horn"
                                // First, check if other players' stable contains a DESTROYABLE Unicorn card
                                ArrayList<Integer> destroyablePlayers324 = new ArrayList<Integer>();

                                for (int i = 0; i < 4; ++i) {
                                    ArrayList<Card> destroyableUnicornCards = new ArrayList<Card>();

                                    if (i != GameController.gameController.playerIndex) {
                                        for (Card stableCard : UUPlayer.player.stable.get(i)) {
                                            // If in the stable contains either "Pandanomium" or "Rainbow Aura" -> NOT Destroyable
                                            if (stableCard.getId() == 505 || card.getId() == 605) {
                                                destroyableUnicornCards.clear();
                                                break;
                                            } else if (stableCard.getType().contains("Unicorn") && !stableCard.isLocked())
                                                destroyableUnicornCards.add(stableCard);
                                        }

                                        if (!destroyableUnicornCards.isEmpty())
                                            destroyablePlayers324.add(i);
                                    }
                                }
                                
                                GameController.gameController.closeInfoGroup();
                                if (!destroyablePlayers324.isEmpty()) {  // If the destroyablePlayers324 list ISN'T EMPTY
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Do you want to SACRIFICE this card, then DESTROY a Unicorn card?");
                                    });

                                    while (GameController.gameController.yesno == null) {}
                                    if (GameController.gameController.yesno == true) {
                                        UUPlayer.player.send(new Actions(card, index, "isSacrificed", actionId));
                                        while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}
                                            loop:
                                            while (true) {  // Loop until a valid player & card has been selected
                                                // Announce
                                                Platform.runLater(() -> {
                                                    GameController.gameController.setInfoGroup("DESTROY a Unicorn card from which player? (Click on their name)");
                                                });
                                                
                                                while (GameController.gameController.targetedPlayer == -1) {}  // Waiting for respond
                                                int destroyedIndex = GameController.gameController.targetedPlayer;

                                                if (destroyablePlayers324.contains(destroyedIndex))  // If the player is in the list
                                                    while (true) {
                                                        // Announce
                                                        Platform.runLater(() -> {
                                                            GameController.gameController.setInfoGroup("View the Unicorn card in the selected player's stable that you want to destroy & click Target");
                                                        });

                                                        while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                                                        Card destroyedUnicornCard = GameController.gameController.selectedCard;

                                                        if (destroyedUnicornCard.getType().contains("Unicorn") && !destroyedUnicornCard.isLocked()) {  // If the chosen card is VALID
                                                            UUPlayer.player.send(new Actions(destroyedUnicornCard, destroyedIndex, "isDestroyed", actionId + 1));
                                                            while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId + 1))) {}
                                                            
                                                            break loop;  // Break the outer labeled while loop
                                                        } else {  // If the chosen card is INVALID, repeat from destroyed player selection
                                                            // Announce
                                                            Platform.runLater(() -> {
                                                                GameController.gameController.setInfoGroup("Cannot DESTROY this card!");
                                                            });

                                                            break;  // Break the inner while loop
                                                        }
                                                    }
                                                else  // If not, again
                                                    // Announce
                                                    Platform.runLater(() -> {
                                                        GameController.gameController.setInfoGroup("Please select another player!");
                                                    });

                                                GameController.gameController.closeInfoGroup();
                                            }
                                    }
                                } else  // If there is no destroyable target
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("No destroyable target. Shark With a Horn effect is DISREGARDED.");
                                    });
                                    
                                GameController.gameController.closeInfoGroup();
                                break;
                            case 325:  // "Stabby the Unicorn"
                                break;
                            case 326:  // "Swift Flying Unicorn"
                                boolean discardPileIsValid326 = false;
                                // Make sure there is a Neigh card in the discard pile to be taken
                                if (!UUPlayer.player.discardPile.isEmpty())
                                    for (Card discardPileCard : UUPlayer.player.discardPile)
                                        if (discardPileCard.getName().contains("Neigh")) {
                                            discardPileIsValid326 = true;
                                            break;
                                        }
                                        
                                GameController.gameController.closeInfoGroup();
                                if (discardPileIsValid326) {
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Do you want to add a Neigh card from the discard pile to your hand?");
                                    });

                                    while (GameController.gameController.yesno == null) {}
                                    if (GameController.gameController.yesno == true) {
                                        Platform.runLater(() -> {
                                            GameController.gameController.setCardsGridPane(UUPlayer.player.discardPile);
                                        });
                                        
                                        while (true) {
                                            // Open the cardsGridPane
                                            Platform.runLater(() -> {
                                                GameController.gameController.toggleCardsGridPane();
                                            });
                                            
                                            while (GameController.gameController.targetClick == null) {}
                                            Card selectedCard = GameController.gameController.selectedCard;
                                            
                                            if (selectedCard.getName().contains("Neigh")) {
                                                // Close the cardsGridPane
                                                Platform.runLater(() -> {
                                                    GameController.gameController.toggleCardsGridPane();
                                                });

                                                // Effects
                                                UUPlayer.player.discardPile.remove(selectedCard);  // Remove the selected card from the discard pile
                                                UUPlayer.player.hand.get(index).add(selectedCard);
                                                
                                                break;  // Break the while loop
                                            } else
                                                // Close the cardsGridPane
                                                Platform.runLater(() -> {
                                                    GameController.gameController.toggleCardsGridPane();
                                                });
                                                
                                            GameController.gameController.closeInfoGroup();
                                        }
                                    }
                                } else  // If no Neigh card was found
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Impossible action. Swift Flying Unicorn effect is DISREGARDED.");
                                    });
                                
                                GameController.gameController.closeInfoGroup();
                                break;
                            case 327:  // "The Great Narwhal"
                                boolean deckIsValid327 = false;
                                // Make sure there is a card with 'Narwhal' in its name in the deck to be taken
                                if (!UUPlayer.player.deck.isEmpty())
                                    for (Card deckCard : UUPlayer.player.deck)
                                        if (deckCard.getName().contains("Narwhal")) {
                                            deckIsValid327 = true;
                                            break;
                                        }
                                
                                GameController.gameController.closeInfoGroup();
                                if (deckIsValid327) {
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Do you want to search the deck for a card with 'Narwhal' in its name and add it to your hand, then shuffle the deck?");
                                    });
                                    
                                    while (GameController.gameController.yesno == null) {}  // Waiting for respond
                                    if (GameController.gameController.yesno == true) {
                                        Platform.runLater(() -> {
                                            GameController.gameController.setCardsGridPane(UUPlayer.player.deck);
                                        });

                                        while (true) {
                                            // Open the cardsGridPane
                                            Platform.runLater(() -> {
                                                GameController.gameController.toggleCardsGridPane();
                                            });
                                            
                                            while (GameController.gameController.targetClick == null) {}
                                            
                                            if (GameController.gameController.selectedCard.getName().contains("Narwhal")) {
                                                // Close the cardsGridPane
                                                Platform.runLater(() -> {
                                                    GameController.gameController.toggleCardsGridPane();
                                                });

                                                // Effects
                                                UUPlayer.player.deck.remove(GameController.gameController.selectedCard);  // Remove the selected card from the deck
                                                UUPlayer.player.hand.get(index).add(GameController.gameController.selectedCard);  // Add it to the player's hand
                                                
                                                Collections.shuffle(UUPlayer.player.deck);  // Shuffle the deck

                                                break;  // Break the while loop
                                            } else
                                                // Close the cardsGridPane
                                                Platform.runLater(() -> {
                                                    GameController.gameController.toggleCardsGridPane();
                                                });
                                                
                                            GameController.gameController.closeInfoGroup();
                                        }
                                    }
                                } else
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("No valid target. The Great Narwhal effect is DISREGARDED.");
                                    });
                                
                                GameController.gameController.closeInfoGroup();
                                break;
                            case 328:  // "Unicorn on the Cob"
                                // DRAW 2 cards (DRAW as much as possible)
                                for (int i = 1; i <= 2; ++i)
                                    if (!UUPlayer.player.deck.isEmpty())
                                        UUPlayer.player.hand.get(index).add(UUPlayer.player.deck.remove(0));
                                       
                                // Broadcast hand update
                                UUPlayer.player.send(new CardPackage("HAND_UPDATE"));
                                while (!UUPlayer.player.receivedMessage.equals("HAND_UPDATE")) {}

                                // DISCARD a card (DISCARD as much as possible)
                                UUPlayer.player.send(new Actions(null, index, "Discard", actionId));
                                while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}

                                break;
                            case 329:  // - Check effects (related to 2 cards back to top of the deck) "Unicorn Oracle"
                                GameController.gameController.closeInfoGroup();
                                if (UUPlayer.player.deck.size() > 0) {  // If the deck ISN'T EMPTY {
                                    ArrayList<Card> deckTop3 = new ArrayList<Card>();

                                    for (int i = 0; i < 3; ++i)
                                        if (UUPlayer.player.deck.size() > i)
                                            deckTop3.add(UUPlayer.player.deck.get(i));
                                        
                                    Platform.runLater(() -> {
                                        GameController.gameController.setCardsGridPane(deckTop3);
                                    });

                                    while (true) {
                                        // Open the cardsGridPane
                                        Platform.runLater(() -> {
                                            GameController.gameController.toggleCardsGridPane();
                                        });
                                        
                                        while (GameController.gameController.targetClick == null) {}
                                        
                                        // Close the cardsGridPane
                                        Platform.runLater(() -> {
                                            GameController.gameController.toggleCardsGridPane();
                                        });

                                        // Effects
                                        UUPlayer.player.deck.remove(GameController.gameController.selectedCard);  // Remove the selected card from the deck
                                        UUPlayer.player.hand.get(index).add(GameController.gameController.selectedCard);  // Add it to the player's hand

                                        if (deckTop3.size() > 0) {
                                            int i = deckTop3.size();
                                            Collections.shuffle(UUPlayer.player.deck.subList(0, i));
                                        }
                                        
                                        break;  // Break the while loop
                                    }
                                } else
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Impossible action. Unicorn Oracle effect is DISREGARDED.");
                                    });
                                
                                GameController.gameController.closeInfoGroup();
                                break;
                            case 330:  // "Unicorn Phoenix"
                                break;
                            default:
                                break;
                        }
                        
                        break;  // Break the card type switch
                    case "Downgrade":
                        switch (card.getId()) {
                            case 501:  // "Barbed Wire"
                                UUPlayer.player.barbedWire = true;
                                break;
                            case 502:  // "Blinding Light"
                                UUPlayer.player.unicornCardsAreBasic = true;
                                break;
                            case 503:  // "Broken Stable"
                                UUPlayer.player.cantPlayUpgrade = true;
                                break;
                            case 505:  // "Pandamonium"
                                UUPlayer.player.pandas = true;
                                break;
                            case 507:  // "Slowdown"
                                UUPlayer.player.cantPlayNeighSlowdown = true;
                                break;
                            case 508:  // "Tiny Stable"
                                UUPlayer.player.tinyStable = true;
                                break;
                            default:
                                break;
                        }
                        
                        break;
                    case "Upgrade":
                        switch (card.getId()) {
                            case 608:  // "Yay"
                                UUPlayer.player.cantBeNeighd = true;  // Add the continuous effect to the player
                                break;
                            default:
                                break;
                        }
                        
                        break;
                    default:
                        break;
                }

                break;
            case "leave":
                removeFromStable(index, card);
                
                // Effects
                switch (card.getType()) {
                    case "Magical Unicorn":
                        switch (card.getId()) {
                            case 304:  // "Black Knight Unicorn"
                                UUPlayer.player.blackKnightUnicorn = false;  // Remove the continuous effect from the player
                                break;
                            case 309:  // "Ginormous Unicorn"
                                UUPlayer.player.cantPlayNeighGinormous = false;  // Remove the continuous effect from the player
                                break;
                            case 319:  // "Queen Bee Unicorn"
                                UUPlayer.player.basicCanEnterStable = -1;  // Remove the continuous effect from the player
                                break;
                            default:
                                break;
                        }

                        break;
                    case "Downgrade":
                        switch (card.getId()) {
                            case 501:  // "Barbed Wire"
                                UUPlayer.player.barbedWire = false;
                                break;
                            case 502:  // "Blinding Light"
                                UUPlayer.player.unicornCardsAreBasic = false;
                                break;
                            case 503:  // "Broken Stable"
                                UUPlayer.player.cantPlayUpgrade = false;
                                break;
                            case 505:  // "Pandamonium"
                                UUPlayer.player.pandas = false;
                                break;
                            case 507:  // "Slowdown"
                                UUPlayer.player.cantPlayNeighSlowdown = false;
                                break;
                            case 508:  // "Tiny Stable"
                                UUPlayer.player.tinyStable = false;
                                break;
                            default:
                                break;
                        }
                        
                        break;
                    case "Upgrade":
                        switch (card.getId()) {
                            case 608:  // "Yay"
                                UUPlayer.player.cantBeNeighd = false;  // Remove the continuous effect from the player
                                break;
                            default:
                                break;
                        }
                        
                        break;
                    default:
                        break;
                }

                break;
            case "Draw":  // For BOT effects
                if (!UUPlayer.player.deck.isEmpty())
                    UUPlayer.player.hand.get(index).add(UUPlayer.player.deck.remove(0));

                break;
            case "Discard":  // Discard a card
                int canDiscard = UUPlayer.player.hand.get(index).size();
                for (Card handCard : UUPlayer.player.hand.get(index))
                    if (handCard.isLocked())
                        --canDiscard;

                GameController.gameController.closeInfoGroup();
                if (canDiscard > 0) {
                    while (true) {  // To make sure the chosen card is VALID
                        // Announce
                        Platform.runLater(() -> {
                            GameController.gameController.setInfoGroup("View the card to be discarded & click Target");
                        });

                        while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                        Card discardedCardDiscard = GameController.gameController.selectedCard;

                        if (!discardedCardDiscard.isLocked()) {  // If the chosen card is VALID
                            UUPlayer.player.hand.get(index).remove(GameController.gameController.selectedCard);  // Remove the card from hand
                            UUPlayer.player.discardPile.add(GameController.gameController.selectedCard);  // Add the card to the discard pile

                            break;  // Break the while loop
                        } else  // If the chosen card is INVALID
                            // Announce
                            Platform.runLater(() -> {
                                GameController.gameController.setInfoGroup("Cannot DISCARD this card. Please select another card!");
                            });
                        
                        GameController.gameController.closeInfoGroup();
                    }
                }
                
                break;
            case "Sacrifice":  // Sacrifice a UNICORN card
                // First, check if the player's stable contains a SACRIFICABLE Unicorn card
                ArrayList<Card> sacrificableUnicornCards = new ArrayList<Card>();

                for (Card stableCard : UUPlayer.player.stable.get(index)) {
                    // If in the stable contains either "Pandanomium" -> NOT Sacrificable
                    if (stableCard.getId() == 505) {
                        sacrificableUnicornCards.clear();
                        break;
                    } else if (stableCard.getType().contains("Unicorn") && !stableCard.isLocked())
                        sacrificableUnicornCards.add(stableCard);
                }

                GameController.gameController.closeInfoGroup();
                if (!sacrificableUnicornCards.isEmpty())
                    while (true) {  // To make sure the chosen card is VALID
                        // Announce
                        Platform.runLater(() -> {
                            GameController.gameController.setInfoGroup("View the Unicorn card in your stable to be sacrificed & click Target");
                        });

                        while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                        Card sacrificedcard = GameController.gameController.selectedCard;

                        if (sacrificedcard.getType().contains("Unicorn") && !sacrificedcard.isLocked()) {  // If the chosen card is VALID
                            UUPlayer.player.receivedMessage = "";
                            UUPlayer.player.send(new Actions(GameController.gameController.selectedCard, index, "isSacrificed", actionId));
                            while (!UUPlayer.player.receivedMessage.equals(Integer.toString(actionId))) {}

                            break;  // Break the while loop
                        } else  // If the chosen card is INVALID
                            // Announce
                            Platform.runLater(() -> {
                                GameController.gameController.setInfoGroup("Your selected card is INVALID");
                            });
                        
                        GameController.gameController.closeInfoGroup();
                    }
                
                break;
            default:
                break;
        }

        --actionId;  // Return with the original actionId
        UUPlayer.player.send(new CardPackage(Integer.toString(actionId)));  // Broad cast the new data after the action has been handled
    }
}