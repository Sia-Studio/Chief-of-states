// file: src/main/java/fr/example/gui/nationalprojects/NationalProjectsTooltipBuilder.java
package fr.example.gui.nationalprojects;

import fr.example.game.country.CountryRuntime;
import fr.example.gui.GuiContext;

/**
 * Injecte: national_projects.node.<id>.tooltip
 * Texte BRUT: &keys + \n + valeurs finales.
 * GuiTooltip se charge de traduire + resolve @bindings.
 */
public final class NationalProjectsTooltipBuilder {

    private NationalProjectsTooltipBuilder() {}

    public static void injectAllTooltips(CountryRuntime c, NationalProjectsTreeDataset ds) {
        if (c == null || ds == null) return;

        for (var n : ds.nodes) {
            if (n == null || n.id == null) continue;

            String tip = buildTooltipForNode(c, ds, n);
            GuiContext.set("national_projects.node." + n.id + ".tooltip", tip == null ? "" : tip);
        }
    }

    /** ✅ Permet au panneau gauche de réutiliser le tooltip injecté */
    public static String getTooltipForNodeId(String nodeId) {
        if (nodeId == null || nodeId.isBlank()) return "";
        String k = "national_projects.node." + nodeId.trim() + ".tooltip";
        String v = GuiContext.get(k);
        return v == null ? "" : v;
    }

    private static String buildTooltipForNode(CountryRuntime c, NationalProjectsTreeDataset ds, NationalProjectsTreeDataset.Node n) {
        StringBuilder sb = new StringBuilder();

        if (n.name != null && !n.name.isBlank()) sb.append(n.name.trim()).append("\n\n");

        sb.append("&category").append(" : ").append(n.category == null ? "" : n.category).append("\n");

        if (n.completed) sb.append("&status").append(" : ").append("&completed").append("\n");
        else if (n.active) sb.append("&status").append(" : ").append("&in_progress").append("\n");
        else if (n.locked) sb.append("&status").append(" : ").append("&locked").append("\n");
        else if (n.available) sb.append("&status").append(" : ").append("&available").append("\n");
        else sb.append("&status").append(" : ").append("&unavailable").append("\n");

        if (n.active) {
            int pct = Math.round(Math.max(0f, Math.min(1f, n.progress)) * 100f);
            sb.append("&progress").append(" : ").append(pct).append("%\n");
        }

        boolean hasReq = false;
        for (var e : ds.edges) {
            if (e != null && n.id.equals(e.toId)) {
                if (!hasReq) {
                    sb.append("\n").append("&requires").append("\n");
                    hasReq = true;
                }
                sb.append("- ").append(e.fromId).append("\n");
            }
        }

        return sb.toString().trim();
    }
}