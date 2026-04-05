package fr.example.decisions.parser;

import fr.example.conditions.ConditionNode;
import fr.example.conditions.parser.ConditionParser;
import fr.example.decisions.DecisionCategoryDef;

import java.util.ArrayList;
import java.util.List;

public final class DecisionCategoryParser {

    private DecisionCategoryParser() {}

    // =================================================
    // API COMPATIBLE DecisionLoader
    // =================================================
    public static DecisionCategoryDef parseLines(List<String> lines) {
        List<DecisionCategoryDef> all = parseAll(lines);
        return all.isEmpty() ? null : all.get(0);
    }

    // =================================================
    // PARSE 0..N CATEGORIES
    // =================================================
    public static List<DecisionCategoryDef> parseAll(List<String> lines) {

        List<DecisionCategoryDef> out = new ArrayList<>();

        String id = null;
        String icon = null;
        String background = null;

        StringBuilder visibleBlock = null;
        StringBuilder allowBlock = null;

        boolean inVisible = false;
        boolean inAllow = false;

        for (String raw : lines) {

            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;

            // =========================
            // CATEGORY = xxx {
            // =========================
            if (line.startsWith("category")) {

                // flush précédente
                if (id != null) {
                    out.add(build(
                            id, icon, background,
                            visibleBlock, allowBlock
                    ));
                }

                // 🔒 PARSING ROBUSTE
                int eq = line.indexOf('=');
                int brace = line.indexOf('{');

                if (eq == -1) {
                    throw new RuntimeException(
                            "Invalid category syntax: " + line
                    );
                }

                id = line.substring(
                        eq + 1,
                        brace == -1 ? line.length() : brace
                ).trim();

                icon = null;
                background = null;
                visibleBlock = new StringBuilder();
                allowBlock = new StringBuilder();
                inVisible = false;
                inAllow = false;
                continue;
            }

            if (line.startsWith("icon")) {
                icon = strip(line);
                continue;
            }

            if (line.startsWith("background")) {
                background = strip(line);
                continue;
            }

            if (line.startsWith("visible")) {
                inVisible = true;
                continue;
            }

            if (line.startsWith("allow")) {
                inAllow = true;
                continue;
            }

            if (line.equals("}")) {
                if (inVisible) inVisible = false;
                else if (inAllow) inAllow = false;
                continue;
            }

            if (inVisible) visibleBlock.append(line).append('\n');
            if (inAllow) allowBlock.append(line).append('\n');
        }

        // flush dernière
        if (id != null) {
            out.add(build(
                    id, icon, background,
                    visibleBlock, allowBlock
            ));
        }

        return out;
    }

    // =================================================
    // BUILD
    // =================================================
    private static DecisionCategoryDef build(
            String id,
            String icon,
            String background,
            StringBuilder visibleBlock,
            StringBuilder allowBlock
    ) {

        ConditionNode visible = null;
        ConditionNode allow = null;

        if (visibleBlock != null && !visibleBlock.isEmpty()) {
            visible = ConditionParser.parseBlock(
                    visibleBlock.toString()
            );
        }

        if (allowBlock != null && !allowBlock.isEmpty()) {
            allow = ConditionParser.parseBlock(
                    allowBlock.toString()
            );
        }

        if (icon == null) {
            icon = "textures/icons/decisions/" + id + ".png";
        }

        if (background == null || background.isBlank()) {
            background = "textures/gui/decision_category_bg.png";
        }

        return new DecisionCategoryDef(
                id,
                icon,
                background,
                visible,
                allow
        );
    }

    private static String strip(String line) {
        return line.substring(line.indexOf('=') + 1)
                .trim()
                .replace("\"", "");
    }
}
