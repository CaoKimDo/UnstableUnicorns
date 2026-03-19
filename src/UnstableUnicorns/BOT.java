package UnstableUnicorns;

import java.util.ArrayList;

import javafx.application.Platform;

// The BOT Effect chain
public class BOT {
    // First link: Conditional argument to be done after targeting process is completed
    private static ArrayList<Actions> condArgs = new ArrayList<Actions>();
    // Second link: Effect to be done after the first link is completed
    private static ArrayList<Actions> effects = new ArrayList<Actions>();
    // No. of cards in the deck that can be DRAWN
    private static int ableToDraw, ableToDiscard;

    public static void getBeginningCards() {
        // Reset the lists & set ableToDraw = deck.size()
        condArgs.clear();
        effects.clear();
        ableToDraw = UUPlayer.player.deck.size();
        ableToDiscard = UUPlayer.player.hand.get(GameController.gameController.playerIndex).size();
        
        // Get "beginning" card(s) & targeting
        for (Card card : UUPlayer.player.stable.get(GameController.gameController.playerIndex))
            if (card.getDescription().contains("beginning")) {
                UUPlayer.player.send(card);  // Set all players' largeCardImageView1 to show the card
                GameController.gameController.closeInfoGroup();
                targeting(card);  // Targeting
            }
            
        System.out.println(condArgs + "\n--------\n" + effects);  // Debug
        
        // Announces
        Platform.runLater(() -> {
            GameController.gameController.setInfoGroup("Beginning of Turn - Targeting is completed!");
        });
        
        UUPlayer.player.send(new CardPackage("BOT_TARGETING_END"));
    }

    public static void execute() {
        // First link
        for (Actions action : condArgs) {
            UUPlayer.player.receivedMessage = "";
            UUPlayer.player.send(action);
            while (!(UUPlayer.player.receivedMessage.equals(Integer.toString(action.actionId)))) {}
        }

        // Second link
        for (Actions action : effects) {
            UUPlayer.player.receivedMessage = "";
            UUPlayer.player.send(action);
            while (!(UUPlayer.player.receivedMessage.equals(Integer.toString(action.actionId)))) {}
        }

        // Unlock all cards - CHECK THIS!!!
        for (int i = 0; i < 4; ++i) {
            for (Card card : UUPlayer.player.stable.get(i))
                card.setLocked(false);
            for (Card card : UUPlayer.player.hand.get(i))
                card.setLocked(false);
        }
        for (Card card : UUPlayer.player.deck)
            card.setLocked(false);
        for (Card card : UUPlayer.player.discardPile)
            card.setLocked(false);
        for (Card card : UUPlayer.player.nursery)
            card.setLocked(false);

        // Announce
        Platform.runLater(() -> {
            GameController.gameController.setInfoGroup("Beginning of Turn phase is completed!");
        });

        if (UUPlayer.player.endTurn) {
            UUPlayer.player.endTurn = false;  // Reset
            UUPlayer.player.send(new CardPackage("END_TURN"));
        } else
            UUPlayer.player.send(new CardPackage("BOT_END"));
    }
    
