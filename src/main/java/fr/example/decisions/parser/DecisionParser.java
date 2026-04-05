package fr.example.decisions.parser;

import fr.example.conditions.ConditionNode;
import fr.example.conditions.parser.ConditionParser;
import fr.example.decisions.DecisionDef;
import fr.example.effects.Effect;
import fr.example.effects.parser.EffectParser;
import fr.example.effects.cost.Cost;
import fr.example.effects.cost.CompositeCost;

import java.util.ArrayList;
import java.util.List;

public final class DecisionParser {

    private DecisionParser() {}

    public static List<DecisionDef> parseLines(List<String> lines) {

        List<DecisionDef> result = new ArrayList<>();

        String currentId = null;
        String category = null;

        Cost cost = null;
        List<Effect> effects = new ArrayList<>();

        ConditionNode visible = null;
        ConditionNode allow = null;

        boolean once = false;
        int cooldownDays = 0;

        boolean inDecision = false;
        boolean inEffects = false;
        boolean inCost = false;
        boolean inVisible = false;
        boolean inAllow = false;

        StringBuilder visibleBlock = new StringBuilder();
        StringBuilder allowBlock = new StringBuilder();

        for (String raw : lines) {

            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;

            // START DECISION
            if (line.startsWith("decision")) {
                inDecision = true;

                currentId = null;
                category = null;
                cost = null;
                effects.clear();
                visible = null;
                allow = null;
                once = false;
                cooldownDays = 0;

                continue;
            }

            // END DECISION
            if (line.equals("}") && inDecision
                    && !inEffects && !inCost
                    && !inVisible && !inAllow) {

                if (currentId != null && category != null) {
                    System.out.println(
                            "[DECISION PARSER] build decision "
                                    + currentId + " category=" + category
                                    + " effects=" + effects.size()
                    );

                    result.add(
                            new DecisionDef(
                                    currentId,
                                    category,
                                    cost,
                                    visible,
                                    allow,
                                    List.copyOf(effects),
                                    cooldownDays,
                                    once
                            )
                    );
                } else {
                    System.out.println(
                            "[DECISION PARSER] skip decision (missing id/category) id="
                                    + currentId + " category=" + category
                    );
                }

                inDecision = false;
                continue;
            }

            if (!inDecision) continue;

            // SIMPLE FIELDS
            if (line.startsWith("id")) {
                currentId = stripValue(line);
                continue;
            }

            if (line.startsWith("category")) {
                category = stripValue(line);
                continue;
            }

            if (line.startsWith("once")) {
                String v = stripValue(line);
                once = v.equalsIgnoreCase("yes")
                        || v.equalsIgnoreCase("true");
                continue;
            }

            if (line.startsWith("cooldown_days")) {
                String v = stripValue(line);
                cooldownDays = parseIntSafe(v, 0);
                continue;
            }

            // BLOCK STARTS
            if (line.startsWith("effects")) { inEffects = true; continue; }

            if (line.startsWith("cost")) {
                inCost = true;
                cost = new CompositeCost();
                continue;
            }

            if (line.startsWith("visible")) {
                inVisible = true;
                visibleBlock.setLength(0);
                continue;
            }

            if (line.startsWith("allow")) {
                inAllow = true;
                allowBlock.setLength(0);
                continue;
            }

            // BLOCK ENDS
            if (line.equals("}")) {

                if (inEffects) { inEffects = false; continue; }
                if (inCost)    { inCost = false;    continue; }

                if (inVisible) {
                    visible = ConditionParser.parseBlock(visibleBlock.toString());
                    inVisible = false;
                    continue;
                }

                if (inAllow) {
                    allow = ConditionParser.parseBlock(allowBlock.toString());
                    inAllow = false;
                    continue;
                }
            }

            // EFFECTS
            if (inEffects) {
                String[] kv = line.split("=");
                if (kv.length == 2) {
                    Effect e = EffectParser.parse(kv[0].trim(), kv[1].trim());
                    effects.add(e);
                    System.out.println("[DECISION PARSER] add effect " + kv[0].trim());
                }
                continue;
            }

            // COST
            if (inCost) {
                String[] kv = line.split("=");
                if (kv.length == 2 && cost instanceof CompositeCost c) {
                    c.add(kv[0].trim(), parseIntSafe(kv[1].trim(), 0));
                }
                continue;
            }

            // CONDITIONS
            if (inVisible) visibleBlock.append(line).append("\n");
            if (inAllow)   allowBlock.append(line).append("\n");
        }

        return result;
    }

    private static String stripValue(String line) {
        int eq = line.indexOf('=');
        if (eq == -1) return line.trim();
        String v = line.substring(eq + 1).trim();
        // enlève guillemets si présents
        if (v.startsWith("\"") && v.endsWith("\"") && v.length() >= 2) {
            v = v.substring(1, v.length() - 1);
        }
        return v.trim();
    }

    private static int parseIntSafe(String s, int def) {
        try { return Integer.parseInt(s.trim()); }
        catch (Exception e) { return def; }
    }
}
