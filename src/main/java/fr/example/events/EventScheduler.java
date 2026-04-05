package fr.example.events;

import fr.example.conditions.ConditionContext;
import fr.example.gui.GuiContext;

public final class EventScheduler {

    private EventScheduler() {}

    public static void onNewDay() {

        ConditionContext ctx =
                GuiContext.getConditionContext();

        for (Event e : EventRegistry.getAll()) {
            if (e.canFire(ctx)) {
                EventService.fire(e.getId());
            }
        }
    }
}
