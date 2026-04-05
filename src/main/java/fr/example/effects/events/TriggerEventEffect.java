package fr.example.effects.events;

import fr.example.effects.Effect;
import fr.example.effects.EffectContext;
import fr.example.events.EventService;

public final class TriggerEventEffect implements Effect {

    private final String eventId;

    public TriggerEventEffect(String eventId) {
        this.eventId = eventId;
    }

    @Override
    public void apply(EffectContext ctx) {

        String eid = (eventId == null) ? "" : eventId.trim();

        if (eid.isBlank()) {
            System.err.println("[EFFECT][TRIGGER_EVENT] Invalid event id");
            return;
        }

        String countryId = "null";
        try {
            if (ctx != null && ctx.getCountry() != null && ctx.getCountry().getData() != null) {
                countryId = ctx.getCountry().getData().getId();
            }
        } catch (Throwable ignored) {}

        System.out.println(
                "[EFFECT][TRIGGER_EVENT] Fire event = " + eid
                        + " country=" + countryId
        );

        try {
            EventService.fire(eid);
            System.out.println("[EFFECT][TRIGGER_EVENT] fire() done id=" + eid);
        } catch (Throwable t) {
            System.err.println("[EFFECT][TRIGGER_EVENT] fire() FAILED id=" + eid + " : " + t);
            t.printStackTrace();
        }
    }
}