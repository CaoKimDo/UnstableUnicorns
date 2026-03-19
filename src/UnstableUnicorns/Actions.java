package UnstableUnicorns;

import java.io.Serializable;

public class Actions implements Serializable{
    public Card card;
    public int index, actionId;
    public String action;
    
    public Actions(Card card, int index, String action, int actionId) {
        this.card = card;
        this.index = index;
        this.action = action;
        this.actionId = actionId;
    }
}