package application;

import javafx.animation.FadeTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Line;
import javafx.stage.Stage;
import javafx.util.Duration;

public class MainMenu {

    private final Stage primaryStage;

    // ── Image paths ───────────────────────────────────────────────────────────
    private static final String IMG_BG           = "/MainMenu.png";
    private static final String IMG_NEW_GAME     = "/NewGameButton.png";
    private static final String IMG_INSTRUCTIONS = "/InstructionButton.png";
    private static final String IMG_CREDITS      = "/CreditsButton.png";
    private static final String IMG_EXIT         = "/ExitButton.png";
    private static final String IMG_ABOUT_WIN    = "/AboutWindow.png";
    private static final String IMG_INSTR_WIN    = "/InstructionsWindow.png";

    // Scene dimensions
    private static final double W = 800;
    private static final double H = 600;

    public MainMenu(Stage primaryStage) {
        this.primaryStage = primaryStage;
    }

    public Scene createScene() {
        StackPane root = new StackPane();

        // ── Layer 1: Main Menu view ───────────────────────────────────────────
        StackPane mainView = buildMainView(root);

        // ── Layer 2: About view ───────────────────────────────────────────────
        StackPane aboutView = buildAboutView(mainView);
        aboutView.setVisible(false);

        // ── Layer 3: Instructions view ────────────────────────────────────────
        StackPane instrView = buildInstructionsView(mainView);
        instrView.setVisible(false);

        // Wire up buttons in main view
        Button btnCredits = (Button) mainView.lookup("#btnCredits");
        Button btnInstr   = (Button) mainView.lookup("#btnInstr");

        btnCredits.setOnAction(e -> switchView(mainView, aboutView));
        btnInstr.setOnAction(e  -> switchView(mainView, instrView));

        root.getChildren().addAll(mainView, aboutView, instrView);

        // Fade in on load
        FadeTransition fadeIn = new FadeTransition(Duration.millis(800), root);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);
        fadeIn.play();

