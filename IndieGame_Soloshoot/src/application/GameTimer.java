package application;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import javafx.animation.AnimationTimer;
import javafx.scene.Scene;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;
import javafx.stage.Stage;

public class GameTimer extends AnimationTimer {
    private GraphicsContext gc;
    private Scene theScene;
    private Player myPlayer;
    private ArrayList<Goblin> goblins;
    private ArrayList<Wolf> wolves;
    private ArrayList<Boss> bosses;
    private ArrayList<Buff> buffs;
    private Image background;
    private Stage primaryStage;

    // ── Game state ────────────────────────────────────────────────────────────
    private boolean gameOver  = false;
    private boolean playerWon = false;

    // ── Score ─────────────────────────────────────────────────────────────────
    private int score = 0;

    // ── 1 minute game timer ───────────────────────────────────────────────────
    private long gameStartTime             = -1;
    private static final long GAME_DURATION_NS = 60_000_000_000L;

    // ── Normal enemy spawn settings (Tier 1 base) ─────────────────────────────
    public static final int MAX_NUM_GOBLINS     = 5;
    public static final int MAX_NUM_WOLVES      = 3;
    private static final long SPAWN_INTERVAL_NS = 3_000_000_000L;
    private long lastSpawnTime                  = 0;

    // ── Boss spawn settings ───────────────────────────────────────────────────
    private static final long BOSS_SPAWN_INTERVAL_NS = 10_000_000_000L;
    private long lastBossSpawnTime                   = 0;

    // ── Scatter state ─────────────────────────────────────────────────────────
    private boolean scattering             = false;
    private long    scatterEndTime         = 0;
    private static final long SCATTER_DURATION_NS = 2_000_000_000L;

    // ── Progressive difficulty ────────────────────────────────────────────────
    private int currentTier = 0; // 0 = uninitialised, 1 / 2 / 3 = active tier

    // Tier 2 (20–40 s)
    private static final int  MAX_GOBLINS_T2      = 7;
    private static final int  MAX_WOLVES_T2       = 5;
    private static final long BOSS_INTERVAL_T2_NS = 7_000_000_000L;

    // Tier 3 (40–60 s)
    private static final int  MAX_GOBLINS_T3      = 10;
    private static final int  MAX_WOLVES_T3       = 7;
    private static final long BOSS_INTERVAL_T3_NS = 5_000_000_000L;

    // ── Tier announcement banner ──────────────────────────────────────────────
    private String tierBannerText  = "";
    private long   tierBannerEndNs = 0;
    private static final long BANNER_DURATION_NS = 2_500_000_000L;

    // ── Key & mouse tracking ──────────────────────────────────────────────────
    private Set<KeyCode> heldKeys = new HashSet<>();
    private double mouseX         = 0;
    private double mouseY         = 0;

    public GameTimer(GraphicsContext gc, Scene theScene,
                     Image background, Stage primaryStage) {
        this.gc           = gc;
        this.theScene     = theScene;
        this.background   = background;
        this.primaryStage = primaryStage;
        this.myPlayer     = new Player("Going Merry", 100, 100);
        this.goblins      = new ArrayList<>();
        this.wolves       = new ArrayList<>();
        this.bosses       = new ArrayList<>();
        this.buffs        = new ArrayList<>();
        spawnGoblins();
        spawnWolves();
        handleKeyPressEvent();
        handleMouseEvent();
    }

