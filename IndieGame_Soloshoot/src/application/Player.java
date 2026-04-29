package application;
import java.util.ArrayList;
import java.util.Random;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.util.Duration;

public class Player extends Sprite {
    private String name;
    private int strength;
    private boolean alive;
    private ArrayList<Dagger> daggers;
    private final static int PLAYER_WIDTH = 80;

    // ── Health ────────────────────────────────────────────────────────────────
    private int health    = 3;
    private int maxHealth = 3;

    // ── Dagger damage (increases each time a boss is killed) ──────────────────
    private int daggerDamage        = 20;
    private static final int DAMAGE_PER_BOSS_KILL = 5;

    // ── Heart UI settings ─────────────────────────────────────────────────────
    private static final int HEART_SIZE    = 36;
    private static final int HEART_X       = 20;
    private static final int HEART_Y       = 10;
    private static final int HEART_SPACING = 2;

    // ── Heart images ──────────────────────────────────────────────────────────
    private static final Image IMG_HEART_FULL    = loadHeartImg("/Heart.png");
    private static final Image IMG_HEART_DAMAGED = loadHeartImg("/HeartDamaged.png");
    private static final Image IMG_HEART_EMPTY   = loadHeartImg("/HeartEmpty.png");

    // ── Shield heart images ───────────────────────────────────────────────────
    private static final Image IMG_SHIELD_HEART_FULL = loadHeartImg("/ShieldHeartFull.png");
    private static final Image IMG_SHIELD_HEART_HALF = loadHeartImg("/ShieldHeartHalf.png");

    // ── Shield stack ──────────────────────────────────────────────────────────
    private int[] shieldStack = new int[3];
    private int   shieldCount = 0;

    private static Image loadHeartImg(String path) {
        try {
            var stream = Player.class.getResourceAsStream(path);
            if (stream == null) {
                System.out.println("Warning: Heart image not found: " + path);
                return null;
            }
            return new Image(stream, HEART_SIZE, HEART_SIZE, true, true);
        } catch (Exception e) {
            System.out.println("Warning: Could not load heart image: " + path);
            return null;
        }
    }

    // ── Hit cooldown ──────────────────────────────────────────────────────────
    private boolean canBeDamaged      = true;
    private static final long HIT_COOLDOWN_NS = 2_000_000_000L;
    private long lastHitTime          = 0;

    // ── Mouse position ────────────────────────────────────────────────────────
    private double mouseX = 0;
    private double mouseY = 0;

    // ── Facing variables ──────────────────────────────────────────────────────
    private int facingDX = 1;
    private int facingDY = 0;

    // ── Dash variables ────────────────────────────────────────────────────────
    private boolean dashing         = false;
    private long    dashEndTime     = 0;
    private long    dashCooldownEnd = 0;
    private static final long DASH_DURATION_NS  = 200_000_000L;
    private static final long DASH_COOLDOWN_NS  = 2_000_000_000L;
    private static final int  DASH_SPEED        = 9;
    private static final int  NORMAL_SPEED      = 3;

    // ── Buff states ───────────────────────────────────────────────────────────
    private boolean speedBuffActive  = false;

    // ── Animation state ───────────────────────────────────────────────────────
    private enum AnimState { IDLE, UP, DOWN, LEFT, RIGHT, ATTACK }
    private AnimState currentAnim = AnimState.IDLE;
    private boolean isAttacking   = false;

    // ── Preloaded static GIFs ─────────────────────────────────────────────────
    private static final Image IMG_IDLE  = loadGif("/PlayerIdle.gif");
    private static final Image IMG_UP    = loadGif("/PlayerUp.gif");
    private static final Image IMG_DOWN  = loadGif("/PlayerDown.gif");
    private static final Image IMG_LEFT  = loadGif("/PlayerLeft.gif");
    private static final Image IMG_RIGHT = loadGif("/PlayerRight.gif");

    private static Image loadGif(String path) {
        try {
            var stream = Player.class.getResourceAsStream(path);
            if (stream == null) {
                System.out.println("Warning: GIF not found: " + path);
                return null;
            }
            return new Image(stream, PLAYER_WIDTH, PLAYER_WIDTH, true, true);
        } catch (Exception e) {
            System.out.println("Warning: Could not load: " + path);
            return null;
        }
    }

    private static Image loadFreshGif(String path) {
        try {
            var stream = Player.class.getResourceAsStream(path);
            if (stream == null) return null;
            return new Image(stream, PLAYER_WIDTH, PLAYER_WIDTH, true, true);
        } catch (Exception e) {
            return null;
        }
    }

    public Player(String name, int x, int y) {
        super(x, y);
        this.name     = name;
        Random r      = new Random();
        this.strength = r.nextInt(151) + 100;
        this.alive    = true;
        this.daggers  = new ArrayList<>();
        if (IMG_IDLE != null) this.loadImage(IMG_IDLE);
    }

