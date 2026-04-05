// file: src/main/java/fr/example/events/EventService.java
package fr.example.events;

import fr.example.GameContext;
import fr.example.conditions.ConditionContext;

public final class EventService {

    private EventService() {}

    public static void fire(String id) {

        if (id == null || id.isBlank()) {
            System.err.println("[EVENT] fire: invalid id");
            return;
        }

        String eventId = id.trim();

        Event event = EventRegistry.get(eventId);
        if (event == null) {
            System.err.println("[EVENT] fire: not found id=" + eventId);
            return;
        }

        if (GameContext.getPlayerCountryOrNull() == null) {
            System.err.println("[EVENT] fire: player country is null (id=" + eventId + ")");
            return;
        }

        ConditionContext ctx = GameContext.getConditionContextOrNull();
        if (ctx == null) {
            ctx = new ConditionContext();
        }

        try {
            ctx.setCountryId(GameContext.getPlayerCountry().getId());
        } catch (Throwable t) {
            System.err.println("[EVENT] fire: failed to bind player country (id=" + eventId + ")");
            t.printStackTrace();
            return;
        }

        if (!event.canFire(ctx)) {
            System.out.println("[EVENT] fire: blocked by trigger id=" + eventId);
            return;
        }

        int imm = (event.getImmediateEffects() == null) ? 0 : event.getImmediateEffects().size();
        int opt = (event.getOptions() == null) ? 0 : event.getOptions().size();

        System.out.println("[EVENT] fire id=" + eventId + " immediate=" + imm + " options=" + opt);

        EventExecutor.execute(event.getImmediateEffects());

        if (event.hasOptions()) {
            System.out.println("[EVENT] open GUI popup for id=" + eventId);
            fr.example.events.gui.EventGuiController.open(event);
        } else {
            System.out.println("[EVENT] no options -> no popup for id=" + eventId);
        }
    }
}