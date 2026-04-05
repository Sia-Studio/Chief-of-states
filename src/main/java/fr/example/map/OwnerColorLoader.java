package fr.example.map;

import java.util.HashMap;
import java.util.Map;

public class OwnerColorLoader {

    private static final int DEFAULT_COLOR = 0xFF969696;

    public static Map<String, Integer> loadOwners(
            Map<String, State> states
    ) throws Exception {

        Map<String, Integer> colors = new HashMap<>();

        for (State st : states.values()) {

            String owner = st.getOwner();

            if (colors.containsKey(owner)) continue;

            if ("NONE".equals(owner)) {
                colors.put(owner, DEFAULT_COLOR);
                continue;
            }

            Country c = CountryLoader.loadCountry(owner);

            int rgb = Integer.parseInt(
                    c.getHexa().substring(1),
                    16
            );
            colors.put(owner, 0xFF000000 | rgb);
        }

        return colors;
    }
}