    public boolean isAlive()   { return this.alive;       }
    public String getName()    { return this.name;        }
    public void die()          { this.alive = false;      }
    public int getHealth()     { return this.health;      }
    public int getMaxHealth()  { return this.maxHealth;   }
    public boolean hasShield() { return shieldCount > 0;  }
    public int getDaggerDamage() { return this.daggerDamage; }

    public ArrayList<Dagger> getDaggers() { return this.daggers; }

    // ── Called by GameTimer each time a boss is killed ────────────────────────
    public void increaseDamage() {
        daggerDamage += DAMAGE_PER_BOSS_KILL;
        System.out.println("Dagger damage increased to: " + daggerDamage);
    }

    // ── Apply buff ────────────────────────────────────────────────────────────
    public void applyBuff(Buff.BuffType type) {
        switch (type) {
            case HEAL -> {
                if (health < maxHealth) health++;
            }
            case SPEED -> {
                speedBuffActive = true;
                Timeline speedTimer = new Timeline(
                    new KeyFrame(Duration.millis(5000),
                                 e -> speedBuffActive = false)
                );
                speedTimer.setCycleCount(1);
                speedTimer.play();
            }
            case SHIELD -> {
                // First check if any existing shield heart is damaged and repair it
                boolean repaired = false;
                for (int i = 0; i < shieldCount; i++) {
                    if (shieldStack[i] == 1) {
                        shieldStack[i] = 2;
                        repaired = true;
                        break;
                    }
                }
                // If nothing repaired, add a new shield heart
                if (!repaired && shieldCount < maxHealth) {
                    shieldStack[shieldCount] = 2;
                    shieldCount++;
                }
            }
        }
    }

    // ── Take damage only if cooldown has passed ───────────────────────────────
    public void takeHit(long currentNanoTime) {
        if (!canBeDamaged) return;
        if (currentNanoTime - lastHitTime < HIT_COOLDOWN_NS) return;

        // Shield absorbs hit first
        if (shieldCount > 0) {
            int topShield = shieldCount - 1;
            if (shieldStack[topShield] == 2) {
                shieldStack[topShield] = 1;
            } else {
                shieldStack[topShield] = 0;
                shieldCount--;
            }
            lastHitTime  = currentNanoTime;
            canBeDamaged = false;
            Timeline cd = new Timeline(
                new KeyFrame(Duration.millis(2000), e -> canBeDamaged = true)
            );
            cd.setCycleCount(1);
            cd.play();
            return;
        }

        // No shield — take real damage
        health--;
        lastHitTime  = currentNanoTime;
        canBeDamaged = false;

        if (health <= 0) {
            health     = 0;
            this.alive = false;
        }

        Timeline hitCooldown = new Timeline(
            new KeyFrame(Duration.millis(2000), e -> canBeDamaged = true)
        );
        hitCooldown.setCycleCount(1);
        hitCooldown.play();
    }

    public void setMousePosition(double mouseX, double mouseY) {
        this.mouseX = mouseX;
        this.mouseY = mouseY;
    }

    public void dash(long currentNanoTime) {
        if (currentNanoTime >= dashCooldownEnd && !dashing) {
            dashing         = true;
            dashEndTime     = currentNanoTime + DASH_DURATION_NS;
            dashCooldownEnd = currentNanoTime + DASH_COOLDOWN_NS;
        }
    }

    public boolean isDashing()    { return dashing; }
    public boolean canBeDamaged() { return canBeDamaged; }

    public double getDashCooldownRemaining(long currentNanoTime) {
        long remaining = dashCooldownEnd - currentNanoTime;
        return remaining > 0 ? remaining / 1_000_000_000.0 : 0;
    }

    public void updateFacing(boolean up, boolean down,
                             boolean left, boolean right) {
        boolean horizontal = left || right;
        boolean vertical   = up   || down;
        if (horizontal && !vertical) {
            facingDX = right ? 1 : -1;
            facingDY = 0;
        } else if (vertical && !horizontal) {
            facingDY = down ? 1 : -1;
            facingDX = 0;
        }
    }

    public void updateAnimation(boolean up, boolean down,
                                boolean left, boolean right) {
        if (isAttacking) return;
        boolean moving = up || down || left || right;
        if (!moving)             setAnim(AnimState.IDLE);
        else if (up && !down)    setAnim(AnimState.UP);
        else if (down && !up)    setAnim(AnimState.DOWN);
        else if (left && !right) setAnim(AnimState.LEFT);
        else if (right && !left) setAnim(AnimState.RIGHT);
    }

    private void setAnim(AnimState newState) {
        if (currentAnim == newState) return;
        currentAnim = newState;
        switch (newState) {
            case IDLE   -> { if (IMG_IDLE  != null) loadImage(IMG_IDLE);  }
            case UP     -> { if (IMG_UP    != null) loadImage(IMG_UP);    }
            case DOWN   -> { if (IMG_DOWN  != null) loadImage(IMG_DOWN);  }
            case LEFT   -> { if (IMG_LEFT  != null) loadImage(IMG_LEFT);  }
            case RIGHT  -> { if (IMG_RIGHT != null) loadImage(IMG_RIGHT); }
            case ATTACK -> {}
        }
    }

