// file: src/main/java/fr/example/map/vector/VectorTriangulator.java
package fr.example.map.vector;

import java.util.ArrayList;
import java.util.List;

/**
 * Triangulation simple ear clipping pour polygones simples.
 *
 * Hypothèses V1 :
 * - on triangule uniquement le contour externe
 * - les holes sont ignorés (ok avec l'extracteur actuel qui produit surtout des outers)
 * - polygon simple non auto-intersectant
 */
public final class VectorTriangulator {

    private static final double EPS = 1e-9;

    public float[] triangulate(VectorShape shape) {
        if (shape == null || !shape.isValid() || shape.getOuter() == null) {
            return new float[0];
        }
        return triangulate(shape.getOuter());
    }

    public float[] triangulate(VectorPolyline polyline) {
        if (polyline == null || polyline.size() < 3) {
            return new float[0];
        }

        List<int[]> src = polyline.getPoints();
        if (src == null || src.size() < 3) {
            return new float[0];
        }

        // copie locale sans doublon final éventuel
        List<double[]> pts = new ArrayList<>(src.size());
        for (int[] p : src) {
            if (p == null || p.length < 2) continue;
            pts.add(new double[]{p[0], p[1]});
        }

        if (pts.size() < 3) return new float[0];

        if (samePoint(pts.get(0), pts.get(pts.size() - 1))) {
            pts.remove(pts.size() - 1);
        }

        if (pts.size() < 3) return new float[0];

        boolean ccw = signedArea(pts) > 0.0;

        List<Integer> indices = new ArrayList<>(pts.size());
        for (int i = 0; i < pts.size(); i++) {
            indices.add(i);
        }

        List<Float> out = new ArrayList<>(pts.size() * 6);

        int guard = 0;
        while (indices.size() > 3 && guard++ < 100_000) {
            boolean earFound = false;

            for (int i = 0; i < indices.size(); i++) {
                int iPrev = indices.get((i - 1 + indices.size()) % indices.size());
                int iCurr = indices.get(i);
                int iNext = indices.get((i + 1) % indices.size());

                double[] a = pts.get(iPrev);
                double[] b = pts.get(iCurr);
                double[] c = pts.get(iNext);

                if (!isConvex(a, b, c, ccw)) continue;

                boolean containsPoint = false;
                for (int j = 0; j < indices.size(); j++) {
                    int idx = indices.get(j);
                    if (idx == iPrev || idx == iCurr || idx == iNext) continue;

                    double[] p = pts.get(idx);
                    if (pointInTriangle(p, a, b, c)) {
                        containsPoint = true;
                        break;
                    }
                }

                if (containsPoint) continue;

                appendTriangle(out, a, b, c, ccw);
                indices.remove(i);
                earFound = true;
                break;
            }

            if (!earFound) {
                // fallback pragmatique : rien plutôt qu'un mauvais mesh
                return toArray(out);
            }
        }

        if (indices.size() == 3) {
            double[] a = pts.get(indices.get(0));
            double[] b = pts.get(indices.get(1));
            double[] c = pts.get(indices.get(2));
            appendTriangle(out, a, b, c, ccw);
        }

        return toArray(out);
    }

    private void appendTriangle(List<Float> out, double[] a, double[] b, double[] c, boolean ccw) {
        if (ccw) {
            out.add((float) a[0]); out.add((float) a[1]);
            out.add((float) b[0]); out.add((float) b[1]);
            out.add((float) c[0]); out.add((float) c[1]);
        } else {
            out.add((float) a[0]); out.add((float) a[1]);
            out.add((float) c[0]); out.add((float) c[1]);
            out.add((float) b[0]); out.add((float) b[1]);
        }
    }

    private boolean isConvex(double[] a, double[] b, double[] c, boolean ccw) {
        double cross = cross(a, b, c);
        return ccw ? (cross > EPS) : (cross < -EPS);
    }

    private double cross(double[] a, double[] b, double[] c) {
        double abx = b[0] - a[0];
        double aby = b[1] - a[1];
        double acx = c[0] - a[0];
        double acy = c[1] - a[1];
        return abx * acy - aby * acx;
    }

    private boolean pointInTriangle(double[] p, double[] a, double[] b, double[] c) {
        double c1 = cross(a, b, p);
        double c2 = cross(b, c, p);
        double c3 = cross(c, a, p);

        boolean hasNeg = (c1 < -EPS) || (c2 < -EPS) || (c3 < -EPS);
        boolean hasPos = (c1 > EPS) || (c2 > EPS) || (c3 > EPS);

        return !(hasNeg && hasPos);
    }

    private double signedArea(List<double[]> pts) {
        double area = 0.0;
        for (int i = 0; i < pts.size(); i++) {
            double[] p0 = pts.get(i);
            double[] p1 = pts.get((i + 1) % pts.size());
            area += p0[0] * p1[1] - p1[0] * p0[1];
        }
        return area * 0.5;
    }

    private boolean samePoint(double[] a, double[] b) {
        return Math.abs(a[0] - b[0]) < EPS && Math.abs(a[1] - b[1]) < EPS;
    }

    private float[] toArray(List<Float> src) {
        float[] out = new float[src.size()];
        for (int i = 0; i < src.size(); i++) {
            out[i] = src.get(i);
        }
        return out;
    }
}