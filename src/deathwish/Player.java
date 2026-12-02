package deathwish;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

public class Player {
    public static final int WIDTH = 22;
    public static final int HEIGHT = 28;
    public static final int MAX_SLEEP = 100;
    public static final int FAIRY_HIT_SLEEP = 25;

    private static final int MOVE_SPEED = 5;
    private static final int AIR_DRIFT = 4;
    private static final int JUMP_SPEED = 12;
    private static final int SECOND_JUMP_SPEED = 14;
    private static final int GRAVITY = 1;
    private static final int MAX_FALL_SPEED = 9;
    private static final int INVULNERABILITY_FRAMES = 60;
    private static final int HURT_ANIM_FRAMES = 18;
    private static final int ATTACK_ANIM_FRAMES = 12;

    private static final int DRAW_WIDTH = 36;
    private static final int DRAW_HEIGHT = 44;

    private final SpriteAnimator animator = new SpriteAnimator();

    private int x;
    private int y;
    private int verticalSpeed;
    private boolean onGround;
    private int coyoteFrames;
    private int jumpBufferFrames;
    private int jumpsUsed;
    private int sleepMeter;
    private int invulnerabilityTimer;
    private int hurtAnimationTimer;
    private int attackAnimationTimer;
    private boolean asleepOrDead;
    private boolean fatalHazardDeath;
    private boolean facingRight = true;
    private boolean movingHorizontally;
    private int spawnX;
    private int spawnY;

    public Player(int x, int y) {
        this.x = x;
        this.y = y;
        this.spawnX = x;
        this.spawnY = y;
        updateAnimationState(false);
    }

    public void update(World world, boolean movingLeft, boolean movingRight, boolean jumpPressed) {
        if (invulnerabilityTimer > 0) {
            invulnerabilityTimer--;
        }
        if (hurtAnimationTimer > 0) {
            hurtAnimationTimer--;
        }
        if (attackAnimationTimer > 0) {
            attackAnimationTimer--;
        }

        if (jumpPressed) {
            jumpBufferFrames = 8;
        } else if (jumpBufferFrames > 0) {
            jumpBufferFrames--;
        }

        if (onGround) {
            coyoteFrames = 8;
            jumpsUsed = 0;
        } else if (coyoteFrames > 0) {
            coyoteFrames--;
        }

        int horizontalSpeed = 0;
        if (movingLeft) {
            horizontalSpeed -= onGround ? MOVE_SPEED : AIR_DRIFT;
        }
        if (movingRight) {
            horizontalSpeed += onGround ? MOVE_SPEED : AIR_DRIFT;
        }

        if (horizontalSpeed > 0) {
            facingRight = true;
        } else if (horizontalSpeed < 0) {
            facingRight = false;
        }
        movingHorizontally = (horizontalSpeed != 0);

        moveHorizontally(world, horizontalSpeed);

        if (jumpBufferFrames > 0) {
            if (coyoteFrames > 0 || onGround) {
                verticalSpeed = -JUMP_SPEED;
                onGround = false;
                coyoteFrames = 0;
                jumpsUsed = 1;
                jumpBufferFrames = 0;
            } else if (jumpsUsed < 2) {
                verticalSpeed = -SECOND_JUMP_SPEED;
                jumpsUsed = 2;
                jumpBufferFrames = 0;
            }
        }

        verticalSpeed = Math.min(verticalSpeed + GRAVITY, MAX_FALL_SPEED);
        moveVertically(world, verticalSpeed);

        updateAnimationState(false);
        animator.update();
    }

    public void triggerAttackAnimation() {
        attackAnimationTimer = ATTACK_ANIM_FRAMES;
    }

    public Rectangle getAttackHitbox() {
        int reach = 56;
        int slashX = facingRight ? x + WIDTH - 4 : x - reach + 4;
        return new Rectangle(slashX, y - 10, reach, HEIGHT + 20);
    }

    public void updateSetpieceAnimation(boolean asleepPose) {
        movingHorizontally = false;
        updateAnimationState(asleepPose);
        animator.update();
    }

    public void updateFailureAnimation() {
        movingHorizontally = false;
        updateAnimationState(false);
        animator.update();
    }

    private void updateAnimationState(boolean forceSleepPose) {
        String baseState;
        String prefix;
        int frameCount;
        int speed;
        boolean loop;

        if (asleepOrDead) {
            if (fatalHazardDeath) {
                baseState = "DEATH";
                prefix = "player_max/max_death_";
                frameCount = 3;
                speed = 8;
                loop = false;
            } else {
                baseState = "SLEEP";
                prefix = "player_max/max_sleep_";
                frameCount = 4;
                speed = 9;
                loop = false;
            }
        } else if (forceSleepPose) {
            baseState = "SLEEP";
            prefix = "player_max/max_sleep_";
            frameCount = 4;
            speed = 10;
            loop = false;
        } else if (hurtAnimationTimer > 0) {
            baseState = "HURT";
            prefix = "player_max/max_hurt_";
            frameCount = 3;
            speed = 6;
            loop = false;
        } else if (!onGround) {
            if (verticalSpeed < 0) {
                baseState = "JUMP";
                prefix = "player_max/max_jump_";
                frameCount = 4;
                speed = 5;
                loop = false;
            } else {
                baseState = "FALL";
                prefix = "player_max/max_fall_";
                frameCount = 5;
                speed = 5;
                loop = true;
            }
        } else if (movingHorizontally) {
            baseState = "RUN";
            prefix = "player_max/max_run_";
            frameCount = 7;
            speed = 4;
            loop = true;
        } else {
            baseState = "IDLE";
            prefix = "player_max/max_idle_";
            frameCount = 4;
            speed = 9;
            loop = true;
        }

        String stateKey = baseState + (facingRight ? "_R" : "_L");
        BufferedImage[] frames = facingRight
                ? AssetLoader.getAnimationFrames(prefix, frameCount)
                : AssetLoader.getFlippedAnimationFrames(prefix, frameCount);
        animator.setAnimation(stateKey, frames, speed, loop);
    }

