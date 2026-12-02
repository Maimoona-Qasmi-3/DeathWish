package deathwish;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

public class Enemy {
    private static final int WIDTH = 24;
    private static final int HEIGHT = 24;
    private static final int DRAW_WIDTH = 44;
    private static final int DRAW_HEIGHT = 48;
    private static final int DETECTION_RANGE_X = 260;
    private static final int DETECTION_RANGE_Y = 120;
    private static final int ATTACK_COOLDOWN_FRAMES = 90;
    private static final int ATTACK_ANIM_FRAMES = 22;
    private static final double PROJECTILE_SPEED = 4.2;

    private final SpriteAnimator animator = new SpriteAnimator();

    private final int initialX;
    private final int initialY;
    private int x;
    private int y;
    private final int minX;
    private final int maxX;
    private int direction = 1;
    private boolean facingRight = true;
    private final int speed = 2;
    private int attackCooldown = 30;
    private int attackAnimTimer = 0;
    private int bobCounter = 0;
    private int hp = 2;
    private int hitFlashTimer = 0;

    public Enemy(int x, int y, int minX, int maxX) {
        this.initialX = x;
        this.initialY = y;
        this.x = x;
        this.y = y;
        this.minX = minX;
        this.maxX = maxX;
        updateAnimationState();
    }

    public void reset() {
        this.x = initialX;
        this.y = initialY;
        this.direction = 1;
        this.facingRight = true;
        this.attackCooldown = 30;
        this.attackAnimTimer = 0;
        this.bobCounter = 0;
        this.hp = 2;
        this.hitFlashTimer = 0;
        this.animator.reset();
        updateAnimationState();
    }

    public void takeDamage(int amount) {
        hp = Math.max(0, hp - amount);
        hitFlashTimer = 8;
        direction *= -1;
    }

    public boolean isDead() {
        return hp <= 0;
    }

    public void update(Player player, World world) {
        bobCounter++;
        if (attackCooldown > 0) {
            attackCooldown--;
        }
        if (attackAnimTimer > 0) {
            attackAnimTimer--;
        }
        if (hitFlashTimer > 0) {
            hitFlashTimer--;
        }

        int nextX = x + direction * speed;
        if (nextX <= minX || nextX + WIDTH >= maxX || world.collides(nextX, y, WIDTH, HEIGHT)) {
            direction *= -1;
        } else {
            x = nextX;
        }

        int playerCenterX = player.getX() + player.getWidth() / 2;
        int playerCenterY = player.getY() + player.getHeight() / 2;
        int enemyCenterX = x + WIDTH / 2;
        int enemyCenterY = y + HEIGHT / 2;

        int dx = playerCenterX - enemyCenterX;
        int dy = playerCenterY - enemyCenterY;

        boolean playerInRange = Math.abs(dx) <= DETECTION_RANGE_X && Math.abs(dy) <= DETECTION_RANGE_Y;
        if (playerInRange) {
            facingRight = dx >= 0;
        } else {
            facingRight = direction >= 0;
        }

        if (attackCooldown == 0 && playerInRange) {
            world.spawnProjectile(enemyCenterX, enemyCenterY, dx, dy, PROJECTILE_SPEED);
            attackCooldown = ATTACK_COOLDOWN_FRAMES;
            attackAnimTimer = ATTACK_ANIM_FRAMES;
        }

        updateAnimationState();
        animator.update();
    }

    private void updateAnimationState() {
        String baseState;
        String prefix;
        int frameCount;
        int animSpeed;
        boolean loop;

        if (attackAnimTimer > 0) {
            baseState = "ATTACK";
            prefix = "enemy_sleep_fairy/fairy_attack_";
            frameCount = 3;
            animSpeed = 6;
            loop = false;
        } else if (speed > 0) {
            baseState = "FLY";
            prefix = "enemy_sleep_fairy/fairy_fly_";
            frameCount = 4;
            animSpeed = 6;
            loop = true;
        } else {
            baseState = "IDLE";
            prefix = "enemy_sleep_fairy/fairy_idle_";
            frameCount = 5;
            animSpeed = 8;
            loop = true;
        }

        String stateKey = baseState + (facingRight ? "_R" : "_L");
        BufferedImage[] frames = facingRight
                ? AssetLoader.getAnimationFrames(prefix, frameCount)
                : AssetLoader.getFlippedAnimationFrames(prefix, frameCount);
        animator.setAnimation(stateKey, frames, animSpeed, loop);
    }

    public void draw(Graphics2D graphics) {
        BufferedImage frame = animator.getCurrentFrame();
        int hoverOffset = (int) Math.round(Math.sin(bobCounter * 0.12) * 3.0);

        if (frame != null) {
            Graphics2D g2d = (Graphics2D) graphics.create();
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            double scale = DRAW_HEIGHT / 150.0;
            int renderW = Math.max(DRAW_WIDTH, (int) Math.round(frame.getWidth() * scale));
            int renderH = Math.max(DRAW_HEIGHT, (int) Math.round(frame.getHeight() * scale));
            int drawX = x + (WIDTH - renderW) / 2;
            int drawY = (y + HEIGHT) - renderH + hoverOffset;
            g2d.drawImage(frame, drawX, drawY, renderW, renderH, null);
            if (hitFlashTimer > 0) {
                g2d.setColor(new Color(255, 255, 255, 140));
                g2d.fillOval(x, y + hoverOffset, WIDTH, HEIGHT);
            }
            g2d.dispose();
            return;
        }

        graphics.setColor(hitFlashTimer > 0 ? Color.WHITE : new Color(181, 42, 42));
        graphics.fillRect(x, y + hoverOffset, WIDTH, HEIGHT);
        graphics.setColor(new Color(255, 214, 130));
        graphics.fillRect(x + 6, y + 6 + hoverOffset, 5, 5);
        graphics.fillRect(x + 13, y + 6 + hoverOffset, 5, 5);
    }

    public Rectangle getBounds() {
        return new Rectangle(x, y, WIDTH, HEIGHT);
    }

    public boolean intersects(Player player) {
        return getBounds().intersects(player.getBounds());
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }
}