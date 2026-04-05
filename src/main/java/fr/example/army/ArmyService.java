// file: src/main/java/fr/example/army/ArmyService.java
package fr.example.army;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.example.army.map.ArmyCantonProvider;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Système Armée.
 *
 * RÈGLES :
 * - update() = tick monde / journalier éventuel
 * - le mouvement continu est piloté par updateMovementByMinutes(...)
 * - vitesse par défaut : 1 pixel = 20 minutes de jeu
 *
 * ✅ MULTI-SELECTION :
 * - vérité principale = selectedDivisionIds
 * - Division.selected = simple miroir runtime pour compat
 */
public class ArmyService {

    public static final float DEFAULT_MINUTES_PER_PIXEL = 20f;

    private final ArmyCantonProvider cantonProvider;
    private final List<Division> divisions = new ArrayList<>();

    /**
     * Centres des cantons en pixels map.
     * Injectés par MapPanel quand la map est prête.
     */
    private Map<Integer, int[]> cantonCenters = Collections.emptyMap();

    /**
     * Coût de déplacement par pixel.
     * Par défaut : 20 minutes de jeu par pixel.
     */
    private float minutesPerPixel = DEFAULT_MINUTES_PER_PIXEL;

    /**
     * ✅ Multi-sélection centralisée.
     * On stocke les IDs pour éviter les soucis de référence.
     * LinkedHashSet = ordre stable d'insertion.
     */
    private final LinkedHashSet<String> selectedDivisionIds = new LinkedHashSet<>();

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final Path DIVISIONS_DIR_FS =
            Paths.get("resources_ldn", "divisions");

    public ArmyService(ArmyCantonProvider cantonProvider) {
        this.cantonProvider = cantonProvider;
    }

    public void load() {

        divisions.clear();
        selectedDivisionIds.clear();

        if (Files.isDirectory(DIVISIONS_DIR_FS)) {
            loadAllFromFolderFs(DIVISIONS_DIR_FS);
            if (!divisions.isEmpty()) {
                syncDivisionSelectionFlags();
                System.out.println("[ARMY] Loaded " + divisions.size()
                        + " divisions (FS folder=" + DIVISIONS_DIR_FS + ")");
                return;
            }
        }

        ClassLoader cl = ArmyService.class.getClassLoader();

        InputStream index =
                cl.getResourceAsStream("divisions/_index.txt");

        if (index != null) {
            loadFromIndex(index, cl);
            syncDivisionSelectionFlags();
            System.out.println("[ARMY] Loaded " + divisions.size()
                    + " divisions (classpath index)");
            return;
        }

        InputStream single =
                cl.getResourceAsStream("divisions/WAN_divisions.json");

        if (single == null) {
            throw new RuntimeException(
                    "Aucune définition de divisions trouvée "
                            + "(ni FS resources_ldn/divisions/*.json, "
                            + "ni divisions/_index.txt, ni divisions/WAN_divisions.json)"
            );
        }

        loadFromSingleJson(single);
        syncDivisionSelectionFlags();
        System.out.println("[ARMY] Loaded " + divisions.size()
                + " divisions (classpath single)");
    }

    private void loadAllFromFolderFs(Path dir) {
        try {
            List<Path> jsons = Files.list(dir)
                    .filter(p -> p != null && p.toString().toLowerCase(Locale.ROOT).endsWith(".json"))
                    .sorted(Comparator.comparing(
                            p -> p.getFileName().toString().toLowerCase(Locale.ROOT)
                    ))
                    .collect(Collectors.toList());

            for (Path p : jsons) {
                try (InputStream in = Files.newInputStream(p)) {
                    loadFromSingleJson(in);
                } catch (Exception e) {
                    System.err.println("[ARMY] Failed to load divisions file: " + p + " err=" + e);
                }
            }

        } catch (Exception e) {
            System.err.println("[ARMY] FS folder scan failed: " + dir + " err=" + e);
        }
    }

