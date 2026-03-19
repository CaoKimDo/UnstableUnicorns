package UnstableUnicorns;

import java.util.ArrayList;
import java.util.Collections;

public class GameState {
    // Automatically load cards when the game starts
    private static ArrayList<Card> allCards = new ArrayList<Card>(CardLoader.loadCards());
    
    private static int players = 4, mostColors = 0, index;
    
    private static void waitForAllPlayers(String note) {
        boolean keepWaiting = true;
        while (keepWaiting) {
            keepWaiting = false;

            for (int i = 0; i < players; ++i)
                if (!UUPlayerHandler.playerList.get(i).getNote.equals(note) &&
                !UUPlayerHandler.playerList.get(i).getNote.equals("END_TURN") &&
                !UUPlayerHandler.playerList.get(i).getNote.equals("TAKE_ANOTHER_TURN")) {
                    keepWaiting = true;
                    break;
                }
        }
    }
    
    private static int winningCheck() {
        ArrayList<Integer> theTop = new ArrayList<Integer>();
        int[] totalUnicorns = new int[players];
        int theMostUnicorns = 0;

        // Get the total of Unicorn cards in all players' stable
        for (int i = 0; i < players; ++i) {
            int count = 0;

            for (Card card : UUPlayer.player.stable.get(i)) {
                if (card.getId() == 505) {
                    count = 0;
                    break;
                } else if (card.getId() / 100 < 4) {
                    ++count;

                    if (card.getId() == 309)  // If the player has Ginormous Unicorn, +1 more to count
                        ++count;
                }
            }

            totalUnicorns[i] = count;
            theMostUnicorns = Math.max(theMostUnicorns, count);
        }

        // Find the top players
        for (int i = 0; i < players; ++i)
            if (totalUnicorns[i] == theMostUnicorns)
                theTop.add(i);
                
        if (theMostUnicorns >= 7 || UUPlayer.player.deck.isEmpty()) {
            if (theTop.size() > 1) {
                ArrayList<Integer> theTopLettersCount = new ArrayList<Integer>();
                int[] totalLetters = new int[players];
                int theMostLetters = 0;

                for (int i : theTop) {
                    int count = 0;

                    for (Card card : UUPlayer.player.stable.get(i))
                        if (card.getId() / 100 < 4)
                            for (int charIndex = 0; charIndex < card.getName().length(); ++charIndex)
                                if (Character.isLetter(card.getName().charAt(charIndex)))
                                    ++count;
                    
                    totalLetters[i] = count;
                    theMostLetters = Math.max(theMostLetters, count);
                }

                // Find the top letters count
                for (int i : theTop)
                    if (totalLetters[i] == theMostLetters)
                        theTopLettersCount.add(i);

                if (theTopLettersCount.size() > 1)
                    return -2;
                else
                    return theTopLettersCount.get(0);
            } else
                return theTop.get(0);
        } else
            return -1;
    }
    
    // Initial steps
    public static void start() {
        // Create three piles: Discard pile, Deck pile with shuffled black cards, Nursery pile
        UUPlayer.player.discardPile = new ArrayList<Card>();
        UUPlayer.player.deck = new ArrayList<Card>(allCards.subList(13, 127));
        Collections.shuffle(UUPlayer.player.deck);  // Shuffle the deck
        UUPlayer.player.nursery = new ArrayList<Card>(allCards.subList(0, 13));

        // Deal 5 cards from the shuffled deck to each player
        for (int i = 0; i < players * 5; ++i) {
            Card card = UUPlayer.player.deck.remove(0);
            UUPlayer.player.hand.get(i % players).add(card);
        }

        // Let each player choose a Baby Unicorn card & place it in their stable
        for (int i = 0; i < players; ++i) {
            UUPlayerHandler.playerList.get(i).send(new CardPackage("Get a Baby Unicorn card"));
            
            // Extra step to find which player has the most colors
            while (!(UUPlayerHandler.playerList.get(i).receivedObj instanceof int)) {}  // Avoid error & wait a bit for the getTotalColors arrival
            System.out.println("[GameState] getTotalColors has arrived.");  // Debug
            if ((int) UUPlayerHandler.playerList.get(i).receivedObj > mostColors) {
                mostColors = (int) UUPlayerHandler.playerList.get(i).receivedObj;
                index = i;
            }

            // Wait for the Baby Unicorn card selection
            waitForAllPlayers(Integer.toString(i)); // Avoid error & wait a bit for the selected card to arrive
            System.out.println("[GameState] Selected Baby Unicorn card has arrived.");  // Debug
            System.out.println("[GameState] Player " + i + " updated stable: " + UUPlayer.player.stable.get(i));  // Debug
        }
        
        System.out.println("Beginner index: " + index);  // Debug

        /* Initial steps have been completed & the main game starts from here
        Players take turns until a player or some players reach the requiredUnicorns */
        while (winningCheck() == -1) {
            System.out.println("=== Player " + index + " turn ===");  // Debug
            
            // Beginning of Turn phase
            UUPlayerHandler.playerList.get(index).send("BOT_TARGETING");
            waitForAllPlayers("BOT_TARGETING_END");
            UUPlayerHandler.playerList.get(index).send("BOT_EXECUTE");
            waitForAllPlayers("BOT_END");
            
            if (winningCheck() != -1)
                break;
            else if (UUPlayerHandler.playerList.get(index).getNote.equals("END_TURN")) {
                for (int i = 0; i < players; ++i)
                    UUPlayerHandler.playerList.get(i).getNote = "";  // Reset
                    
                index = (index + 1) % players;  // Moving on to another player's turn
                continue;  // Skip the rest parts
            }

            // Draw phase
            UUPlayerHandler.playerList.get(index).send("DRAW");
            waitForAllPlayers("DRAW_END");

            // Action phase
            UUPlayerHandler.playerList.get(index).send("ACTION");
            waitForAllPlayers("ACTION_END");

            if (winningCheck() != -1)
                break;
            else if (UUPlayerHandler.playerList.get(index).getNote.equals("TAKE_ANOTHER_TURN")) {
                for (int i = 0; i < players; ++i)
                    UUPlayerHandler.playerList.get(i).getNote = "";  // Reset

                continue;  // The while loop will repeat with the same index value
            }
            
            // End of Turn phase
            UUPlayerHandler.playerList.get(index).send("EOT");
            waitForAllPlayers("EOT_END");

            index = (index + 1) % players;
        }

        UUPlayerHandler.playerList.get(0).broadcast(winningCheck());
    }
}