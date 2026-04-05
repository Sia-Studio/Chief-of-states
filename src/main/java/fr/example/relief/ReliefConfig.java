// file: src/main/java/fr/example/relief/ReliefConfig.java
package fr.example.relief;

public final class ReliefConfig {

    private ReliefConfig() {}

    public static boolean ENABLE_RELIEF = true;
    public static boolean HOI4_STYLE_FLAT_RELIEF = false;

    public static float OVERLAY_LIGHT_DIR_X = -0.82f;
    public static float OVERLAY_LIGHT_DIR_Y = -0.28f;
    public static float OVERLAY_LIGHT_DIR_Z =  0.50f;

    public static float OVERLAY_SAMPLE_DISTANCE = 1.0f;
    public static float OVERLAY_SLOPE_STRENGTH = 6.0f;

    public static float OVERLAY_SHADOW_STRENGTH = 1.05f;
    public static float OVERLAY_HIGHLIGHT_STRENGTH = 0.92f;

    public static float OVERLAY_HEIGHT_BRIGHTNESS = 0.42f;
    public static float OVERLAY_HEIGHT_DARKNESS = 0.30f;

    public static int OVERLAY_HIGHLIGHT_ALPHA_MAX = 172;
    public static int OVERLAY_SHADOW_ALPHA_MAX = 210;

    public static float HEIGHTMAP_OFFSET_X = 0f;
    public static float HEIGHTMAP_OFFSET_Y = 0f;

    public static float HEIGHTMAP_SCALE_X = 1.0f;
    public static float HEIGHTMAP_SCALE_Y = 1.0f;

    public static float TERRAIN_TILT_DEG = 32f;
    public static float MAP_VERTICAL_SCALE = 1f;

    public static int MESH_STEP = 2;
    public static float HEIGHT_SCALE = 365f;
    public static float RELIEF_EXAGGERATION = 2.18f;
    public static float WATER_LEVEL = 0.25f;
    public static int HEIGHT_SMOOTH_RADIUS = 1;

    /**
     * Lumière plus neutre :
     * - un peu moins frontale
     * - légèrement plus verticale
     * - moins de rendu chaud / ocre
     */
    public static float LIGHT_DIR_X = -0.52f;
    public static float LIGHT_DIR_Y =  0.18f;
    public static float LIGHT_DIR_Z =  0.83f;

    /**
     * IMPORTANT :
     * avant AMBIENT_STRENGTH=1.20f écrasait totalement
     * le relief et donnait un rendu trop plat / chaud.
     */
    public static float AMBIENT_STRENGTH = 0.62f;
    public static float DIFFUSE_STRENGTH = 0.52f;
    public static float RIDGE_STRENGTH   = 0.05f;

    public static float POLITICAL_OVERLAY_ALPHA = 0.60f;

    /**
     * Pipeline principal.
     */
    public static boolean ENABLE_TERRAIN_ATLAS = true;
    public static float TERRAIN_ATLAS_TILING = 12.0f;

    /**
     * Faible influence de la base_map pour éviter
     * la dominante jaune / ocre.
     */
    public static float BASE_MAP_TINT_STRENGTH = 0.000001f;

    /**
     * Fallback legacy si atlas absent / non prêt.
     */
    public static boolean ENABLE_MULTI_TERRAIN_TEXTURES = true;
    public static boolean ENABLE_WATER_TEXTURE = true;

    public static float GRASS_SLOPE_START = 0.18f;
    public static float ROCK_SLOPE_START = 0.42f;

    public static float SNOW_HEIGHT_START = 0.82f;
    public static float SNOW_HEIGHT_FULL = 0.95f;

    public static float CANTON_BORDER_ALPHA = 0.55f;
    public static float STATE_BORDER_OUTER_ALPHA = 0.30f;
    public static float STATE_BORDER_MID_ALPHA   = 0.50f;
    public static float STATE_BORDER_CORE_ALPHA  = 0.70f;

    /**
     * Très faible recoloration terrain pour garder
     * un rendu neutre.
     */
    public static float TERRAIN_TINT_STRENGTH = 0.08f;
    public static float VALLEY_DARKEN_STRENGTH = 0.08f;

    public static float GRASS_TILING = 18.0f;
    public static float ROCK_TILING = 22.0f;
    public static float SNOW_TILING = 16.0f;

    public static float WATER_ALPHA = 0.78f;
    public static float WATER_TILING = 6.0f;

    public static float WATER_SPEED_1_X = 0.006f;
    public static float WATER_SPEED_1_Y = -0.004f;
    public static float WATER_SPEED_2_X = -0.008f;
    public static float WATER_SPEED_2_Y = 0.005f;

    public static float WATER_DETAIL_STRENGTH = 0.22f;
    public static float WATER_SHINE_STRENGTH = 0.12f;
    public static float WATER_BASE_DARKEN = 0.96f;
}