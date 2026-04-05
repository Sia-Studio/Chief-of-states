package fr.example.parties;

import java.util.Collection;
import java.util.List;

public class PartyService {

    public PartyService() {
        List<Party> loaded = PartyLoader.loadAllParties();
        PartyRegistry.registerAll(loaded);
    }

    // =========================
    // QUERY
    // =========================

    public Collection<Party> getAll() {
        return PartyRegistry.getAll();
    }

    public Party getById(String id) {
        return PartyRegistry.get(id);
    }
}
