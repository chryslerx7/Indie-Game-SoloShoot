package application;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

public class GameStage {
    public static final int WINDOW_HEIGHT = 600;
    public static final int WINDOW_WIDTH  = 800;
    private Scene scene;
    private Stage stage;
    private Group root;
    private Canvas canvas;
    private GraphicsContext gc;
    private GameTimer gametimer;

    public GameStage() {
        this.root   = new Group();
        this.scene  = new Scene(root, WINDOW_WIDTH, WINDOW_HEIGHT, Color.CADETBLUE);
        this.canvas = new Canvas(WINDOW_WIDTH, WINDOW_HEIGHT);
        this.gc     = canvas.getGraphicsContext2D();
    }

    public void setStage(Stage stage) {
        this.stage = stage;
        this.root.getChildren().add(canvas);
        this.stage.setTitle("Eldoria");
        this.stage.setScene(this.scene);
        this.stage.setResizable(false);

        // ✅ Load background safely
        Image background = null;
        try {
            var stream = getClass().getResourceAsStream("/InGameBackground.png");
            if (stream != null) {
                background = new Image(stream);
            } else {
                System.out.println("Warning: InGameBackground.png not found.");
            }
        } catch (Exception e) {
            System.out.println("Warning: Failed to load background. " + e.getMessage());
        }

        // ✅ Create GameTimer with stage reference for menu navigation
        this.gametimer = new GameTimer(gc, scene, background, stage);
        this.gametimer.start();
        this.stage.show();
        this.root.requestFocus();
    }
}