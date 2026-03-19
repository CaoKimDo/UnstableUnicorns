package UnstableUnicorns;

import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;

public class CardLoader {
    public static ArrayList<Card> loadCards() {
        ArrayList<Card> cards = new ArrayList<Card>();
        JSONParser parser = new JSONParser();

        try {
            ClassLoader classLoader = CardLoader.class.getClassLoader();
            InputStreamReader reader = new InputStreamReader(classLoader.getResourceAsStream("resources/cards.json"));
            Object obj = parser.parse(reader);
            JSONArray cardArray = (JSONArray) obj;

            // Loop through each card in the array & create Card objects
            for (Object cardObj : cardArray) {
                JSONObject cardJson = (JSONObject) cardObj;

                int id = Integer.parseInt(cardJson.get("id").toString());
                String name = (String) cardJson.get("name");
                String type = (String) cardJson.get("type");
                String description = (String) cardJson.get("description");
                String cornerColor = (String) cardJson.get("cornerColor");
                int quantity = Integer.parseInt(cardJson.get("quantity").toString());
                String imagePath = (String) cardJson.get("imagePath");

                // Create Card object(s) & add it to the list
                for (int i = 0 ; i < quantity; ++i)
                    cards.add(new Card(id, name, type, description, cornerColor, imagePath));
            }
        } catch (IOException | ParseException e) {
            System.err.println("[CardLoader] Error when loading cards");
            e.printStackTrace();
        }

        return cards;
    }
}