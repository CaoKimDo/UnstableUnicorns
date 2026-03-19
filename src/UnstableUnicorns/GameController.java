package UnstableUnicorns;

import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.ResourceBundle;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.GridPane;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.stage.Stage;

public class GameController implements Initializable {
    public static GameController gameController = new GameController();
    private static HashMap<String, Image> imageCache = new HashMap<String, Image>();

    public volatile int playerIndex, targetedPlayer = -1;
    public volatile Boolean yesno = null, targetClick = null;
    public volatile Card selectedCard;
    
    private GridPane[] stable = new GridPane[4];
    private GridPane[] hand = new GridPane[4];

    private Parent root;
    private Scene scene;
    public Stage stage;  // This stage taks the one that was created in UU

    @FXML
    private AnchorPane backgroundAnchorPane;

    @FXML
    private ImageView deckImageView;

    @FXML
    private ImageView discardPileImageView;

    @FXML
    private ImageView largeCardImageView;

    @FXML
    private ImageView largeCardImageView1;

    @FXML
    private ImageView nurseryImageView;

    @FXML
    private GridPane cardsGridPane;

    @FXML
    private GridPane handGridPane0;

    @FXML
    private GridPane handGridPane1;

    @FXML
    private GridPane handGridPane2;

    @FXML
    private GridPane handGridPane3;

    @FXML
    private GridPane selectBabyUnicornGridPane;

    @FXML
    private GridPane stableGridPane0;

    @FXML
    private GridPane stableGridPane1;

    @FXML
    private GridPane stableGridPane2;

    @FXML
    private GridPane stableGridPane3;

    @FXML
    private ScrollPane cardsScrollPane;

    @FXML
    private ScrollPane scrollPane0;

    @FXML
    private ScrollPane scrollPane1;

    @FXML
    private ScrollPane scrollPane2;

    @FXML
    private ScrollPane scrollPane3;

    @FXML
    private Group infoGroup;
    
    @FXML
    private TextFlow textFlow;

    @FXML
    private Text nameText0;

    @FXML
    private Text nameText1;

    @FXML
    private Text nameText2;

    @FXML
    private Text nameText3;
    
    @FXML
    private Text text;

    @FXML
    private Button yesButton;

    @FXML
    private Button noButton;

    @FXML
    private Button targetButton;
    
    @FXML
    public void viewHandMouseClicked0(ActionEvent event) {
        handGridPane0.setVisible(!handGridPane0.isVisible());
    }

    @FXML
    public void viewHandMouseClicked1(ActionEvent event) {
        handGridPane1.setVisible(!handGridPane1.isVisible());
    }

    @FXML
    public void viewHandMouseClicked2(ActionEvent event) {
        handGridPane2.setVisible(!handGridPane2.isVisible());
    }

    @FXML
    public void viewHandMouseClicked3(ActionEvent event) {
        handGridPane3.setVisible(!handGridPane3.isVisible());
    }

    @FXML
    public void yesButtonAction(ActionEvent event) {
        yesno = true;
        infoGroup.setVisible(false);
    }

    @FXML
    public void noButtonAction(ActionEvent event) {
        yesno = false;
        infoGroup.setVisible(false);
    }

    @FXML
    public void targetButtonAction(ActionEvent event) {
        targetClick = true;
    }

    private Image getCachedImage(String imagePath) {
        if (imageCache.containsKey(imagePath))
            return imageCache.get(imagePath);
        else {
            Image image = new Image(imagePath);
            imageCache.put(imagePath, image);
            return image;
        }
    }

    public void largeView(Card card) {
        selectedCard = card;
        largeCardImageView.setImage(getCachedImage(card.getImagePath()));
    }

    public void largeView1(Card card) {
        largeCardImageView1.setImage(getCachedImage(card.getImagePath()));
    }
    
    public void setInfoGroup(String info) {
        yesno = null;  // Reset yesno & waiting for respond
        targetClick = null;  // Reset targetClick
        targetedPlayer = -1;  // Reset targetedPlayer
        text.setText(info);
        infoGroup.setVisible(true);
    }

    public void closeInfoGroup() {
        yesno = null;
        targetClick = null;
        targetedPlayer = -1;
        infoGroup.setVisible(false);
    }

    // Clears the specified GridPane & disposes of all ImageView resources
    public void clearGridPane(GridPane gridPane) {
        for (Node node : gridPane.getChildren())
            if (node instanceof ImageView) {
                ImageView imageView = (ImageView) node;
                
                if (imageView.getImage() != null)
                    imageView.getImage().cancel();  // Cancel any ongoing image loading (if applicable)
                    
                imageView.setImage(null);  // Release the image reference
            }
            
        gridPane.getChildren().clear();  // Remove all nodes from the GridPane
    }

