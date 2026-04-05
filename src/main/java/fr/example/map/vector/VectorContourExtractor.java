// file: src/main/java/fr/example/map/vector/VectorContourExtractor.java
package fr.example.map.vector;

import fr.example.map.State;
import fr.example.map.staterenderer.StateColorRenderer;

import java.awt.image.BufferedImage;
import java.util.*;

/**
 * Raster -> Vector contours
 *
 * Source de vérité :
 * - StateColorRenderer.getCantonAt(x,y)
 * - StateColorRenderer.getStateAt(x,y)
 *
 * Objectifs :
 * - ne PAS toucher au picking
 * - produire des contours canton + état robustes
 * - conserver une compat totale avec la map raster existante
 */
public final class VectorContourExtractor {

    public VectorShapeRegistry extract(
            StateColorRenderer color,
            Map<String, State> states
    ) {
        VectorShapeRegistry registry = new VectorShapeRegistry();

        if (color == null) return registry;

        BufferedImage img = color.getCantonImage();
        if (img == null) return registry;

        int w = img.getWidth();
        int h = img.getHeight();

        // =================================================
        // CANTONS
        // =================================================
        Map<Integer, Set<VectorEdge>> cantonEdges = extractCantonEdges(color, w, h);

        int cantonEdgeCount = 0;
        for (Map.Entry<Integer, Set<VectorEdge>> e : cantonEdges.entrySet()) {
            cantonEdgeCount += e.getValue().size();

            VectorShape shape = buildBestShapeFromEdges(e.getValue());
            if (shape != null && shape.isValid()) {
                registry.putCantonShape(e.getKey(), shape);
            }
        }

        // =================================================
        // STATES
        // =================================================
        int stateEdgeCount = 0;

        if (states != null && !states.isEmpty()) {
            Map<String, Set<VectorEdge>> stateEdges = extractStateEdges(color, w, h);

            for (Map.Entry<String, Set<VectorEdge>> e : stateEdges.entrySet()) {
                stateEdgeCount += e.getValue().size();

                List<VectorShape> shapes = buildAllShapesFromEdges(e.getValue());
                registry.putStateShapes(e.getKey(), shapes);
            }
        }

        System.out.println(
                "[VECTOR] cantonEdges=" + cantonEdgeCount
                        + " cantonShapes=" + registry.getCantonShapes().size()
                        + " | stateEdges=" + stateEdgeCount
                        + " stateShapes=" + registry.getAllStateShapes().size()
        );

        return registry;
    }

