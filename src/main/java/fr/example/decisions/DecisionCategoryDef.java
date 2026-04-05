package fr.example.decisions;

import fr.example.conditions.ConditionNode;

/**
 * Définition statique d'une catégorie de décisions.
 *
 * Correspond à :
 * category = <id> { ... }
 */
public final class DecisionCategoryDef {

    public final String id;
    public final String icon;
    public final String background;
    public final ConditionNode visible;
    public final ConditionNode allow;

    public DecisionCategoryDef(
            String id,
            String icon,
            String background,
            ConditionNode visible,
            ConditionNode allow
    ) {
        this.id = id;
        this.icon = icon;
        this.background = background;
        this.visible = visible;
        this.allow = allow;
    }
}
