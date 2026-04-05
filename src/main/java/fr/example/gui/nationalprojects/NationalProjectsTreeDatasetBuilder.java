// file: src/main/java/fr/example/gui/nationalprojects/NationalProjectsTreeDatasetBuilder.java
package fr.example.gui.nationalprojects;

import fr.example.game.country.CountryRuntime;

import java.lang.reflect.Field;
import java.util.*;

public final class NationalProjectsTreeDatasetBuilder {

    private static final float GRID_SIZE = 110f;
    private static final float NODE_W = 96f;
    private static final float NODE_H = 96f;

    private static final String UNKNOWN_ICON =
            "textures/national_projects/unknown_national_project.png";

    private NationalProjectsTreeDatasetBuilder() {}

    public static NationalProjectsTreeDataset buildDatasetForCountry(CountryRuntime c) {

        NationalProjectsTreeDataset ds = new NationalProjectsTreeDataset();

        String countryId = (c == null || c.getData() == null) ? null : c.getData().getId();
        if (countryId == null || countryId.isBlank()) return ds;

        List<NationalProjectsLoader.ProjectDef> defs =
                NationalProjectsLoader.getForCountry(countryId);

        if (defs == null || defs.isEmpty()) return ds;

        NationalProjectsRuntime rt = null;
        try { rt = (c != null) ? c.getNationalProjectsRuntime() : null; } catch (Throwable ignored) {}

        // index
        Map<String, NationalProjectsLoader.ProjectDef> byId = new HashMap<>();
        for (NationalProjectsLoader.ProjectDef d : defs) {
            if (d == null || d.id == null || d.id.isBlank()) continue;
            byId.put(d.id.trim(), d);
        }

        // opposites bidir
        Map<String, Set<String>> oppMap = new HashMap<>();
        for (NationalProjectsLoader.ProjectDef d : defs) {
            if (d == null || d.id == null || d.id.isBlank()) continue;
            String id = d.id.trim();

            Set<String> opps = readOppositeIds(d);
            if (opps.isEmpty()) continue;

            for (String o : opps) {
                if (o == null) continue;
                String opp = o.trim();
                if (opp.isEmpty()) continue;

                oppMap.computeIfAbsent(id, k -> new LinkedHashSet<>()).add(opp);
                oppMap.computeIfAbsent(opp, k -> new LinkedHashSet<>()).add(id);
            }
        }

        // catégories occupées
        Set<String> busyCategories = new HashSet<>();
        if (rt != null) {
            try {
                for (String activeId : rt.getActiveProjectIdsView()) {
                    if (activeId == null || activeId.isBlank()) continue;
                    NationalProjectsLoader.ProjectDef def = byId.get(activeId.trim());
                    if (def == null) continue;
                    String cat = safe(def.category);
                    if (!cat.isEmpty()) busyCategories.add(cat);
                }
            } catch (Throwable ignored) {}
        }

        // ✅ resolve absolute grid positions with relative_position (float)
        Map<String, float[]> absGridMemo = new HashMap<>();
        Set<String> resolving = new HashSet<>();

        int maxX = 0;
        int maxY = 0;

        for (NationalProjectsLoader.ProjectDef d : defs) {
            if (d == null || d.id == null || d.id.isBlank()) continue;

            String pid = d.id.trim();

            NationalProjectsTreeDataset.Node n = new NationalProjectsTreeDataset.Node();
            n.id = pid;
            n.name = "&" + pid;

            n.category = safe(d.category);

            String icon = safe(d.icon);
            n.icon = icon.isEmpty() ? UNKNOWN_ICON : icon;

            float[] g = resolveAbsGrid(pid, byId, absGridMemo, resolving);
            float gx = (g == null) ? d.gridX : g[0];
            float gy = (g == null) ? d.gridY : g[1];

            n.x = gx * GRID_SIZE;
            n.y = gy * GRID_SIZE;
            n.w = NODE_W;
            n.h = NODE_H;

            n.visible = !n.category.isEmpty();

            n.locked = false;
            n.completed = false;
            n.active = false;
            n.available = n.visible;

            int defTotal = Math.max(0, d.timeForCompletionDays);
            n.totalDays = defTotal;
            n.remainingDays = defTotal;
            n.progress = 0f;

            n.oppositeId = resolveFirstOppositeId(d);

            // runtime overlay
            if (rt != null) {

                boolean completed = false;
                boolean active = false;

                try { completed = rt.isCompleted(pid); } catch (Throwable ignored) {}
                try { active = rt.isActive(pid); } catch (Throwable ignored) {}

                n.completed = completed;
                n.active = active;

                if (n.completed) {

                    n.available = false;
                    n.locked = false;
                    n.remainingDays = 0;
                    n.progress = 1f;

                    try {
                        int t = rt.getTotalDays(pid);
                        if (t > 0) n.totalDays = t;
                    } catch (Throwable ignored) {}

                } else if (n.active) {

                    n.available = false;
                    n.locked = false;

                    int total = defTotal;
                    int rem = defTotal;

                    try {
                        int t = rt.getTotalDays(pid);
                        if (t >= 0) total = t;
                    } catch (Throwable ignored) {}

                    try {
                        int r = rt.getRemainingDays(pid);
                        if (r >= 0) rem = r;
                    } catch (Throwable ignored) {}

                    n.totalDays = Math.max(0, total);
                    n.remainingDays = Math.max(0, rem);

                    if (n.totalDays > 0) {
                        int done = Math.max(0, n.totalDays - n.remainingDays);
                        if (done > n.totalDays) done = n.totalDays;
                        n.progress = (float) done / (float) n.totalDays;
                    } else {
                        n.progress = 0f;
                    }

                } else {

                    // ✅ requires
                    boolean reqOk = prereqOk(rt, d);

                    boolean busyCat = (!n.category.isEmpty() && busyCategories.contains(n.category));

                    boolean blockedByOpposite = false;
                    Set<String> opps = oppMap.get(pid);
                    if (opps != null && !opps.isEmpty()) {
                        for (String o : opps) {
                            if (o == null || o.isBlank()) continue;
                            String opp = o.trim();
                            boolean oppActive = false;
                            boolean oppCompleted = false;
                            try { oppActive = rt.isActive(opp); } catch (Throwable ignored) {}
                            try { oppCompleted = rt.isCompleted(opp); } catch (Throwable ignored) {}
                            if (oppActive || oppCompleted) { blockedByOpposite = true; break; }
                        }
                    }

                    if (!reqOk || busyCat || blockedByOpposite) {
                        n.locked = true;
                        n.available = false;
                    } else {
                        n.locked = false;
                        n.available = n.visible;
                    }

                    n.progress = 0f;
                    n.totalDays = defTotal;
                    n.remainingDays = defTotal;
                }
            }

            ds.nodes.add(n);

            maxX = Math.max(maxX, Math.round(n.x + n.w));
            maxY = Math.max(maxY, Math.round(n.y + n.h));
        }

        // edges from requires (flat) => pour OR on trace tous les liens possibles
        for (NationalProjectsLoader.ProjectDef d : defs) {
            if (d == null || d.id == null || d.id.isBlank()) continue;
            String to = d.id.trim();

            if (d.requiresGroups == null || d.requiresGroups.isEmpty()) continue;

            for (List<String> group : d.requiresGroups) {
                if (group == null || group.isEmpty()) continue;
                for (String req : group) {
                    String from = (req == null) ? "" : req.trim();
                    if (from.isEmpty()) continue;

                    NationalProjectsTreeDataset.Edge e = new NationalProjectsTreeDataset.Edge();
                    e.fromId = from;
                    e.toId = to;
                    ds.edges.add(e);
                }
            }
        }

        ds.contentWidth = Math.max(0, maxX);
        ds.contentHeight = Math.max(0, maxY);

        return ds;
    }