    // ── Shoot — passes current daggerDamage into each new dagger ─────────────
    public void shoot() {
        if (isAttacking) return; // prevent rapid fire while attack animation plays
        double cx = this.x + this.width  / 2;
        double cy = this.y + this.height / 2;
        double dx = mouseX - cx;
        double dy = mouseY - cy;
        double distance = Math.sqrt(dx * dx + dy * dy);
        double dirX = (distance > 0) ? dx / distance : 1;
        double dirY = (distance > 0) ? dy / distance : 0;

        Dagger d = new Dagger((int)cx, (int)cy, dirX, dirY, daggerDamage);
        this.daggers.add(d);

        if (!isAttacking) {
            isAttacking = true;
            currentAnim = AnimState.ATTACK;
            Image freshAttack = loadFreshGif("/PlayerAttack.gif");
            if (freshAttack != null) this.loadImage(freshAttack);

            Timeline attackTimer = new Timeline(
                new KeyFrame(Duration.millis(200), e -> {
                    isAttacking = false;
                    currentAnim = AnimState.IDLE;
                    if (IMG_IDLE != null) loadImage(IMG_IDLE);
                })
            );
            attackTimer.setCycleCount(1);
            attackTimer.play();
        }
    }

    public void move(long currentNanoTime, boolean up, boolean down,
                     boolean left, boolean right) {
        if (dashing && currentNanoTime >= dashEndTime) dashing = false;

        int speed = dashing ? DASH_SPEED :
                    (speedBuffActive ? NORMAL_SPEED * 2 : NORMAL_SPEED);

        int moveX = 0, moveY = 0;
        if (left)  moveX -= speed;
        if (right) moveX += speed;
        if (up)    moveY -= speed;
        if (down)  moveY += speed;

        this.x += moveX;
        this.y += moveY;

        if (this.x < 0) this.x = 0;
        if (this.x + this.width > GameStage.WINDOW_WIDTH)
            this.x = (int)(GameStage.WINDOW_WIDTH - this.width);
        if (this.y < 0) this.y = 0;
        if (this.y + this.height > GameStage.WINDOW_HEIGHT)
            this.y = (int)(GameStage.WINDOW_HEIGHT - this.height);
    }

    // ── Render player ─────────────────────────────────────────────────────────
    @Override
    void render(GraphicsContext gc) {
        if (this.img == null) return;

        // Flash when invincible
        if (!canBeDamaged) {
            long now      = System.nanoTime();
            boolean flash = ((now - lastHitTime) / 200_000_000L) % 2 == 0;
            if (flash) gc.setGlobalAlpha(0.4);
        }

        gc.drawImage(this.img, this.x, this.y, this.width, this.height);
        gc.setGlobalAlpha(1.0);
    }

    // ── Render hearts UI ──────────────────────────────────────────────────────
    public void renderHealthBar(GraphicsContext gc) {
        for (int i = 0; i < maxHealth; i++) {
            int drawX = HEART_X + i * (HEART_SIZE + HEART_SPACING);
            int drawY = HEART_Y;

            Image heartImg;

            if (i < shieldCount) {
                heartImg = (shieldStack[i] == 2)
                         ? IMG_SHIELD_HEART_FULL
                         : IMG_SHIELD_HEART_HALF;
            } else if (i < health) {
                heartImg = IMG_HEART_FULL;
            } else if (i == health) {
                heartImg = IMG_HEART_DAMAGED;
            } else {
                heartImg = IMG_HEART_EMPTY;
            }

            if (heartImg != null) {
                gc.drawImage(heartImg, drawX, drawY, HEART_SIZE, HEART_SIZE);
            } else {
                if (i < health) gc.setFill(Color.RED);
                else            gc.setFill(Color.DARKGRAY);
                gc.fillOval(drawX, drawY, HEART_SIZE, HEART_SIZE);
            }
        }

        // Speed indicator
        if (speedBuffActive) {
            gc.setFill(Color.CYAN);
            gc.setFont(javafx.scene.text.Font.font("Georgia", 11));
            gc.fillText("⚡ SPEED ACTIVE", HEART_X, 90);
        }

        // ── Dagger damage indicator ───────────────────────────────────────────
        gc.setFill(Color.color(0, 0, 0, 0.45));
        gc.fillRoundRect(HEART_X - 4, 97, 90, 18, 5, 5);
        gc.setFill(Color.web("#e8c87a"));
        gc.setFont(javafx.scene.text.Font.font("Georgia", 11));
        gc.fillText("⚔ DMG: " + daggerDamage, HEART_X, 111);
    }
}