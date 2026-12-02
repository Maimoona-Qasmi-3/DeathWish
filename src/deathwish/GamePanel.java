package deathwish;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.InputMap;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.Timer;

public class GamePanel extends JPanel {
    private static final int TOTAL_LEVELS = 4;
    private static final int SETPIECE_DURATION_FRAMES = 150;
    private static final int FAILED_DURATION_FRAMES = 75;

    private final MenuRenderer menuRenderer = new MenuRenderer();
    private final Random seedGenerator = new Random();

    private GameState currentState = GameState.MAIN_MENU;
    private GameState previousStateBeforePause = GameState.PLAYING_GAME_ROOM;
    private GameState previousStateBeforeControls = GameState.MAIN_MENU;

    private int currentLevelNumber = 1;
    private long currentLevelSeed = 1001L;
    private World world;
    private Player player;
    private BossCora bossCora;

    private int menuSelectedIndex = 0;
    private int transitionTimer = 0;
    private int attackCooldown = 0;

    private boolean movingLeft;
    private boolean movingRight;
    private boolean jumpPressed;

    public GamePanel() {
        AssetLoader.preloadAllAssets();
        this.world = new World(LevelConfig.forLevel(1), RoomType.CHECKPOINT_ROOM, currentLevelSeed);
        this.player = new Player(world.getSpawnX(), world.getSpawnY());

        setPreferredSize(new Dimension(world.getWidth(), world.getHeight()));
        setBackground(new Color(14, 16, 22));
        setupControls();
        setupMouseControls();

        Timer gameTimer = new Timer(16, event -> updateGame());
        gameTimer.start();
    }

    private void startNewRun() {
        currentLevelNumber = 1;
        currentLevelSeed = Math.abs(seedGenerator.nextLong() % 900000L) + 100000L;
        loadRoom(currentLevelNumber, RoomType.CHECKPOINT_ROOM);
    }

    private void restartCurrentLevel() {
        currentLevelSeed = Math.abs(seedGenerator.nextLong() % 900000L) + 100000L;
        loadRoom(currentLevelNumber, RoomType.CHECKPOINT_ROOM);
    }

    private void loadRoom(int levelNumber, RoomType roomType) {
        clearMovementInputs();
        attackCooldown = 0;
        LevelConfig config = LevelConfig.forLevel(levelNumber);
        world = new World(config, roomType, currentLevelSeed);
        player = new Player(world.getSpawnX(), world.getSpawnY());
        player.respawnAtCheckpoint();

        if (roomType == RoomType.CHECKPOINT_ROOM) {
            currentState = GameState.PLAYING_CHECKPOINT;
        } else if (roomType == RoomType.GAME_ROOM) {
            currentState = (levelNumber == 4) ? GameState.BOSS_FIGHT : GameState.PLAYING_GAME_ROOM;
            bossCora = (levelNumber == 4) ? new BossCora(31 * World.TILE_SIZE, 10 * World.TILE_SIZE) : null;
        } else {
            currentState = GameState.PLAYING_SETPIECE;
            transitionTimer = SETPIECE_DURATION_FRAMES;
            player.setPosition((world.getWidth() / 2) - 90, (World.WORLD_HEIGHT - 3) * World.TILE_SIZE);
            player.setFacingRight(true);
            player.updateSetpieceAnimation(false);
        }
    }

    private void clearMovementInputs() {
        movingLeft = false;
        movingRight = false;
        jumpPressed = false;
    }

