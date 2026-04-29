package application;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;

public class Buff extends Sprite {

    private static final int BUFF_SIZE = 50;

    public enum BuffType { HEAL, SPEED, SHIELD }

    private BuffType type;

    // ── Preloaded images ──────────────────────────────────────────────────────
    private static final Image IMG_HEAL   = loadImg("/HealBuff.png");
    private static final Image IMG_SPEED  = loadImg("/SpeedBuff.png");
    private static final Image IMG_SHIELD = loadImg("/ShieldBuff.png");

    private static Image loadImg(String path) {
        try {
            var stream = Buff.class.getResourceAsStream(path);
            if (stream == null) {
                System.out.println("Warning: Buff image not found: " + path);
                return null;
            }
            return new Image(stream, BUFF_SIZE, BUFF_SIZE, true, true);
        } catch (Exception e) {
            System.out.println("Warning: Could not load buff: " + path);
            return null;
        }
    }

    public Buff(int x, int y, BuffType type) {
        super(x, y);
        this.type = type;
        switch (type) {
            case HEAL   -> { if (IMG_HEAL   != null) loadImage(IMG_HEAL);   }
            case SPEED  -> { if (IMG_SPEED  != null) loadImage(IMG_SPEED);  }
            case SHIELD -> { if (IMG_SHIELD != null) loadImage(IMG_SHIELD); }
        }
        // Fallback size if image missing
        if (this.width == 0)  this.width  = BUFF_SIZE;
        if (this.height == 0) this.height = BUFF_SIZE;
    }

    public BuffType getType() { return type; }

    // ── Render ────────────────────────────────────────────────────────────────
    @Override
    void render(GraphicsContext gc) {
        if (this.img != null) {
            gc.drawImage(this.img, this.x, this.y, this.width, this.height);
        } else {
            // Fallback colored circle if image missing
            switch (type) {
                case HEAL   -> gc.setFill(javafx.scene.paint.Color.GREEN);
                case SPEED  -> gc.setFill(javafx.scene.paint.Color.CYAN);
                case SHIELD -> gc.setFill(javafx.scene.paint.Color.GOLD);
            }
            gc.fillOval(this.x, this.y, BUFF_SIZE, BUFF_SIZE);
        }
    }
}