    // =========================================================
    // requires helper (AND of OR-groups)
    // =========================================================
    private static boolean prereqOk(NationalProjectsRuntime rt, NationalProjectsLoader.ProjectDef def) {
        if (rt == null || def == null) return true;
        List<List<String>> groups = def.requiresGroups;
        if (groups == null || groups.isEmpty()) return true;

        for (List<String> g : groups) {
            if (g == null || g.isEmpty()) continue;
            boolean any = false;
            for (String id : g) {
                if (id == null || id.isBlank()) continue;
                try {
                    if (rt.isCompleted(id.trim())) { any = true; break; }
                } catch (Throwable ignored) {}
            }
            if (!any) return false;
        }
        return true;
    }

    // =========================================================
    // relative_position: abs grid resolver
    // =========================================================
    private static float[] resolveAbsGrid(
            String id,
            Map<String, NationalProjectsLoader.ProjectDef> byId,
            Map<String, float[]> memo,
            Set<String> resolving
    ) {
        if (id == null) return null;
        String pid = id.trim();
        if (pid.isEmpty()) return null;

        float[] got = memo.get(pid);
        if (got != null) return got;

        if (!resolving.add(pid)) {
            NationalProjectsLoader.ProjectDef d0 = byId.get(pid);
            float[] cyc = new float[]{
                    (d0 == null ? 0f : d0.gridX),
                    (d0 == null ? 0f : d0.gridY)
            };
            memo.put(pid, cyc);
            return cyc;
        }

        NationalProjectsLoader.ProjectDef d = byId.get(pid);
        if (d == null) {
            resolving.remove(pid);
            return null;
        }

        String rel = safe(d.relative_position);
        float gx = d.gridX;
        float gy = d.gridY;

        if (!rel.isEmpty()) {
            NationalProjectsLoader.ProjectDef anchor = byId.get(rel);
            if (anchor != null && anchor.id != null) {
                float[] a = resolveAbsGrid(anchor.id, byId, memo, resolving);
                if (a != null) {
                    gx = a[0] + d.gridX;
                    gy = a[1] + d.gridY;
                }
            }
        }

        float[] out = new float[]{ gx, gy };
        memo.put(pid, out);
        resolving.remove(pid);
        return out;
    }