    @Override
    public void handle(long currentNanoTime) {
        if (gameStartTime == -1) {
            gameStartTime     = currentNanoTime;
            lastBossSpawnTime = currentNanoTime;
            lastSpawnTime     = currentNanoTime;
        }

        gc.clearRect(0, 0, GameStage.WINDOW_WIDTH, GameStage.WINDOW_HEIGHT);
        if (background != null) {
            gc.drawImage(background, 0, 0,
                         GameStage.WINDOW_WIDTH, GameStage.WINDOW_HEIGHT);
        }

        if (gameOver)  { renderGameOver();  return; }
        if (playerWon) { renderWinScreen(); return; }

        long elapsed    = currentNanoTime - gameStartTime;
        long remaining  = GAME_DURATION_NS - elapsed;
        if (remaining < 0) remaining = 0;
        int secondsLeft = (int)(remaining / 1_000_000_000L);

        // ── Update difficulty tier ────────────────────────────────────────────
        updateDifficulty(elapsed, currentNanoTime);

        // ── Win condition ─────────────────────────────────────────────────────
        if (remaining <= 0) {
            playerWon = true;
        }

        boolean up    = heldKeys.contains(KeyCode.UP)    || heldKeys.contains(KeyCode.W);
        boolean down  = heldKeys.contains(KeyCode.DOWN)  || heldKeys.contains(KeyCode.S);
        boolean left  = heldKeys.contains(KeyCode.LEFT)  || heldKeys.contains(KeyCode.A);
        boolean right = heldKeys.contains(KeyCode.RIGHT) || heldKeys.contains(KeyCode.D);

        myPlayer.setMousePosition(mouseX, mouseY);
        myPlayer.updateFacing(up, down, left, right);
        myPlayer.updateAnimation(up, down, left, right);
        myPlayer.move(currentNanoTime, up, down, left, right);

        if (scattering && currentNanoTime >= scatterEndTime) {
            scattering = false;
        }

        // ── Spawn normal enemies ──────────────────────────────────────────────
        if (currentNanoTime - lastSpawnTime >= SPAWN_INTERVAL_NS) {
            spawnGoblins();
            spawnWolves();
            lastSpawnTime = currentNanoTime;
        }

        // ── Spawn boss (interval shrinks each tier) ───────────────────────────
        long bossInterval = currentTier == 3 ? BOSS_INTERVAL_T3_NS
                          : currentTier == 2 ? BOSS_INTERVAL_T2_NS
                          : BOSS_SPAWN_INTERVAL_NS;
        if (currentNanoTime - lastBossSpawnTime >= bossInterval) {
            spawnBoss();
            lastBossSpawnTime = currentNanoTime;
        }

        moveDaggers();
        moveGoblins(currentNanoTime);
        moveWolves(currentNanoTime);
        moveBosses(currentNanoTime);
        checkCollisions();
        checkPlayerHit(currentNanoTime);
        checkBossCollisions();
        checkBuffPickups();

        if (!myPlayer.isAlive()) gameOver = true;

        // ── Render ────────────────────────────────────────────────────────────
        myPlayer.render(gc);
        renderGoblins();
        renderWolves();
        renderBosses();
        renderBuffs();
        renderDaggers();
        renderDashCooldown(currentNanoTime);
        myPlayer.renderHealthBar(gc);
        renderGameTimer(secondsLeft);
        renderScore();
        renderDifficultyTier();
        renderTierBanner(currentNanoTime);
    }

    // ── Progressive difficulty ────────────────────────────────────────────────
    private void updateDifficulty(long elapsedNs, long currentNanoTime) {
        long seconds = elapsedNs / 1_000_000_000L;
        int newTier  = seconds < 20 ? 1 : seconds < 40 ? 2 : 3;
        if (newTier == currentTier) return; // no change, skip

        currentTier = newTier;

        // Trigger banner
        tierBannerText  = switch (currentTier) {
            case 2  -> "⚔  Difficulty: MEDIUM";
            case 3  -> "💀  Difficulty: HARD";
            default -> "";
        };
        tierBannerEndNs = currentNanoTime + BANNER_DURATION_NS;

        System.out.println("Difficulty tier → " + currentTier);
    }

    // ── Render current tier label (top-left, below dash HUD) ─────────────────
    private void renderDifficultyTier() {
        if (currentTier < 1) return;

        String label = switch (currentTier) {
            case 1  -> "Tier 1";
            case 2  -> "Tier 2";
            case 3  -> "Tier 3";
            default -> "";
        };
        Color tierColor = switch (currentTier) {
            case 1  -> Color.web("#5dcaa5");  // teal
            case 2  -> Color.web("#ef9f27");  // amber
            case 3  -> Color.web("#d85a30");  // coral/red
            default -> Color.LIGHTGRAY;
        };

        gc.setFont(Font.font("Georgia", 13));
        gc.setTextAlign(TextAlignment.LEFT);
        gc.setFill(Color.color(0, 0, 0, 0.45));
        gc.fillRoundRect(14, 116, 72, 20, 5, 5);
        gc.setFill(tierColor);
        gc.fillText(label, 20, 131);
    }

