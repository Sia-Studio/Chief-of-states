// file: src/main/java/fr/example/map/MapRenderInvalidation.java
package fr.example.map;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * MapRenderInvalidation — COS WM
 *
 * Convention :
 * - "__ALL__"  => full refresh (recolor only / safe)
 * - "__TOPO__" => topology changed (cantons moved between states) => must rebuild mapping + borders
 * - sinon      => stateId (partiel)
 *
 * + LINKS :
 * - dirtyLinks => rebuild overlay des liens (highway/railway/subway)
 *
 * + HEIGHTMAP :
 * - dirtyHeightmap => rebuild overlay heightmap
 *
 * ⚠️ IMPORTANT :
 * - TOPO est plus fort que ALL, et ALL plus fort que states.
 */
public final class MapRenderInvalidation {

    private static final String ALL  = "__ALL__";
    private static final String TOPO = "__TOPO__";

    // full refresh prioritaire
    private static volatile boolean dirtyAll = false;

    // topology changed (split/merge)
    private static volatile boolean dirtyTopology = false;

    // links overlay dirty (highway/railway/subway)
    private static volatile boolean dirtyLinks = false;

    // heightmap overlay dirty
    private static volatile boolean dirtyHeightmap = false;

    // states dirty (ordre stable)
    private static final Set<String> dirtyStates = new LinkedHashSet<>();

    // queue de consommation
    private static final Deque<String> consumeQueue = new ArrayDeque<>();

    private MapRenderInvalidation() {}

    // =================================================
    // API
    // =================================================

    public static void invalidatePolitical() {
        invalidatePolitical(null);
    }

    public static void invalidatePolitical(String stateId) {
        if (stateId == null || stateId.isBlank()) {
            invalidateAllPolitical();
        } else {
            invalidateStatePolitical(stateId);
        }
    }

    /** Full refresh (safe). */
    public static void invalidateAllPolitical() {
        dirtyAll = true;
        synchronized (dirtyStates) {
            dirtyStates.clear();
            consumeQueue.clear();
        }
    }

    /** Topology refresh (split/merge). */
    public static void invalidateTopology() {
        dirtyTopology = true;

        // TOPO écrase tout
        dirtyAll = false;
        synchronized (dirtyStates) {
            dirtyStates.clear();
            consumeQueue.clear();
        }
    }

    /** Partiel (recolor state). */
    public static void invalidateStatePolitical(String stateId) {

        if (stateId == null) return;

        String id = stateId.trim();
        if (id.isEmpty()) return;

        // TOPO/ALL écrasent
        if (dirtyTopology || dirtyAll) return;

        synchronized (dirtyStates) {
            dirtyStates.add(id);
        }
    }

    // =================================================
    // LINKS API
    // =================================================

    public static void invalidateLinks() {
        dirtyLinks = true;
    }

    public static boolean consumeLinksDirty() {
        boolean d = dirtyLinks;
        dirtyLinks = false;
        return d;
    }

    // =================================================
    // HEIGHTMAP API
    // =================================================

    public static void invalidateHeightmap() {
        dirtyHeightmap = true;
    }

    public static boolean consumeHeightmapDirty() {
        boolean d = dirtyHeightmap;
        dirtyHeightmap = false;
        return d;
    }

    // =================================================
    // ALIAS COMPAT
    // =================================================

    public static void markPoliticalDirty() {
        invalidateAllPolitical();
    }

    public static void markPoliticalDirty(String stateId) {
        invalidatePolitical(stateId);
    }

    // =================================================
    // CONSUME
    // =================================================

    public static String consumePoliticalDirtyStateId() {

        // TOPO prioritaire
        if (dirtyTopology) {
            dirtyTopology = false;
            return TOPO;
        }

        // ALL ensuite
        if (dirtyAll) {
            dirtyAll = false;
            return ALL;
        }

        synchronized (dirtyStates) {

            if (consumeQueue.isEmpty() && !dirtyStates.isEmpty()) {
                for (String s : dirtyStates) {
                    consumeQueue.addLast(s);
                }
                dirtyStates.clear();
            }

            return consumeQueue.isEmpty() ? null : consumeQueue.removeFirst();
        }
    }

    // =================================================
    // STATE
    // =================================================

    public static boolean hasDirty() {

        if (dirtyTopology || dirtyAll || dirtyLinks || dirtyHeightmap) {
            return true;
        }

        synchronized (dirtyStates) {
            return !dirtyStates.isEmpty() || !consumeQueue.isEmpty();
        }
    }

    public static int pendingStatesCount() {
        synchronized (dirtyStates) {
            return dirtyStates.size() + consumeQueue.size();
        }
    }
}