    // =================================================
    // CANTON EDGES
    // =================================================
    private Map<Integer, Set<VectorEdge>> extractCantonEdges(
            StateColorRenderer color,
            int w,
            int h
    ) {
        Map<Integer, Set<VectorEdge>> out = new LinkedHashMap<>();

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                Integer c = color.getCantonAt(x, y);
                if (c == null || c <= 0) continue;

                Set<VectorEdge> edges = out.computeIfAbsent(c, k -> new LinkedHashSet<>());

                // top
                if (!Objects.equals(color.getCantonAt(x, y - 1), c)) {
                    edges.add(new VectorEdge(x, y, x + 1, y));
                }

                // right
                if (!Objects.equals(color.getCantonAt(x + 1, y), c)) {
                    edges.add(new VectorEdge(x + 1, y, x + 1, y + 1));
                }

                // bottom
                if (!Objects.equals(color.getCantonAt(x, y + 1), c)) {
                    edges.add(new VectorEdge(x + 1, y + 1, x, y + 1));
                }

                // left
                if (!Objects.equals(color.getCantonAt(x - 1, y), c)) {
                    edges.add(new VectorEdge(x, y + 1, x, y));
                }
            }
        }

        return out;
    }

    // =================================================
    // STATE EDGES
    // =================================================
    private Map<String, Set<VectorEdge>> extractStateEdges(
            StateColorRenderer color,
            int w,
            int h
    ) {
        Map<String, Set<VectorEdge>> out = new LinkedHashMap<>();

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {

                State s = color.getStateAt(x, y);
                if (s == null) continue;

                String stateId = s.getId();
                if (stateId == null || stateId.isBlank()) continue;

                Set<VectorEdge> edges = out.computeIfAbsent(stateId, k -> new LinkedHashSet<>());

                State top    = color.getStateAt(x, y - 1);
                State right  = color.getStateAt(x + 1, y);
                State bottom = color.getStateAt(x, y + 1);
                State left   = color.getStateAt(x - 1, y);

                if (shouldDrawStateBoundary(s, top)) {
                    edges.add(new VectorEdge(x, y, x + 1, y));
                }

                if (shouldDrawStateBoundary(s, right)) {
                    edges.add(new VectorEdge(x + 1, y, x + 1, y + 1));
                }

                if (shouldDrawStateBoundary(s, bottom)) {
                    edges.add(new VectorEdge(x + 1, y + 1, x, y + 1));
                }

                if (shouldDrawStateBoundary(s, left)) {
                    edges.add(new VectorEdge(x, y + 1, x, y));
                }
            }
        }

        return out;
    }

    /**
     * Règle alignée avec l’ancien comportement, mais plus robuste :
     *
     * - si voisin == même état -> pas de frontière
     * - si voisin == null -> OUI frontière (bord externe / vide / hors map)
     * - si ocean pur <-> ocean pur -> pas de frontière
     * - sinon -> frontière
     */
    private boolean shouldDrawStateBoundary(State a, State b) {
        if (a == null) return false;
        if (b == a) return false;

        // Bord externe / hors map / zone transparente
        if (b == null) return true;

        boolean aPureOcean = isPureOcean(a);
        boolean bPureOcean = isPureOcean(b);

        if (aPureOcean && bPureOcean) return false;

        return true;
    }

    private boolean isPureOcean(State s) {
        if (s == null) return false;
        String t = s.getType();
        if (t == null) return false;
        return "ocean".equalsIgnoreCase(t.trim());
    }

    // =================================================
    // SHAPES BUILD
    // =================================================
    private VectorShape buildBestShapeFromEdges(Set<VectorEdge> edges) {
        List<VectorShape> shapes = buildAllShapesFromEdges(edges);
        if (shapes.isEmpty()) return null;

        VectorShape best = null;
        double bestArea = -1.0;

        for (VectorShape s : shapes) {
            if (s == null || !s.isValid() || s.getOuter() == null) continue;

            double area = Math.abs(s.getOuter().absArea());
            if (area > bestArea) {
                bestArea = area;
                best = s;
            }
        }

        return best;
    }

    private List<VectorShape> buildAllShapesFromEdges(Set<VectorEdge> edges) {
        List<VectorShape> out = new ArrayList<>();
        if (edges == null || edges.isEmpty()) return out;

        List<VectorPolyline> loops = buildLoops(edges);
        if (loops.isEmpty()) return out;

        // V1 pragmatique :
        // chaque boucle fermée => 1 shape indépendante.
        // Suffisant pour faire ressortir les frontières d’états.
        for (VectorPolyline loop : loops) {
            if (loop == null || !loop.isValidLoop()) continue;

            VectorShape s = new VectorShape();
            s.setOuter(loop);
            out.add(s);
        }

        return out;
    }

    // =================================================
    // LOOP BUILD
    // =================================================
    private List<VectorPolyline> buildLoops(Set<VectorEdge> edges) {
        List<VectorPolyline> loops = new ArrayList<>();
        if (edges == null || edges.isEmpty()) return loops;

        Map<Long, List<VectorEdge>> outgoing = new HashMap<>();
        for (VectorEdge e : edges) {
            outgoing.computeIfAbsent(e.startKey(), k -> new ArrayList<>()).add(e);
        }

        Set<VectorEdge> used = new HashSet<>();

        for (VectorEdge start : edges) {
            if (start == null || used.contains(start)) continue;

            VectorPolyline loop = followLoop(start, outgoing, used);
            if (loop != null && loop.isValidLoop()) {
                VectorPolyline simplified = simplifyCollinear(loop);
                if (simplified != null && simplified.isValidLoop()) {
                    loops.add(simplified);
                } else {
                    loops.add(loop);
                }
            }
        }

        return loops;
    }

    private VectorPolyline followLoop(
            VectorEdge start,
            Map<Long, List<VectorEdge>> outgoing,
            Set<VectorEdge> used
    ) {
        if (start == null) return null;

        VectorPolyline pl = new VectorPolyline();
        pl.addPoint(start.x0(), start.y0());

        VectorEdge current = start;
        used.add(current);

        int guard = 0;
        while (guard++ < 1_000_000) {

            pl.addPoint(current.x1(), current.y1());

            if (current.endKey() == start.startKey()) {
                pl.setClosed(true);
                break;
            }

            List<VectorEdge> candidates =
                    outgoing.getOrDefault(current.endKey(), Collections.emptyList());

            VectorEdge next = chooseNextEdge(current, candidates, used);
            if (next == null) {
                break;
            }

            used.add(next);
            current = next;
        }

        return pl;
    }

    /**
     * Choix du prochain edge :
     * - non utilisé
     * - pas de demi-tour
     * - priorité au left turn, puis straight, puis right turn
     *
     * Cela marche bien pour des contours orthogonaux orientés.
     */
    private VectorEdge chooseNextEdge(
            VectorEdge current,
            List<VectorEdge> candidates,
            Set<VectorEdge> used
    ) {
        if (current == null || candidates == null || candidates.isEmpty()) return null;

        int cdx = current.dx();
        int cdy = current.dy();

        VectorEdge best = null;
        int bestScore = Integer.MIN_VALUE;

        for (VectorEdge e : candidates) {
            if (e == null || used.contains(e)) continue;

            int ndx = e.dx();
            int ndy = e.dy();

            // demi-tour interdit
            if (ndx == -cdx && ndy == -cdy) continue;

            int score = turnScore(cdx, cdy, ndx, ndy);

            if (score > bestScore) {
                bestScore = score;
                best = e;
            }
        }

        return best;
    }

    /**
     * Score :
     * - left turn > straight > right turn > back
     */
    private int turnScore(int cdx, int cdy, int ndx, int ndy) {
        int cross = cdx * ndy - cdy * ndx;
        int dot = cdx * ndx + cdy * ndy;

        if (cross > 0) return 3;               // left
        if (cross == 0 && dot > 0) return 2;   // straight
        if (cross < 0) return 1;               // right
        return -100;                           // back/invalid
    }

    // =================================================
    // SIMPLE SIMPLIFICATION
    // =================================================
    private VectorPolyline simplifyCollinear(VectorPolyline src) {
        if (src == null || src.size() < 3) return src;

        List<int[]> pts = src.getPoints();
        if (pts == null || pts.size() < 3) return src;

        List<int[]> out = new ArrayList<>();

        int n = pts.size();
        for (int i = 0; i < n; i++) {
            int[] prev = pts.get((i - 1 + n) % n);
            int[] cur  = pts.get(i);
            int[] next = pts.get((i + 1) % n);

            if (prev == null || cur == null || next == null) continue;

            int dx1 = Integer.compare(cur[0] - prev[0], 0);
            int dy1 = Integer.compare(cur[1] - prev[1], 0);

            int dx2 = Integer.compare(next[0] - cur[0], 0);
            int dy2 = Integer.compare(next[1] - cur[1], 0);

            boolean collinear = (dx1 == dx2 && dy1 == dy2);

            if (!collinear) {
                out.add(new int[]{cur[0], cur[1]});
            }
        }

        // sécurité : si on a trop simplifié, on garde la source
        if (out.size() < 4) {
            return src;
        }

        VectorPolyline pl = new VectorPolyline();
        for (int[] p : out) {
            pl.addPoint(p[0], p[1]);
        }
        pl.setClosed(src.isClosed());

        return pl;
    }
}