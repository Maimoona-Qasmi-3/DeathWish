package deathwish;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

public class Projectile {
    private static final int SIZE = 8;
    private static final int DRAW_SIZE = 20;
    private static final double MAX_RANGE_PIXELS = 6.0 * World.TILE_SIZE;

    private final SpriteAnimator animator = new SpriteAnimator();

    private double x;
    private double y;
    private final double velocityX;
    private final double velocityY;
    private double distanceTraveled;
    private boolean expired;

    public Projectile(double x, double y, double dirX, double dirY, double speed) {
        this.x = x - SIZE / 2.0;
        this.y = y - SIZE / 2.0;

        double magnitude = Math.hypot(dirX, dirY);
        if (magnitude < 0.0001) {
            this.velocityX = speed;
            this.velocityY = 0;
        } else {
            this.velocityX = (dirX / magnitude) * speed;
            this.velocityY = (dirY / magnitude) * speed;
        }

        BufferedImage[] frames = AssetLoader.getAnimationFrames("enemy_sleep_fairy/fairy_projectile_", 3);
        animator.setAnimation("ORB", frames, 5, true);
    }

    public void update(World world) {
        if (expired) {
            return;
        }

        x += velocityX;
        y += velocityY;
        distanceTraveled += Math.hypot(velocityX, velocityY);
        animator.update();

        if (distanceTraveled >= MAX_RANGE_PIXELS) {
            expired = true;
            return;
        }

        if (world.collides((int) Math.round(x), (int) Math.round(y), SIZE, SIZE)) {
            expired = true;
        }
    }

    public void draw(Graphics2D graphics) {
        if (expired) {
            return;
        }
        double lifeRatio = Math.max(0.0, 1.0 - (distanceTraveled / MAX_RANGE_PIXELS));
        float alphaFloat = (float) Math.max(0.35, Math.min(1.0, 0.45 + 0.55 * lifeRatio));

        BufferedImage frame = animator.getCurrentFrame();
        if (frame != null) {
            Graphics2D g2d = (Graphics2D) graphics.create();
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            Composite old = g2d.getComposite();
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alphaFloat));
            int drawX = (int) Math.round(x + SIZE / 2.0 - DRAW_SIZE / 2.0);
            int drawY = (int) Math.round(y + SIZE / 2.0 - DRAW_SIZE / 2.0);
            g2d.drawImage(frame, drawX, drawY, DRAW_SIZE, DRAW_SIZE, null);
            g2d.setComposite(old);
            g2d.dispose();
            return;
        }

        int alpha = (int) (110 + 145 * lifeRatio);
        graphics.setColor(new Color(168, 85, 247, alpha));
        graphics.fillOval((int) Math.round(x), (int) Math.round(y), SIZE, SIZE);
        graphics.setColor(new Color(233, 213, 255, alpha));
        graphics.fillOval((int) Math.round(x) + 2, (int) Math.round(y) + 2, SIZE - 4, SIZE - 4);
    }

    public Rectangle getBounds() {
        return new Rectangle((int) Math.round(x), (int) Math.round(y), SIZE, SIZE);
    }

    public boolean intersects(Player player) {
        return !expired && getBounds().intersects(player.getBounds());
    }

    public boolean isExpired() {
        return expired;
    }

    public int getX() {
        return (int) Math.round(x);
    }

    public int getY() {
        return (int) Math.round(y);
    }
}