    private static String safe(String s) {
        if (s == null) return "";
        String t = s.trim();
        return t.isEmpty() ? "" : t;
    }

    // ---------------------------------------------------------
    // Opposites tolerant parsing (same spirit)
    // ---------------------------------------------------------
    private static Set<String> readOppositeIds(NationalProjectsLoader.ProjectDef d) {
        Set<String> out = new LinkedHashSet<>();
        if (d == null) return out;

        String direct = readStringField(d, "oppositeId");
        if (direct != null && !direct.isBlank()) out.add(direct.trim());

        out.addAll(readStringListField(d, "opposite"));
        out.addAll(readStringListField(d, "opposites"));
        out.addAll(readStringListField(d, "oppositeIds"));

        out.remove(null);
        out.remove("");
        return out;
    }

    private static String readStringField(Object obj, String fieldName) {
        try {
            Field f = obj.getClass().getField(fieldName);
            Object v = f.get(obj);
            if (v == null) return null;
            String s = String.valueOf(v).trim();
            return s.isEmpty() ? null : s;
        } catch (Throwable ignored) {}
        return null;
    }

    private static Set<String> readStringListField(Object obj, String fieldName) {
        Set<String> out = new LinkedHashSet<>();
        try {
            Field f = obj.getClass().getField(fieldName);
            Object v = f.get(obj);
            if (!(v instanceof List<?> list) || list.isEmpty()) return out;

            for (Object it : list) {
                if (it == null) continue;
                String s = String.valueOf(it).trim();
                if (!s.isEmpty()) out.add(s);
            }
        } catch (Throwable ignored) {}
        return out;
    }

    private static String resolveFirstOppositeId(NationalProjectsLoader.ProjectDef d) {
        if (d == null) return null;

        String direct = readStringField(d, "oppositeId");
        if (direct != null && !direct.isBlank()) return direct.trim();

        Set<String> a = readStringListField(d, "opposite");
        if (!a.isEmpty()) return a.iterator().next();

        a = readStringListField(d, "opposites");
        if (!a.isEmpty()) return a.iterator().next();

        a = readStringListField(d, "oppositeIds");
        if (!a.isEmpty()) return a.iterator().next();

        return null;
    }
}