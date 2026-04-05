// file: src/main/java/fr/example/map/models/ObjModelLoader.java
package fr.example.map.models;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ObjModelLoader {

    private ObjModelLoader() {}

    public static ObjModel load(String objPath) {
        if (objPath == null || objPath.isBlank()) {
            throw new IllegalArgumentException("OBJ path is blank");
        }

        File objFile = new File(objPath);
        if (!objFile.exists()) {
            throw new IllegalArgumentException("OBJ not found: " + objPath);
        }

        File objDir = objFile.getParentFile();

        List<float[]> positions = new ArrayList<>();
        List<float[]> texcoords = new ArrayList<>();
        List<float[]> normals = new ArrayList<>();

        Map<String, ObjMaterial> materials = new LinkedHashMap<>();
        materials.put("default", new ObjMaterial("default"));

        String currentMaterial = "default";
        String currentObject = "rail";

        Map<String, MeshCollector> collectors = new LinkedHashMap<>();

        float minX = Float.POSITIVE_INFINITY;
        float minY = Float.POSITIVE_INFINITY;
        float minZ = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY;
        float maxY = Float.NEGATIVE_INFINITY;
        float maxZ = Float.NEGATIVE_INFINITY;

        try (BufferedReader br = new BufferedReader(
                new FileReader(objFile, StandardCharsets.UTF_8))) {

            String line;
            while ((line = br.readLine()) != null) {
                line = stripComment(line).trim();
                if (line.isEmpty()) continue;

                if (line.startsWith("mtllib ")) {
                    String mtlName = line.substring(7).trim();
                    File mtlFile = resolveRelative(objDir, mtlName);
                    if (mtlFile.exists()) {
                        loadMtl(mtlFile, materials);
                    }
                    continue;
                }

                if (line.startsWith("o ") || line.startsWith("g ")) {
                    currentObject = line.substring(2).trim();
                    if (currentObject.isBlank()) currentObject = "rail";
                    continue;
                }

                if (line.startsWith("usemtl ")) {
                    currentMaterial = line.substring(7).trim();
                    if (currentMaterial.isBlank()) currentMaterial = "default";
                    materials.putIfAbsent(currentMaterial, new ObjMaterial(currentMaterial));
                    continue;
                }

                if (line.startsWith("v ")) {
                    String[] t = splitWs(line);
                    if (t.length >= 4) {
                        float x = parseFloat(t[1], 0f);
                        float y = parseFloat(t[2], 0f);
                        float z = parseFloat(t[3], 0f);

                        positions.add(new float[]{x, y, z});

                        if (x < minX) minX = x;
                        if (y < minY) minY = y;
                        if (z < minZ) minZ = z;
                        if (x > maxX) maxX = x;
                        if (y > maxY) maxY = y;
                        if (z > maxZ) maxZ = z;
                    }
                    continue;
                }

                if (line.startsWith("vt ")) {
                    String[] t = splitWs(line);
                    float u = t.length >= 2 ? parseFloat(t[1], 0f) : 0f;
                    float v = t.length >= 3 ? parseFloat(t[2], 0f) : 0f;
                    texcoords.add(new float[]{u, v});
                    continue;
                }

                if (line.startsWith("vn ")) {
                    String[] t = splitWs(line);
                    if (t.length >= 4) {
                        float nx = parseFloat(t[1], 0f);
                        float ny = parseFloat(t[2], 0f);
                        float nz = parseFloat(t[3], 1f);
                        normals.add(new float[]{nx, ny, nz});
                    }
                    continue;
                }

                if (line.startsWith("f ")) {
                    String[] t = splitWs(line);
                    if (t.length < 4) continue;

                    final String objectName = currentObject;
                    final String materialName = currentMaterial;
                    final String collectorKey = objectName + "##" + materialName;

                    MeshCollector collector = collectors.get(collectorKey);
                    if (collector == null) {
                        collector = new MeshCollector(objectName, materialName);
                        collectors.put(collectorKey, collector);
                    }

                    FaceVertex[] poly = new FaceVertex[t.length - 1];
                    for (int i = 1; i < t.length; i++) {
                        poly[i - 1] = parseFaceVertex(t[i], positions.size(), texcoords.size(), normals.size());
                    }

                    for (int i = 1; i < poly.length - 1; i++) {
                        appendVertex(collector, poly[0], positions, texcoords, normals);
                        appendVertex(collector, poly[i], positions, texcoords, normals);
                        appendVertex(collector, poly[i + 1], positions, texcoords, normals);
                    }
                }
            }

        } catch (Exception e) {
            throw new RuntimeException("Failed to load OBJ: " + objPath, e);
        }

        List<ObjMesh> meshes = new ArrayList<>();
        for (MeshCollector c : collectors.values()) {
            meshes.add(new ObjMesh(
                    c.name,
                    c.materialName,
                    c.positions.toArray(),
                    c.normals.toArray(),
                    c.uvs.toArray()
            ));
        }

        if (Float.isInfinite(minX)) minX = 0f;
        if (Float.isInfinite(minY)) minY = 0f;
        if (Float.isInfinite(minZ)) minZ = 0f;
        if (Float.isInfinite(maxX)) maxX = 1f;
        if (Float.isInfinite(maxY)) maxY = 1f;
        if (Float.isInfinite(maxZ)) maxZ = 1f;

        System.out.println(
                "[OBJ] loaded meshes=" + meshes.size()
                        + " materials=" + materials.size()
                        + " bounds=(" + minX + "," + minY + "," + minZ + ")->("
                        + maxX + "," + maxY + "," + maxZ + ")"
        );

        return new ObjModel(
                objFile,
                meshes,
                materials,
                minX, minY, minZ,
                maxX, maxY, maxZ
        );
    }

    private static void loadMtl(File mtlFile, Map<String, ObjMaterial> materials) {
        File dir = mtlFile.getParentFile();
        ObjMaterial current = null;

        try (BufferedReader br = new BufferedReader(
                new FileReader(mtlFile, StandardCharsets.UTF_8))) {

            String line;
            while ((line = br.readLine()) != null) {
                line = stripComment(line).trim();
                if (line.isEmpty()) continue;

                if (line.startsWith("newmtl ")) {
                    String name = line.substring(7).trim();
                    if (name.isBlank()) name = "default";
                    current = new ObjMaterial(name);
                    materials.put(name, current);
                    continue;
                }

                if (current == null) continue;

                if (line.startsWith("Kd ")) {
                    String[] t = splitWs(line);
                    if (t.length >= 4) {
                        current.setKd(
                                parseFloat(t[1], 1f),
                                parseFloat(t[2], 1f),
                                parseFloat(t[3], 1f)
                        );
                    }
                    continue;
                }

                if (line.startsWith("d ")) {
                    String[] t = splitWs(line);
                    if (t.length >= 2) {
                        current.setAlpha(parseFloat(t[1], 1f));
                    }
                    continue;
                }

                if (line.startsWith("Tr ")) {
                    String[] t = splitWs(line);
                    if (t.length >= 2) {
                        float tr = parseFloat(t[1], 0f);
                        current.setAlpha(1f - tr);
                    }
                    continue;
                }

                if (line.startsWith("map_Kd ")) {
                    String tex = line.substring(7).trim();
                    if (!tex.isBlank()) {
                        current.setDiffuseTexturePath(resolveRelative(dir, tex).getPath());
                    }
                }
            }

        } catch (Exception e) {
            System.err.println("[OBJ][MTL] failed load " + mtlFile + " : " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void appendVertex(
            MeshCollector collector,
            FaceVertex fv,
            List<float[]> positions,
            List<float[]> texcoords,
            List<float[]> normals
    ) {
        float[] p = safeLookup(positions, fv.vIdx, new float[]{0f, 0f, 0f});
        float[] t = safeLookup(texcoords, fv.vtIdx, new float[]{0f, 0f});
        float[] n = safeLookup(normals, fv.vnIdx, new float[]{0f, 0f, 1f});

        collector.positions.add3(p[0], p[1], p[2]);
        collector.uvs.add2(t[0], 1f - t[1]);
        collector.normals.add3(n[0], n[1], n[2]);
    }

    private static FaceVertex parseFaceVertex(String token, int vCount, int vtCount, int vnCount) {
        String[] s = token.split("/", -1);

        int v = s.length >= 1 && !s[0].isBlank() ? resolveObjIndex(Integer.parseInt(s[0]), vCount) : -1;
        int vt = s.length >= 2 && !s[1].isBlank() ? resolveObjIndex(Integer.parseInt(s[1]), vtCount) : -1;
        int vn = s.length >= 3 && !s[2].isBlank() ? resolveObjIndex(Integer.parseInt(s[2]), vnCount) : -1;

        return new FaceVertex(v, vt, vn);
    }

    private static int resolveObjIndex(int objIndex, int size) {
        if (size <= 0) return -1;
        if (objIndex > 0) return objIndex - 1;
        if (objIndex < 0) return size + objIndex;
        return -1;
    }

    private static File resolveRelative(File dir, String path) {
        File f = new File(path);
        if (f.isAbsolute()) return f;
        return new File(dir, path);
    }

    private static String stripComment(String line) {
        int idx = line.indexOf('#');
        return idx >= 0 ? line.substring(0, idx) : line;
    }

    private static String[] splitWs(String s) {
        return s.trim().split("\\s+");
    }

    private static float parseFloat(String s, float def) {
        try {
            return Float.parseFloat(s);
        } catch (Exception ignored) {
            return def;
        }
    }

    private static float[] safeLookup(List<float[]> list, int idx, float[] def) {
        if (idx < 0 || idx >= list.size()) return def;
        float[] v = list.get(idx);
        return v == null ? def : v;
    }

    private static final class FaceVertex {
        final int vIdx;
        final int vtIdx;
        final int vnIdx;

        FaceVertex(int vIdx, int vtIdx, int vnIdx) {
            this.vIdx = vIdx;
            this.vtIdx = vtIdx;
            this.vnIdx = vnIdx;
        }
    }

    private static final class MeshCollector {
        final String name;
        final String materialName;
        final FloatCollector positions = new FloatCollector();
        final FloatCollector normals = new FloatCollector();
        final FloatCollector uvs = new FloatCollector();

        MeshCollector(String name, String materialName) {
            this.name = name == null ? "mesh" : name.trim();
            this.materialName = materialName == null ? "default" : materialName.trim();
        }
    }

    private static final class FloatCollector {
        private float[] data = new float[256];
        private int size = 0;

        void add2(float a, float b) {
            ensure(2);
            data[size++] = a;
            data[size++] = b;
        }

        void add3(float a, float b, float c) {
            ensure(3);
            data[size++] = a;
            data[size++] = b;
            data[size++] = c;
        }

        void ensure(int add) {
            int need = size + add;
            if (need <= data.length) return;
            int n = data.length;
            while (n < need) n *= 2;
            float[] copy = new float[n];
            System.arraycopy(data, 0, copy, 0, size);
            data = copy;
        }

        float[] toArray() {
            float[] out = new float[size];
            System.arraycopy(data, 0, out, 0, size);
            return out;
        }
    }
}