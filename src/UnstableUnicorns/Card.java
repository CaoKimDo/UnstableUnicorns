package UnstableUnicorns;

import java.io.Serializable;

public class Card implements Serializable {
    private int id;
    private String name, type, description, cornerColor, imagePath;
    private boolean locked;

    // Constructor
    public Card(int id, String name, String type, String description, String cornerColor, String imagePath) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.description = description;
        this.cornerColor = cornerColor;
        this.imagePath = imagePath;
        this.locked = false;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getType() {
        return type;
    }

    public String getDescription() {
        return description;
    }

    public String getCornerColor() {
        return cornerColor;
    }

    public String getImagePath() {
        return imagePath;
    }

    // For debug
    public String getInfo() {
        return "Card{" +
               "id=" + id +
               ", name='" + name + '\'' +
               ", type='" + type + '\'' +
               ", description='" + description + '\'' +
               ", cornerColor='" + cornerColor + '\'' +
               ", imagePath='" + imagePath + '\'' +
               '}';
    }

    public boolean isLocked() {
        return locked;
    }
    
    public void setLocked(boolean locked) {
        this.locked = locked;
    }
}