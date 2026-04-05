package fr.example.events;

import java.util.*;

public final class EventRegistry {

    private static final Map<String, Event> EVENTS =
            new HashMap<>();

    private EventRegistry() {}

    public static void register(Event event) {
        EVENTS.put(event.getId(), event);
    }

    public static Event get(String id) {
        return EVENTS.get(id);
    }

    public static Collection<Event> getAll() {
        return EVENTS.values();
    }

    public static void clear() {
        EVENTS.clear();
    }
}
