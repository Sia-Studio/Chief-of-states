// file: src/main/java/fr/example/util/ResourceLoader.java
package fr.example.util;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

public final class ResourceLoader {

    private static final Map<String, BufferedImage> IMAGE_CACHE = new ConcurrentHashMap<>();

    private ResourceLoader() {}

    public static BufferedImage image(String path) {
        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException("path vide/null");
        }

        String key = path.trim().replace('\\', '/');

        // cache soft (évite reload disque/jar)
        BufferedImage cached = IMAGE_CACHE.get(key);
        if (cached != null) return cached;

        try (InputStream in = Objects.requireNonNull(
                ResourceLoader.class.getClassLoader().getResourceAsStream(key),
                "Ressource introuvable : " + key
        )) {
            BufferedImage img = ImageIO.read(in);
            if (img == null) {
                throw new RuntimeException("Erreur chargement image : " + key + " (ImageIO.read returned null)");
            }
            IMAGE_CACHE.put(key, img);
            return img;

        } catch (Exception e) {
            throw new RuntimeException("Erreur chargement image : " + key, e);
        }
    }

    /** Debug/dev: permet de recharger une ressource modifiée. */
    public static void clearCache() {
        IMAGE_CACHE.clear();
    }
}