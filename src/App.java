import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.util.Duration;

// The window: settings and buttons on top, the map in the middle, numbers and the log on the right.
public class App extends Application {
    private static final int TILE = 18; // pixels per cell
    private final Rectangle[][] tiles = new Rectangle[Simulation.SIZE][Simulation.SIZE];
    private final Pane units = new Pane(); // unit markers drawn over the map
    private final Label stats = new Label();
    private final TextArea log = new TextArea();
    private final ComboBox<String> terrainBox = new ComboBox<>();
    private final ComboBox<String> stormBox = new ComboBox<>();
    private final RadioButton phase2 = new RadioButton("Phase 2 (firefighters)");
    private final TextField seedField = new TextField("101");
    private final Button playButton = new Button("Play");
    private final Timeline clock = new Timeline(new KeyFrame(Duration.millis(300), e -> stepOnce()));
    private Simulation sim;
    private int logShown; // log lines already in the text area

    public void start(Stage stage) {
        terrainBox.getItems().addAll(Forest.TERRAINS);
        terrainBox.setValue("PLAINS");
        stormBox.getItems().addAll("OFF", "AUTO", "TEST");
        stormBox.setValue("AUTO");
        RadioButton phase1 = new RadioButton("Phase 1 (no response)");
        ToggleGroup phases = new ToggleGroup();
        phase1.setToggleGroup(phases);
        phase2.setToggleGroup(phases);
        phase2.setSelected(true);
        seedField.setPrefColumnCount(5);
        Button newButton = new Button("New run");
        Button stepButton = new Button("Step");
        newButton.setOnAction(e -> newRun());
        playButton.setOnAction(e -> play(playButton.getText().equals("Play")));
        stepButton.setOnAction(e -> {
            play(false);
            stepOnce();
        });
        clock.setCycleCount(Animation.INDEFINITE);
        HBox controls = new HBox(8, new Label("Terrain"), terrainBox, new Label("Storm"), stormBox, phase1, phase2,
                new Label("Seed"), seedField, newButton, playButton, stepButton);
        controls.setAlignment(Pos.CENTER_LEFT);

        Pane board = new Pane();
        for (int r = 0; r < Simulation.SIZE; r++) {
            for (int c = 0; c < Simulation.SIZE; c++) {
                tiles[r][c] = new Rectangle(c * TILE, r * TILE, TILE - 1, TILE - 1);
                board.getChildren().add(tiles[r][c]);
            }
        }
        board.getChildren().add(units);
        board.setPrefSize(Simulation.SIZE * TILE, Simulation.SIZE * TILE);

        log.setEditable(false);
        log.setPrefWidth(430);
        VBox side = new VBox(8, stats, log);
        VBox.setVgrow(log, Priority.ALWAYS);
        BorderPane root = new BorderPane(board, controls, side, null, null);
        BorderPane.setMargin(board, new Insets(10, 10, 0, 0));
        BorderPane.setMargin(side, new Insets(10, 0, 0, 0));
        root.setPadding(new Insets(10));
        newRun();
        stage.setTitle("InfernoSIM Simple");
        stage.setScene(new Scene(root));
        stage.show();
    }

    private void newRun() {
        play(false);
        try {
            long seed = Long.parseLong(seedField.getText().trim());
            int terrain = terrainBox.getSelectionModel().getSelectedIndex();
            sim = new Simulation(phase2.isSelected() ? 2 : 1, seed, terrain, stormBox.getValue());
            log.setText(sim.settings() + "\n");
            logShown = 0;
            draw();
        } catch (NumberFormatException ex) {
            log.setText("The seed must be a whole number.\n");
        } catch (IllegalArgumentException ex) {
            log.setText(ex.getMessage() + "\n");
        }
    }

    private void play(boolean on) {
        playButton.setText(on ? "Pause" : "Play");
        if (on) {
            clock.play();
        } else {
            clock.stop();
        }
    }

    private void stepOnce() {
        if (sim == null || sim.isFinished()) {
            play(false);
            return;
        }
        sim.step();
        for (; logShown < sim.getLog().size(); logShown++) {
            log.appendText(sim.getLog().get(logShown) + "\n");
        }
        if (sim.isFinished()) {
            play(false);
            log.appendText("Run over: " + (sim.stopReason().equals("OUT") ? "the fire is out" : "time limit")
                    + " after " + sim.getMinute() + " minutes, " + sim.getAffected() + " cells affected.\n");
        }
        draw();
    }

    private void draw() {
        for (int r = 0; r < Simulation.SIZE; r++) {
            for (int c = 0; c < Simulation.SIZE; c++) {
                tiles[r][c].setFill(colour(sim.getForest().get(r, c)));
            }
        }
        units.getChildren().clear();
        String text = "Minute " + sim.getMinute() + "\nBurning " + sim.getActive() + "   Affected " + sim.getAffected()
                + "\nWeather " + sim.getWeather();
        Dispatcher d = sim.getDispatcher();
        if (d != null) {
            text += "\nWater reserve " + d.getWaterSupply() + "   Credits " + d.getBudget();
            for (Unit u : d.getUnits()) {
                text += "\n" + u + ": water " + u.getWater() + (u.getRow() < 0 ? ", at base" : "")
                        + (u.isRefilling() ? ", refilling" : "");
                if (u.getRow() >= 0) { // parked aircraft are off the map
                    Circle dot = new Circle(u.getCol() * TILE + TILE / 2.0, u.getRow() * TILE + TILE / 2.0, TILE / 2.0);
                    dot.setFill(u instanceof Aircraft ? Color.GOLD : Color.WHITE);
                    dot.setStroke(Color.BLACK);
                    Text id = new Text(u.getCol() * TILE + 5, u.getRow() * TILE + 13, "" + u.getId());
                    units.getChildren().addAll(dot, id);
                }
            }
        }
        stats.setText(text);
    }

    private static Color colour(Cell cell) {
        if (cell.getGround() == Cell.WATER) {
            return Color.web("#3b7dd8");
        } else if (cell.getGround() == Cell.ROCK) {
            return Color.web("#8c8c8c");
        } else if (cell.getState() == Cell.BURNING) {
            return Color.web("#ff5a00");
        } else if (cell.getState() == Cell.BURNED) {
            return Color.web("#3a2a20");
        } else if (cell.getState() == Cell.FIREBREAK) {
            return Color.web("#d2b48c");
        }
        String plant = cell.getPlant().name();
        Color green = plant.equals("Grass") ? Color.web("#a6d854") : plant.equals("Shrub") ? Color.web("#6b8e23")
                : plant.equals("Pine") ? Color.web("#2e6b30") : Color.web("#4f8f3a");
        return cell.getHeight() >= 2 ? green.darker() : green; // high ground is darker
    }
}
