package application;
import javafx.geometry.Rectangle2D;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;

public class Sprite {
    protected Image img;
    protected int x, y, dx, dy;
    protected boolean visible;
    protected double width;
    protected double height;

    public Sprite(int xPos, int yPos) {
        this.x = xPos;
        this.y = yPos;
        this.visible = true;
    }

    protected void loadImage(Image img) {
        this.img = img;
        setSize();
    }

    void render(GraphicsContext gc) {
        gc.drawImage(this.img, this.x, this.y);
    }

    // ✅ THIS IS THE FIX - added move() method
    public void move() {
        this.x += this.dx;
        this.y += this.dy;

        // Keeps the sprite within screen bounds
        if (this.x < 0) this.x = 0;
        if (this.y < 0) this.y = 0;
        if (this.x + this.width > GameStage.WINDOW_WIDTH)
            this.x = (int)(GameStage.WINDOW_WIDTH - this.width);
        if (this.y + this.height > GameStage.WINDOW_HEIGHT)
            this.y = (int)(GameStage.WINDOW_HEIGHT - this.height);
    }

    private void setSize() {
        if (img != null) {
            this.width = this.img.getWidth();
            this.height = this.img.getHeight();
        }
    }

    public boolean collidesWith(Sprite other) {
        return this.getBounds().intersects(other.getBounds());
    }

    private Rectangle2D getBounds() {
        return new Rectangle2D(this.x, this.y, this.width, this.height);
    }

    public int getX() { return x; }
    public int getY() { return y; }

    public boolean isVisible() {
        return visible;
    }

    public void setDX(int dx) {
        this.dx = dx;
    }

    public void setDY(int dy) {
        this.dy = dy;
    }

    public void setVisible(boolean value) {
        this.visible = value;
    }

    public void setX(int x) {
        this.x = x;
    }

    public void setY(int y) {
        this.y = y;
    }
}