    private static void targeting(Card beginningCard) {
        switch (beginningCard.getId()) {
            case 321:  // Rhinocorn: Requires a DESTROY of Unicorn card A & a change to endTurn
                // First, check if the stable contains Downgrade card "Blinding Light". If yes, return.
                if (UUPlayer.player.unicornCardsAreBasic)
                    return;

                // Check if other players' stable contains a DESTROYABLE Unicorn card
                ArrayList<Integer> destroyablePlayers = new ArrayList<Integer>();

                for (int i = 0; i < 4; ++i) {
                    ArrayList<Card> destroyableUnicornCards = new ArrayList<Card>();

                    if (i != GameController.gameController.playerIndex) {
                        for (Card card : UUPlayer.player.stable.get(i)) {
                            // If in the stable contains either "Pandanomium" or "Rainbow Aura" -> NOT Destroyable
                            if (card.getId() == 505 || card.getId() == 605) {
                                destroyableUnicornCards.clear();
                                break;
                            } else if (card.getType().contains("Unicorn") && !card.isLocked())
                                destroyableUnicornCards.add(card);
                        }

                        if (!destroyableUnicornCards.isEmpty())
                            destroyablePlayers.add(i);
                    }
                }
                
                if (!destroyablePlayers.isEmpty()) {  // If the destroyablePlayers list ISN'T EMPTY
                    // Announce
                    Platform.runLater(() -> {
                        GameController.gameController.setInfoGroup("Do you want to DESTROY a Unicorn card & immediately end your turn?");
                    });
                        
                    while (GameController.gameController.yesno == null) {}  // Waiting for respond
                    if (GameController.gameController.yesno == true)  // If "Yes"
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

                                    if (!destroyedCard.isLocked()) {  // If the chosen card is VALID
                                        destroyedCard.setLocked(true);  // Lock the card
                                        // "A DESTROY of the given Unicorn card" to condArgs
                                        condArgs.add(new Actions(destroyedCard, destroyedIndex, "isDestroyed", 0));
                                        // "endTurn = true"
                                        UUPlayer.player.endTurn = true;
                                        
                                        return;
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
                    else  // If "No"
                        return;
                } else {  // If the list is empty
                    Platform.runLater(() -> {
                        GameController.gameController.setInfoGroup("Impossible action. Rhinocorn is DISREGARDED in this turn.");
                    });

                    return;
                }
            case 506:  // Sadistic Ritual: Requires a SACRIFICE of Unicorn card B & a card in DECK to be DRAWN
                // First, check if the player's stable contains a SACRIFICABLE Unicorn card
                ArrayList<Card> sacrificableUnicornCards = new ArrayList<Card>();

                for (Card card : UUPlayer.player.stable.get(GameController.gameController.playerIndex)) {
                    // If in the stable contains either "Pandanomium" -> NOT Sacrificable
                    if (card.getId() == 505) {
                        sacrificableUnicornCards.clear();
                        break;
                    } else if (card.getType().contains("Unicorn") && !card.isLocked())
                        sacrificableUnicornCards.add(card);
                }

                if (!sacrificableUnicornCards.isEmpty())  // If there is a SACRIFICABLE Unicorn card
                    while (true) {  // Loop until a valid card has been selected
                        // Announce
                        Platform.runLater(() -> {
                            GameController.gameController.setInfoGroup("View the Unicorn card that you want to sacrifice & click Target");
                        });

                        while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                        Card sacrificedCard = GameController.gameController.selectedCard;

                        if (!sacrificedCard.isLocked()) {  // If the chosen card is VALID
                            sacrificedCard.setLocked(true);  // Lock the card
                            // "A SACRIFICE of the given Unicorn card" to condArgs
                            condArgs.add(new Actions(sacrificedCard, GameController.gameController.playerIndex, "isSacrificed", 0));
                            // "DRAW a card" to effects (If there is a card that can be drawn)
                            if (ableToDraw > 0) {
                                effects.add(new Actions(sacrificedCard, GameController.gameController.playerIndex, "Draw", 0));
                                --ableToDraw;  // ableToDraw - 1
                            }
                            
                            return;
                        } else  // If the chosen card is INVALID
                            // Announce
                            Platform.runLater(() -> {
                                GameController.gameController.setInfoGroup("Cannot SACRIFICE this card. Please select another Unicorn card!");
                            });

                        GameController.gameController.closeInfoGroup();
                    }
                else {
                    // Announce
                    Platform.runLater(() -> {
                        GameController.gameController.setInfoGroup("Impossible action. Sadistic Ritual is DISREGARDED in this turn.");
                    });

                    return;
                }
            case 601:  // Caffeine Overload: Requires a SACRIFICE of card C & 2 CARDS in DECK to be DRAWN
                // First, check if the player's stable contains a SACRIFICABLE card
                ArrayList<Card> sacrificableCards = new ArrayList<Card>();

                for (Card card : UUPlayer.player.stable.get(GameController.gameController.playerIndex))
                    if (!card.isLocked())
                        sacrificableCards.add(card);
                        
                if (!sacrificableCards.isEmpty()) {  // If there is a SACRIFICABLE card
                    // Announce
                    Platform.runLater(() -> {
                        GameController.gameController.setInfoGroup("Do you want to SACRIFICE a card, then DRAW 2 cards?");
                    });
                    
                    while (GameController.gameController.yesno == null) {}  // Waiting for respond
                    if (GameController.gameController.yesno == true)  // If "Yes"
                        while (true) {  // Loop until a valid card has been selected
                            // Announce
                            Platform.runLater(() -> {
                                GameController.gameController.setInfoGroup("View the card that you want to sacrifice & click Target");
                            });

                            while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                            Card sacrificedCard = GameController.gameController.selectedCard;

                            if (!sacrificedCard.isLocked()) {  // If the chosen card is VALID
                                sacrificedCard.setLocked(true);  // Lock the card
                                // "A SACRIFICE of the given card" to condArgs
                                condArgs.add(new Actions(sacrificedCard, GameController.gameController.playerIndex, "isSacrificed", 0));
                                // "DRAW 2 cards" to effects (If there are 2 cards that can be drawn)
                                if (ableToDraw > 1) {
                                    effects.add(new Actions(sacrificedCard, GameController.gameController.playerIndex, "Draw", 0));
                                    effects.add(new Actions(sacrificedCard, GameController.gameController.playerIndex, "Draw", 0));
                                    ableToDraw -= 2;  // ableToDraw - 2
                                } else if (ableToDraw > 0 && ableToDraw < 2) {
                                    effects.add(new Actions(sacrificedCard, GameController.gameController.playerIndex, "Draw", 0));
                                    ableToDraw -= 1;  // ableToDraw - 1
                                }
                                
                                return;
                            } else  // If the chosen card is INVALID
                                // Announce
                                Platform.runLater(() -> {
                                    GameController.gameController.setInfoGroup("Cannot SACRIFICE this card. Please select another card!");
                                });
                            
                            GameController.gameController.closeInfoGroup();
                        }
                    else  // If "No"
                        return;
                } else {
                    Platform.runLater(() -> {
                        GameController.gameController.setInfoGroup("Impossible action. Caffeine Overload is DISREGARDED in this turn.");
                    });

                    return;
                }
            case 602:  // Claw Machine: Requires a DISCARD of card D & a card in DECK to be DRAWN
                if (ableToDiscard > 0) {  // If there is a DISCARDABLE card
                    // Announce
                    Platform.runLater(() -> {
                        GameController.gameController.setInfoGroup("Do you want to DISCARD a card, then DRAW a card?");
                    });

                    while (GameController.gameController.yesno == null) {}
                    if (GameController.gameController.yesno == true)  // If "Yes"
                        while (true) {  // Loop until a valid card has been selected
                            // Announce
                            Platform.runLater(() -> {
                                GameController.gameController.setInfoGroup("View the card that you want to discard & click Target");
                            });

                            while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                            Card discardedCard = GameController.gameController.selectedCard;
                            
                            if (!discardedCard.isLocked()) {  // If the chosen card is VALID
                                discardedCard.setLocked(true);  // Lock the card
                                // "A DISCARD of the given card" to condArgs
                                condArgs.add(new Actions(discardedCard, GameController.gameController.playerIndex, "isDiscarded", 0));
                                --ableToDiscard;  // ableToDiscard - 1
                                // "DRAW a card" to effects (If there is a card that can be drawn)
                                if (ableToDraw > 0) {
                                    effects.add(new Actions(discardedCard, GameController.gameController.playerIndex, "Draw", 0));
                                    --ableToDraw;  // ableToDraw - 1
                                }
                                
                                GameController.gameController.closeInfoGroup();
                                return;
                            } else // If the chosen card is INVALID
                                Platform.runLater(() -> {
                                    GameController.gameController.setInfoGroup("Cannot DISCARD this card. Please select another card!");
                                });
                                
                            GameController.gameController.closeInfoGroup();
                        }
                    else  // If "No"
                        return;
                } else {
                    Platform.runLater(() -> {
                        GameController.gameController.setInfoGroup("Impossible action. Claw Machine is DISREGARDED in this turn.");
                    });

                    return;
                }
            case 603:  // Double Dutch
                UUPlayer.player.mayPlayTwo = true;
                return;
            case 604:  // Glitter Bomb: Requires a SACRIFICE of card E & a card EE to be DESTROYED
                // First, check if the player's stable contains a SACRIFICABLE card & other players' stable contains a DESTROYABLE card
                ArrayList<Card> sacrificableCards604 = new ArrayList<Card>();
                ArrayList<Integer> destroyablePlayers604 = new ArrayList<Integer>();

                for (Card card : UUPlayer.player.stable.get(GameController.gameController.playerIndex))
                    if (!card.isLocked())
                        sacrificableCards604.add(card);

                for (int i = 0; i < 4; ++i) {
                    ArrayList<Card> destroyableCards = new ArrayList<Card>();

                    if (i != GameController.gameController.playerIndex) {
                        boolean rainbowAura = false;

                        for (Card card : UUPlayer.player.stable.get(i)) {
                            // If in the stable contains "Rainbow Aura"
                            if (card.getId() == 605)
                                rainbowAura = true;
                                
                            if (!card.isLocked())
                                if ((card.getType().contains("Unicorn") && !rainbowAura) || !card.getType().contains("Unicorn"))
                                    destroyableCards.add(card);
                        }

                        if (!destroyableCards.isEmpty())
                            destroyablePlayers604.add(i);
                    }
                }
                
                if (!sacrificableCards604.isEmpty()) {
                    // Announce
                    Platform.runLater(() -> {
                        GameController.gameController.setInfoGroup("Do you want to SACRIFICE a card, then DESTROY a card?");
                    });

                    while (GameController.gameController.yesno == null) {}
                    if (GameController.gameController.yesno == true) {  // If "Yes"
                        while (true) {  // Loop until a valid card has been selected
                            Platform.runLater(() -> {
                                GameController.gameController.setInfoGroup("View the card that you want to sacrifice & click Target");
                            });

                            while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                            Card sacrificedCard = GameController.gameController.selectedCard;
                            
                            if (!sacrificedCard.isLocked()) {  // If the chosen card is VALID
                                sacrificedCard.setLocked(true);  // Lock the card
                                // "A SACRIFICE of the given card" to condArgs
                                condArgs.add(new Actions(sacrificedCard, GameController.gameController.playerIndex, "isSacrificed", 0));
                                
                                if (!destroyablePlayers604.isEmpty()) {
                                    GameController.gameController.closeInfoGroup();
                                    // Announce
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("DESTROY a card from which player? (Click on their name)");
                                    });
                                    
                                    while (GameController.gameController.targetedPlayer == -1) {}  // Waiting for respond
                                    int destroyedIndex = GameController.gameController.targetedPlayer;

                                    if (destroyablePlayers604.contains(destroyedIndex))  // If the player is in the list
                                        while (true) {  // Loop until a valid card has been selected
                                            // Announce
                                            Platform.runLater(() -> {
                                                GameController.gameController.setInfoGroup("View the card in the selected player's stable that you want to destroy & click Target");
                                            });
                
                                            while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                                            Card destroyedCard = GameController.gameController.selectedCard;
                                            
                                            if (!destroyedCard.isLocked()) {  // If the chosen card is VALID
                                                destroyedCard.setLocked(true);  // Lock the card
                                                // "The given card to be DESTROYED" to effects
                                                effects.add(new Actions(destroyedCard, destroyedIndex, "isDestroyed", 0));
                                                
                                                return;
                                            } else  // If the chosen card is INVALID
                                                // Announce
                                                Platform.runLater(() -> {
                                                    GameController.gameController.setInfoGroup("Cannot DESTROY this card. Please select another card!");
                                                });
                                                
                                            GameController.gameController.closeInfoGroup();
                                        }
                                    else {  // If not, again
                                        // Announce
                                        Platform.runLater(() -> {
                                            GameController.gameController.setInfoGroup("Please select another player!");
                                        });
                                        
                                        sacrificedCard.setLocked(false);  // Unlock the card
                                    }
                                }
                            } else  // If the chosen card is INVALID
                                // Announce
                                Platform.runLater(() -> {
                                    GameController.gameController.setInfoGroup("Cannot SACRIFICE this card. Please select another card!");
                                });
                                
                            GameController.gameController.closeInfoGroup();
                        }
                    } else  // If "No"
                        return;
                } else {
                    Platform.runLater(() -> {
                        GameController.gameController.setInfoGroup("Impossible action. Glitter Bomb is DISREGARDED in this turn.");
                    });

                    return;
                }
            case 606:  // Rainbow Lasso: Requires a DISCARD of 3 cards F, G, H & a Unicorn card FGH to be STOLEN
                // First, check if other players' stable contains a STEALABLE Unicorn card
                ArrayList<Integer> stealablePlayers = new ArrayList<Integer>();

                for (int i = 0; i < 4; ++i) {
                    ArrayList<Card> stealableUnicornCards = new ArrayList<Card>();

                    if (i != GameController.gameController.playerIndex) {
                        for (Card card : UUPlayer.player.stable.get(i)) {
                            // If in the stable contains "Pandanomium" -> NOT Stealable
                            if (card.getId() == 505) {
                                stealableUnicornCards.clear();
                                break;
                            } else if (card.getType().contains("Unicorn") && !card.isLocked())
                                stealableUnicornCards.add(card);
                        }

                        if (!stealableUnicornCards.isEmpty())
                            stealablePlayers.add(i);
                    }
                }

                if (ableToDiscard > 2) {  // If there are 3 DISCARDABLE cards
                    // Announce
                    Platform.runLater(() -> {
                        GameController.gameController.setInfoGroup("Do you want to DISCARD 3 cards, then STEAL a Unicorn card?");
                    });

                    while (GameController.gameController.yesno == null) {}
                    if (GameController.gameController.yesno == true) {  // If "Yes"
                        for (int i = 1; i <= 3; ++i) {
                            int discardedIndex = i;

                            while (true) {  // Loop until a valid card has been selected
                                // Announce
                                Platform.runLater(() -> {
                                    GameController.gameController.setInfoGroup("View the card No. " + discardedIndex + " that you want to discard & click Target");
                                });

                                while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                                Card discardedCard = GameController.gameController.selectedCard;
                                
                                if (!discardedCard.isLocked()) {  // If the chosen card is VALID
                                    discardedCard.setLocked(true);  // Lock the card
                                    // "A DISCARD of 3 given cards" to condArgs
                                    condArgs.add(new Actions(discardedCard, GameController.gameController.playerIndex, "isDiscarded", 0));
                                    -- ableToDiscard;  // ableToDiscard - 1
                                    
                                    break;
                                } else  // If the chosen card is VALID
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Cannot DISCARD this card. Please select another card!");
                                    });

                                GameController.gameController.closeInfoGroup();
                            }
                        }
                        
                        if (!stealablePlayers.isEmpty())
                            while (true) {  // Loop until a valid player & card has been selected
                                // Announce
                                Platform.runLater(() -> {
                                    GameController.gameController.setInfoGroup("STEAL a Unicorn card from which player? (Click on their name)");
                                });
                                
                                while (GameController.gameController.targetedPlayer == -1) {}  // Waiting for respond
                                int stolenIndex = GameController.gameController.targetedPlayer;
                                
                                if (stealablePlayers.contains(stolenIndex))
                                    while (true) {
                                        Platform.runLater(() -> {
                                            GameController.gameController.setInfoGroup("View the Unicorn card in the selected player's stable that you want to steal & click Target");
                                        });
            
                                        while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                                        Card stolenCard = GameController.gameController.selectedCard;
                                        
                                        if (!stolenCard.isLocked()) {
                                            stolenCard.setLocked(true);  // Lock the card
                                            // "The given Unicorn card to be STOLEN" to effects
                                            effects.add(new Actions(stolenCard, stolenIndex, "leave", 0));
                                            effects.add(new Actions(stolenCard, GameController.gameController.playerIndex, "enter", 0));
                                            
                                            return;
                                        } else {  // If the chosen card is INVALID, repeat
                                            Platform.runLater(() -> {
                                                GameController.gameController.setInfoGroup("Cannot STEAL this Unicorn card. Please select another card!");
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
                    } else  // If "No"
                        return;
                } else {
                    // Announce
                    Platform.runLater(() -> {
                        GameController.gameController.setInfoGroup("Impossible action. Rainbow Lasso is DISREGARDED in this turn.");
                    });

                    return;
                }
            case 607:  // Stable Artillery: Requires a DISCARD of 2 cards I, J & a Unicorn card IJ to be DESTROYED
                // First, check if other players' stable contains a DESTROYABLE Unicorn card
                ArrayList<Integer> destroyablePlayers607 = new ArrayList<Integer>();

                for (int i = 0; i < 4; ++i) {
                    ArrayList<Card> destroyableUnicornCards = new ArrayList<Card>();

                    if (i != GameController.gameController.playerIndex) {
                        for (Card card : UUPlayer.player.stable.get(i)) {
                            // If in the stable contains either "Pandanomium" or "Rainbow Aura" -> NOT Destroyable
                            if (card.getId() == 505 || card.getId() == 605) {
                                destroyableUnicornCards.clear();
                                break;
                            } else if (card.getType().contains("Unicorn") && !card.isLocked())
                                destroyableUnicornCards.add(card);
                        }

                        if (!destroyableUnicornCards.isEmpty())
                            destroyablePlayers607.add(i);
                    }
                }

                if (ableToDiscard > 1) {  // If there are 2 DISCARDABLE cards
                    // Announce
                    Platform.runLater(() -> {
                        GameController.gameController.setInfoGroup("Do you want to DISCARD 2 cards, then DESTROY a Unicorn card?");
                    });

                    while (GameController.gameController.yesno == null) {}
                    if (GameController.gameController.yesno == true) {  // If "Yes"
                        for (int i = 1; i <= 2; ++i) {
                            int discardedIndex = i;

                            while (true) {  // Loop until a valid card has been selected
                                // Announce
                                Platform.runLater(() -> {
                                    GameController.gameController.setInfoGroup("View the card No. " + discardedIndex + " that you want to discard & click Target");
                                });

                                while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                                Card discardedCard = GameController.gameController.selectedCard;
                                
                                if (!discardedCard.isLocked()) {  // If the chosen card is VALID
                                    discardedCard.setLocked(true);  // Lock the card
                                    // "A DISCARD of 3 given cards" to condArgs
                                    condArgs.add(new Actions(discardedCard, GameController.gameController.playerIndex, "isDiscarded", 0));
                                    -- ableToDiscard;  // ableToDiscard - 1
                                    
                                    break;
                                } else  // If the chosen card is VALID
                                    Platform.runLater(() -> {
                                        GameController.gameController.setInfoGroup("Cannot DISCARD this card. Please select another card!");
                                    });

                                GameController.gameController.closeInfoGroup();
                            }
                        }
                        
                        if (!destroyablePlayers607.isEmpty())
                            while (true) {  // Loop until a valid player & card has been selected
                                // Announce
                                Platform.runLater(() -> {
                                    GameController.gameController.setInfoGroup("DESTROY a Unicorn card from which player? (Click on their name)");
                                });
                                
                                while (GameController.gameController.targetedPlayer == -1) {}  // Waiting for respond
                                int destroyedIndex = GameController.gameController.targetedPlayer;
                                
                                if (destroyablePlayers607.contains(destroyedIndex))
                                    while (true) {
                                        Platform.runLater(() -> {
                                            GameController.gameController.setInfoGroup("View the Unicorn card in the selected player's stable that you want to destroy & click Target");
                                        });
            
                                        while (GameController.gameController.targetClick == null) {}  // Waiting for respond
                                        Card destroyedCard = GameController.gameController.selectedCard;
                                        
                                        if (!destroyedCard.isLocked()) {
                                            destroyedCard.setLocked(true);  // Lock the card
                                            // "The given Unicorn card to be DESTROYED" to effects
                                            effects.add(new Actions(destroyedCard, destroyedIndex, "isDestroyed", 0));
                                            
                                            return;
                                        } else {  // If the chosen card is INVALID, repeat
                                            Platform.runLater(() -> {
                                                GameController.gameController.setInfoGroup("Cannot DESTROY this Unicorn card. Please select another card!");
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
                    } else  // If "No"
                        return;
                } else {
                    Platform.runLater(() -> {
                        GameController.gameController.setInfoGroup("Impossible action. Stable Artillery is DISREGARDED in this turn.");
                    });

                    return;
                }
            default:
                return;
        }
    }
}