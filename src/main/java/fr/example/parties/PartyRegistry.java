// file: src/main/java/fr/example/parties/PartyRegistry.java
package fr.example.parties;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class PartyRegistry {

    private static final Map<String, Party> STORE =
            new ConcurrentHashMap<>();

    private PartyRegistry() {}

    // =================================================
    // INIT
    // =================================================

    public static void registerAll(Iterable<Party> list) {

        STORE.clear();

        if (list == null) return;

        for (Party p : list) {
            if (p == null || p.getId() == null) continue;
            STORE.put(p.getId(), p);
        }
    }

    // =================================================
    // QUERY
    // =================================================

    public static Party get(String id) {
        if (id == null) return null;
        return STORE.get(id);
    }

    public static Collection<Party> getAll() {
        return STORE.values();
    }

    public static boolean exists(String id) {
        return STORE.containsKey(id);
    }

    // =================================================
    // TRI PAR POSITION
    // =================================================

    public static int getPositionSafe(String partyId) {

        Party p = get(partyId);

        if (p == null) return 0;

        try {
            return p.getPosition();
        } catch (Throwable t) {
            return 0;
        }
    }

    public static List<String> sortIdsByPosition(Collection<String> partyIds) {

        List<String> ids = new ArrayList<>();

        if (partyIds != null) {
            ids.addAll(partyIds);
        }

        ids.sort((a, b) -> {

            int pa = getPositionSafe(a);
            int pb = getPositionSafe(b);

            if (pa != pb) {
                return Integer.compare(pa, pb);
            }

            String sa = (a == null) ? "" : a;
            String sb = (b == null) ? "" : b;

            return sa.compareToIgnoreCase(sb);
        });

        return ids;
    }

    // =================================================
    // RECHERCHE PAR IDEOLOGIE
    // =================================================

    public static List<Party> getByIdeology(String ideologyId) {

        List<Party> out = new ArrayList<>();

        if (ideologyId == null || ideologyId.isBlank()) {
            return out;
        }

        for (Party p : STORE.values()) {

            if (p != null && p.hasIdeology(ideologyId)) {
                out.add(p);
            }
        }

        out.sort((a, b) -> {

            int pa = a.getPosition();
            int pb = b.getPosition();

            if (pa != pb) {
                return Integer.compare(pa, pb);
            }

            String sa = a.getId() == null ? "" : a.getId();
            String sb = b.getId() == null ? "" : b.getId();

            return sa.compareToIgnoreCase(sb);
        });

        return out;
    }
}