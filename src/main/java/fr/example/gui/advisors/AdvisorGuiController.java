package fr.example.gui.advisors;

import fr.example.GameContext;
import fr.example.characters.CharacterData;
import fr.example.characters.CharacterRegistry;
import fr.example.characters.GenericCharacterFactory;
import fr.example.culture.CultureService;
import fr.example.game.country.CountryRuntime;
import fr.example.gui.GuiContext;
import fr.example.gui.GuiManager;
import fr.example.ministry.MinistryService;
import fr.example.ministry.MinistryType;

import java.util.*;

/**
 * AdvisorGuiController — COS WM
 *
 * - advisors_selection : injecte rows + flat pour le pick
 * - pick : pending + openTab advisors_ministry
 * - chooseMinistry : recrute réellement + assigne ministère + remplit bindings slot
 */
public final class AdvisorGuiController {

    private static final int MAX_SLOTS = 30;
    private static final int COLS = 2;

    private static final int MIN_AVAILABLE = 6;
    private static final int MAX_AVAILABLE = 12;

    private static final String UNKNOWN_PORTRAIT = "textures/characters/Portrait_Unknown.png";
    private static final String UNKNOWN_NAME = "Unknown Advisor";

    // pending keys (ministry step)
    private static final String PENDING_ACTIVE   = "advisors.pending.active";
    private static final String PENDING_SLOT     = "advisors.pending.slot";
    private static final String PENDING_ID       = "advisors.pending.id";
    private static final String PENDING_NAME     = "advisors.pending.name";
    private static final String PENDING_PORTRAIT = "advisors.pending.portrait";

    private AdvisorGuiController() {}

    // =================================================
    // UPDATE
    // =================================================
    public static void update() {

        CountryRuntime country = GameContext.getPlayerCountryOrNull();
        if (country == null) return;

        injectSlotsGrid(country);
        injectAvailableList(country);
    }

    // =================================================
    // PICK => pending + open ministry picker
    // =================================================
    public static void pickAdvisor(String availableFlatIndexStr) {

        CountryRuntime country = GameContext.getPlayerCountryOrNull();
        if (country == null) return;

        int availableIndex = parseIntSafe(availableFlatIndexStr, 0);

        int slotIndex = GuiContext.getInt("advisors.selected_slot", -1);
        if (slotIndex < 0 || slotIndex >= MAX_SLOTS) {
            System.out.println("[ADVISORS][PICK] invalid selected_slot=" + slotIndex);
            return;
        }

        String base = "advisors.available." + availableIndex;

        String pickedId = GuiContext.get(base + ".id");
        String pickedName = GuiContext.get(base + ".name");
        String pickedPortrait = GuiContext.get(base + ".portrait");

        if (pickedId == null || pickedId.isBlank()) {
            System.out.println("[ADVISORS][PICK] missing id for availableIndex=" + availableIndex);
            return;
        }

        if (pickedName == null || pickedName.isBlank()) pickedName = UNKNOWN_NAME;
        if (pickedPortrait == null || pickedPortrait.isBlank()) pickedPortrait = UNKNOWN_PORTRAIT;

        // ✅ pending (étape ministry)
        GuiContext.set(PENDING_ACTIVE, "1");
        GuiContext.set(PENDING_SLOT, String.valueOf(slotIndex));
        GuiContext.set(PENDING_ID, pickedId);
        GuiContext.set(PENDING_NAME, pickedName);
        GuiContext.set(PENDING_PORTRAIT, pickedPortrait);

        System.out.println("[ADVISORS][PICK_PENDING] slot=" + slotIndex + " <- " + pickedName + " (" + pickedId + ")");

        GuiManager.openTab("advisors_ministry");
    }

