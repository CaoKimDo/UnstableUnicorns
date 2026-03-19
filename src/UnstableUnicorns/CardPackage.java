package UnstableUnicorns;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;

public class CardPackage implements Serializable {
    public String note;
    public ArrayList<Card> nursery, deck, discardPile;
    public ConcurrentHashMap<Integer, ArrayList<Card>> stable, hand;
    public int basicCanEnterStable;  // Queen Bee Unicorn card's effect

    public CardPackage(String note) {
        this.note = new String(note);
        nursery = new ArrayList<Card>(UUPlayer.player.nursery);
        deck = new ArrayList<Card>(UUPlayer.player.deck);
        discardPile = new ArrayList<Card>(UUPlayer.player.discardPile);

        stable = new ConcurrentHashMap<Integer, ArrayList<Card>>();
        hand = new ConcurrentHashMap<Integer, ArrayList<Card>>();
        for (int i = 0; i < 4; ++i) {
            stable.put(i, new ArrayList<Card>(UUPlayer.player.stable.get(i)));  // Deep copy
            hand.put(i, new ArrayList<Card>(UUPlayer.player.hand.get(i)));  // Deep copy
        }

        basicCanEnterStable = UUPlayer.player.basicCanEnterStable;
    }
}