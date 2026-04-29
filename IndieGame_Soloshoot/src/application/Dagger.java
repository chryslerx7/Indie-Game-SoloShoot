package application;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.transform.Rotate;

public class Dagger extends Sprite {
    public final static int DAGGER_WIDTH = 110;
    private final double DAGGER_SPEED = 10;
    private int damage;

    // ── Direction (normalized, can be any angle now) ──────────────────────────
    private double dirX;
    private double dirY;
    private double rotation; // degrees for rendering

    public int getDamage() { return this.damage; }

    // ── Preloaded image ───────────────────────────────────────────────────────
    private static final Image DAGGER_IMAGE = loadDaggerImg("/Dagger.png");

    private static Image loadDaggerImg(String path) {
        try {
            var stream = Dagger.class.getResourceAsStream(path);
            if (stream == null) {
                System.out.println("Warning: Dagger image not found: " + path);
                return null;
            }
            return new Image(stream, DAGGER_WIDTH, DAGGER_WIDTH, true, true);
        } catch (Exception e) {
            System.out.println("Warning: Could not load dagger image: " + path);
            return null;
        }
    }

    // ── damage is now passed in by Player so it scales with boss kills ────────
    public Dagger(int x, int y, double dirX, double dirY, int damage) {
        super(x, y);
        this.dirX   = dirX;
        this.dirY   = dirY;
        this.damage = damage;
        this.rotation = Math.toDegrees(Math.atan2(dirY, dirX));
        if (DAGGER_IMAGE != null) this.loadImage(DAGGER_IMAGE);
    }

    public void move() {
        this.x += (int)(dirX * DAGGER_SPEED);
        this.y += (int)(dirY * DAGGER_SPEED);
        // Disappear when off screen in any direction
        if (this.getX() > GameStage.WINDOW_WIDTH  ||
            this.getX() < 0                        ||
            this.getY() > GameStage.WINDOW_HEIGHT  ||
            this.getY() < 0) {
            this.setVisible(false);
        }
    }

    // ── Render with rotation toward mouse direction ───────────────────────────
    @Override
    void render(GraphicsContext gc) {
        if (this.img == null) return;
        double cx = this.x + this.width  / 2;
        double cy = this.y + this.height / 2;
        gc.save();
        Rotate r = new Rotate(rotation, cx, cy);
        gc.setTransform(
            r.getMxx(), r.getMyx(),
            r.getMxy(), r.getMyy(),
            r.getTx(),  r.getTy()
        );
        gc.drawImage(this.img, this.x, this.y, this.width, this.height);
        gc.restore();
    }
}