        return new Scene(root, W, H);
    }

    // ── Build the main menu view ──────────────────────────────────────────────
    private StackPane buildMainView(StackPane root) {
        StackPane view = new StackPane();

        // Background
        ImageView bg = loadImageView(IMG_BG, W, H);
        view.getChildren().add(bg);

        // Buttons VBox
        VBox buttons = new VBox(12);
        buttons.setAlignment(Pos.CENTER);
        StackPane.setAlignment(buttons, Pos.CENTER);
        buttons.setTranslateY(60);

        Button btnStart  = createImageButton(IMG_NEW_GAME,     200, 60);
        Button btnInstr  = createImageButton(IMG_INSTRUCTIONS, 350, 65);
        Button btnCredit = createImageButton(IMG_CREDITS,      200, 50);
        Button btnExit   = createImageButton(IMG_EXIT,         200, 50);

        btnCredit.setId("btnCredits");
        btnInstr.setId("btnInstr");

        btnStart.setOnAction(e -> {
            GameStage gameStage = new GameStage();
            gameStage.setStage(primaryStage);
        });
        btnExit.setOnAction(e -> showExitConfirm(root));

        buttons.getChildren().addAll(btnStart, btnInstr, btnCredit, btnExit);
        view.getChildren().add(buttons);

        return view;
    }

    // ── Build the Instructions view ───────────────────────────────────────────
    private StackPane buildInstructionsView(StackPane mainView) {
        StackPane view = new StackPane();

        ImageView windowBg = loadImageView(IMG_INSTR_WIN, W, H);
        view.getChildren().add(windowBg);

        // Content
        VBox content = new VBox(14);
        content.setAlignment(Pos.CENTER);
        content.setMaxWidth(420);
        StackPane.setAlignment(content, Pos.CENTER);

        Label title = makeContentTitle("HOW TO PLAY");

        String[][] controls = {
            { "Move",  "W  A  S  D"       },
            { "Aim",   "Mouse Panning"    },
            { "Shoot", "Space"             },
            { "Dash",  "Shift"             },
        };

        VBox rows = new VBox(10);
        rows.setAlignment(Pos.CENTER);

        for (String[] row : controls) {
            HBox line = new HBox();
            line.setAlignment(Pos.CENTER);
            line.setMaxWidth(360);

            Label action = new Label(row[0]);
            action.setMinWidth(150);
            action.setStyle(
                "-fx-text-fill: #e8c87a;" +
                "-fx-font-family: Georgia;" +
                "-fx-font-size: 13px;" +
                "-fx-font-weight: bold;"
            );

            Label sep = new Label(":");
            sep.setStyle(
                "-fx-text-fill: #9e8a6b;" +
                "-fx-font-family: Georgia;" +
                "-fx-font-size: 13px;"
            );
            sep.setMinWidth(16);

            Label key = new Label(row[1]);
            key.setStyle(
                "-fx-text-fill: #c8b88a;" +
                "-fx-font-family: Georgia;" +
                "-fx-font-size: 13px;"
            );

            line.getChildren().addAll(action, sep, key);
            rows.getChildren().add(line);
        }

        content.getChildren().addAll(title, rows);
        view.getChildren().add(content);

        // Back button
        view.getChildren().add(buildBackButton(view, mainView));
        return view;
    }

    // ── Build the About / Credits view ────────────────────────────────────────
    private StackPane buildAboutView(StackPane mainView) {
        StackPane view = new StackPane();

        ImageView windowBg = loadImageView(IMG_ABOUT_WIN, W, H);
        view.getChildren().add(windowBg);

        // ── Scrollable content ────────────────────────────────────────────────
        VBox content = new VBox(18);
        content.setAlignment(Pos.CENTER);
        content.setMaxWidth(440);
        content.setPadding(new Insets(10, 10, 10, 10));

        // ── About section ─────────────────────────────────────────────────────
        Label aboutTitle = makeContentTitle("ABOUT");

        Label aboutBody = new Label(
            "This game is inspired by the anime and web novel Solo Leveling. " +
            "Join and play into a world of shadows as you make your journey into a " +
            "2 dimensional game. Fighting into an endless level full of shadows, " +
            "summon an army of undead soldiers known as \"Shadows\". Prove that you " +
            "are a worthy disciple of the Shadow Monarch. From the minions into the " +
            "final boss, gameplay gradually intensifies until you fall or Arise — " +
            "proving that you are the only worthy disciple of the Shadow Monarch."
        );
        aboutBody.setStyle(
            "-fx-text-fill: #c8b88a;" +
            "-fx-font-family: Georgia;" +
            "-fx-font-size: 13px;" +
            "-fx-text-alignment: center;"
        );
        aboutBody.setWrapText(true);
        aboutBody.setMaxWidth(400);
        aboutBody.setAlignment(Pos.CENTER);

        // ── Divider ───────────────────────────────────────────────────────────
        Line divider = new Line(0, 0, 220, 0);
        divider.setStroke(Color.web("#e8c87a", 0.3));

        // ── Developers section ────────────────────────────────────────────────
        Label creditsTitle = makeContentTitle("DEVELOPERS");

        Label devDesc = new Label(
            "A small group of IT students working on a game with their passion on the line " +
            "to turn their vision into reality, delivering an engaging and visually appealing " +
            "experience while continuously improving performance and gameplay."
        );
        devDesc.setStyle(
            "-fx-text-fill: #c8b88a;" +
            "-fx-font-family: Georgia;" +
            "-fx-font-size: 13px;" +
            "-fx-text-alignment: center;"
        );
        devDesc.setWrapText(true);
        devDesc.setMaxWidth(400);
        devDesc.setAlignment(Pos.CENTER);

        // ── Developer names ───────────────────────────────────────────────────
        String[] names = {
            "Amier Venedict Chuaco",
            "Arleejhon De Leon",
            "Gabriel Erliz John",
            "Jhed Sarmiento",
            "Jamer Laureta",
            "Vahn Harold Cueco", 
            "Kirk Hinrich Banzon"
        };

        VBox namesList = new VBox(6);
        namesList.setAlignment(Pos.CENTER);
        for (String name : names) {
            Label lbl = new Label(name);
            lbl.setStyle(
                "-fx-text-fill: #9e8a6b;" +
                "-fx-font-family: Georgia;" +
                "-fx-font-size: 13px;"
            );
            namesList.getChildren().add(lbl);
        }

        Label version = new Label("Version: Developing Phase");
        version.setStyle(
            "-fx-text-fill: #9e8a6b;" +
            "-fx-font-family: Georgia;" +
            "-fx-font-size: 11px;"
        );

        content.getChildren().addAll(
            aboutTitle, aboutBody,
            divider,
            creditsTitle, devDesc, namesList, version
        );

        // ── Transparent ScrollPane ────────────────────────────────────────────
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setPrefSize(460, 340);
        scroll.setMaxSize(460, 340);
        scroll.setStyle(
            "-fx-background: transparent;" +
            "-fx-background-color: transparent;" +
            "-fx-border-color: transparent;"
        );

        // Make the inner viewport transparent
        scroll.skinProperty().addListener((obs, oldSkin, newSkin) -> {
            Region vp = (Region) scroll.lookup(".viewport");
            if (vp != null) vp.setStyle("-fx-background-color: transparent;");
        });

        StackPane.setAlignment(scroll, Pos.CENTER);
        scroll.setTranslateY(20);

        view.getChildren().add(scroll);

        // ── Back button ───────────────────────────────────────────────────────
        view.getChildren().add(buildBackButton(view, mainView));
        return view;
    }

    // ── Reusable back button ──────────────────────────────────────────────────
    private Button buildBackButton(StackPane currentView, StackPane mainView) {
        Button backBtn = new Button("◀  BACK");
        String baseStyle =
            "-fx-background-color: rgba(0,0,0,0.55);" +
            "-fx-text-fill: #e8c87a;" +
            "-fx-font-family: Georgia;" +
            "-fx-font-size: 13px;" +
            "-fx-border-color: rgba(232,200,122,0.4);" +
            "-fx-border-width: 1;" +
            "-fx-border-radius: 4;" +
            "-fx-background-radius: 4;" +
            "-fx-cursor: hand;" +
            "-fx-padding: 8 18 8 18;";
        String hoverStyle =
            "-fx-background-color: rgba(232,200,122,0.15);" +
            "-fx-text-fill: #e8c87a;" +
            "-fx-font-family: Georgia;" +
            "-fx-font-size: 13px;" +
            "-fx-border-color: rgba(232,200,122,0.7);" +
            "-fx-border-width: 1;" +
            "-fx-border-radius: 4;" +
            "-fx-background-radius: 4;" +
            "-fx-cursor: hand;" +
            "-fx-padding: 8 18 8 18;";

        backBtn.setStyle(baseStyle);
        backBtn.setOnMouseEntered(e -> backBtn.setStyle(hoverStyle));
        backBtn.setOnMouseExited(e  -> backBtn.setStyle(baseStyle));

        StackPane.setAlignment(backBtn, Pos.BOTTOM_CENTER);
        backBtn.setTranslateY(-30);
        backBtn.setOnAction(e -> switchView(currentView, mainView));

        return backBtn;
    }

    // ── Reusable section title label ──────────────────────────────────────────
    private Label makeContentTitle(String text) {
        Label label = new Label(text);
        label.setStyle(
            "-fx-text-fill: #e8c87a;" +
            "-fx-font-family: Georgia;" +
            "-fx-font-size: 16px;" +
            "-fx-font-weight: bold;" +
            "-fx-effect: dropshadow(gaussian, rgba(232,200,122,0.4), 10, 0, 0, 0);"
        );
        return label;
    }

    // ── Switch visibility between two views with a fade ──────────────────────
    private void switchView(StackPane hideView, StackPane showView) {
        FadeTransition fadeOut = new FadeTransition(Duration.millis(250), hideView);
        fadeOut.setFromValue(1);
        fadeOut.setToValue(0);
        fadeOut.setOnFinished(e -> {
            hideView.setVisible(false);
            showView.setOpacity(0);
            showView.setVisible(true);
            FadeTransition fadeIn = new FadeTransition(Duration.millis(250), showView);
            fadeIn.setFromValue(0);
            fadeIn.setToValue(1);
            fadeIn.play();
        });
        fadeOut.play();
    }

    // ── Create a button using an image (no background chrome) ────────────────
    private Button createImageButton(String imagePath, double width, double height) {
        Button btn = new Button();
        btn.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-border-color: transparent;" +
            "-fx-cursor: hand;" +
            "-fx-padding: 0;"
        );

        try {
            Image img = new Image(getClass().getResourceAsStream(imagePath));
            ImageView iv = new ImageView(img);
            iv.setFitWidth(width);
            iv.setFitHeight(height);
            iv.setPreserveRatio(true);
            btn.setGraphic(iv);
        } catch (Exception ex) {
            btn.setText(imagePath);
            btn.setStyle(
                "-fx-background-color: transparent;" +
                "-fx-text-fill: #e8c87a;" +
                "-fx-font-family: Georgia;" +
                "-fx-font-size: 14px;" +
                "-fx-cursor: hand;"
            );
            System.out.println("Image not found: " + imagePath);
        }

        btn.addEventHandler(MouseEvent.MOUSE_ENTERED, e -> {
            if (btn.getGraphic() != null)
                btn.getGraphic().setStyle("-fx-effect: dropshadow(gaussian, rgba(232,200,122,0.5), 10, 0, 0, 0);");
        });
        btn.addEventHandler(MouseEvent.MOUSE_EXITED, e -> {
            if (btn.getGraphic() != null)
                btn.getGraphic().setStyle("");
        });

        return btn;
    }

    // ── Load an ImageView safely ──────────────────────────────────────────────
    private ImageView loadImageView(String path, double w, double h) {
        ImageView iv = new ImageView();
        try {
            Image img = new Image(getClass().getResourceAsStream(path));
            iv.setImage(img);
        } catch (Exception ex) {
            System.out.println("Image not found: " + path);
        }
        iv.setFitWidth(w);
        iv.setFitHeight(h);
        iv.setPreserveRatio(false);
        return iv;
    }

    // ── Exit confirmation overlay ─────────────────────────────────────────────
    private void showExitConfirm(StackPane root) {
        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.7);");

        VBox box = new VBox(16);
        box.setAlignment(Pos.CENTER);
        box.setMaxWidth(300);
        box.setStyle(
            "-fx-background-color: #160f2a;" +
            "-fx-border-color: rgba(232,200,122,0.35);" +
            "-fx-border-width: 1;" +
            "-fx-padding: 32 40 32 40;"
        );

        Label msg = new Label("Leave the Realm?");
        msg.setStyle(
            "-fx-text-fill: #e8c87a;" +
            "-fx-font-family: Georgia;" +
            "-fx-font-size: 16px;" +
            "-fx-font-weight: bold;"
        );

        Label sub = new Label("Are you sure you wish to exit?");
        sub.setStyle(
            "-fx-text-fill: #9e8a6b;" +
            "-fx-font-family: Georgia;" +
            "-fx-font-size: 13px;"
        );

        HBox btns = new HBox(12);
        btns.setAlignment(Pos.CENTER);

        Button stay = makeDialogBtn("Stay");
        Button exit = makeDialogBtn("Exit");

        stay.setOnAction(e -> root.getChildren().remove(overlay));
        exit.setOnAction(e -> primaryStage.close());

        btns.getChildren().addAll(stay, exit);
        box.getChildren().addAll(msg, sub, btns);
        overlay.getChildren().add(box);

        root.getChildren().add(overlay);
    }

    private Button makeDialogBtn(String text) {
        Button btn = new Button(text);
        btn.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-text-fill: #e8c87a;" +
            "-fx-font-family: Georgia;" +
            "-fx-font-size: 12px;" +
            "-fx-border-color: rgba(232,200,122,0.35);" +
            "-fx-border-width: 1;" +
            "-fx-cursor: hand;" +
            "-fx-padding: 8 24 8 24;"
        );
        return btn;
    }
}