    public void toggleCardsGridPane() {
        cardsScrollPane.setVisible(!cardsScrollPane.isVisible());
    }

    @SuppressWarnings("unused")
    public void setCardsGridPane(ArrayList<Card> cards) {
        yesno = null;  // Reset yesno & waiting for respond
        targetClick = null;  // Reset targetClick
        targetedPlayer = -1;  // Reset targetedPlayer
        
        clearGridPane(cardsGridPane);

        for (int i = 0; i < cards.size(); ++i) {
            Card card = cards.get(i);
            ImageView iv = new ImageView(getCachedImage(card.getImagePath()));
            iv.setFitWidth(240);
            iv.setFitHeight(335.2);
            iv.setOnMouseClicked(event -> largeView(card));

            cardsGridPane.add(iv, i % 6, i / 6);
        }
        
        System.out.println("[GameController] sASC");  // Debug
    }

    public void setThreePiles() {
        if (!UUPlayer.player.nursery.isEmpty())
            nurseryImageView.setImage(getCachedImage(UUPlayer.player.nursery.get(UUPlayer.player.nursery.size() - 1).getImagePath()));
        else
            nurseryImageView.setImage(null);
        if (!UUPlayer.player.discardPile.isEmpty())
            discardPileImageView.setImage(getCachedImage(UUPlayer.player.discardPile.get(UUPlayer.player.discardPile.size() - 1).getImagePath()));
        else
            discardPileImageView.setImage(null);
        System.out.println("[GameController] sTP");  // Debug
    }
    
    @SuppressWarnings("unused")
    public void setHandGridPanes() {
        // Check for Downgrade card "Nanny Cam"
        int nannyCamIndex = -1;
        for (int i = 0; i < 4; ++i)
            for (Card card : UUPlayer.player.stable.get(i))
                if (card.getId() == 504) {
                    nannyCamIndex = i;
                    break;
                }

        for (int i = 0 ; i < 4; ++i) {
            int trueIndex = (GameController.gameController.playerIndex + i) % 4;
            clearGridPane(hand[trueIndex]);  // Clear old data
            
            for (int j = 0; j < UUPlayer.player.hand.get(trueIndex).size(); ++j) {
                ImageView iv = new ImageView();
                
                if (trueIndex == GameController.gameController.playerIndex || trueIndex == nannyCamIndex) {
                    Card card = UUPlayer.player.hand.get(trueIndex).get(j);
                    iv = new ImageView(getCachedImage(card.getImagePath()));
                    iv.setOnMouseClicked(event -> largeView(card));
                } else {
                    int cardIndex = j;
                    iv = new ImageView(getCachedImage("resources/images/800.png"));
                    iv.setOnMouseClicked(event -> {
                        selectedCard = UUPlayer.player.hand.get(trueIndex).get(cardIndex);
                        largeCardImageView.setImage(getCachedImage("resources/images/800.png"));
                    });
                }
                
                iv.setFitWidth(240);
                iv.setFitHeight(335.2);

                hand[trueIndex].add(iv, j % 6, j / 6);
            }
        }
        
        UUPlayer.player.send(UUPlayer.player.note);
        System.out.println("[GameController] sHGP");  // Debug
    }
    
    public void setStableGridPanes() {
        for (int i = 0; i < 4; ++i) {
            clearGridPane(stable[i]);  // Clear old data
            
            int unicornCardsCol = -1, upDownCardsCol = -1;  // Set starting column indices for 2 rows
            for (Card card : UUPlayer.player.stable.get(i)) {
                if (card.getId() / 100 < 4) {
                    ++unicornCardsCol;
                    stable[i].add(getIV(card), unicornCardsCol, 0);
                } else {
                    ++upDownCardsCol;
                    stable[i].add(getIV(card), upDownCardsCol, 1);
                }
            }
        }
        System.out.println("[GameController] sSGP");  // Debug
    }
    
    @SuppressWarnings("unused")
    public ImageView getIV(Card card) {
        ImageView iv = new ImageView(getCachedImage(card.getImagePath()));
        iv.setFitWidth(75);
        iv.setFitHeight(104.75);
        iv.setOnMouseClicked(event -> largeView(card));
        return iv;
    }

    @SuppressWarnings("unused")
    public void getABabyUnicorn() {
        selectBabyUnicornGridPane.setVisible(true);
        selectBabyUnicornGridPane.setStyle("-fx-background-color:rgb(237, 220, 195); -fx-border-color: blue; -fx-border-width: 2px");
        clearGridPane(selectBabyUnicornGridPane);

        for (int i = 0; i < UUPlayer.player.nursery.size(); ++i) {
            String imagePath = UUPlayer.player.nursery.get(i).getImagePath();

            ImageView iv = new ImageView(getCachedImage(imagePath));
            iv.setFitWidth(240);
            iv.setFitHeight(335.2);
            iv.setOnMouseClicked(event -> selectAndClose(imagePath));

            selectBabyUnicornGridPane.add(iv, i % 6, i / 6);
        }
        System.out.println("[GameController] gABU");  // Debug
    }