    // =================================================
    // MINISTRY CHOICE => recruit + assign ministry
    // ministryStr attendu: "WAR", "ECONOMY", ...
    // =================================================
    public static void chooseMinistry(String ministryStr) {

        CountryRuntime country = GameContext.getPlayerCountryOrNull();
        if (country == null) return;

        String active = GuiContext.get(PENDING_ACTIVE);
        if (!"1".equals(active)) {
            System.out.println("[ADVISORS][MINISTRY] no pending active");
            return;
        }

        int slotIndex = GuiContext.getInt(PENDING_SLOT, -1);
        if (slotIndex < 0 || slotIndex >= MAX_SLOTS) {
            System.out.println("[ADVISORS][MINISTRY] invalid pending slot=" + slotIndex);
            clearPending();
            return;
        }

        String pickedId = GuiContext.get(PENDING_ID);
        String pickedName = GuiContext.get(PENDING_NAME);
        String pickedPortrait = GuiContext.get(PENDING_PORTRAIT);

        if (pickedId == null || pickedId.isBlank()) {
            System.out.println("[ADVISORS][MINISTRY] missing pending id");
            clearPending();
            return;
        }

        MinistryType type;
        try {
            type = MinistryType.valueOf(ministryStr.trim().toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            System.out.println("[ADVISORS][MINISTRY] invalid ministry=" + ministryStr);
            return;
        }

        if (pickedName == null || pickedName.isBlank()) pickedName = UNKNOWN_NAME;
        if (pickedPortrait == null || pickedPortrait.isBlank()) pickedPortrait = UNKNOWN_PORTRAIT;

        // ✅ 1) Affectation runtime (slots)
        country.assignAdvisorToSlot(slotIndex, pickedId);

        // ✅ 2) Affectation cabinet (ministry -> advisor)
        CharacterData cd = resolveCharacterData(pickedId);
        if (cd != null) {
            MinistryService.assign(country, type, cd);
        } else {
            System.out.println("[ADVISORS][MINISTRY] CharacterData not found for id=" + pickedId + " (cabinet not assigned)");
        }

        // ✅ 3) Affectation GUI slot + ministry label
        GuiContext.set("advisors.slot." + slotIndex + ".id", pickedId);
        GuiContext.set("advisors.slot." + slotIndex + ".name", pickedName);
        GuiContext.set("advisors.slot." + slotIndex + ".portrait", pickedPortrait);
        GuiContext.set("advisors.slot." + slotIndex + ".ministry", type.name()); // EN enum name

        System.out.println("[ADVISORS][ASSIGN] slot=" + slotIndex + " <- " + pickedName + " (" + pickedId + ") ministry=" + type.name());

        clearPending();
    }

    private static void clearPending() {
        GuiContext.set(PENDING_ACTIVE, "0");
        GuiContext.set(PENDING_SLOT, "");
        GuiContext.set(PENDING_ID, "");
        GuiContext.set(PENDING_NAME, "");
        GuiContext.set(PENDING_PORTRAIT, "");
    }

    private static CharacterData resolveCharacterData(String pickedId) {
        if (pickedId == null) return null;

        // Support "CHAR:xxx" si ton registry stocke l'id brut
        String raw = pickedId.startsWith("CHAR:") ? pickedId.substring("CHAR:".length()) : pickedId;

        CharacterData cd = CharacterRegistry.getById(pickedId);
        if (cd != null) return cd;

        return CharacterRegistry.getById(raw);
    }

    // =================================================
    // GRID (advisors.gui)
    // =================================================
    private static void injectSlotsGrid(CountryRuntime country) {

        int recruited = 0;
        for (int i = 0; i < MAX_SLOTS; i++) {
            if (isSlotRecruited(i)) recruited++;
        }

        int visibleSlots = (recruited == 0) ? 1 : (recruited + 1);
        visibleSlots = Math.min(MAX_SLOTS, Math.max(1, visibleSlots));

        int rows = (visibleSlots + COLS - 1) / COLS;
        GuiContext.set("advisors.rows.count", String.valueOf(rows));

        for (int slotIndex = 0; slotIndex < rows * COLS; slotIndex++) {

            int row = slotIndex / COLS;
            int col = slotIndex % COLS;

            String portrait = (slotIndex >= visibleSlots)
                    ? UNKNOWN_PORTRAIT
                    : resolveSlotPortrait(slotIndex);

            GuiContext.set("advisors.rows." + row + "." + col + ".portrait", portrait);

            // ✅ name + id + ministry pour affichage
            String name = (slotIndex >= visibleSlots) ? "" : resolveSlotName(slotIndex);
            GuiContext.set("advisors.rows." + row + "." + col + ".name", name);

            String id = (slotIndex >= visibleSlots) ? "" : resolveSlotId(slotIndex);
            GuiContext.set("advisors.rows." + row + "." + col + ".id", id);

            String ministry = (slotIndex >= visibleSlots) ? "" : resolveSlotMinistry(slotIndex);
            GuiContext.set("advisors.rows." + row + "." + col + ".ministry", ministry);
        }
    }

    private static boolean isSlotRecruited(int slotIndex) {
        String id = GuiContext.get("advisors.slot." + slotIndex + ".id");
        return id != null && !id.isBlank();
    }

    private static String resolveSlotPortrait(int slotIndex) {
        String p = GuiContext.get("advisors.slot." + slotIndex + ".portrait");
        if (p != null && !p.isBlank()) return p;
        return UNKNOWN_PORTRAIT;
    }

    private static String resolveSlotMinistry(int slotIndex) {
        if (!isSlotRecruited(slotIndex)) return "";
        String m = GuiContext.get("advisors.slot." + slotIndex + ".ministry");
        if (m == null) return "";
        return m.trim();
    }

    private static String resolveSlotName(int slotIndex) {
        if (!isSlotRecruited(slotIndex)) return "";
        String n = GuiContext.get("advisors.slot." + slotIndex + ".name");
        if (n == null) return "";
        return n.trim();
    }

    private static String resolveSlotId(int slotIndex) {
        String id = GuiContext.get("advisors.slot." + slotIndex + ".id");
        if (id == null) return "";
        return id.trim();
    }

    // =================================================
    // AVAILABLE LIST (advisors_selection.gui)
    // =================================================
    private static void injectAvailableList(CountryRuntime country) {

        GuiContext.clearPrefix("advisors.available.");
        GuiContext.clearPrefix("advisors.available.rows.");

        String countryId = country.getId();

        Set<String> recruited = new HashSet<>();
        for (int i = 0; i < MAX_SLOTS; i++) {
            String id = GuiContext.get("advisors.slot." + i + ".id");
            if (id != null && !id.isBlank()) recruited.add(id);
        }

        List<CharacterData> advisors =
                new ArrayList<>(CharacterRegistry.getForRole(countryId, "advisor"));

        ensureMinAdvisors(country, advisors, MIN_AVAILABLE);

        CharacterData president = country.getPresident();
        CharacterData pm = country.getPrimeMinister();

        List<Entry> entries = new ArrayList<>();

        for (CharacterData cd : advisors) {
            if (cd == null) continue;
            if (cd == president || cd == pm) continue;

            String id = "CHAR:" + cd.getId();
            if (recruited.contains(id)) continue;

            String name = cd.getName();
            if (name == null || name.isBlank()) name = cd.getId();

            String portrait = cd.getPortraitTexture();
            if (portrait == null || portrait.isBlank()) portrait = UNKNOWN_PORTRAIT;

            entries.add(new Entry(id, name, portrait));
        }

        if (entries.size() > MAX_AVAILABLE) {
            entries = entries.subList(0, MAX_AVAILABLE);
        }

        while (entries.size() < MIN_AVAILABLE) {

            CharacterData g = generateAndRegisterGenericAdvisor(country);
            if (g == null) break;

            String id = "CHAR:" + g.getId();
            if (recruited.contains(id)) break;

            String name = (g.getName() == null || g.getName().isBlank()) ? g.getId() : g.getName();

            String portrait = g.getPortraitTexture();
            if (portrait == null || portrait.isBlank()) portrait = UNKNOWN_PORTRAIT;

            entries.add(new Entry(id, name, portrait));
        }

        GuiContext.set("advisors.available.count", String.valueOf(entries.size()));

        int rows = (entries.size() + COLS - 1) / COLS;
        GuiContext.set("advisors.available.rows.count", String.valueOf(rows));

        for (int i = 0; i < rows * COLS; i++) {

            int row = i / COLS;
            int col = i % COLS;

            Entry e = (i < entries.size())
                    ? entries.get(i)
                    : new Entry("", "", UNKNOWN_PORTRAIT);

            GuiContext.set("advisors.available." + i + ".id", e.id);
            GuiContext.set("advisors.available." + i + ".name", e.name);
            GuiContext.set("advisors.available." + i + ".portrait", e.portrait);

            GuiContext.set("advisors.available.rows." + row + "." + col + ".id", e.id);
            GuiContext.set("advisors.available.rows." + row + "." + col + ".name", e.name);
            GuiContext.set("advisors.available.rows." + row + "." + col + ".portrait", e.portrait);
        }
    }

    private static void ensureMinAdvisors(CountryRuntime country, List<CharacterData> advisors, int min) {

        int current = advisors.size();
        if (current >= min) return;

        for (int i = current; i < min; i++) {
            CharacterData g = generateAndRegisterGenericAdvisor(country);
            if (g != null) advisors.add(g);
        }
    }

    private static CharacterData generateAndRegisterGenericAdvisor(CountryRuntime country) {

        if (country == null || country.getData() == null) return null;

        String countryId = country.getId();

        String cultureId = CultureService.resolveForCountry(country.getData());
        if (cultureId == null || cultureId.isBlank()) {
            cultureId = "GENERIC_CULTURE";
        }

        CharacterData g = GenericCharacterFactory.generate(
                countryId,
                cultureId,
                "MALE",
                45,
                List.of("advisor")
        );

        CharacterRegistry.register(countryId, g);
        return g;
    }

    private static int parseIntSafe(String v, int def) {
        try {
            if (v == null) return def;
            return Integer.parseInt(v.trim());
        } catch (Exception e) {
            return def;
        }
    }

    private static final class Entry {
        final String id;
        final String name;
        final String portrait;

        Entry(String id, String name, String portrait) {
            this.id = id;
            this.name = name;
            this.portrait = portrait;
        }
    }
}
