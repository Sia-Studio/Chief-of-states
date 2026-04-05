// file: src/main/java/fr/example/gui/laws/LawsGuiActionDispatcher.java
package fr.example.gui.laws;

import fr.example.gui.GuiContext;
import fr.example.gui.GuiManager;

import java.lang.reflect.Method;

public final class LawsGuiActionDispatcher {

    private LawsGuiActionDispatcher() {}

    // =================================================
    // DISPATCH
    // =================================================
    public static void handle(String action, String arg) {

        if (action == null || action.isBlank()) return;

        String a = action.trim();

        System.out.println(
                "[LAWS][GUI][ACTION] action=" + a
                        + (arg != null ? " arg=" + arg : "")
        );

        // =========================
        // OPEN TAB (overview)
        // =========================
        if ("open_tab.laws".equals(a) || "laws.open".equals(a)) {

            // ✅ RUPA-like : inject first, open after
            LawsGuiController.onOpen();
            openTabCompat("laws");
            return;
        }

        // =========================
        // OPEN SLOT LIST
        // supports:
        // - action="laws.open_list" arg="0"
        // - action="laws.open_list.0" arg=null
        // - action="laws.open_list.@i" (GUI binding déjà résolu par GuiButton)
        // =========================
        if (a.startsWith("laws.open_list")) {

            String index = arg;
            if (index == null || index.isBlank()) {
                index = suffixAfterLastDot(a);
            }
            if (index == null || index.isBlank()) return;

            // bouton envoie un index -> on résout slotId via GuiContext
            String slotId = GuiContext.get("laws.slots." + index + ".id");
            if (slotId == null || slotId.isBlank()) {
                System.out.println("[LAWS][GUI] slotId not found for index=" + index);
                return;
            }

            // ✅ inject list data BEFORE opening the tab
            LawsListGuiController.open(slotId);

            // ✅ IMPORTANT : open the list tab AFTER injection
            openTabCompat("laws_list");
            return;
        }

        System.out.println("[LAWS][GUI][ACTION] Unknown action: " + a);
    }

    // =================================================
    // COMPAT openTab (évite "Expected 2 arguments")
    // =================================================
    private static void openTabCompat(String tabId) {

        if (tabId == null || tabId.isBlank()) return;

        // 1) openTab(String)
        try {
            Method m = GuiManager.class.getMethod("openTab", String.class);
            m.invoke(null, tabId);
            return;
        } catch (NoSuchMethodException ignored) {
        } catch (Exception e) {
            System.err.println("[LAWS][GUI] openTab(String) failed: " + e);
            return;
        }

        // 2) openTab(String, boolean)
        try {
            Method m = GuiManager.class.getMethod("openTab", String.class, boolean.class);
            m.invoke(null, tabId, true);
            return;
        } catch (NoSuchMethodException ignored) {
        } catch (Exception e) {
            System.err.println("[LAWS][GUI] openTab(String, boolean) failed: " + e);
            return;
        }

        // 3) openTab(String, String)
        try {
            Method m = GuiManager.class.getMethod("openTab", String.class, String.class);
            m.invoke(null, tabId, null);
            return;
        } catch (NoSuchMethodException ignored) {
        } catch (Exception e) {
            System.err.println("[LAWS][GUI] openTab(String, String) failed: " + e);
            return;
        }

        System.err.println("[LAWS][GUI] No compatible openTab(...) found for tabId=" + tabId);
    }

    private static String suffixAfterLastDot(String s) {
        if (s == null) return null;
        int idx = s.lastIndexOf('.');
        if (idx == -1 || idx == s.length() - 1) return null;
        return s.substring(idx + 1);
    }
}