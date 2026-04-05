package fr.example.ideology;

import java.util.List;

/**
 * Service de chargement et d'accès aux idéologies.
 *
 * RÈGLES :
 * - Service DATA uniquement
 * - Aucune logique gameplay
 */
public class IdeologyService {

    private final List<Ideology> loadedIdeologies;

    public IdeologyService() {
        try {
            this.loadedIdeologies =
                    List.copyOf(
                            IdeologyLoader.loadIdeologies()
                    );
        } catch (Exception e) {
            throw new RuntimeException(
                    "Impossible de charger les idéologies",
                    e
            );
        }
    }

    // =========================
    // ACCESS
    // =========================

    public List<Ideology> getAllIdeologies() {
        return loadedIdeologies;
    }

    public Ideology findByName(String name) {
        if (name == null) return null;

        return loadedIdeologies.stream()
                .filter(i ->
                        i.getName().equalsIgnoreCase(name))
                .findFirst()
                .orElse(null);
    }

    public Ideology findById(String id) {
        if (id == null) return null;

        return loadedIdeologies.stream()
                .filter(i -> i.getId().equals(id))
                .findFirst()
                .orElse(null);
    }

    // =========================
    // DEFAULT (🔥 CLÉ DE LA STABILITÉ)
    // =========================

    /**
     * Idéologie par défaut utilisée pour
     * l'initialisation des CountryRuntime.
     *
     * ⚠️ Ne fait AUCUN mapping parti → idéologie.
     */
    public Ideology getDefaultIdeology() {
        if (loadedIdeologies.isEmpty()) {
            return null;
        }
        return loadedIdeologies.get(0);
    }
}
