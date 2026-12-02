package deathwish;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class BossCora {
    private static final int MAX_HP = 100;
    private static final int WIDTH = 48;
    private static final int HEIGHT = 64;

    private int x;
    private int y;
    private int hp = MAX_HP;
    private int phase = 1;
    private int attackTimer = 45;
    private int telegraphTimer;
    private int sweepTimer;
    private int hitFlashTimer;
    private boolean facingRight;
    private boolean enragedAnimation;
    private final List<Rectangle> orbs = new ArrayList<>();
    private final List<Rectangle> sweeps = new ArrayList<>();
    private final List<Integer> orbDx = new ArrayList<>();
    private final List<Integer> orbDy = new ArrayList<>();

    public BossCora(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public void update(Player player, World world) {
        if (hp <= 0) {
            world.setExitReached(true);
            return;
        }
        if (hitFlashTimer > 0) {
            hitFlashTimer--;
        }

        int targetX = player.getX() + (player.getX() < world.getWidth() / 2 ? 150 : -180);
        targetX = Math.max(2 * World.TILE_SIZE, Math.min(world.getWidth() - 3 * World.TILE_SIZE, targetX));
        int moveStep = phase == 1 ? 2 : 3;
        if (Math.abs(targetX - x) > moveStep) {
            x += Integer.signum(targetX - x) * moveStep;
        }

        facingRight = player.getX() >= x;
        int baseHoverY = (World.WORLD_HEIGHT - 3) * World.TILE_SIZE - HEIGHT + 10;
        y = baseHoverY + (int) (Math.sin(System.nanoTime() / 320000000.0) * 10);

        if (sweepTimer > 0) {
            sweepTimer--;
        } else if (!sweeps.isEmpty()) {
            sweeps.clear();
        }

        if (telegraphTimer > 0) {
            telegraphTimer--;
            if (telegraphTimer == 0) {
                spawnOrb(player);
                if (phase == 2) {
                    spawnSweep();
                }
            }
        } else {
            attackTimer--;
            if (attackTimer <= 0) {
                telegraphTimer = 32;
                attackTimer = phase == 1 ? 85 : 60;
            }
        }

        for (int i = orbs.size() - 1; i >= 0; i--) {
            Rectangle orb = orbs.get(i);
            orb.x += orbDx.get(i);
            orb.y += orbDy.get(i);
            if (orb.intersects(player.getBounds())) {
                player.takeSleepHit(18);
                orbs.remove(i);
                orbDx.remove(i);
                orbDy.remove(i);
            } else if (orb.x < -40 || orb.x > world.getWidth() + 40 || orb.y < -40 || orb.y > world.getHeight() + 40) {
                orbs.remove(i);
                orbDx.remove(i);
                orbDy.remove(i);
            }
        }

        for (Rectangle sweep : sweeps) {
            if (sweep.intersects(player.getBounds())) {
                player.takeSleepHit(30);
            }
        }

        if (player.getBounds().intersects(getBounds())) {
            player.takeSleepHit(35);
        }
    }

    private void spawnOrb(Player player) {
        int centerX = x + WIDTH / 2;
        int centerY = y + HEIGHT / 2;
        int targetX = player.getX() + player.getWidth() / 2;
        int targetY = player.getY() + player.getHeight() / 2;
        double angle = Math.atan2(targetY - centerY, targetX - centerX);
        double speed = phase == 1 ? 6.0 : 8.0;

        orbs.add(new Rectangle(centerX - 8, centerY - 8, 16, 16));
        orbDx.add((int) Math.round(Math.cos(angle) * speed));
        orbDy.add((int) Math.round(Math.sin(angle) * speed));
    }

    private void spawnSweep() {
        sweepTimer = 42;
        int sweepY = (World.WORLD_HEIGHT - 3) * World.TILE_SIZE;
        sweeps.clear();
        for (int column = 2; column < World.WORLD_WIDTH - 2; column += 5) {
            sweeps.add(new Rectangle(column * World.TILE_SIZE, sweepY, 3 * World.TILE_SIZE, 2 * World.TILE_SIZE));
        }
    }

    public void takeDamage(int amount) {
        if (hp <= 0) {
            return;
        }
        hp = Math.max(0, hp - amount);
        hitFlashTimer = 10;
        if (hp <= MAX_HP / 2 && phase == 1) {
            phase = 2;
            enragedAnimation = true;
        }
    }

    public void draw(Graphics2D graphics) {
        BufferedImage sprite;
        if (phase == 1) {
            sprite = AssetLoader.getImage(telegraphTimer > 0
                    ? "boss_angel_of_death/angel_attack_1.png"
                    : "boss_angel_of_death/angel_idle_1.png");
        } else {
            sprite = AssetLoader.getImage(enragedAnimation
                    ? "boss_angel_of_death/angel_final_phase_enraged.png"
                    : "boss_angel_of_death/angel_float_1.png");
        }

        if (sprite != null) {
            graphics.drawImage(sprite, facingRight ? x : x + WIDTH,
                    y, facingRight ? WIDTH : -WIDTH, HEIGHT, null);
        } else {
            graphics.setColor(phase == 1 ? new Color(180, 190, 210) : new Color(130, 58, 230));
            graphics.fillRect(x, y, WIDTH, HEIGHT);
        }

        if (hitFlashTimer > 0) {
            graphics.setColor(new Color(255, 255, 255, 130));
            graphics.fillRect(x, y, WIDTH, HEIGHT);
        }

        for (Rectangle sweep : sweeps) {
            graphics.setColor(new Color(240, 68, 68, 150));
            graphics.fillRect(sweep.x, sweep.y, sweep.width, sweep.height);
        }

        for (Rectangle orb : orbs) {
            BufferedImage orbSprite = AssetLoader.getImage("boss_angel_of_death/angel_green_orb_projectile.png");
            if (orbSprite != null) {
                graphics.drawImage(orbSprite, orb.x, orb.y, orb.width, orb.height, null);
            } else {
                graphics.setColor(new Color(120, 255, 150));
                graphics.fillOval(orb.x, orb.y, orb.width, orb.height);
            }
        }

        graphics.setColor(new Color(12, 14, 20, 220));
        graphics.fillRoundRect(320, 12, 640, 38, 8, 8);
        graphics.setColor(new Color(80, 18, 24));
        graphics.fillRect(336, 28, 608, 14);
        graphics.setColor(phase == 1 ? new Color(220, 95, 95) : new Color(178, 82, 255));
        graphics.fillRect(336, 28, (int) (608 * (hp / (double) MAX_HP)), 14);
        graphics.setColor(Color.WHITE);
        graphics.drawRect(336, 28, 608, 14);
        graphics.setColor(new Color(245, 245, 248));
        graphics.drawString("CORA - " + (phase == 1 ? "ANGEL OF DEATH" : "ENRAGED PHASE"),
                336, 24);
    }

    public Rectangle getBounds() {
        return new Rectangle(x, y, WIDTH, HEIGHT);
    }

    public boolean isDead() {
        return hp <= 0;
    }

    public int getHp() {
        return hp;
    }

    public int getPhase() {
        return phase;
    }
}