    private void loadFromIndex(InputStream index, ClassLoader cl) {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(index, StandardCharsets.UTF_8))) {

            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#") || line.startsWith("//")) continue;

                InputStream in =
                        cl.getResourceAsStream("divisions/" + line);

                if (in == null) {
                    throw new RuntimeException(
                            "Division introuvable : divisions/" + line
                    );
                }

                loadFromSingleJson(in);
            }

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @SuppressWarnings("unchecked")
    private void loadFromSingleJson(InputStream in) {
        try {
            Map<?, ?> root = MAPPER.readValue(in, Map.class);
            Object raw = root.get("divisions");
            if (!(raw instanceof List<?> list)) return;

            for (Object o : list) {
                Division d = MAPPER.convertValue(o, Division.class);
                if (d != null && d.getId() != null && !d.getId().isBlank()) {
                    divisions.add(d);
                }
            }

        } catch (Exception e) {
            throw new RuntimeException("Erreur chargement divisions", e);
        }
    }

    /**
     * Tick monde / journalier.
     *
     * IMPORTANT :
     * - le mouvement continu ne se fait PLUS ici
     * - cette méthode reste disponible pour la logique armée globale future
     */
    public void update() {
        // réservé à une future logique de tick journalier armée
    }

    /**
     * Mouvement continu piloté par le temps de jeu.
     *
     * @param deltaGameMinutes minutes de jeu écoulées depuis le dernier update
     */
    public void updateMovementByMinutes(float deltaGameMinutes) {
        if (deltaGameMinutes <= 0f) return;
        if (divisions.isEmpty()) return;

        for (Division d : divisions) {
            if (d == null) continue;

            d.updateMovementByMinutes(
                    deltaGameMinutes,
                    cantonCenters,
                    minutesPerPixel
            );
        }
    }

    public List<Division> getDivisions() {
        return divisions;
    }

    public ArmyCantonProvider getCantonProvider() {
        return cantonProvider;
    }

    public Division getDivisionAtIndex(int index) {
        if (index < 0 || index >= divisions.size()) return null;
        return divisions.get(index);
    }

    public void issueMoveOrder(Division division, List<Integer> path) {
        if (division == null) return;
        if (path == null || path.isEmpty()) return;

        division.setCurrentPath(path, cantonCenters);

        System.out.println("[ARMY] move order division=" + division.getId()
                + " path=" + path);
    }

    public void setCantonCenters(Map<Integer, int[]> cantonCenters) {
        this.cantonCenters = (cantonCenters == null)
                ? Collections.emptyMap()
                : cantonCenters;
    }

    public Map<Integer, int[]> getCantonCenters() {
        return cantonCenters;
    }

    public void setMinutesPerPixel(float minutesPerPixel) {
        if (minutesPerPixel <= 0f) return;
        this.minutesPerPixel = minutesPerPixel;
    }

    public float getMinutesPerPixel() {
        return minutesPerPixel;
    }

    // =================================================
    // ✅ MULTI-SELECTION API
    // =================================================

    public void clearSelection() {
        selectedDivisionIds.clear();
        syncDivisionSelectionFlags();
    }

    public void selectSingle(Division d) {
        selectedDivisionIds.clear();

        if (d != null && d.getId() != null && !d.getId().isBlank()) {
            selectedDivisionIds.add(d.getId());
        }

        syncDivisionSelectionFlags();
    }

    public void toggleSelection(Division d) {
        if (d == null || d.getId() == null || d.getId().isBlank()) return;

        String id = d.getId();

        if (selectedDivisionIds.contains(id)) {
            selectedDivisionIds.remove(id);
        } else {
            selectedDivisionIds.add(id);
        }

        syncDivisionSelectionFlags();
    }

    public boolean isSelected(Division d) {
        return d != null
                && d.getId() != null
                && selectedDivisionIds.contains(d.getId());
    }

    public List<Division> getSelectedDivisions() {
        if (selectedDivisionIds.isEmpty()) return Collections.emptyList();

        List<Division> out = new ArrayList<>();
        for (Division d : divisions) {
            if (isSelected(d)) out.add(d);
        }
        return out;
    }

    public Division getPrimarySelectedDivision() {
        if (selectedDivisionIds.isEmpty()) return null;

        for (Division d : divisions) {
            if (isSelected(d)) return d;
        }
        return null;
    }

    public Set<String> getSelectedDivisionIds() {
        return Collections.unmodifiableSet(selectedDivisionIds);
    }

    public int getSelectedCount() {
        return selectedDivisionIds.size();
    }

    private void syncDivisionSelectionFlags() {
        for (Division d : divisions) {
            if (d == null) continue;
            d.setSelected(isSelected(d));
        }
    }
}