    public void selectAndClose(String imagePath) {
        System.out.println("[GameController] Selected card's imagePath: " + imagePath);  // Debug
        selectBabyUnicornGridPane.setVisible(false);
        
        for (Card card : UUPlayer.player.nursery) {
            if (card.getImagePath().equals(imagePath)) {
                UUPlayer.player.nursery.remove(card);
                UUPlayer.player.stable.get(playerIndex).add(card);
                UUPlayer.player.send(new CardPackage(Integer.toString(playerIndex)));
                break;
            }
        }
    }
    
    public void start() throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/resources/fxml/Game.fxml"));
        root = loader.load();
        gameController = loader.getController();
        
        scene = new Scene(root);

        stage.setScene(scene);
        //stage.setFullScreen(true);
        stage.show();
    }

    @SuppressWarnings("unused")
    @Override  // Player & stableGridPanes indexing
    public void initialize(URL location, ResourceBundle resources) {
        for (int i = 0; i < 4; ++i)
            if (UUPlayer.playerNamesList.get(i).equals(UUPlayer.player.getName())) {
                playerIndex = i;  // Set the player's index

                int truei0 = i % 4, truei1 = (i + 1) % 4, truei2 = (i + 2) % 4, truei3 = (i + 3) % 4;

                // Referencing & mapping the 4 stableGridPanes, handGridPanes & nameTexts
                stable[truei0] = stableGridPane0;
                stable[truei1] = stableGridPane1;
                stable[truei2] = stableGridPane2;
                stable[truei3] = stableGridPane3;
                hand[truei0] = handGridPane0;
                hand[truei1] = handGridPane1;
                hand[truei2] = handGridPane2;
                hand[truei3] = handGridPane3;
                nameText0.setText(UUPlayer.playerNamesList.get(truei0));
                nameText1.setText(UUPlayer.playerNamesList.get(truei1));
                nameText2.setText(UUPlayer.playerNamesList.get(truei2));
                nameText3.setText(UUPlayer.playerNamesList.get(truei3));
                
                // Set styles
                hand[truei0].setStyle("-fx-background-color: #f1c27d; -fx-border-color: black; -fx-border-width: 2px");
                hand[truei1].setStyle("-fx-background-color:rgb(169, 160, 148); -fx-border-color: black; -fx-border-width: 2px");
                hand[truei2].setStyle("-fx-background-color:rgb(169, 160, 148); -fx-border-color: black; -fx-border-width: 2px");
                hand[truei3].setStyle("-fx-background-color:rgb(169, 160, 148); -fx-border-color: black; -fx-border-width: 2px");
                cardsGridPane.setStyle("-fx-background-color:rgb(27, 65, 64); -fx-border-color: black; -fx-border-width: 2px");
                textFlow.setStyle("-fx-background-color:rgb(161, 205, 235); -fx-border-color: brown; -fx-border-width: 5px");
                yesButton.setStyle("-fx-background-color:rgb(167, 229, 167); -fx-border-color: black; -fx-border-width: 2px; -fx-border-radius: 5px; -fx-background-radius: 5px");
                noButton.setStyle("-fx-background-color:rgb(229, 167, 167); -fx-border-color: black; -fx-border-width: 2px; -fx-border-radius: 5px; -fx-background-radius: 5px");
                targetButton.setStyle("-fx-background-color:rgb(255, 241, 47); -fx-border-color: black; -fx-border-width: 1px; -fx-border-radius: 5px; -fx-background-radius: 5px");
                
                // Add click listeners to backgroundAnchorPane, largeCardImageView & 4 nameTexts
                backgroundAnchorPane.setOnMouseClicked(event -> {
                    if (event.getTarget() == backgroundAnchorPane) {
                        handGridPane0.setVisible(false);
                        handGridPane1.setVisible(false);
                        handGridPane2.setVisible(false);
                        handGridPane3.setVisible(false);
                        yesno = null;  // Reset yesno & waiting for respond
                        targetClick = null;  // Reset targetClick
                        targetedPlayer = -1;  // Reset targetedPlayer
                    }
                });
                largeCardImageView.setOnMouseClicked(event -> {
                    largeCardImageView.setImage(getCachedImage("resources/images/Rules.png"));
                });
                nameText0.setOnMouseClicked(event -> targetedPlayer = truei0);
                nameText1.setOnMouseClicked(event -> targetedPlayer = truei1);
                nameText2.setOnMouseClicked(event -> targetedPlayer = truei2);
                nameText3.setOnMouseClicked(event -> targetedPlayer = truei3);

                break;
            }
    }
}