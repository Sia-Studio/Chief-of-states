// file: src/main/java/fr/example/gui/nationalprojects/NationalProjectsCompletionPopup.java
package fr.example.gui.nationalprojects;

import fr.example.gui.GuiPopupManager;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Map;

public final class NationalProjectsCompletionPopup {

    private static final Path POPUP_FILE =
            Paths.get("resources_ldn", "gui", "national_project_complete_popup.gui");

    private static final String PREFIX = "np_complete.";

    private NationalProjectsCompletionPopup() {}

    public static void openForProject(String projectId) {
        if (projectId == null || projectId.isBlank()) return;

        String pid = projectId.trim();

        String popupId = PREFIX + pid;

        Map<String, String> ctx = new LinkedHashMap<>();
        ctx.put("np.popup.project_id", pid);
        ctx.put("np.popup.title", "Projet national terminé");
        ctx.put("np.popup.desc", "&" + pid);
        ctx.put("np.popup.complete_text", "Achever");
        ctx.put("np.popup.complete_action", "np.complete." + pid);

        GuiPopupManager.openPopup(popupId, POPUP_FILE, ctx);
    }

    public static boolean isCompletionPopup(String popupId) {
        return popupId != null && popupId.startsWith(PREFIX);
    }
}