    // ── Render tier change announcement banner ────────────────────────────────
    private void renderTierBanner(long currentNanoTime) {
        if (tierBannerText.isEmpty() || currentNanoTime > tierBannerEndNs) return;

        // Fade out in the last 0.5 s
        double timeLeft = (tierBannerEndNs - currentNanoTime) / 1_000_000_000.0;
        double alpha    = Math.min(1.0, timeLeft / 0.5);

        double cx = GameStage.WINDOW_WIDTH  / 2.0;
        double cy = GameStage.WINDOW_HEIGHT / 2.0 - 60;

        gc.setGlobalAlpha(alpha);
        gc.setFill(Color.color(0, 0, 0, 0.65));
        gc.fillRoundRect(cx - 160, cy - 22, 320, 44, 10, 10);

        gc.setFont(Font.font("Georgia", 22));
        gc.setTextAlign(TextAlignment.CENTER);

        Color bannerColor = currentTier == 3
                          ? Color.web("#d85a30")
                          : Color.web("#ef9f27");
        gc.setFill(bannerColor);
        gc.fillText(tierBannerText, cx, cy + 8);

        gc.setGlobalAlpha(1.0); // restore
        gc.setTextAlign(TextAlignment.LEFT);
    }

    // ── Drop buff at position with 25% chance ─────────────────────────────────
    private void tryDropBuff(int x, int y) {
        Random r = new Random();
        if (r.nextInt(100) < 25) {
            int roll = r.nextInt(3);
            Buff.BuffType type = switch (roll) {
                case 0 -> Buff.BuffType.HEAL;
                case 1 -> Buff.BuffType.SPEED;
                default -> Buff.BuffType.SHIELD;
            };
            buffs.add(new Buff(x, y, type));
        }
    }

    // ── Check if player walks over a buff ─────────────────────────────────────
    private void checkBuffPickups() {
        for (int i = 0; i < buffs.size(); i++) {
            Buff b = buffs.get(i);
            if (b.isVisible() && b.collidesWith(myPlayer)) {
                myPlayer.applyBuff(b.getType());
                buffs.remove(i);
                i--;
            }
        }
    }

    // ── Render buffs on ground ────────────────────────────────────────────────
    private void renderBuffs() {
        for (Buff b : buffs) b.render(gc);
    }

    // ── Render score top right ────────────────────────────────────────────────
    private void renderScore() {
        gc.setTextAlign(TextAlignment.RIGHT);
        gc.setFont(Font.font("Georgia", 14));
        gc.setFill(Color.color(0, 0, 0, 0.5));
        gc.fillRoundRect(GameStage.WINDOW_WIDTH - 142,
                         8, 132, 24, 6, 6);
        gc.setFill(Color.web("#e8c87a"));
        gc.fillText("Kills: " + score,
                    GameStage.WINDOW_WIDTH - 16, 26);
        gc.setTextAlign(TextAlignment.LEFT);
    }

    // ── Spawn boss ────────────────────────────────────────────────────────────
    private void spawnBoss() {
        Boss b = Boss.spawnFromEdge();
        bosses.add(b);
        System.out.println("Boss spawned! Total: " + bosses.size());
    }

    // ── Move bosses ───────────────────────────────────────────────────────────
    private void moveBosses(long currentNanoTime) {
        int playerCX = (int)(myPlayer.getX() + 40);
        int playerCY = (int)(myPlayer.getY() + 40);
        for (int i = 0; i < bosses.size(); i++) {
            Boss b = bosses.get(i);
            if (b.isAlive()) {
                b.update(currentNanoTime, playerCX, playerCY);
            } else {
                tryDropBuff(b.getX(), b.getY());
                score++;
                myPlayer.increaseDamage(); // ++ damage per boss kill
                bosses.remove(i);
                i--;
            }
        }
    }

    // ── Boss instant-kills player on contact ──────────────────────────────────
    private void checkBossCollisions() {
        for (Boss b : bosses) {
            if (b.isAlive() && b.collidesWith(myPlayer)) {
                myPlayer.die();
            }
        }
    }

