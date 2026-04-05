// file: src/main/java/fr/example/laws/LawEffectService.java
package fr.example.laws;

import fr.example.characters.CharacterRoleKeys;
import fr.example.effects.Effect;
import fr.example.effects.EffectContext;
import fr.example.effects.parser.EffectParser;
import fr.example.economy.CountryEconomy;
import fr.example.economy.modifier.ModifierContainer;
import fr.example.game.country.CountryRuntime;
import fr.example.government.ExecutiveSystemType;
import fr.example.government.GovernmentModel;
import fr.example.government.GovernmentService;
import fr.example.government.PartySystemType;
import fr.example.government.RepresentationType;
import fr.example.government.SuffrageType;
import fr.example.laws.national.NationalLawService;
import fr.example.modifier.ModifierInstance;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class LawEffectService {

    private LawEffectService() {}

    public static void apply(CountryRuntime country, String slotId, Law law) {

        if (country == null || law == null) return;
        if (slotId == null) slotId = "unknown_slot";

        ModifierContainer mods = country.getModifiers();

        // =================================================
        // 0) CLEAN MODIFIERS OF PREVIOUS LAW IN SAME SLOT
        // =================================================
        String slotPrefix = "law:" + slotId + ":";
        try {
            mods.getAll().stream()
                    .filter(m -> m != null && m.getId() != null && m.getId().startsWith(slotPrefix))
                    .map(ModifierInstance::getId)
                    .distinct()
                    .forEach(mods::removeById);
        } catch (Throwable t) {
            // no crash
        }

        // =================================================
        // 1) APPLY NUMERIC MODIFIERS
        // =================================================
        for (Map.Entry<String, Object> e : law.getModifier().entrySet()) {

            String key = (e.getKey() == null) ? "" : e.getKey().trim();
            if (key.isBlank()) continue;

            double value = parseDoubleSafe(e.getValue(), 0.0);

            String id = slotPrefix + key;

            mods.add(
                    ModifierInstance.permanent(
                            id,
                            key,
                            value
                    )
            );

            System.out.println(
                    "[LAW MODIFIER] slot=" + slotId
                            + " law=" + law.getId()
                            + " -> " + key + "=" + value
                            + " (id=" + id + ")"
            );
        }

        // =================================================
        // 2) LEGACY / SPECIAL CASES KEPT FOR COMPAT
        // =================================================
        applyLegacySpecialCases(country, slotId, law);

        // =================================================
        // 3) GENERIC SCRIPT EFFECTS (HOI4-LIKE)
        // IMPORTANT:
        // on NE repars pas les clés réservées aux lois/gouvernement/rôles
        // =================================================
        applyScriptEffects(country, law);
    }

    // =================================================
    // LEGACY / SPECIAL CASES
    // =================================================
    private static void applyLegacySpecialCases(CountryRuntime country, String slotId, Law law) {

        Map<String, Object> eff = law.getEffect();
        if (eff == null || eff.isEmpty()) return;

        // -------------------------
        // TAXATION
        // -------------------------
        if ("taxation".equalsIgnoreCase(slotId)) {

            Object jobOnly = eff.get("tax_job_only");

            String jobId = (jobOnly == null) ? null : String.valueOf(jobOnly).trim();
            if (jobId != null && jobId.isBlank()) jobId = null;

            CountryEconomy eco = country.getEconomy();
            if (eco != null) {
                eco.setTaxJobOnly(jobId);
            }

            System.out.println(
                    "[LAW EFFECT][TAXATION] "
                            + law.getId()
                            + " tax_job_only=" + (jobId == null ? "none" : jobId)
            );
        }

        // -------------------------
        // GOVERNMENT (4 statuts)
        // -------------------------
        applyGovernmentEffects(country, slotId, law);

        // -------------------------
        // NATIONAL LAWS (compat)
        // -------------------------
        Object addNl = eff.get("add_national_law");
        if (!(addNl instanceof Map<?, ?>) && !(addNl instanceof java.util.List<?>)) {
            String id = readString(addNl);
            if (id != null && !id.isBlank()) {
                NationalLawService.add(country, id);
                System.out.println("[LAW EFFECT][ADD_NATIONAL_LAW][LEGACY] " + law.getId() + " -> " + id);
            }
        }

        Object remNl = eff.get("remove_national_law");
        if (!(remNl instanceof Map<?, ?>) && !(remNl instanceof java.util.List<?>)) {
            String id = readString(remNl);
            if (id != null && !id.isBlank()) {
                NationalLawService.remove(country, id);
                System.out.println("[LAW EFFECT][REMOVE_NATIONAL_LAW][LEGACY] " + law.getId() + " -> " + id);
            }
        }
    }

    // =================================================
    // GENERIC SCRIPT EFFECTS
    // =================================================
    private static void applyScriptEffects(CountryRuntime country, Law law) {

        Map<String, Object> eff = law.getEffect();
        if (eff == null || eff.isEmpty()) return;

        Map<String, Object> filtered = filterGenericScriptEffects(eff);
        if (filtered.isEmpty()) return;

        try {
            Effect parsed = EffectParser.parseMap(filtered);
            if (parsed == null) return;

            EffectContext ctx = new EffectContext(
                    safeWorld(),
                    country,
                    null
            );

            parsed.apply(ctx);

            System.out.println("[LAW EFFECT][SCRIPT][OK] law=" + law.getId());
        } catch (Throwable t) {
            System.err.println("[LAW EFFECT][SCRIPT][ERROR] law=" + law.getId() + " : " + t);
            t.printStackTrace();
        }
    }

    private static Map<String, Object> filterGenericScriptEffects(Map<String, Object> eff) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (eff == null || eff.isEmpty()) return out;

        for (Map.Entry<String, Object> e : eff.entrySet()) {
            String key = e.getKey();
            if (key == null || key.isBlank()) continue;

            if (isReservedLawEffectKey(key)) {
                continue;
            }

            out.put(key, e.getValue());
        }

        return out;
    }

    private static boolean isReservedLawEffectKey(String key) {
        if (key == null || key.isBlank()) return false;

        if ("set_representation".equalsIgnoreCase(key)) return true;
        if ("set_executive".equalsIgnoreCase(key)) return true;
        if ("set_suffrage".equalsIgnoreCase(key)) return true;
        if ("set_party_plurality".equalsIgnoreCase(key)) return true;

        return CharacterRoleKeys.isInstitutionRole(key);
    }

    private static fr.example.game.World safeWorld() {
        try {
            return fr.example.GameContext.getWorldOrNull();
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void applyGovernmentEffects(CountryRuntime country, String slotId, Law law) {

        Map<String, Object> eff = law.getEffect();
        if (eff == null || eff.isEmpty()) return;

        String repRaw = readString(eff.get("set_representation"));
        String execRaw = readString(eff.get("set_executive"));
        String sufRaw = readString(eff.get("set_suffrage"));
        String psRaw = readString(eff.get("set_party_plurality"));

        if (repRaw == null && execRaw == null && sufRaw == null && psRaw == null) return;

        GovernmentModel cur = GovernmentService.getGovernmentOrNull(country);
        if (cur == null) {
            System.out.println("[LAW EFFECT][GOV][SKIP] current government is null");
            return;
        }

        RepresentationType rep = parseRepresentation(repRaw);
        ExecutiveSystemType exec = parseExecutive(execRaw);
        SuffrageType suf = parseSuffrage(sufRaw);
        PartySystemType ps = parsePartySystem(psRaw);

        GovernmentModel next = new GovernmentModel(
                rep != null ? rep : cur.getRepresentation(),
                exec != null ? exec : cur.getExecutive(),
                suf != null ? suf : cur.getSuffrage(),
                ps != null ? ps : cur.getPartySystem()
        );

        boolean ok = GovernmentService.setGovernment(country, next);
        if (!ok) {
            System.out.println("[LAW EFFECT][GOV][REJECT] law=" + law.getId() + " slot=" + slotId + " next=" + next);
            return;
        }

        System.out.println("[LAW EFFECT][GOV][OK] law=" + law.getId()
                + " rep=" + next.getRepresentation()
                + " exec=" + next.getExecutive()
                + " suf=" + next.getSuffrage()
                + " party=" + next.getPartySystem());
    }

    private static RepresentationType parseRepresentation(String raw) {
        String s = norm(raw);
        if (s == null) return null;

        RepresentationType v = tryEnum(RepresentationType.class, s);
        if (v != null) return v;

        if (s.equals("dictature")) s = "dictatorship";
        if (s.equals("theocratie")) s = "theocracy";

        return tryEnum(RepresentationType.class, s);
    }

    private static ExecutiveSystemType parseExecutive(String raw) {
        String s = norm(raw);
        if (s == null) return null;

        ExecutiveSystemType v = tryEnum(ExecutiveSystemType.class, s);
        if (v != null) return v;

        if (s.equals("absolu")) s = "absolute";
        if (s.equals("absolu_direct")) s = "absolute_direct";
        if (s.equals("parlementaire")) s = "parliamentary";
        if (s.equals("presidentiel")) s = "presidential";
        if (s.equals("anarchique")) s = "anarchic";
        if (s.equals("systeme_des_conseils") || s.equals("conseils")) s = "council_system";
        if (s.equals("vote_fermier")) s = "farmer_vote";

        return tryEnum(ExecutiveSystemType.class, s);
    }

    private static SuffrageType parseSuffrage(String raw) {
        String s = norm(raw);
        if (s == null) return null;

        SuffrageType v = tryEnum(SuffrageType.class, s);
        if (v != null) return v;

        if (s.equals("censitaire")) s = "censitary";
        if (s.equals("corporatocratie")) s = "corporatocracy";
        if (s.equals("coopérative")) s = "cooperative";
        if (s.equals("college_electoral") || s.equals("collège_électoral")) s = "electoral_college";
        if (s.equals("clérical")) s = "clerical";

        return tryEnum(SuffrageType.class, s);
    }

    private static PartySystemType parsePartySystem(String raw) {
        String s = norm(raw);
        if (s == null) return null;

        PartySystemType v = tryEnum(PartySystemType.class, s);
        if (v != null) return v;

        if (s.equals("one_party") || s.equals("monopartisme") || s.equals("monoparty")) {
            return firstOf(PartySystemType.class, "ONE_PARTY", "ONEPARTY", "MONOPARTY", "MONOPARTISME");
        }
        if (s.equals("two_party") || s.equals("bipartisme") || s.equals("biparty")) {
            return firstOf(PartySystemType.class, "TWO_PARTY", "TWOPARTY", "BIPARTY", "BIPARTISME");
        }
        if (s.equals("multi_party") || s.equals("multipartisme") || s.equals("multiparty")) {
            return firstOf(PartySystemType.class, "MULTI_PARTY", "MULTIPARTY", "MULTIPARTISME");
        }

        return null;
    }

    private static <E extends Enum<E>> E firstOf(Class<E> cls, String... names) {
        if (names == null) return null;
        for (String n : names) {
            E v = tryEnumExact(cls, n);
            if (v != null) return v;
        }
        return null;
    }

    private static <E extends Enum<E>> E tryEnum(Class<E> cls, String idLike) {
        if (cls == null || idLike == null) return null;

        String a = idLike.toUpperCase(Locale.ROOT);
        String b = a.replace('-', '_');
        String c = b.replace(' ', '_');

        E v = tryEnumExact(cls, a);
        if (v != null) return v;

        v = tryEnumExact(cls, b);
        if (v != null) return v;

        v = tryEnumExact(cls, c);
        if (v != null) return v;

        String d = c.replace("_", "");
        return tryEnumExact(cls, d);
    }

    private static <E extends Enum<E>> E tryEnumExact(Class<E> cls, String name) {
        try {
            return Enum.valueOf(cls, name);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String norm(String raw) {
        if (raw == null) return null;
        String s = raw.trim();
        if (s.isEmpty()) return null;
        s = stripQuotes(s);
        s = s.trim().toLowerCase(Locale.ROOT);
        s = s.replace('-', '_').replace(' ', '_');
        return s;
    }

    private static String readString(Object o) {
        if (o == null) return null;

        if (o instanceof Map<?, ?> || o instanceof java.util.List<?>) {
            return null;
        }

        String s = String.valueOf(o).trim();
        if (s.isBlank()) return null;
        return stripQuotes(s);
    }

    private static double parseDoubleSafe(Object v, double def) {
        if (v == null) return def;
        if (v instanceof Number n) return n.doubleValue();
        try {
            return Double.parseDouble(String.valueOf(v));
        } catch (Exception ignored) {
            return def;
        }
    }

    private static String stripQuotes(String s) {
        if (s == null) return null;
        String t = s.trim();
        if (t.length() >= 2) {
            if ((t.startsWith("\"") && t.endsWith("\"")) || (t.startsWith("'") && t.endsWith("'"))) {
                return t.substring(1, t.length() - 1).trim();
            }
        }
        return t;
    }
}