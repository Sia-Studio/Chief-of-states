package fr.example.map.country;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.example.conditions.context.PartyContext;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public final class CountryPoliticsLoader {

    private static final ObjectMapper MAPPER =
            new ObjectMapper();

    private static final Map<String, PartyContext> CACHE =
            new HashMap<>();

    private CountryPoliticsLoader() {}

    public static PartyContext apply(String countryId) {
        return loadFor(countryId);
    }

    public static PartyContext loadFor(String countryId) {

        if (countryId == null) {
            return new PartyContext();
        }

        if (CACHE.containsKey(countryId)) {
            return CACHE.get(countryId);
        }

        PartyContext ctx = new PartyContext();

        try {
            File f = new File(
                    "resources_ldn/countries/" + countryId + ".json"
            );

            JsonNode root = MAPPER.readTree(f);
            JsonNode politics = root.path("politics");

            if (politics.isMissingNode()) {
                CACHE.put(countryId, ctx);
                return ctx;
            }

            JsonNode pops = politics.path("parties_popularities");
            if (pops.isObject()) {
                pops.fields().forEachRemaining(e ->
                        ctx.setPartyPopularity(
                                e.getKey(),
                                e.getValue().asInt()
                        )
                );
            }

            for (JsonNode n : politics.path("legal_parties")) {
                ctx.setLegal(n.asText(), true);
            }

            for (JsonNode n : politics.path("illegal_parties")) {
                ctx.setLegal(n.asText(), false);
            }

        } catch (Exception e) {
            throw new RuntimeException(
                    "Error loading politics for country " + countryId,
                    e
            );
        }

        CACHE.put(countryId, ctx);
        return ctx;
    }
}
