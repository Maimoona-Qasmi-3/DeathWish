package deathwish;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.Arrays;
import java.util.List;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import deathwish.BiomeVisuals.Biome;

public class Phase3APreviewDemo extends JPanel {

    private static final int WIDTH = 1024;
    private static final int HEIGHT = 420;

    private int currentLevel = 1;
    private boolean inCheckpointRoom = true;
    private CheckpointRoom checkpointRoom;

    private int playerX;
    private int playerY;
    private final int playerW = 24;
    private final int playerH = 34;

    public Phase3APreviewDemo() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(Color.BLACK);
        setFocusable(true);
        loadScene();

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                int code = e.getKeyCode();
                if (code == KeyEvent.VK_1) { currentLevel = 1; loadScene(); }
                else if (code == KeyEvent.VK_2) { currentLevel = 2; loadScene(); }
                else if (code == KeyEvent.VK_3) { currentLevel = 3; loadScene(); }
                else if (code == KeyEvent.VK_4) { currentLevel = 4; loadScene(); }
                else if (code == KeyEvent.VK_TAB || code == KeyEvent.VK_SPACE) {
                    inCheckpointRoom = !inCheckpointRoom;
                    loadScene();
                } else if (code == KeyEvent.VK_LEFT || code == KeyEvent.VK_A) {
                    playerX = Math.max(16, playerX - 18);
                } else if (code == KeyEvent.VK_RIGHT || code == KeyEvent.VK_D) {
                    playerX = Math.min(WIDTH - playerW - 16, playerX + 18);
                }
                repaint();
            }
        });

        new Timer(60, e -> repaint()).start();
    }

    private void loadScene() {
        checkpointRoom = new CheckpointRoom(currentLevel, WIDTH, HEIGHT);
        if (inCheckpointRoom) {
            playerX = checkpointRoom.getSpawnX(playerW);
            playerY = checkpointRoom.getSpawnY(playerH);
        } else {
            playerX = 72;
            playerY = HEIGHT - 68 - playerH;
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

        if (inCheckpointRoom) {
            checkpointRoom.update(0.06, new Rectangle(playerX, playerY, playerW, playerH));
            checkpointRoom.render(g2);
        } else {
            Rectangle floor = new Rectangle(0, HEIGHT - 68, WIDTH, 68);
            List<Rectangle> platforms = Arrays.asList(
                new Rectangle(150, 265, 160, 24),
                new Rectangle(355, 225, 165, 24),
                new Rectangle(565, 260, 155, 24),
                new Rectangle(765, 200, 175, 24)
            );
            GameRoomRenderer.renderRoomLayer(g2, null, currentLevel, WIDTH, HEIGHT, floor, platforms);
        }

        // Player placeholder sprite
        g2.setColor(new Color(235, 180, 120));
        g2.fillRect(playerX, playerY, playerW, playerH);
        g2.setColor(new Color(42, 30, 22));
        g2.drawRect(playerX, playerY, playerW, playerH);

        // HUD info bar
        g2.setFont(new Font("Monospaced", Font.BOLD, 13));
        g2.setColor(Color.WHITE);
        String mode = inCheckpointRoom ? "Checkpoint Room (Centered Spawn)" : "Game Room (Biome Platforms)";
        g2.drawString("Level " + currentLevel + " (" + Biome.fromLevel(currentLevel) + ") | " + mode + " | Keys: [1-4] Level, [SPACE] Toggle Room, [A/D] Move", 18, 24);

        g2.dispose();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Deathwish - Phase 3A Visual Overhaul");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(new Phase3APreviewDemo());
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
