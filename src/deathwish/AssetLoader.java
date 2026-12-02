package deathwish;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;

public final class AssetLoader {
    private static final Map<String, BufferedImage> IMAGE_CACHE = new HashMap<>();
    private static final Map<String, BufferedImage> FLIPPED_CACHE = new HashMap<>();
    private static final Map<String, BufferedImage[]> SEQUENCE_CACHE = new HashMap<>();

    private AssetLoader() {
    }

    public static BufferedImage getImage(String relativePath) {
        if (relativePath == null || relativePath.isEmpty()) {
            return null;
        }
        String normalized = relativePath.replace('\\', '/');
        if (IMAGE_CACHE.containsKey(normalized)) {
            return IMAGE_CACHE.get(normalized);
        }

        BufferedImage loaded = loadFromDiskOrClasspath(normalized);
        IMAGE_CACHE.put(normalized, loaded);
        return loaded;
    }

    public static BufferedImage getFlippedImage(String relativePath) {
        if (relativePath == null || relativePath.isEmpty()) {
            return null;
        }
        String normalized = relativePath.replace('\\', '/');
        if (FLIPPED_CACHE.containsKey(normalized)) {
            return FLIPPED_CACHE.get(normalized);
        }

        BufferedImage original = getImage(normalized);
        if (original == null) {
            FLIPPED_CACHE.put(normalized, null);
            return null;
        }

        BufferedImage flipped = flipHorizontal(original);
        FLIPPED_CACHE.put(normalized, flipped);
        return flipped;
    }

    public static BufferedImage[] getAnimationFrames(String prefixPath, int frameCount) {
        String key = prefixPath + "#" + frameCount;
        if (SEQUENCE_CACHE.containsKey(key)) {
            return SEQUENCE_CACHE.get(key);
        }

        List<BufferedImage> frames = new ArrayList<>();
        for (int i = 1; i <= frameCount; i++) {
            BufferedImage frame = getImage(prefixPath + i + ".png");
            if (frame != null) {
                frames.add(frame);
            }
        }
        BufferedImage[] result = frames.toArray(new BufferedImage[0]);
        SEQUENCE_CACHE.put(key, result);
        return result;
    }

    public static BufferedImage[] getFlippedAnimationFrames(String prefixPath, int frameCount) {
        String key = prefixPath + "#flipped#" + frameCount;
        if (SEQUENCE_CACHE.containsKey(key)) {
            return SEQUENCE_CACHE.get(key);
        }

        List<BufferedImage> frames = new ArrayList<>();
        for (int i = 1; i <= frameCount; i++) {
            BufferedImage frame = getFlippedImage(prefixPath + i + ".png");
            if (frame != null) {
                frames.add(frame);
            }
        }
        BufferedImage[] result = frames.toArray(new BufferedImage[0]);
        SEQUENCE_CACHE.put(key, result);
        return result;
    }

