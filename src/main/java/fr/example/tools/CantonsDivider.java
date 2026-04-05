// file: src/main/java/fr/example/tools/CantonsDivider.java
package fr.example.tools;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Objects;
import java.util.Queue;
import java.util.Random;
import java.util.Set;

/**
 * Outil de découpage de zones connexes pour map.bmp.
 *
 * But :
 * - lire zzz_tools/map.bmp
 * - détecter chaque zone connexe de même couleur
 * - attribuer une couleur unique à chaque zone non reliée
 * - conserver le fond noir tel quel
 *
 * Exemple :
 * - si deux îlots ont la même couleur dans l'image source mais ne se touchent pas,
 *   ils recevront deux couleurs différentes dans l'image de sortie.
 *
 * Sorties :
 * - zzz_tools/map_divided.bmp
 *
 * Règles :
 * - connexité 4-voisins (haut, bas, gauche, droite)
 * - la couleur noire pure (0,0,0) est traitée comme fond et n'est pas divisée
 */
public final class CantonsDivider {

    private static final String INPUT_PATH  = "resources_ldn/zzz_tools/map.bmp";
    private static final String OUTPUT_PATH = "resources_ldn/zzz_tools/map_divided.bmp";

    /** Fond ignoré et recopié tel quel. */
    private static final int BACKGROUND_RGB = 0x000000;

    /** Connexité 4 directions pour éviter les contacts diagonaux. */
    private static final int[] DX = { 1, -1, 0, 0 };
    private static final int[] DY = { 0, 0, 1, -1 };

    private CantonsDivider() {}

    public static void main(String[] args) {
        try {
            divide();
        } catch (Exception e) {
            System.err.println("[CantonsDivider] ERROR: " + e.getMessage());
            e.printStackTrace(System.err);
        }
    }

