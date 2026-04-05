package fr.example.conditions;

import java.util.List;

public class LogicalConditionNode implements ConditionNode {

    public enum Type {
        AND, OR, NOT
    }

    private final Type type;
    private final List<ConditionNode> children;

    public LogicalConditionNode(Type type, List<ConditionNode> children) {
        this.type = type;
        this.children = children;
    }

    @Override
    public boolean evaluate(ConditionContext ctx) {

        switch (type) {
            case AND:
                for (ConditionNode c : children)
                    if (!c.evaluate(ctx)) return false;
                return true;

            case OR:
                for (ConditionNode c : children)
                    if (c.evaluate(ctx)) return true;
                return false;

            case NOT:
                return children.isEmpty() || !children.get(0).evaluate(ctx);
        }

        return false;
    }
}