    public static void preloadAllAssets() {
        getImage("backgrounds/bg_open_fields.png");
        getImage("backgrounds/bg_city.png");
        getImage("backgrounds/bg_nuclear_facility.png");
        getImage("backgrounds/bg_gates_of_hell.png");

        getImage("rooms/fields_checkpoint_room.png");
        getImage("rooms/fields_setpiece_room.png");
        getImage("rooms/city_checkpoint_room.png");
        getImage("rooms/city_setpiece_room.png");
        getImage("rooms/nuclear_checkpoint_room.png");
        getImage("rooms/nuclear_setpiece_room.png");
        getImage("rooms/hell_checkpoint_room.png");
        getImage("rooms/hell_setpiece_room.png");

        getImage("tiles_city/platform_grass_tile_a.png");
        getImage("tiles_city/platform_grass_tile_b.png");
        getImage("tiles_city/platform_grass_small.png");
        getImage("tiles_city/platform_grass_medium.png");
        getImage("tiles_city/platform_grass_long.png");
        getImage("tiles_city/platform_grass_railing.png");
        getImage("tiles_city/platform_steel_hazard.png");
        getImage("tiles_city/floating_island_small.png");
        getImage("tiles_city/floating_island_medium.png");
        getImage("tiles_city/floating_island_large.png");

        getImage("tiles_nuclear/nuclear_platform_short.png");
        getImage("tiles_nuclear/nuclear_platform_long.png");
        getImage("tiles_nuclear/nuclear_platform_railing.png");

        getImage("hazards/lava_spike.png");
        getImage("hazards/lava_block_wide.png");
        getImage("hazards/lava_pillar_tall.png");
        getImage("hazards/nuclear_acid_vat.png");

        getImage("props_nature/bush.png");
        getImage("props_nature/tree_small.png");
        getImage("props_nature/tree_large.png");
        getImage("props_city/crate.png");
        getImage("props_city/barrel_red.png");
        getImage("props_city/street_lamp.png");
        getImage("props_city/sign_no_future.png");
        getImage("props_city/wooden_barricade.png");
        getImage("props_nuclear/nuclear_barrel.png");
        getImage("props_nuclear/nuclear_crate.png");
        getImage("props_nuclear/nuclear_door.png");
        getImage("props_nuclear/nuclear_terminal.png");
        getImage("props_nuclear/nuclear_radiation_sign.png");
        getImage("props_nuclear/nuclear_wall_lamp.png");

        getImage("player_max/max_portrait.png");
        getAnimationFrames("player_max/max_idle_", 4);
        getFlippedAnimationFrames("player_max/max_idle_", 4);
        getAnimationFrames("player_max/max_run_", 7);
        getFlippedAnimationFrames("player_max/max_run_", 7);
        getAnimationFrames("player_max/max_jump_", 4);
        getFlippedAnimationFrames("player_max/max_jump_", 4);
        getAnimationFrames("player_max/max_fall_", 5);
        getFlippedAnimationFrames("player_max/max_fall_", 5);
        getAnimationFrames("player_max/max_hurt_", 3);
        getFlippedAnimationFrames("player_max/max_hurt_", 3);
        getAnimationFrames("player_max/max_sleep_", 4);
        getFlippedAnimationFrames("player_max/max_sleep_", 4);
        getAnimationFrames("player_max/max_death_", 3);
        getFlippedAnimationFrames("player_max/max_death_", 3);

        getImage("enemy_sleep_fairy/fairy_portrait.png");
        getAnimationFrames("enemy_sleep_fairy/fairy_idle_", 5);
        getFlippedAnimationFrames("enemy_sleep_fairy/fairy_idle_", 5);
        getAnimationFrames("enemy_sleep_fairy/fairy_fly_", 4);
        getFlippedAnimationFrames("enemy_sleep_fairy/fairy_fly_", 4);
        getAnimationFrames("enemy_sleep_fairy/fairy_attack_", 3);
        getFlippedAnimationFrames("enemy_sleep_fairy/fairy_attack_", 3);
        getAnimationFrames("enemy_sleep_fairy/fairy_death_", 4);
        getFlippedAnimationFrames("enemy_sleep_fairy/fairy_death_", 4);
        getAnimationFrames("enemy_sleep_fairy/fairy_projectile_", 3);

        getImage("boss_angel_of_death/angel_portrait.png");
        getAnimationFrames("boss_angel_of_death/angel_idle_", 5);
        getFlippedAnimationFrames("boss_angel_of_death/angel_idle_", 5);
        getAnimationFrames("boss_angel_of_death/angel_float_", 4);
        getFlippedAnimationFrames("boss_angel_of_death/angel_float_", 4);
    }

    private static BufferedImage loadFromDiskOrClasspath(String normalized) {
        String[] candidatePaths = {
            "assets/" + normalized,
            "Assets/" + normalized,
            "../assets/" + normalized,
            "../Assets/" + normalized,
            normalized
        };

        for (String path : candidatePaths) {
            File file = new File(path);
            if (file.exists() && file.isFile()) {
                try {
                    BufferedImage img = ImageIO.read(file);
                    if (img != null) {
                        return img;
                    }
                } catch (IOException ignored) {
                }
            }
        }

        String[] resourcePaths = {
            "/assets/" + normalized,
            "/Assets/" + normalized,
            "/" + normalized
        };
        for (String res : resourcePaths) {
            try (InputStream stream = AssetLoader.class.getResourceAsStream(res)) {
                if (stream != null) {
                    BufferedImage img = ImageIO.read(stream);
                    if (img != null) {
                        return img;
                    }
                }
            } catch (IOException ignored) {
            }
        }

        return null;
    }

    private static BufferedImage flipHorizontal(BufferedImage source) {
        int w = source.getWidth();
        int h = source.getHeight();
        BufferedImage flipped = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = flipped.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        AffineTransform transform = AffineTransform.getScaleInstance(-1.0, 1.0);
        transform.translate(-w, 0);
        g2d.drawImage(source, transform, null);
        g2d.dispose();
        return flipped;
    }
}
