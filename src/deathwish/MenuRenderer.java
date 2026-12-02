package deathwish;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class MenuRenderer {
    public static class MenuButton {
        private final String label;
        private final Rectangle bounds;

        public MenuButton(String label, Rectangle bounds) {
            this.label = label;
            this.bounds = bounds;
        }

        public String getLabel() {
            return label;
        }

        public Rectangle getBounds() {
            return bounds;
        }
    }

    private static final Color BACKDROP_DARK = new Color(14, 16, 22);
    private static final Color OVERLAY_BACKDROP = new Color(10, 12, 18, 215);
    private static final Color CRIMSON_ACCENT = new Color(196, 45, 62);
    private static final Color CRIMSON_GLOW = new Color(235, 75, 92);
    private static final Color CARD_BG = new Color(24, 28, 38, 230);
    private static final Color CARD_SELECTED = new Color(54, 26, 36, 245);
    private static final Color TEXT_PRIMARY = new Color(240, 242, 248);
    private static final Color TEXT_MUTED = new Color(175, 182, 198);

    private static final Font TITLE_FONT = new Font("Monospaced", Font.BOLD, 54);
    private static final Font SUBTITLE_FONT = new Font("Monospaced", Font.PLAIN, 15);
    private static final Font HEADING_FONT = new Font("Monospaced", Font.BOLD, 30);
    private static final Font BUTTON_FONT = new Font("Monospaced", Font.BOLD, 18);
    private static final Font BODY_FONT = new Font("Monospaced", Font.PLAIN, 15);

    public List<MenuButton> buildMainMenuButtons(int width, int height) {
        String[] labels = {"PLAY", "CONTROLS", "EXIT"};
        return buildCenteredButtons(labels, width, height / 2 + 10, 260, 44, 16);
    }

    public List<MenuButton> buildPauseMenuButtons(int width, int height) {
        String[] labels = {"RESUME", "RESTART LEVEL", "CONTROLS", "MAIN MENU", "EXIT"};
        return buildCenteredButtons(labels, width, height / 2 - 75, 270, 40, 12);
    }

    public List<MenuButton> buildControlsButtons(int width, int height) {
        String[] labels = {"BACK"};
        return buildCenteredButtons(labels, width, height - 84, 220, 42, 0);
    }

    public List<MenuButton> buildEndingButtons(int width, int height) {
        String[] labels = {"RETURN TO MAIN MENU", "EXIT"};
        return buildCenteredButtons(labels, width, height / 2 + 55, 280, 42, 14);
    }

    private List<MenuButton> buildCenteredButtons(
            String[] labels, int screenWidth, int startY, int btnWidth, int btnHeight, int gap) {
        List<MenuButton> buttons = new ArrayList<>();
        int x = (screenWidth - btnWidth) / 2;
        for (int i = 0; i < labels.length; i++) {
            int y = startY + i * (btnHeight + gap);
            buttons.add(new MenuButton(labels[i], new Rectangle(x, y, btnWidth, btnHeight)));
        }
        return buttons;
    }

    public void drawMainMenu(Graphics2D g, int width, int height, List<MenuButton> buttons, int selectedIndex) {
        applyPixelHints(g);
        g.setColor(BACKDROP_DARK);
        g.fillRect(0, 0, width, height);

        BufferedImage hellBg = AssetLoader.getImage("backgrounds/bg_gates_of_hell.png");
        if (hellBg != null) {
            g.drawImage(hellBg, 0, 0, width, height, null);
            g.setPaint(new GradientPaint(
                    0, 0, new Color(10, 12, 18, 210),
                    0, height, new Color(14, 10, 16, 175)));
            g.fillRect(0, 0, width, height);
        }

        // Character portraits flanking the title menu
        BufferedImage maxPortrait = AssetLoader.getImage("player_max/max_portrait.png");
        if (maxPortrait != null) {
            g.drawImage(maxPortrait, 84, height - 340, 175, 300, null);
        }

        BufferedImage angelPortrait = AssetLoader.getImage("boss_angel_of_death/angel_portrait.png");
        if (angelPortrait != null) {
            g.drawImage(angelPortrait, width - 365, height - 360, 325, 330, null);
        }

        g.setColor(CRIMSON_ACCENT);
        g.fillRect(0, height - 42, width, 2);

        drawCenteredText(g, "DEATHWISH", TITLE_FONT, CRIMSON_GLOW, width, 122);
        drawCenteredText(
                g,
                "CURSED WITH IMMORTALITY  //  SEEKING CORA BEYOND SLEEP",
                SUBTITLE_FONT,
                TEXT_PRIMARY,
                width,
                158);

        drawButtons(g, buttons, selectedIndex);

        drawCenteredText(
                g,
                "USE UP/DOWN OR MOUSE TO SELECT  •  ENTER TO CONFIRM",
                SUBTITLE_FONT,
                TEXT_MUTED,
                width,
                height - 16);
    }

    public void drawControlsScreen(Graphics2D g, int width, int height, List<MenuButton> buttons, int selectedIndex) {
        applyPixelHints(g);
        g.setColor(OVERLAY_BACKDROP);
        g.fillRect(0, 0, width, height);

        drawCenteredText(g, "CONTROLS & RULES", HEADING_FONT, CRIMSON_GLOW, width, 74);

        int panelW = 680;
        int panelH = 290;
        int panelX = (width - panelW) / 2;
        int panelY = 104;

        g.setColor(CARD_BG);
        g.fillRect(panelX, panelY, panelW, panelH);
        g.setColor(CRIMSON_ACCENT);
        g.setStroke(new BasicStroke(2f));
        g.drawRect(panelX, panelY, panelW, panelH);

        String[][] rows = {
            {"MOVE LEFT / RIGHT", "A / D  or  LEFT / RIGHT ARROWS"},
            {"JUMP / DOUBLE JUMP", "W, UP ARROW, or SPACE"},
            {"INTERACT / ENTER DOOR", "E or ENTER (at room doors)"},
            {"RETRY FROM CHECKPOINT", "R (resets same seeded level)"},
            {"PAUSE / BACK", "ESC"},
            {"SLEEP METER RULE", "Fairy projectiles add +25 Sleep (100 = Reset)"},
            {"HAZARD RULE", "Spikes / Rods / Acid / Lava reset immediately"}
        };

        g.setFont(BODY_FONT);
        int rowY = panelY + 38;
        for (String[] row : rows) {
            g.setColor(CRIMSON_GLOW);
            g.drawString(row[0], panelX + 28, rowY);
            g.setColor(TEXT_PRIMARY);
            g.drawString(row[1], panelX + 290, rowY);
            rowY += 36;
        }

        drawButtons(g, buttons, selectedIndex);
    }

    public void drawPauseOverlay(Graphics2D g, int width, int height, List<MenuButton> buttons, int selectedIndex) {
        applyPixelHints(g);
        g.setColor(OVERLAY_BACKDROP);
        g.fillRect(0, 0, width, height);

        drawCenteredText(g, "PAUSED", HEADING_FONT, TEXT_PRIMARY, width, height / 2 - 115);
        drawButtons(g, buttons, selectedIndex);
    }

    public void drawEndingScreen(Graphics2D g, int width, int height, List<MenuButton> buttons, int selectedIndex) {
        applyPixelHints(g);
        g.setColor(BACKDROP_DARK);
        g.fillRect(0, 0, width, height);

        BufferedImage hellBg = AssetLoader.getImage("rooms/hell_checkpoint_room.png");
        if (hellBg != null) {
            g.drawImage(hellBg, 0, 0, width, height, null);
            g.setColor(new Color(10, 12, 18, 195));
            g.fillRect(0, 0, width, height);
        }

        BufferedImage angelPortrait = AssetLoader.getImage("boss_angel_of_death/angel_portrait.png");
        if (angelPortrait != null) {
            g.drawImage(angelPortrait, width - 350, height - 350, 315, 320, null);
        }

        BufferedImage maxPortrait = AssetLoader.getImage("player_max/max_portrait.png");
        if (maxPortrait != null) {
            g.drawImage(maxPortrait, 80, height - 330, 170, 290, null);
        }

        drawCenteredText(g, "ETERNAL REST CLAIMED", HEADING_FONT, CRIMSON_GLOW, width, 120);
        drawCenteredText(
                g,
                "Cora accepts Max's mortal soul. The witch's curse is broken.",
                BODY_FONT,
                TEXT_PRIMARY,
                width,
                168);
        drawCenteredText(
                g,
                "Completed all 4 Realms: Open Fields  •  Cityscape  •  Nuclear Facility  •  Hell",
                SUBTITLE_FONT,
                TEXT_MUTED,
                width,
                202);

        drawButtons(g, buttons, selectedIndex);
    }

    private void drawButtons(Graphics2D g, List<MenuButton> buttons, int selectedIndex) {
        g.setFont(BUTTON_FONT);
        FontMetrics metrics = g.getFontMetrics();

        for (int i = 0; i < buttons.size(); i++) {
            MenuButton button = buttons.get(i);
            Rectangle r = button.getBounds();
            boolean selected = (i == selectedIndex);

            g.setColor(selected ? CARD_SELECTED : CARD_BG);
            g.fillRect(r.x, r.y, r.width, r.height);

            g.setColor(selected ? CRIMSON_GLOW : new Color(85, 92, 110));
            g.setStroke(new BasicStroke(selected ? 2.5f : 1.5f));
            g.drawRect(r.x, r.y, r.width, r.height);

            String text = selected ? "> " + button.getLabel() + " <" : button.getLabel();
            int textX = r.x + (r.width - metrics.stringWidth(text)) / 2;
            int textY = r.y + ((r.height - metrics.getHeight()) / 2) + metrics.getAscent();

            g.setColor(selected ? TEXT_PRIMARY : TEXT_MUTED);
            g.drawString(text, textX, textY);
        }
    }

    private void drawCenteredText(Graphics2D g, String text, Font font, Color color, int width, int y) {
        g.setFont(font);
        g.setColor(color);
        FontMetrics metrics = g.getFontMetrics();
        int x = (width - metrics.stringWidth(text)) / 2;
        g.drawString(text, x, y);
    }

    private void applyPixelHints(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
    }
}
