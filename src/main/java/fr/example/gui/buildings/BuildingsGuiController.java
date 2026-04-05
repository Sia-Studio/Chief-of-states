// file: src/main/java/fr/example/gui/buildings/BuildingsGuiController.java
package fr.example.gui.buildings;

import fr.example.buildings.BuildingDef;
import fr.example.buildings.BuildingService;
import fr.example.buildings.construction.ConstructionMode;
import fr.example.gui.GuiContext;

import java.util.*;

public final class BuildingsGuiController {

    private static final String FALLBACK_ICON = "textures/gui/unknown.png";

    private static int lastRowsCount = 0;
    private static int lastQueueCount = 0;

    // borne “safe”
    private static final int SANITIZE_MAX = 80;

    private BuildingsGuiController() {}

    /** À appeler UNIQUEMENT quand on ouvre l’écran buildings (anti ghost-values). */
    public static void sanitizeForOpen() {
        // rows
        for (int i = 0; i < SANITIZE_MAX; i++) clearRowSlot(i);
        GuiContext.set("buildings.rows.count", "0");
        lastRowsCount = 0;

        // queue
        for (int i = 0; i < SANITIZE_MAX; i++) clearQueueSlot(i);
        GuiContext.set("buildings.queue.count", "0");
        lastQueueCount = 0;

        GuiContext.set("buildings.preview", "");
        GuiContext.set("buildings.active_building", "");
        GuiContext.set("buildings.selected_building", "");
    }

    public static void update() {

        // ✅ defs garantis (idempotent)
        BuildingService.loadAll();

        // ===== Texte UI
        GuiContext.set("buildings.legend_title", "Légende (mode construction)");
        GuiContext.set("buildings.legend_1", "Vert : cantons contrôlés");
        GuiContext.set("buildings.legend_2", "Gris : cantons non contrôlés");
        GuiContext.set("buildings.legend_3", "Bleu : cantons avec constructions");
        GuiContext.set("buildings.legend_4", "Double-clic désactivé en mode construction");

        String selected = safe(ConstructionMode.getSelectedBuildingId());
        if (ConstructionMode.isActive() && !selected.isBlank()) {
            GuiContext.set(
                    "buildings.subtitle",
                    "Mode construction : " + BuildingService.getDisplayName(selected)
                            + " — clic gauche +1 / clic droit -1 sur un canton"
            );
        } else {
            GuiContext.set(
                    "buildings.subtitle",
                    "Construction (sélectionne un bâtiment puis clique sur la carte)"
            );
        }

        injectPreview();
        injectBuildingsRows();
        injectConstructionQueue();
    }

    // =================================================
    // PREVIEW
    // =================================================
    private static void injectPreview() {

        String bid = safe(ConstructionMode.getLastBuildingId());
        int cantonId = ConstructionMode.getLastCantonId();
        int delta = ConstructionMode.getLastDelta();
        int total = ConstructionMode.getLastTotal();

        if (bid.isBlank() || cantonId < 0 || delta == 0) {
            GuiContext.set("buildings.preview", "");
            return;
        }

        String name = BuildingService.getDisplayName(bid);
        if (name == null || name.isBlank()) name = bid;

        String sign = (delta > 0) ? "+" : "-";
        GuiContext.set(
                "buildings.preview",
                sign + " " + name + " (x" + Math.abs(delta) + ") — Canton " + cantonId + " — total: " + total
        );
    }

    // =================================================
    // ROWS
    // =================================================
    private static void injectBuildingsRows() {

        List<BuildingDef> defs = new ArrayList<>(BuildingService.getAll());
        defs.removeIf(Objects::isNull);

        defs.sort(Comparator.comparing(
                BuildingDef::getId,
                Comparator.nullsLast(String::compareToIgnoreCase)
        ));

        int count = defs.size();
        GuiContext.set("buildings.rows.count", String.valueOf(count));

        String selectedId = safe(ConstructionMode.getSelectedBuildingId());

        for (int i = 0; i < defs.size(); i++) {

            BuildingDef def = defs.get(i);
            if (def == null) continue;

            String id = safe(def.getId());
            if (id.isBlank()) continue;

            String name = BuildingService.getDisplayName(id);
            if (name == null || name.isBlank()) name = id;

            String icon = safe(def.getIcon());
            if (icon.isBlank()) icon = FALLBACK_ICON;

            String meta = safe(def.getCategory());
            if (meta.isBlank()) meta = "building";

            GuiContext.set("buildings.rows." + i + ".id", id);
            GuiContext.set("buildings.rows." + i + ".name", name);
            GuiContext.set("buildings.rows." + i + ".icon", icon);
            GuiContext.set("buildings.rows." + i + ".meta", meta);
            GuiContext.set("buildings.rows." + i + ".level", "0");
            GuiContext.set("buildings.rows." + i + ".is_selected",
                    String.valueOf(!selectedId.isBlank() && id.equalsIgnoreCase(selectedId)));
        }

        if (lastRowsCount > count) {
            for (int i = count; i < lastRowsCount; i++) clearRowSlot(i);
        }
        lastRowsCount = count;
    }

