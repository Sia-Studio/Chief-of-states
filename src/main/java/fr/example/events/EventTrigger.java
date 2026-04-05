package fr.example.events;

import fr.example.conditions.ConditionContext;

@FunctionalInterface
public interface EventTrigger {
    boolean evaluate(ConditionContext ctx);
}