    public static void divide() throws IOException {
        File inputFile = new File(INPUT_PATH);
        if (!inputFile.exists()) {
            throw new IOException("Input file not found: " + inputFile.getAbsolutePath());
        }

        BufferedImage input = ImageIO.read(inputFile);
        if (input == null) {
            throw new IOException("Unable to read BMP image: " + inputFile.getAbsolutePath());
        }

        int width = input.getWidth();
        int height = input.getHeight();

        BufferedImage output = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        boolean[][] visited = new boolean[height][width];

        // On copie d'abord l'image source pour garder le fond intact.
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                output.setRGB(x, y, rgb24(input.getRGB(x, y)));
            }
        }

        Set<Integer> usedOutputColors = new HashSet<>();
        usedOutputColors.add(rgb24(BACKGROUND_RGB));

        int components = 0;
        int recoloredPixels = 0;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (visited[y][x]) continue;

                int srcRgb = rgb24(input.getRGB(x, y));
                visited[y][x] = true;

                // Fond noir : on le laisse tel quel.
                if (isBackground(srcRgb)) {
                    continue;
                }

                // Flood fill d'une composante connexe de même couleur source.
                Component component = floodFillComponent(input, visited, x, y, srcRgb);

                int newColor = generateUniqueColor(srcRgb, usedOutputColors, components + 1);
                usedOutputColors.add(newColor);

                for (Pixel p : component.pixels) {
                    output.setRGB(p.x, p.y, newColor);
                }

                components++;
                recoloredPixels += component.size;
            }
        }

        File outputFile = new File(OUTPUT_PATH);
        File parent = outputFile.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("Unable to create output directory: " + parent.getAbsolutePath());
        }

        boolean ok = ImageIO.write(output, "bmp", outputFile);
        if (!ok) {
            throw new IOException("No writer available for BMP output.");
        }

        System.out.println("[CantonsDivider] Done.");
        System.out.println("[CantonsDivider] Input : " + inputFile.getAbsolutePath());
        System.out.println("[CantonsDivider] Output: " + outputFile.getAbsolutePath());
        System.out.println("[CantonsDivider] Width=" + width + ", Height=" + height);
        System.out.println("[CantonsDivider] Components recolored=" + components);
        System.out.println("[CantonsDivider] Pixels recolored=" + recoloredPixels);
    }

    private static Component floodFillComponent(
            BufferedImage input,
            boolean[][] visited,
            int startX,
            int startY,
            int targetRgb
    ) {
        int width = input.getWidth();
        int height = input.getHeight();

        Queue<Pixel> queue = new ArrayDeque<>();
        Component component = new Component();

        queue.add(new Pixel(startX, startY));
        component.add(startX, startY);

        while (!queue.isEmpty()) {
            Pixel p = queue.poll();

            for (int i = 0; i < 4; i++) {
                int nx = p.x + DX[i];
                int ny = p.y + DY[i];

                if (nx < 0 || ny < 0 || nx >= width || ny >= height) {
                    continue;
                }
                if (visited[ny][nx]) {
                    continue;
                }

                int rgb = rgb24(input.getRGB(nx, ny));
                if (rgb != targetRgb) {
                    continue;
                }

                visited[ny][nx] = true;
                queue.add(new Pixel(nx, ny));
                component.add(nx, ny);
            }
        }

        return component;
    }

    /**
     * Génère une couleur de sortie unique, non noire, non déjà utilisée.
     * On évite autant que possible de retomber sur une couleur source triviale.
     */
    private static int generateUniqueColor(int sourceRgb, Set<Integer> used, int index) {
        // D'abord une génération déterministe basée sur l'index.
        int candidate = deterministicColor(index);
        if (isAcceptableColor(candidate, sourceRgb, used)) {
            return candidate;
        }

        // Fallback pseudo-aléatoire déterministe.
        Random rnd = new Random(0xC0FFEE42L + (long) index * 2654435761L);
        for (int i = 0; i < 50_000; i++) {
            int r = 30 + rnd.nextInt(196);
            int g = 30 + rnd.nextInt(196);
            int b = 30 + rnd.nextInt(196);
            candidate = (r << 16) | (g << 8) | b;

            if (isAcceptableColor(candidate, sourceRgb, used)) {
                return candidate;
            }
        }

        throw new IllegalStateException("Unable to generate a unique color for component " + index);
    }

    private static boolean isAcceptableColor(int candidate, int sourceRgb, Set<Integer> used) {
        if (isBackground(candidate)) return false;
        if (used.contains(candidate)) return false;
        if (candidate == sourceRgb) return false;
        return true;
    }

    /**
     * Palette déterministe simple via permutation de teintes encodée en RGB.
     */
    private static int deterministicColor(int index) {
        int r = (index * 73) % 256;
        int g = (index * 151) % 256;
        int b = (index * 199) % 256;

        // Évite les couleurs trop sombres/proches du fond.
        r = normalizeChannel(r);
        g = normalizeChannel(g);
        b = normalizeChannel(b);

        return (r << 16) | (g << 8) | b;
    }

    private static int normalizeChannel(int v) {
        if (v < 32) return v + 64;
        if (v > 245) return v - 32;
        return v;
    }

    private static boolean isBackground(int rgb24) {
        return rgb24(rgb24) == BACKGROUND_RGB;
    }

    private static int rgb24(int argbOrRgb) {
        return argbOrRgb & 0x00FFFFFF;
    }

    private static final class Pixel {
        final int x;
        final int y;

        Pixel(int x, int y) {
            this.x = x;
            this.y = y;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Pixel)) return false;
            Pixel pixel = (Pixel) o;
            return x == pixel.x && y == pixel.y;
        }

        @Override
        public int hashCode() {
            return Objects.hash(x, y);
        }
    }

    private static final class Component {
        final java.util.List<Pixel> pixels = new java.util.ArrayList<>();
        int size = 0;

        void add(int x, int y) {
            pixels.add(new Pixel(x, y));
            size++;
        }
    }
}