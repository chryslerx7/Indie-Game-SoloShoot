package application;

import java.util.Random;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;

public class Boss extends Sprite {

    private static final int BOSS_WIDTH = 150;

    // ── Animations ────────────────────────────────────────────────────────────
    private static final Image IMG_LEFT  = loadGif("/BossLeft.gif");
    private static final Image IMG_RIGHT = loadGif("/BossRight.gif");

    private static Image loadGif(String path) {
        try {
            var stream = Boss.class.getResourceAsStream(path);
            if (stream == null) {
                System.out.println("Warning: GIF not found: " + path);
                return null;
            }
            return new Image(stream, BOSS_WIDTH, BOSS_WIDTH, true, true);
        } catch (Exception e) {
            System.out.println("Warning: Could not load: " + path);
            return null;
        }
    }

    // ── Health ────────────────────────────────────────────────────────────────
    private int health    = 200;
    private int maxHealth = 200;

    // ── Instance speed field (set by difficulty system) ───────────────────────
    private double bossSpeed = 1.2;

    // ── Position stored as double for smooth movement ─────────────────────────
    private double posX;
    private double posY;

    // ── Facing ────────────────────────────────────────────────────────────────
    private boolean facingLeft = false;

    public Boss(int x, int y) {
        super(x, y);
        this.posX = x;
        this.posY = y;
        if (IMG_RIGHT != null) this.loadImage(IMG_RIGHT);
    }

    public boolean isAlive()  { return this.health > 0;  }
    public int getHealth()    { return this.health;       }
    public int getMaxHealth() { return this.maxHealth;    }

    // ── Called by GameTimer when difficulty tier changes ──────────────────────
    public void setSpeed(double speed) {
        this.bossSpeed = speed;
    }

    public void takeDamage(int damage) {
        this.health -= damage;
        if (this.health < 0) this.health = 0;
    }

    // ── Update — move toward player ───────────────────────────────────────────
    public void update(long currentNanoTime, int playerX, int playerY) {
        moveToward(playerX, playerY);
    }

    // ── Move smoothly toward player using double precision ────────────────────
    private void moveToward(int playerX, int playerY) {
        double dx   = playerX - posX;
        double dy   = playerY - posY;
        double dist = Math.sqrt(dx * dx + dy * dy);
        if (dist < 1) return;

        posX += (dx / dist) * bossSpeed;
        posY += (dy / dist) * bossSpeed;

        // Clamp to screen
        posX = Math.max(0, Math.min(posX, GameStage.WINDOW_WIDTH  - BOSS_WIDTH));
        posY = Math.max(0, Math.min(posY, GameStage.WINDOW_HEIGHT - BOSS_WIDTH));

        // Sync back to sprite int coords for rendering and collision
        this.x = (int) posX;
        this.y = (int) posY;

        // Update facing direction
        boolean nowLeft = dx < 0;
        if (nowLeft != facingLeft) {
            facingLeft = nowLeft;
            if (facingLeft) {
                if (IMG_LEFT  != null) loadImage(IMG_LEFT);
            } else {
                if (IMG_RIGHT != null) loadImage(IMG_RIGHT);
            }
        }
    }

    // ── Spawn from right edge ─────────────────────────────────────────────────
    public static Boss spawnFromEdge() {
        Random r = new Random();
        int x = GameStage.WINDOW_WIDTH + BOSS_WIDTH;
        int y = r.nextInt(GameStage.WINDOW_HEIGHT - BOSS_WIDTH);
        return new Boss(x, y);
    }

    // ── Render ────────────────────────────────────────────────────────────────
    @Override
    void render(GraphicsContext gc) {
        if (this.img != null) {
            gc.drawImage(this.img, this.x, this.y, this.width, this.height);
        }
    }
}