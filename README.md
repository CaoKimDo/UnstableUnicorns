# Unstable Unicorns Game

A Java-based digital implementation of the Unstable Unicorns card game with multiplayer networking capabilities. Built with JavaFX for the graphical user interface.

## Overview

Unstable Unicorns is a strategic card game where players compete to build stable unicorn armies. This project implements the core game mechanics including card effects, and networking for multiplayer gameplay.

## Features

- **Multiplayer Networking**: Host and join game sessions over a network
- **Card System**: Dynamic card loading from JSON with complex effects and interactions
- **Game UI**: JavaFX-based graphical interface with FXML layouts
- **Card Effects**: 
  - Action handling (Sacrifice, Destroy, Discard, Draw, Steal, Enter, Leave)
  - Special card mechanics (Neigh system, magical upgrades, downgrades)
  - Effect chains for card interactions
- **Player Management**: Support for up to 4 players per game

## Prerequisites

- **Java**: JDK 11 or higher
- **JavaFX**: Version 23.0.2 (included in project)
- **Network**: For multiplayer features (requires host and port configuration)

## Project Structure

```
UnstableUnicorns/
├── src/
│   ├── UnstableUnicorns/          # Main source code
│   │   ├── Launch.java            # Application entry point
│   │   ├── GameController.java    # Main game logic controller
│   │   ├── Card.java              # Card model
│   │   ├── CardLoader.java        # JSON card loader
│   │   ├── CardPackage.java       # Card collection management
│   │   ├── UUServer.java          # Server for multiplayer
│   │   ├── UUPlayer.java          # Player model
│   │   ├── UUPlayerHandler.java   # Player communication
│   │   ├── BOT.java               # AI bot logic
│   │   ├── Actions.java           # Card actions
│   │   ├── HandleActions.java     # Action handler
│   │   ├── GameState.java         # Game state management
│   │   ├── GameState.java         # Game state management
│   │   └── Controllers/           # UI Controllers
│   │       ├── MainMenuController.java
│   │       ├── HostController.java
│   │       ├── JoinController.java
│   │       ├── GameController.java
│   │       ├── PlayerWaitingController.java
│   │       └── WaitingController.java
│   └── resources/
│       ├── cards.json             # Card definitions
│       ├── fxml/                  # UI layouts
│       │   ├── Main menu.fxml
│       │   ├── Host menu.fxml
│       │   ├── Join menu.fxml
│       │   ├── Game.fxml
│       │   ├── Player Waiting.fxml
│       │   └── Waiting.fxml
│       └── images/                # Game graphics
├── javafx-sdk-23.0.2/             # JavaFX library
└── bin/                           # Compiled output
```

## Running the Application

### Option 1: From IDE
1. Open the project in your Java IDE (IntelliJ IDEA, Eclipse, NetBeans)
2. Configure JavaFX library path to `javafx-sdk-23.0.2/lib`
3. Run `Launch.java` as the main class

### Option 2: From Command Line
```bash
# Compile
javac -d bin --module-path javafx-sdk-23.0.2/lib --add-modules javafx.controls,javafx.fxml src/UnstableUnicorns/*.java

# Run
java --module-path javafx-sdk-23.0.2/lib --add-modules javafx.controls,javafx.fxml -cp bin UnstableUnicorns.Launch
```

## Game Modes

### Main Menu
- **Host Game**: Create a new game server and wait for players to join
- **Join Game**: Connect to an existing game server

## Game Mechanics

### Card Actions
- **SACRIFICE**: Move unicorn from stable to discard pile
- **DESTROY**: Remove unicorn card from stable
- **DISCARD**: Move card from hand to discard pile
- **DRAW**: Draw card from deck to hand
- **STEAL**: Move opponent's unicorn to your stable
- **ENTER**: Play a unicorn card into your stable
- **LEAVE**: Unicorn leaves the stable

### Special Mechanics
- **Neigh System**: Players can respond to card plays
- **Magical Unicorns**: Special upgrade cards
- **Enchantments**: Downgrade cards that affect stable
- **BOT Effects**: Special cards with unique interactions:
  - **Rhinocorn**: Destroy unicorn at turn start, then end turn
  - **Sadistic Ritual**: Sacrifice unicorn, draw card
  - **Caffeine Overload**: Optional sacrifice for 2 card draw
  - **Glitter Bomb**: Sacrifice to destroy target card
  - **Stabby the Unicorn**: Destroy unicorn when sacrificed/destroyed
  - **...**

## Configuration

### Server Settings
- **Hand Limit**: Maximum cards allowed in hand (configurable)
- **Number of Players**: Up to 4 players per game
- **Port**: Custom network port for server connection

### Cards
Cards are loaded from `resources/cards.json` with the following properties:
- ID, Name, Type, Description
- Corner Color (card category)
- Image Path
- Card Effects and Targeting

## Game Flow

1. **Initialization**: Load cards from JSON and setup game state
2. **Player Connection**: Players establish server connection
3. **Game Start**: All players ready, game begins
4. **Turn Sequence**:
   - Active player plays cards
   - Other players can Neigh (respond)
   - Effects resolved
   - Turn passes to next player
5. **Win Condition**: First player to build a stable of 7 unicorns wins

## Networking

- Uses Java Sockets for client-server communication
- Supports serializable game objects
- Real-time player communication
- Automatic player disconnection handling

## Development Notes

- **Serialization**: Game objects implement `Serializable` for network transmission
- **MVC Pattern**: Separation between model (game logic) and view (JavaFX controllers)
- **Event-Driven**: Card effects trigger based on game events
- **Modular Design**: Each component (Server, Player, Card, Actions) is independent

## Author

Created as part of Object-Oriented Programming in Java course work.

## License

Educational project.

---

**Note**: This is an educational implementation. Game rules and card effects should match the official Unstable Unicorns card game.