    private void updateGame() {
        switch (currentState) {
            case MAIN_MENU:
            case CONTROLS:
            case PAUSED:
            case ENDING:
                break;

            case PLAYING_CHECKPOINT:
            case PLAYING_GAME_ROOM:
            case BOSS_FIGHT:
                if (attackCooldown > 0) {
                    attackCooldown--;
                }
                player.update(world, movingLeft, movingRight, jumpPressed);
                world.update(player);
                if (currentState == GameState.BOSS_FIGHT && bossCora != null) {
                    bossCora.update(player, world);
                    world.setExitReached(bossCora.isDead());
                }

                if (player.isAsleepOrDead()) {
                    clearMovementInputs();
                    currentState = GameState.PLAYER_FAILED;
                    transitionTimer = FAILED_DURATION_FRAMES;
                } else if (world.isExitReached()) {
                    advanceRoom();
                }
                break;

            case PLAYING_SETPIECE:
                transitionTimer--;
                boolean asleepPose = transitionTimer < (SETPIECE_DURATION_FRAMES / 2);
                player.updateSetpieceAnimation(asleepPose);
                if (transitionTimer <= 0) {
                    if (currentLevelNumber < TOTAL_LEVELS) {
                        currentLevelNumber++;
                        currentLevelSeed = Math.abs(seedGenerator.nextLong() % 900000L) + 100000L;
                        loadRoom(currentLevelNumber, RoomType.CHECKPOINT_ROOM);
                    } else {
                        menuSelectedIndex = 0;
                        currentState = GameState.ENDING;
                    }
                }
                break;

            case PLAYER_FAILED:
                transitionTimer--;
                player.updateFailureAnimation();
                if (transitionTimer <= 0) {
                    loadRoom(currentLevelNumber, RoomType.CHECKPOINT_ROOM);
                }
                break;

            case LEVEL_TRANSITION:
                transitionTimer--;
                if (transitionTimer <= 0) {
                    loadRoom(currentLevelNumber, RoomType.GAME_ROOM);
                }
                break;
        }

        jumpPressed = false;
        repaint();
    }

