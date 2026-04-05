package fr.example.characters.culture;

import java.util.List;
import java.util.Random;

public final class NamesPool {

    private final List<String> maleFirstNames;
    private final List<String> femaleFirstNames;

    // ✅ NEW
    private final List<String> nonBinaryFirstNames;

    private final List<String> lastNames;

    private static final Random RNG = new Random();

    /**
     * ✅ Backward-compatible constructor (ancien)
     * -> nonBinary = fallback male (comportement safe)
     */
    public NamesPool(
            List<String> maleFirstNames,
            List<String> femaleFirstNames,
            List<String> lastNames
    ) {
        this(maleFirstNames, femaleFirstNames, /*nonBinary*/ maleFirstNames, lastNames);
    }

    /**
     * ✅ Nouveau constructeur complet
     */
    public NamesPool(
            List<String> maleFirstNames,
            List<String> femaleFirstNames,
            List<String> nonBinaryFirstNames,
            List<String> lastNames
    ) {
        this.maleFirstNames = maleFirstNames;
        this.femaleFirstNames = femaleFirstNames;
        this.nonBinaryFirstNames = nonBinaryFirstNames;
        this.lastNames = lastNames;
    }

    public String randomFirstName(String gender) {

        String g = (gender == null) ? "" : gender.trim();

        // ✅ FEMME (inclut TRANSFEMALE)
        if (isFemale(g)) {
            return femaleFirstNames.get(RNG.nextInt(femaleFirstNames.size()));
        }

        // ✅ NON-BINAIRE (inclut TRANSNB)
        if (isNonBinary(g)) {
            if (nonBinaryFirstNames != null && !nonBinaryFirstNames.isEmpty()) {
                return nonBinaryFirstNames.get(RNG.nextInt(nonBinaryFirstNames.size()));
            }
            // fallback safe
            return maleFirstNames.get(RNG.nextInt(maleFirstNames.size()));
        }

        // ✅ HOMME (inclut TRANSMALE) + défaut
        return maleFirstNames.get(RNG.nextInt(maleFirstNames.size()));
    }

    public String randomLastName() {
        return lastNames.get(RNG.nextInt(lastNames.size()));
    }

    private static boolean isFemale(String g) {
        return "FEMALE".equalsIgnoreCase(g)
                || "TRANSFEMALE".equalsIgnoreCase(g)
                || "TRANS_FEMALE".equalsIgnoreCase(g)
                || "MTF".equalsIgnoreCase(g);
    }

    private static boolean isNonBinary(String g) {
        return "NON_BINARY".equalsIgnoreCase(g)
                || "NONBINARY".equalsIgnoreCase(g)
                || "NB".equalsIgnoreCase(g)
                || "ENBY".equalsIgnoreCase(g)
                || "TRANSNB".equalsIgnoreCase(g)
                || "TRANS_NB".equalsIgnoreCase(g);
    }
}
