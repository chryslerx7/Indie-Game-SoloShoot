package application;

import java.util.Random;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;

public class Goblin extends Sprite {

    private static final int GOBLIN_WIDTH = 100;

    // ── Animations ────────────────────────────────────────────────────────────
    private static final Image IMG_LEFT  = loadGif("/GoblinLeft.gif");
    private static final Image IMG_RIGHT = loadGif("/GoblinRight.gif");

    private static Image loadGif(String path) {
        try {
            var stream = Goblin.class.getResourceAsStream(path);
            if (stream == null) {
                System.out.println("Warning: GIF not found: " + path);
                return null;
            }
            return new Image(stream, GOBLIN_WIDTH, GOBLIN_WIDTH, true, true);
        } catch (Exception e) {
            System.out.println("Warning: Could not load: " + path
                               + " — " + e.getMessage());
            return null;
        }
    }

    // ── Instance speed fields (set by difficulty system) ──────────────────────
    private double goblinSpeed  = 2.0;
    private double scatterSpeed = 2.5;

    private int     health     = 50;
    private boolean facingLeft = false;
    private boolean scattering = false;

    public Goblin(int x, int y) {
        super(x, y);
        if (IMG_RIGHT != null) this.loadImage(IMG_RIGHT);
    }

    public boolean isAlive()      { return this.health > 0; }
    public boolean isScattering() { return this.scattering; }

    public void setScattering(boolean value) {
        this.scattering = value;
    }

    // ── Called by GameTimer when difficulty tier changes ──────────────────────
    public void setSpeed(double speed) {
        this.goblinSpeed  = speed;
        this.scatterSpeed = speed * 1.25;
    }

    public void takeDamage(int damage) {
        this.health -= damage;
        if (this.health < 0) this.health = 0;
    }

    // ── Move straight toward player ───────────────────────────────────────────
    public void moveToward(int playerX, int playerY) {
        double dx = playerX - this.x;
        double dy = playerY - this.y;
        double distance = Math.sqrt(dx * dx + dy * dy);
        if (distance == 0) return;

        this.x += (int)((dx / distance) * goblinSpeed);
        this.y += (int)((dy / distance) * goblinSpeed);

        updateFacing(dx);
    }

    // ── Move away from player ─────────────────────────────────────────────────
    public void moveAwayFrom(int playerX, int playerY) {
        double dx = this.x - playerX;
        double dy = this.y - playerY;
        double distance = Math.sqrt(dx * dx + dy * dy);
        if (distance == 0) return;

        this.x += (int)((dx / distance) * scatterSpeed);
        this.y += (int)((dy / distance) * scatterSpeed);

        // Clamp so they don't go too far off screen
        this.x = Math.max(-GOBLIN_WIDTH,
                 Math.min(this.x, GameStage.WINDOW_WIDTH  + GOBLIN_WIDTH));
        this.y = Math.max(-GOBLIN_WIDTH,
                 Math.min(this.y, GameStage.WINDOW_HEIGHT + GOBLIN_WIDTH));

        updateFacing(dx);
    }

    // ── Push goblin away from player on hit ───────────────────────────────────
    public void pushBack(int playerCX, int playerCY) {
        double dx = this.x - playerCX;
        double dy = this.y - playerCY;
        double distance = Math.sqrt(dx * dx + dy * dy);
        if (distance == 0) return;
        this.x += (int)((dx / distance) * 40);
        this.y += (int)((dy / distance) * 40);
    }

    // ── Update facing left/right ──────────────────────────────────────────────
    private void updateFacing(double dx) {
        boolean nowFacingLeft = dx < 0;
        if (nowFacingLeft != facingLeft) {
            facingLeft = nowFacingLeft;
            if (facingLeft) {
                if (IMG_LEFT  != null) loadImage(IMG_LEFT);
            } else {
                if (IMG_RIGHT != null) loadImage(IMG_RIGHT);
            }
        }
    }

    // ── Spawn from right side ─────────────────────────────────────────────────
    public static Goblin spawnFromEdge() {
        Random r = new Random();
        int x = GameStage.WINDOW_WIDTH + GOBLIN_WIDTH;
        int y = r.nextInt(GameStage.WINDOW_HEIGHT);
        return new Goblin(x, y);
    }

    // ── Render ────────────────────────────────────────────────────────────────
    @Override
    void render(GraphicsContext gc) {
        if (this.img != null) {
            gc.drawImage(this.img, this.x, this.y, this.width, this.height);
        }
    }
}