    // ── Render countdown timer ────────────────────────────────────────────────
    private void renderGameTimer(int secondsLeft) {
        gc.setTextAlign(TextAlignment.CENTER);

        String timeText = String.format("%02d:%02d",
                          secondsLeft / 60, secondsLeft % 60);

        double tw = 80;
        double th = 28;
        double tx = GameStage.WINDOW_WIDTH / 2.0 - tw / 2;
        double ty = 12;

        gc.setFill(Color.color(0, 0, 0, 0.55));
        gc.fillRoundRect(tx, ty, tw, th, 10, 10);

        gc.setFill(secondsLeft <= 10 ? Color.RED : Color.web("#e8c87a"));
        gc.setFont(Font.font("Georgia", 16));
        gc.fillText(timeText, GameStage.WINDOW_WIDTH / 2.0, ty + 20);

        if (secondsLeft <= 10 && secondsLeft > 0) {
            gc.setFont(Font.font("Georgia", 13));
            gc.setFill(Color.web("#e8c87a"));
            gc.fillText("Hang in there!",
                        GameStage.WINDOW_WIDTH / 2.0, ty + 48);
        }

        gc.setTextAlign(TextAlignment.LEFT);
    }

    // ── Win screen ────────────────────────────────────────────────────────────
    private void renderWinScreen() {
        if (background != null) {
            gc.drawImage(background, 0, 0,
                         GameStage.WINDOW_WIDTH, GameStage.WINDOW_HEIGHT);
        }
        gc.setFill(Color.color(0, 0, 0, 0.65));
        gc.fillRect(0, 0, GameStage.WINDOW_WIDTH, GameStage.WINDOW_HEIGHT);

        gc.setTextAlign(TextAlignment.CENTER);

        gc.setFont(Font.font("Georgia", 52));
        gc.setFill(Color.web("#e8c87a"));
        gc.fillText("YOU SURVIVED!",
                    GameStage.WINDOW_WIDTH  / 2.0,
                    GameStage.WINDOW_HEIGHT / 2.0 - 80);

        gc.setFont(Font.font("Georgia", 18));
        gc.setFill(Color.LIGHTGRAY);
        gc.fillText("You lived through the onslaught!",
                    GameStage.WINDOW_WIDTH  / 2.0,
                    GameStage.WINDOW_HEIGHT / 2.0 - 30);

        gc.setFont(Font.font("Georgia", 20));
        gc.setFill(Color.web("#e8c87a"));
        gc.fillText("Total Kills: " + score,
                    GameStage.WINDOW_WIDTH  / 2.0,
                    GameStage.WINDOW_HEIGHT / 2.0 + 10);

        gc.setFont(Font.font("Georgia", 15));
        gc.setFill(Color.LIGHTGRAY);
        gc.fillText("Press  R  to Retry",
                    GameStage.WINDOW_WIDTH  / 2.0,
                    GameStage.WINDOW_HEIGHT / 2.0 + 50);
        gc.fillText("Press  M  to return to Main Menu",
                    GameStage.WINDOW_WIDTH  / 2.0,
                    GameStage.WINDOW_HEIGHT / 2.0 + 80);
    }

    // ── Game Over screen ──────────────────────────────────────────────────────
    private void renderGameOver() {
        if (background != null) {
            gc.drawImage(background, 0, 0,
                         GameStage.WINDOW_WIDTH, GameStage.WINDOW_HEIGHT);
        }
        gc.setFill(Color.color(0, 0, 0, 0.7));
        gc.fillRect(0, 0, GameStage.WINDOW_WIDTH, GameStage.WINDOW_HEIGHT);

        gc.setTextAlign(TextAlignment.CENTER);

        gc.setFont(Font.font("Georgia", 52));
        gc.setFill(Color.RED);
        gc.fillText("GAME OVER",
                    GameStage.WINDOW_WIDTH  / 2.0,
                    GameStage.WINDOW_HEIGHT / 2.0 - 80);

        gc.setFont(Font.font("Georgia", 18));
        gc.setFill(Color.web("#e8c87a"));
        gc.fillText("You have fallen...",
                    GameStage.WINDOW_WIDTH  / 2.0,
                    GameStage.WINDOW_HEIGHT / 2.0 - 30);

        gc.setFont(Font.font("Georgia", 20));
        gc.setFill(Color.web("#e8c87a"));
        gc.fillText("Total Kills: " + score,
                    GameStage.WINDOW_WIDTH  / 2.0,
                    GameStage.WINDOW_HEIGHT / 2.0 + 10);

        gc.setFont(Font.font("Georgia", 15));
        gc.setFill(Color.LIGHTGRAY);
        gc.fillText("Press  R  to Retry",
                    GameStage.WINDOW_WIDTH  / 2.0,
                    GameStage.WINDOW_HEIGHT / 2.0 + 50);
        gc.fillText("Press  M  to return to Main Menu",
                    GameStage.WINDOW_WIDTH  / 2.0,
                    GameStage.WINDOW_HEIGHT / 2.0 + 75);
    }