    private static void clearRowSlot(int i) {
        GuiContext.set("buildings.rows." + i + ".id", "");
        GuiContext.set("buildings.rows." + i + ".name", "");
        GuiContext.set("buildings.rows." + i + ".icon", "");
        GuiContext.set("buildings.rows." + i + ".meta", "");
        GuiContext.set("buildings.rows." + i + ".level", "");
        GuiContext.set("buildings.rows." + i + ".is_selected", "false");
    }

    // =================================================
    // QUEUE
    // =================================================
    private static void injectConstructionQueue() {

        Map<Integer, Map<String, Integer>> q = ConstructionMode.snapshotQueue();
        if (q == null || q.isEmpty()) {
            GuiContext.set("buildings.queue.count", "0");
            if (lastQueueCount > 0) for (int i = 0; i < lastQueueCount; i++) clearQueueSlot(i);
            lastQueueCount = 0;
            return;
        }

        List<QueueRow> rows = new ArrayList<>();
        for (var e : q.entrySet()) {
            Integer cantonId = e.getKey();
            Map<String, Integer> per = e.getValue();
            if (cantonId == null || cantonId <= 0) continue;
            if (per == null || per.isEmpty()) continue;

            for (var b : per.entrySet()) {
                String bid = safe(b.getKey());
                int qty = (b.getValue() == null) ? 0 : Math.max(0, b.getValue());
                if (bid.isBlank() || qty <= 0) continue;
                rows.add(new QueueRow(cantonId, bid, qty));
            }
        }

        rows.sort((a, b) -> {
            int c = Integer.compare(a.cantonId, b.cantonId);
            if (c != 0) return c;
            c = Integer.compare(b.qty, a.qty);
            if (c != 0) return c;
            return a.buildingId.compareToIgnoreCase(b.buildingId);
        });

        int count = rows.size();
        GuiContext.set("buildings.queue.count", String.valueOf(count));

        for (int i = 0; i < rows.size(); i++) {
            QueueRow r = rows.get(i);

            String bid = r.buildingId;
            String bname = BuildingService.getDisplayName(bid);
            if (bname == null || bname.isBlank()) bname = bid;

            GuiContext.set("buildings.queue." + i + ".canton_id", String.valueOf(r.cantonId));
            GuiContext.set("buildings.queue." + i + ".building_id", bid);

            GuiContext.set("buildings.queue." + i + ".building_name", bname);
            GuiContext.set("buildings.queue." + i + ".count", String.valueOf(r.qty));

            // compat legacy
            GuiContext.set("buildings.queue." + i + ".name", bname);
            GuiContext.set("buildings.queue." + i + ".qty", String.valueOf(r.qty));
        }

        if (lastQueueCount > count) {
            for (int i = count; i < lastQueueCount; i++) clearQueueSlot(i);
        }
        lastQueueCount = count;
    }

    private static void clearQueueSlot(int i) {
        GuiContext.set("buildings.queue." + i + ".canton_id", "");
        GuiContext.set("buildings.queue." + i + ".building_id", "");
        GuiContext.set("buildings.queue." + i + ".building_name", "");
        GuiContext.set("buildings.queue." + i + ".count", "0");
        GuiContext.set("buildings.queue." + i + ".name", "");
        GuiContext.set("buildings.queue." + i + ".qty", "0");
    }

    private static String safe(String s) {
        return (s == null) ? "" : s.trim();
    }

    private static final class QueueRow {
        final int cantonId;
        final String buildingId;
        final int qty;

        QueueRow(int cantonId, String buildingId, int qty) {
            this.cantonId = cantonId;
            this.buildingId = (buildingId == null) ? "" : buildingId.trim();
            this.qty = Math.max(0, qty);
        }
    }
}