    private void advanceRoom() {
        RoomType currentRoom = world.getRoomType();
        if (currentRoom == RoomType.CHECKPOINT_ROOM) {
            loadRoom(currentLevelNumber, RoomType.GAME_ROOM);
        } else if (currentRoom == RoomType.GAME_ROOM) {
            if (currentLevelNumber == TOTAL_LEVELS) {
                menuSelectedIndex = 0;
                currentState = GameState.ENDING;
            } else {
                loadRoom(currentLevelNumber, RoomType.SETPIECE_ROOM);
            }
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        int width = getWidth();
        int height = getHeight();

        if (currentState == GameState.MAIN_MENU) {
            menuRenderer.drawMainMenu(g, width, height, getActiveMenuButtons(), menuSelectedIndex);
            g.dispose();
            return;
        }

        if (currentState == GameState.ENDING) {
            menuRenderer.drawEndingScreen(g, width, height, getActiveMenuButtons(), menuSelectedIndex);
            g.dispose();
            return;
        }

        world.draw(g);
        for (Enemy enemy : world.getEnemies()) {
            enemy.draw(g);
        }
        for (Projectile projectile : world.getProjectiles()) {
            projectile.draw(g);
        }
        player.draw(g);
        if (currentState == GameState.BOSS_FIGHT && bossCora != null) {
            bossCora.draw(g);
        }
        drawHud(g);

        if (currentState == GameState.PLAYING_SETPIECE) {
            drawSetpieceOverlay(g, width, height);
        } else if (currentState == GameState.PLAYER_FAILED) {
            drawFailedOverlay(g, width, height);
        } else if (currentState == GameState.PAUSED) {
            menuRenderer.drawPauseOverlay(g, width, height, getActiveMenuButtons(), menuSelectedIndex);
        } else if (currentState == GameState.CONTROLS) {
            menuRenderer.drawControlsScreen(g, width, height, getActiveMenuButtons(), menuSelectedIndex);
        }

        g.dispose();
    }

    private void drawHud(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        // Top-left HUD card with Max portrait icon and Sleep Meter
        g.setColor(new Color(12, 14, 20, 185));
        g.fillRoundRect(12, 10, 232, 46, 8, 8);
        g.setColor(new Color(210, 215, 225, 90));
        g.drawRoundRect(12, 10, 232, 46, 8, 8);

        BufferedImage portrait = AssetLoader.getImage("player_max/max_portrait.png");
        int textStartX = 18;
        if (portrait != null) {
            g.drawImage(portrait, 16, 13, 24, 40, null);
            textStartX = 46;
        }

        int barWidth = 184;
        int barHeight = 13;
        int sleepValue = player.getSleepMeter();
        int maxSleep = player.getMaxSleep();
        int fillWidth = (int) Math.round(barWidth * (sleepValue / (double) maxSleep));

        g.setFont(new Font("Monospaced", Font.BOLD, 12));
        g.setColor(new Color(245, 247, 250, 235));
        g.drawString("SLEEP METER: " + sleepValue + " / " + maxSleep, textStartX, 25);

        g.setColor(new Color(35, 38, 46));
        g.fillRect(textStartX, 32, barWidth, barHeight);
        g.setColor(sleepValue >= 75 ? new Color(239, 68, 68) : new Color(139, 92, 246));
        g.fillRect(textStartX, 32, fillWidth, barHeight);
        g.setColor(new Color(210, 215, 225, 170));
        g.drawRect(textStartX, 32, barWidth, barHeight);

        String roomLabel = formatRoomName(world.getRoomType());
        String statusText = world.getLevelConfig().getLevelName()
                + "  |  "
                + roomLabel
                + "  |  Seed: "
                + world.getLevelSeed();

        g.setFont(new Font("Monospaced", Font.BOLD, 13));
        FontMetrics fm = g.getFontMetrics();
        int statusW = fm.stringWidth(statusText);
        g.setColor(new Color(12, 14, 20, 175));
        g.fillRoundRect(getWidth() - statusW - 28, 10, statusW + 18, 24, 6, 6);
        g.setColor(new Color(245, 247, 250, 235));
        g.drawString(statusText, getWidth() - statusW - 18, 26);

        if (world.getRoomType() == RoomType.CHECKPOINT_ROOM) {
            g.setColor(new Color(12, 14, 20, 170));
            g.fillRoundRect(12, 62, 560, 22, 6, 6);
            g.setColor(new Color(250, 204, 21));
            g.drawString("CHECKPOINT SANCTUARY: Walk right to the golden door to enter the Level.", 18, 77);
        } else if (currentState == GameState.BOSS_FIGHT) {
            g.setColor(new Color(12, 14, 20, 170));
            g.fillRoundRect(12, 62, 585, 22, 6, 6);
            g.setColor(new Color(248, 113, 113));
            g.drawString("HELL ARENA: Defeat Cora (Press F near her); the exit opens after the fight.", 18, 77);
        } else if (currentState == GameState.PLAYING_GAME_ROOM) {
            g.setColor(new Color(12, 14, 20, 170));
            g.fillRoundRect(12, 62, 430, 22, 6, 6);
            g.setColor(new Color(196, 181, 253));
            g.drawString("COMBAT: Press F to slash nearby Sleep Fairies.", 18, 77);
        }
    }

    private void drawSetpieceOverlay(Graphics2D g, int width, int height) {
        float progress = 1.0f - (transitionTimer / (float) SETPIECE_DURATION_FRAMES);
        int fadeAlpha = Math.min(220, Math.max(40, (int) (progress * 220)));

        BufferedImage setpiece = AssetLoader.getImage(world.getLevelConfig().getSetpieceRoomAsset());
        if (setpiece != null) {
            g.drawImage(setpiece, 0, 0, width, height, null);
        }
        BufferedImage tree = world.getLevelConfig().getLevelNumber() == 1
                ? AssetLoader.getImage("props_nature/tree_large.png")
                : null;
        if (tree != null) {
            int treeWidth = 240;
            int treeHeight = 300;
            g.drawImage(tree, width - treeWidth - 40, height - treeHeight - 30,
                    treeWidth, treeHeight, null);
        }
        BufferedImage deathFrame = AssetLoader.getImage(
                "player_max/max_death_" + (1 + (transitionTimer / 45) % 3) + ".png");
        if (deathFrame != null) {
            g.drawImage(deathFrame, width / 2 - 70, height - 190, 140, 170, null);
        }

        g.setColor(new Color(0, 0, 0, fadeAlpha));
        g.fillRect(0, 0, width, height);

        int bannerY = 92;
        g.setColor(new Color(14, 16, 22, 205));
        g.fillRect(0, bannerY - 34, width, 86);
        g.setColor(new Color(235, 75, 92, 180));
        g.drawLine(0, bannerY - 34, width, bannerY - 34);
        g.drawLine(0, bannerY + 52, width, bannerY + 52);

        g.setFont(new Font("Monospaced", Font.BOLD, 22));
        g.setColor(new Color(235, 75, 92));
        String title = world.getLevelConfig().getLevelName().toUpperCase() + " — SETPIECE";
        FontMetrics fm = g.getFontMetrics();
        g.drawString(title, (width - fm.stringWidth(title)) / 2, bannerY);

        g.setFont(new Font("Monospaced", Font.PLAIN, 16));
        g.setColor(new Color(240, 242, 248));
        String desc = world.getLevelConfig().getSetpieceDescription();
        FontMetrics fmDesc = g.getFontMetrics();
        g.drawString(desc, (width - fmDesc.stringWidth(desc)) / 2, bannerY + 32);
    }

    private void drawFailedOverlay(Graphics2D g, int width, int height) {
        g.setColor(new Color(18, 8, 14, 165));
        g.fillRect(0, 0, width, height);

        g.setFont(new Font("Monospaced", Font.BOLD, 26));
        g.setColor(new Color(239, 68, 68));
        String msg = player.isFatalHazardDeath()
                ? "MAX PERISHED IN REALM HAZARD"
                : "MAX FELL INTO DEEP SLUMBER";
        FontMetrics fm = g.getFontMetrics();
        g.drawString(msg, (width - fm.stringWidth(msg)) / 2, height / 2 - 48);

        g.setFont(new Font("Monospaced", Font.PLAIN, 15));
        g.setColor(new Color(225, 228, 235));
        String sub = "Returning to Checkpoint Room (Seed #" + currentLevelSeed + " preserved)...";
        FontMetrics fmSub = g.getFontMetrics();
        g.drawString(sub, (width - fmSub.stringWidth(sub)) / 2, height / 2 - 16);
    }

    private String formatRoomName(RoomType type) {
        switch (type) {
            case CHECKPOINT_ROOM:
                return "Checkpoint Room";
            case GAME_ROOM:
                return "Game Room";
            case SETPIECE_ROOM:
            default:
                return "Setpiece Room";
        }
    }

    private List<MenuRenderer.MenuButton> getActiveMenuButtons() {
        int w = getWidth() > 0 ? getWidth() : world.getWidth();
        int h = getHeight() > 0 ? getHeight() : world.getHeight();
        switch (currentState) {
            case MAIN_MENU:
                return menuRenderer.buildMainMenuButtons(w, h);
            case PAUSED:
                return menuRenderer.buildPauseMenuButtons(w, h);
            case CONTROLS:
                return menuRenderer.buildControlsButtons(w, h);
            case ENDING:
                return menuRenderer.buildEndingButtons(w, h);
            default:
                return Collections.emptyList();
        }
    }

    private boolean isMenuState() {
        return currentState == GameState.MAIN_MENU
                || currentState == GameState.PAUSED
                || currentState == GameState.CONTROLS
                || currentState == GameState.ENDING;
    }

    private boolean isPlayableState() {
        return currentState == GameState.PLAYING_CHECKPOINT
                || currentState == GameState.PLAYING_GAME_ROOM
                || currentState == GameState.BOSS_FIGHT;
    }

    private void executeMenuSelection(int index) {
        List<MenuRenderer.MenuButton> buttons = getActiveMenuButtons();
        if (index < 0 || index >= buttons.size()) {
            return;
        }
        String label = buttons.get(index).getLabel();

        if (currentState == GameState.MAIN_MENU) {
            if ("PLAY".equals(label)) {
                startNewRun();
            } else if ("CONTROLS".equals(label)) {
                previousStateBeforeControls = GameState.MAIN_MENU;
                menuSelectedIndex = 0;
                currentState = GameState.CONTROLS;
            } else if ("EXIT".equals(label)) {
                System.exit(0);
            }
        } else if (currentState == GameState.CONTROLS) {
            if ("BACK".equals(label)) {
                menuSelectedIndex = 0;
                currentState = previousStateBeforeControls;
            }
        } else if (currentState == GameState.PAUSED) {
            if ("RESUME".equals(label)) {
                clearMovementInputs();
                currentState = previousStateBeforePause;
            } else if ("RESTART LEVEL".equals(label)) {
                restartCurrentLevel();
            } else if ("CONTROLS".equals(label)) {
                previousStateBeforeControls = GameState.PAUSED;
                menuSelectedIndex = 0;
                currentState = GameState.CONTROLS;
            } else if ("MAIN MENU".equals(label)) {
                clearMovementInputs();
                menuSelectedIndex = 0;
                currentState = GameState.MAIN_MENU;
            } else if ("EXIT".equals(label)) {
                System.exit(0);
            }
        } else if (currentState == GameState.ENDING) {
            if ("RETURN TO MAIN MENU".equals(label)) {
                menuSelectedIndex = 0;
                currentState = GameState.MAIN_MENU;
            } else if ("EXIT".equals(label)) {
                System.exit(0);
            }
        }
    }

    private void setupMouseControls() {
        MouseAdapter mouseHandler = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                if (!isMenuState()) {
                    return;
                }
                Point p = e.getPoint();
                List<MenuRenderer.MenuButton> buttons = getActiveMenuButtons();
                for (int i = 0; i < buttons.size(); i++) {
                    if (buttons.get(i).getBounds().contains(p)) {
                        menuSelectedIndex = i;
                        repaint();
                        break;
                    }
                }
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (!isMenuState()) {
                    return;
                }
                Point p = e.getPoint();
                List<MenuRenderer.MenuButton> buttons = getActiveMenuButtons();
                for (int i = 0; i < buttons.size(); i++) {
                    if (buttons.get(i).getBounds().contains(p)) {
                        menuSelectedIndex = i;
                        executeMenuSelection(i);
                        repaint();
                        break;
                    }
                }
            }
        };
        addMouseListener(mouseHandler);
        addMouseMotionListener(mouseHandler);
    }

    private void performMeleeAttack() {
        if (!isPlayableState() || attackCooldown > 0) {
            return;
        }
        player.triggerAttackAnimation();
        Rectangle slashBox = player.getAttackHitbox();

        for (Iterator<Enemy> iterator = world.getEnemies().iterator(); iterator.hasNext();) {
            Enemy enemy = iterator.next();
            if (slashBox.intersects(enemy.getBounds())) {
                enemy.takeDamage(1);
                if (enemy.isDead()) {
                    iterator.remove();
                }
            }
        }

        if (currentState == GameState.BOSS_FIGHT && bossCora != null && !bossCora.isDead()) {
            Rectangle bossRange = new Rectangle(
                    bossCora.getBounds().x - 90,
                    bossCora.getBounds().y - 50,
                    bossCora.getBounds().width + 180,
                    bossCora.getBounds().height + 170);
            if (slashBox.intersects(bossCora.getBounds()) || bossRange.intersects(player.getBounds())) {
                bossCora.takeDamage(10);
            }
        }

        attackCooldown = 16;
    }

    private void setupControls() {
        bindKey("pressed F", "attack", this::performMeleeAttack);
        bindKey("pressed LEFT", "left-pressed", () -> {
            if (isPlayableState()) {
                movingLeft = true;
            }
        });
        bindKey("released LEFT", "left-released", () -> movingLeft = false);

        bindKey("pressed RIGHT", "right-pressed", () -> {
            if (isPlayableState()) {
                movingRight = true;
            }
        });
        bindKey("released RIGHT", "right-released", () -> movingRight = false);

        bindKey("pressed A", "a-pressed", () -> {
            if (isPlayableState()) {
                movingLeft = true;
            }
        });
        bindKey("released A", "a-released", () -> movingLeft = false);

        bindKey("pressed D", "d-pressed", () -> {
            if (isPlayableState()) {
                movingRight = true;
            }
        });
        bindKey("released D", "d-released", () -> movingRight = false);

        bindKey("pressed UP", "up-pressed", () -> {
            if (isMenuState()) {
                List<MenuRenderer.MenuButton> buttons = getActiveMenuButtons();
                if (!buttons.isEmpty()) {
                    menuSelectedIndex = (menuSelectedIndex - 1 + buttons.size()) % buttons.size();
                }
            } else if (isPlayableState()) {
                jumpPressed = true;
            }
        });

        bindKey("pressed W", "w-pressed", () -> {
            if (isMenuState()) {
                List<MenuRenderer.MenuButton> buttons = getActiveMenuButtons();
                if (!buttons.isEmpty()) {
                    menuSelectedIndex = (menuSelectedIndex - 1 + buttons.size()) % buttons.size();
                }
            } else if (isPlayableState()) {
                jumpPressed = true;
            }
        });

        bindKey("pressed DOWN", "down-pressed", () -> {
            if (isMenuState()) {
                List<MenuRenderer.MenuButton> buttons = getActiveMenuButtons();
                if (!buttons.isEmpty()) {
                    menuSelectedIndex = (menuSelectedIndex + 1) % buttons.size();
                }
            }
        });

        bindKey("pressed S", "s-pressed", () -> {
            if (isMenuState()) {
                List<MenuRenderer.MenuButton> buttons = getActiveMenuButtons();
                if (!buttons.isEmpty()) {
                    menuSelectedIndex = (menuSelectedIndex + 1) % buttons.size();
                }
            }
        });

        bindKey("pressed SPACE", "space-pressed", () -> {
            if (isMenuState()) {
                executeMenuSelection(menuSelectedIndex);
            } else if (isPlayableState()) {
                jumpPressed = true;
            }
        });

        bindKey("pressed ENTER", "enter-pressed", () -> {
            if (isMenuState()) {
                executeMenuSelection(menuSelectedIndex);
            } else if (isPlayableState() && world.isPlayerNearExitDoor(player)) {
                advanceRoom();
            }
        });

        bindKey("pressed E", "e-pressed", () -> {
            if (isPlayableState() && world.isPlayerNearExitDoor(player)) {
                advanceRoom();
            }
        });

        bindKey("pressed R", "retry", () -> {
            if (isPlayableState()) {
                restartCurrentLevel();
            }
        });

        bindKey("pressed ESCAPE", "escape-pressed", () -> {
            if (isPlayableState()) {
                clearMovementInputs();
                previousStateBeforePause = currentState;
                menuSelectedIndex = 0;
                currentState = GameState.PAUSED;
            } else if (currentState == GameState.PAUSED) {
                clearMovementInputs();
                currentState = previousStateBeforePause;
            } else if (currentState == GameState.CONTROLS) {
                menuSelectedIndex = 0;
                currentState = previousStateBeforeControls;
            }
        });
    }

    private void bindKey(String keyStroke, String actionName, Runnable action) {
        InputMap inputMap = getInputMap(WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = getActionMap();
        inputMap.put(KeyStroke.getKeyStroke(keyStroke), actionName);
        actionMap.put(actionName, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                action.run();
            }
        });
    }
}