    // ── Check if goblin or wolf touches player ────────────────────────────────
    private void checkPlayerHit(long currentNanoTime) {
        int playerCX = (int)(myPlayer.getX() + 40);
        int playerCY = (int)(myPlayer.getY() + 40);

        for (int i = 0; i < goblins.size(); i++) {
            Goblin g = goblins.get(i);
            if (g.isAlive() && g.collidesWith(myPlayer)) {
                myPlayer.takeHit(currentNanoTime);
                g.pushBack(playerCX, playerCY);
                scattering     = true;
                scatterEndTime = currentNanoTime + SCATTER_DURATION_NS;
                for (int j = 0; j < goblins.size(); j++) {
                    if (j != i) goblins.get(j).setScattering(true);
                }
                for (Wolf w : wolves) w.setScattering(true);
                break;
            }
        }

        for (int i = 0; i < wolves.size(); i++) {
            Wolf w = wolves.get(i);
            if (w.isAlive() && w.collidesWith(myPlayer)) {
                myPlayer.takeHit(currentNanoTime);
                w.pushBack(playerCX, playerCY);
                scattering     = true;
                scatterEndTime = currentNanoTime + SCATTER_DURATION_NS;
                for (int j = 0; j < wolves.size(); j++) {
                    if (j != i) wolves.get(j).setScattering(true);
                }
                for (Goblin g : goblins) g.setScattering(true);
                break;
            }
        }

        if (!scattering) {
            for (Goblin g : goblins) g.setScattering(false);
            for (Wolf  w : wolves)   w.setScattering(false);
        }
    }

    // ── Move goblins ──────────────────────────────────────────────────────────
    private void moveGoblins(long currentNanoTime) {
        int playerCX = (int)(myPlayer.getX() + 40);
        int playerCY = (int)(myPlayer.getY() + 40);
        for (int i = 0; i < goblins.size(); i++) {
            Goblin g = goblins.get(i);
            if (g.isAlive()) {
                if (g.isScattering()) g.moveAwayFrom(playerCX, playerCY);
                else                  g.moveToward(playerCX, playerCY);
            } else {
                tryDropBuff(g.getX(), g.getY());
                score++;
                goblins.remove(i);
                i--;
            }
        }
    }

    // ── Move wolves ───────────────────────────────────────────────────────────
    private void moveWolves(long currentNanoTime) {
        int playerCX = (int)(myPlayer.getX() + 40);
        int playerCY = (int)(myPlayer.getY() + 40);
        for (int i = 0; i < wolves.size(); i++) {
            Wolf w = wolves.get(i);
            if (w.isAlive()) {
                if (w.isScattering()) w.moveAwayFrom(playerCX, playerCY);
                else                  w.moveToward(playerCX, playerCY);
            } else {
                tryDropBuff(w.getX(), w.getY());
                score++;
                wolves.remove(i);
                i--;
            }
        }
    }

    // ── Spawn methods (tier-aware) ────────────────────────────────────────────
    private void spawnGoblins() {
        int cap     = currentTier == 3 ? MAX_GOBLINS_T3
                    : currentTier == 2 ? MAX_GOBLINS_T2
                    : MAX_NUM_GOBLINS;
        int toSpawn = cap - goblins.size();
        for (int i = 0; i < toSpawn; i++) {
            goblins.add(Goblin.spawnFromEdge());
        }
    }

    private void spawnWolves() {
        int cap     = currentTier == 3 ? MAX_WOLVES_T3
                    : currentTier == 2 ? MAX_WOLVES_T2
                    : MAX_NUM_WOLVES;
        int toSpawn = cap - wolves.size();
        for (int i = 0; i < toSpawn; i++) {
            wolves.add(Wolf.spawnFromEdge());
        }
    }

    // ── Dash cooldown HUD ─────────────────────────────────────────────────────
    private void renderDashCooldown(long currentNanoTime) {
        double cooldown = myPlayer.getDashCooldownRemaining(currentNanoTime);
        gc.setFont(Font.font("Georgia", 14));
        gc.setTextAlign(TextAlignment.LEFT);

        if (myPlayer.isDashing()) {
            gc.setFill(Color.CYAN);
            gc.fillText("DASH!", 20, 58);
        } else if (cooldown > 0) {
            gc.setFill(Color.ORANGE);
            gc.fillText(String.format("Dash: %.1fs", cooldown), 20, 58);
        } else {
            gc.setFill(Color.LIGHTGREEN);
            gc.fillText("Dash: READY", 20, 58);
        }
    }

