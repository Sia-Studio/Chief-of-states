// file: src/main/java/fr/example/map/vector/VectorShapeCacheIO.java
package fr.example.map.vector;

import java.io.*;

public final class VectorShapeCacheIO {

    private VectorShapeCacheIO() {}

    public static void write(File file, VectorCacheKey key, VectorShapeRegistry registry) throws IOException {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("Cannot create cache directory: " + parent);
        }

        File tmp = new File(file.getAbsolutePath() + ".tmp");

        try (ObjectOutputStream out = new ObjectOutputStream(
                new BufferedOutputStream(new FileOutputStream(tmp))
        )) {
            out.writeObject(key);
            out.writeObject(registry);
        }

        if (file.exists() && !file.delete()) {
            throw new IOException("Cannot delete old cache file: " + file);
        }

        if (!tmp.renameTo(file)) {
            throw new IOException("Cannot rename temp cache file to final file: " + file);
        }
    }

    public static CacheReadResult read(File file) throws IOException, ClassNotFoundException {
        try (ObjectInputStream in = new ObjectInputStream(
                new BufferedInputStream(new FileInputStream(file))
        )) {
            Object k = in.readObject();
            Object r = in.readObject();

            if (!(k instanceof VectorCacheKey key)) {
                throw new IOException("Invalid vector cache key payload");
            }
            if (!(r instanceof VectorShapeRegistry registry)) {
                throw new IOException("Invalid vector registry payload");
            }

            return new CacheReadResult(key, registry);
        }
    }

    public record CacheReadResult(
            VectorCacheKey key,
            VectorShapeRegistry registry
    ) {}
}