    public void draw(Graphics2D graphics) {
        BufferedImage frame = animator.getCurrentFrame();
        boolean blinkHalfAlpha = invulnerabilityTimer > 0 && !asleepOrDead && (invulnerabilityTimer / 4) % 2 == 1;

        if (frame != null) {
            Graphics2D g2d = (Graphics2D) graphics.create();
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            if (blinkHalfAlpha) {
                Composite old = g2d.getComposite();
                g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.45f));
                drawAlignedSprite(g2d, frame);
                g2d.setComposite(old);
            } else {
                drawAlignedSprite(g2d, frame);
            }
            if (attackAnimationTimer > 0) {
                drawSlashArc(g2d);
            }
            g2d.dispose();
            return;
        }

        if (blinkHalfAlpha) {
            graphics.setColor(new Color(140, 190, 255, 160));
        } else {
            graphics.setColor(new Color(225, 228, 235));
        }
        graphics.fillRect(x, y, WIDTH, HEIGHT);
        if (attackAnimationTimer > 0) {
            Graphics2D g2d = (Graphics2D) graphics.create();
            drawSlashArc(g2d);
            g2d.dispose();
        }
    }

    private void drawSlashArc(Graphics2D g2d) {
        Rectangle box = getAttackHitbox();
        int alpha = Math.min(220, attackAnimationTimer * 18);
        g2d.setColor(new Color(192, 132, 252, alpha / 3));
        g2d.fillRoundRect(box.x, box.y + 4, box.width, box.height - 8, 16, 16);
        g2d.setStroke(new BasicStroke(3f));
        g2d.setColor(new Color(243, 232, 255, alpha));
        if (facingRight) {
            g2d.drawArc(box.x - 10, box.y + 2, box.width, box.height - 4, -65, 130);
        } else {
            g2d.drawArc(box.x + 10, box.y + 2, box.width, box.height - 4, 115, 130);
        }
    }

    private void drawAlignedSprite(Graphics2D g2d, BufferedImage frame) {
        double scale = DRAW_HEIGHT / 120.0;
        int renderW = Math.max(DRAW_WIDTH - 4, (int) Math.round(frame.getWidth() * scale));
        int renderH = Math.max(20, (int) Math.round(frame.getHeight() * scale));
        int drawX = x + (WIDTH - renderW) / 2;
        int drawY = (y + HEIGHT) - renderH + 2;
        g2d.drawImage(frame, drawX, drawY, renderW, renderH, null);
    }

    public void takeSleepHit(int amount) {
        if (invulnerabilityTimer > 0 || asleepOrDead) {
            return;
        }

        sleepMeter = Math.min(MAX_SLEEP, sleepMeter + amount);
        invulnerabilityTimer = INVULNERABILITY_FRAMES;
        hurtAnimationTimer = HURT_ANIM_FRAMES;

        if (sleepMeter >= MAX_SLEEP) {
            asleepOrDead = true;
            fatalHazardDeath = false;
            updateAnimationState(false);
            return;
        }

        verticalSpeed = -4;
        updateAnimationState(false);
    }

    public void triggerFatalDamage() {
        sleepMeter = MAX_SLEEP;
        asleepOrDead = true;
        fatalHazardDeath = true;
        updateAnimationState(false);
    }

    public void setCheckpoint(int checkpointX, int checkpointY) {
        this.spawnX = checkpointX;
        this.spawnY = checkpointY;
    }

    public void respawnAtCheckpoint() {
        this.x = spawnX;
        this.y = spawnY;
        this.verticalSpeed = 0;
        this.onGround = false;
        this.coyoteFrames = 0;
        this.jumpBufferFrames = 0;
        this.jumpsUsed = 0;
        this.sleepMeter = 0;
        this.invulnerabilityTimer = 30;
        this.hurtAnimationTimer = 0;
        this.attackAnimationTimer = 0;
        this.asleepOrDead = false;
        this.fatalHazardDeath = false;
        this.facingRight = true;
        this.movingHorizontally = false;
        this.animator.reset();
        updateAnimationState(false);
    }

    public void setPosition(int newX, int newY) {
        this.x = newX;
        this.y = newY;
    }

    public void setFacingRight(boolean facingRight) {
        this.facingRight = facingRight;
    }

    public boolean isAsleepOrDead() {
        return asleepOrDead;
    }

    public boolean isFatalHazardDeath() {
        return fatalHazardDeath;
    }

    public int getSleepMeter() {
        return sleepMeter;
    }

    public int getMaxSleep() {
        return MAX_SLEEP;
    }

    public Rectangle getBounds() {
        return new Rectangle(x, y, WIDTH, HEIGHT);
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getWidth() {
        return WIDTH;
    }

    public int getHeight() {
        return HEIGHT;
    }

    private void moveHorizontally(World world, int distance) {
        int direction = Integer.signum(distance);
        for (int step = 0; step < Math.abs(distance); step++) {
            if (world.collides(x + direction, y, WIDTH, HEIGHT)) {
                return;
            }
            x += direction;
        }
    }

    private void moveVertically(World world, int distance) {
        int direction = Integer.signum(distance);
        onGround = false;

        for (int step = 0; step < Math.abs(distance); step++) {
            if (world.collides(x, y + direction, WIDTH, HEIGHT)) {
                if (direction > 0) {
                    onGround = true;
                    coyoteFrames = 8;
                }
                verticalSpeed = 0;
                return;
            }
            y += direction;
        }
    }
}