    // ── Dagger movement ───────────────────────────────────────────────────────
    private void moveDaggers() {
        ArrayList<Dagger> daggers = myPlayer.getDaggers();
        for (int i = 0; i < daggers.size(); i++) {
            Dagger d = daggers.get(i);
            if (d.isVisible()) d.move();
            else { daggers.remove(i); i--; }
        }
    }

    // ── Render helpers ────────────────────────────────────────────────────────
    private void renderGoblins() {
        for (Goblin g : goblins) g.render(gc);
    }

    private void renderWolves() {
        for (Wolf w : wolves) w.render(gc);
    }

    private void renderBosses() {
        for (Boss b : bosses) b.render(gc);
    }

    private void renderDaggers() {
        ArrayList<Dagger> daggers = myPlayer.getDaggers();
        for (Dagger d : daggers) d.render(gc);
    }

    // ── Dagger vs all enemy collision ─────────────────────────────────────────
    private void checkCollisions() {
        ArrayList<Dagger> daggers = myPlayer.getDaggers();
        for (int i = 0; i < daggers.size(); i++) {
            Dagger d = daggers.get(i);
            for (int j = 0; j < goblins.size(); j++) {
                Goblin g = goblins.get(j);
                if (d.isVisible() && g.isAlive() && d.collidesWith(g)) {
                    g.takeDamage(d.getDamage());
                    d.setVisible(false);
                }
            }
            for (int j = 0; j < wolves.size(); j++) {
                Wolf w = wolves.get(j);
                if (d.isVisible() && w.isAlive() && d.collidesWith(w)) {
                    w.takeDamage(d.getDamage());
                    d.setVisible(false);
                }
            }
            for (int j = 0; j < bosses.size(); j++) {
                Boss b = bosses.get(j);
                if (d.isVisible() && b.isAlive() && d.collidesWith(b)) {
                    b.takeDamage(d.getDamage());
                    d.setVisible(false);
                }
            }
        }
    }

    // ── Mouse tracking ────────────────────────────────────────────────────────
    private void handleMouseEvent() {
        theScene.setOnMouseMoved(e   -> { mouseX = e.getX(); mouseY = e.getY(); });
        theScene.setOnMouseDragged(e -> { mouseX = e.getX(); mouseY = e.getY(); });
    }

    // ── Key handling ──────────────────────────────────────────────────────────
    private void handleKeyPressEvent() {
        theScene.setOnKeyPressed(this::keyPressed);
        theScene.setOnKeyReleased(this::keyReleased);
    }

    private void keyPressed(KeyEvent e) {
        KeyCode code = e.getCode();
        heldKeys.add(code);

        if (!gameOver && !playerWon) {
            if (code == KeyCode.SPACE) myPlayer.shoot();
            if (code == KeyCode.SHIFT) myPlayer.dash(System.nanoTime());
        }

        if (gameOver || playerWon) {
            if (code == KeyCode.R) retryGame();
            if (code == KeyCode.M) goToMainMenu();
        }
    }

    private void keyReleased(KeyEvent e) {
        heldKeys.remove(e.getCode());
    }

    // ── Retry ─────────────────────────────────────────────────────────────────
    private void retryGame() {
        gameOver          = false;
        playerWon         = false;
        scattering        = false;
        gameStartTime     = -1;
        lastBossSpawnTime = 0;
        lastSpawnTime     = 0;
        score             = 0;
        currentTier       = 0;
        tierBannerText    = "";
        tierBannerEndNs   = 0;
        myPlayer          = new Player("Going Merry", 100, 100);
        goblins.clear();
        wolves.clear();
        bosses.clear();
        buffs.clear();
        spawnGoblins();
        spawnWolves();
        try { this.start(); } catch (Exception ex) { /* already running */ }
    }

    // ── Main menu ─────────────────────────────────────────────────────────────
    private void goToMainMenu() {
        this.stop();
        MainMenu menu = new MainMenu(primaryStage);
        primaryStage.setScene(menu.createScene());
    }
}