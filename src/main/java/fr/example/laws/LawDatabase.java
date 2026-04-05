// file: src/main/java/fr/example/laws/LawDatabase.java
package fr.example.laws;

import java.nio.file.*;
import java.util.*;

public final class LawDatabase {

    private static final Map<String, LawSlot> SLOTS = new LinkedHashMap<>();
    private static final Map<String, List<String>> CATEGORY_SLOTS = new LinkedHashMap<>();

    private static final Path LAW_SLOTS_DIR =
            Paths.get("resources_ldn", "laws", "slots");

    private LawDatabase() {}

    // =================================================
    // LOAD ALL (STATIC DEFINITIONS ONLY)
    // =================================================
    public static void loadAll(Map<String, List<String>> categories) {

        SLOTS.clear();
        CATEGORY_SLOTS.clear();

        if (categories != null) {
            for (Map.Entry<String, List<String>> e : categories.entrySet()) {
                String cat = e.getKey();
                List<String> slots = e.getValue();
                CATEGORY_SLOTS.put(
                        cat,
                        slots == null ? List.of() : new ArrayList<>(slots)
                );
            }
        }

        System.out.println("[LAWS][DB] Loading STATIC law slots from " + LAW_SLOTS_DIR);

        if (!Files.exists(LAW_SLOTS_DIR)) {
            System.err.println("[LAWS][DB][ERROR] Directory not found: " + LAW_SLOTS_DIR);
            return;
        }

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(LAW_SLOTS_DIR, "*.json")) {

            for (Path p : stream) {
                System.out.println("[LAWS][DB] Loading slot file: " + p.getFileName());

                LawSlot slot = LawLoader.load(p);
                if (slot == null) {
                    System.err.println("[LAWS][DB][WARN] null slot from file: " + p.getFileName());
                    continue;
                }

                String slotId = slot.getSlotId();
                if (slotId == null || slotId.isBlank()) {
                    System.err.println("[LAWS][DB][WARN] skipped slot with blank id from file: " + p.getFileName());
                    continue;
                }

                SLOTS.put(slotId, slot);
            }

        } catch (Exception e) {
            throw new RuntimeException("Erreur chargement lois", e);
        }

        System.out.println("[LAWS][DB] ===============================");
        System.out.println("[LAWS][DB] Loaded STATIC law slots = " + SLOTS.size());

        for (LawSlot slot : SLOTS.values()) {
            System.out.println(
                    "[LAWS][DB] slot=" + slot.getSlotId()
                            + " laws=" + slot.getLaws().size()
                            + " defaultLawId=" + safe(slot.getDefaultLawId())
            );
        }

        System.out.println("[LAWS][DB] ===============================");
    }

    // =================================================
    // ACCESS
    // =================================================
    public static LawSlot getSlot(String id) {
        return SLOTS.get(id);
    }

    public static List<String> getSlotsForCategory(String category) {
        List<String> slots = CATEGORY_SLOTS.get(category);
        return slots == null ? List.of() : Collections.unmodifiableList(slots);
    }

    public static Map<String, List<String>> getCategories() {
        Map<String, List<String>> out = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> e : CATEGORY_SLOTS.entrySet()) {
            out.put(e.getKey(), Collections.unmodifiableList(e.getValue()));
        }
        return Collections.unmodifiableMap(out);
    }

    public static Collection<LawSlot> getAllSlots() {
        return Collections.unmodifiableCollection(SLOTS.values());
    }

    private static String safe(String s) {
        return s == null ? "none" : s;
    }
}