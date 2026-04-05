// file: src/main/java/fr/example/territories/TerritorySelection.java
package fr.example.territories;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * TerritorySelection — COS WM
 *
 * Sélection multi-cantons (LSHIFT + clic gauche).
 * - Expose Set (pas List) => évite les mismatches
 * - Dirty flag pour rebuild overlay dans MapPanel (clear/merge inclus)
 */
public final class TerritorySelection {

    private TerritorySelection() {}

    private static final LinkedHashSet<Integer> selected = new LinkedHashSet<>();

    private static volatile boolean dirty = true;

    private static void markDirty() { dirty = true; }

    /** Consomme le dirty flag (MapPanel). */
    public static boolean consumeDirty() {
        boolean d = dirty;
        dirty = false;
        return d;
    }

    /** Toggle un canton. @return true si maintenant sélectionné */
    public static boolean toggle(int cantonId) {
        if (cantonId <= 0) return false;
        boolean nowSelected;
        if (selected.contains(cantonId)) {
            selected.remove(cantonId);
            nowSelected = false;
        } else {
            selected.add(cantonId);
            nowSelected = true;
        }
        markDirty();
        return nowSelected;
    }

    public static boolean add(int cantonId) {
        if (cantonId <= 0) return false;
        boolean ok = selected.add(cantonId);
        if (ok) markDirty();
        return ok;
    }

    public static boolean remove(int cantonId) {
        if (cantonId <= 0) return false;
        boolean ok = selected.remove(cantonId);
        if (ok) markDirty();
        return ok;
    }

    public static void clear() {
        if (!selected.isEmpty()) {
            selected.clear();
            markDirty();
        }
    }

    public static boolean isEmpty() {
        return selected.isEmpty();
    }

    public static int count() {
        return selected.size();
    }

    /** Snapshot modifiable (copie) — services */
    public static Set<Integer> snapshot() {
        return new LinkedHashSet<>(selected);
    }

    /** Vue read-only — GUI */
    public static Set<Integer> getSelectedView() {
        return Collections.unmodifiableSet(selected);
    }

    /** Permet de forcer un refresh overlay après merge (si besoin). */
    public static void forceDirty() {
        markDirty();
    }
}
