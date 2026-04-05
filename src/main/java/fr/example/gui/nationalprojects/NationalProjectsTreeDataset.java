// file: src/main/java/fr/example/gui/nationalprojects/NationalProjectsTreeDataset.java
package fr.example.gui.nationalprojects;

import java.util.ArrayList;
import java.util.List;

public final class NationalProjectsTreeDataset {

    public final List<Node> nodes = new ArrayList<>();
    public final List<Edge> edges = new ArrayList<>();

    // requis scrollbars / bounds
    public int contentWidth = 0;
    public int contentHeight = 0;

    public Node findNode(String id) {
        if (id == null) return null;
        for (Node n : nodes) {
            if (n != null && id.equals(n.id)) return n;
        }
        return null;
    }

    public static final class Node {
        public String id;
        public String name;
        public String category;
        public String icon;

        public float x, y, w, h;

        public boolean visible = true;

        public boolean available = false;
        public boolean locked = false;
        public boolean active = false;
        public boolean completed = false;

        public float progress = 0f;

        // ✅ NEW (pour panneau gauche / policy)
        public int totalDays = 0;
        public int remainingDays = 0;

        // ✅ NEW (opposites)
        // On stocke un seul opposite pour l’UI (suffisant pour ton cas)
        public String oppositeId = null;
    }

    public static final class Edge {
        public String fromId;
        public String toId;
    }
}