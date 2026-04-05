package fr.example.conditions;

import java.util.*;

public class GuiConditionParser {

    public static ConditionNode parse(Map<String, Object> data) {

        if (data == null || data.isEmpty())
            return new AtomicConditionNode("always", "yes");

        if (data.containsKey("AND"))
            return new LogicalConditionNode(
                    LogicalConditionNode.Type.AND,
                    parseChildren((Map<String, Object>) data.get("AND"))
            );

        if (data.containsKey("OR"))
            return new LogicalConditionNode(
                    LogicalConditionNode.Type.OR,
                    parseChildren((Map<String, Object>) data.get("OR"))
            );

        if (data.containsKey("NOT"))
            return new LogicalConditionNode(
                    LogicalConditionNode.Type.NOT,
                    List.of(parse((Map<String, Object>) data.get("NOT")))
            );

        // Condition atomique
        Map.Entry<String, Object> e = data.entrySet().iterator().next();
        return new AtomicConditionNode(
                e.getKey(),
                String.valueOf(e.getValue())
        );
    }

    private static List<ConditionNode> parseChildren(Map<String, Object> map) {
        List<ConditionNode> list = new ArrayList<>();
        for (Map.Entry<String, Object> e : map.entrySet()) {
            if (e.getValue() instanceof Map) {
                list.add(parse((Map<String, Object>) e.getValue()));
            } else {
                list.add(new AtomicConditionNode(
                        e.getKey(),
                        String.valueOf(e.getValue())
                ));
            }
        }
        return list;
    }
}
