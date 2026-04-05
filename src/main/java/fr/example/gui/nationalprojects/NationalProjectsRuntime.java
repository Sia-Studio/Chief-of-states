// file: src/main/java/fr/example/gui/nationalprojects/NationalProjectsRuntime.java
package fr.example.gui.nationalprojects;

import fr.example.game.country.CountryRuntime;
import fr.example.gui.GuiPopupManager;

import java.lang.reflect.Field;
import java.util.*;

public final class NationalProjectsRuntime {

    private final Map<String, Progress> activeByProjectId = new LinkedHashMap<>();
    private final Map<String, String> activeByCategory = new LinkedHashMap<>();
    private final Set<String> completed = new LinkedHashSet<>();
    private final Set<String> readyToComplete = new LinkedHashSet<>();

    public NationalProjectsRuntime() {}

    public Set<String> getActiveProjectIdsView() {
        synchronized (this) {
            if (activeByProjectId.isEmpty()) return Collections.emptySet();
            return Collections.unmodifiableSet(new LinkedHashSet<>(activeByProjectId.keySet()));
        }
    }

    public boolean isActive(String projectId) {
        if (projectId == null || projectId.isBlank()) return false;
        String pid = projectId.trim();
        synchronized (this) {
            return activeByProjectId.containsKey(pid);
        }
    }

    public boolean isCompleted(String projectId) {
        if (projectId == null || projectId.isBlank()) return false;
        String pid = projectId.trim();
        synchronized (this) {
            return completed.contains(pid);
        }
    }

    public int getTotalDays(String projectId) {
        if (projectId == null || projectId.isBlank()) return -1;
        String pid = projectId.trim();
        synchronized (this) {
            Progress p = activeByProjectId.get(pid);
            return (p == null) ? -1 : p.totalDays;
        }
    }

    public int getRemainingDays(String projectId) {
        if (projectId == null || projectId.isBlank()) return -1;
        String pid = projectId.trim();
        synchronized (this) {
            Progress p = activeByProjectId.get(pid);
            return (p == null) ? -1 : p.remainingDays;
        }
    }

    public boolean start(CountryRuntime c, String projectId) {
        if (c == null || projectId == null || projectId.isBlank()) return false;

        String pid = projectId.trim();

        synchronized (this) {
            if (completed.contains(pid)) return false;
            if (activeByProjectId.containsKey(pid)) return true;
        }

        NationalProjectsLoader.loadAllIfNeeded();

        String countryId = (c.getData() == null) ? null : c.getData().getId();
        List<NationalProjectsLoader.ProjectDef> defs = NationalProjectsLoader.getForCountry(countryId);

        if (defs == null || defs.isEmpty()) {
            System.err.println("[NPROJECTS][START] defs empty country=" + countryId);
            return false;
        }

        NationalProjectsLoader.ProjectDef def = findDef(defs, pid);
        if (def == null) {
            System.err.println("[NPROJECTS][START] def not found id=" + pid + " country=" + countryId);
            return false;
        }

        if (!prereqOk(def)) {
            System.out.println("[NPROJECTS][START] blocked by requires id=" + pid + " country=" + countryId);
            return false;
        }

        Set<String> opposites = findOppositesBidirectional(defs, pid);
        if (!opposites.isEmpty()) {
            for (String oppId : opposites) {
                if (oppId == null || oppId.isBlank()) continue;
                String o = oppId.trim();

                boolean oppActive;
                boolean oppCompleted;
                synchronized (this) {
                    oppActive = activeByProjectId.containsKey(o);
                    oppCompleted = completed.contains(o);
                }

                if (oppActive || oppCompleted) {
                    System.out.println("[NPROJECTS][START] blocked by opposite id=" + pid
                            + " opposite=" + o
                            + " active=" + oppActive
                            + " completed=" + oppCompleted);
                    return false;
                }
            }
        }

        String cat = safe(def.category);
        if (cat.isEmpty()) {
            System.err.println("[NPROJECTS][START] missing category id=" + pid);
            return false;
        }

        synchronized (this) {
            String already = activeByCategory.get(cat);
            if (already != null && !already.isBlank()) {
                System.out.println("[NPROJECTS][START] category busy cat=" + cat + " active=" + already + " asked=" + pid);
                return false;
            }

            int total = Math.max(0, def.timeForCompletionDays);

            Progress prog = new Progress();
            prog.projectId = pid;
            prog.category = cat;
            prog.totalDays = total;
            prog.remainingDays = total;

            activeByProjectId.put(pid, prog);
            activeByCategory.put(cat, pid);

            System.out.println("[NPROJECTS][START] ok id=" + pid + " cat=" + cat + " days=" + total + " country=" + countryId);

            if (total <= 0) {
                markReadyAndPopup(c, prog);
            }
        }

        try {
            NationalProjectsEffectBridge.executeSelectedProjectEffects(c, def);
        } catch (Throwable t) {
            System.err.println("[NPROJECTS][EFFECTS] selected_project failed id=" + pid + " : " + t);
            t.printStackTrace();
        }

        return true;
    }

    private boolean prereqOk(NationalProjectsLoader.ProjectDef def) {
        if (def == null) return true;
        List<List<String>> groups = def.requiresGroups;
        if (groups == null || groups.isEmpty()) return true;

        synchronized (this) {
            for (List<String> g : groups) {
                if (g == null || g.isEmpty()) continue;

                boolean any = false;
                for (String id : g) {
                    if (id == null || id.isBlank()) continue;
                    if (completed.contains(id.trim())) {
                        any = true;
                        break;
                    }
                }
                if (!any) return false;
            }
        }
        return true;
    }

    public void tickDay(CountryRuntime c) {
        if (c == null) return;

        List<Progress> actives;
        synchronized (this) {
            if (activeByProjectId.isEmpty()) return;
            actives = new ArrayList<>(activeByProjectId.values());
        }

        for (Progress p : actives) {
            if (p == null) continue;

            Progress live;
            synchronized (this) {
                live = activeByProjectId.get(p.projectId);
                if (live == null) continue;

                if (readyToComplete.contains(live.projectId)) continue;

                if (live.remainingDays > 0) live.remainingDays -= 1;

                if (live.remainingDays <= 0) {
                    markReadyAndPopup(c, live);
                }
            }
        }
    }

    public boolean completeManually(CountryRuntime c, String projectId) {
        if (c == null || projectId == null || projectId.isBlank()) return false;

        String pid = projectId.trim();

        Progress p;
        synchronized (this) {
            if (!readyToComplete.contains(pid)) {
                System.out.println("[NPROJECTS][COMPLETE] manual refused (not ready) id=" + pid);
                return false;
            }

            readyToComplete.remove(pid);
            p = activeByProjectId.get(pid);
        }

        try {
            int safety = 16;
            while (GuiPopupManager.hasPopup() && safety-- > 0) {
                String topId = GuiPopupManager.getTopPopupId();
                if (NationalProjectsCompletionPopup.isCompletionPopup(topId)) {
                    System.out.println("[NPROJECTS][COMPLETE] closing NP popup = " + topId);
                    GuiPopupManager.closeTopPopup();
                } else {
                    break;
                }
            }
        } catch (Throwable t) {
            System.err.println("[NPROJECTS][COMPLETE] failed to close NP popup before effects: " + t);
            t.printStackTrace();
        }

        if (p == null) {
            synchronized (this) {
                completed.add(pid);
            }
            System.out.println("[NPROJECTS][COMPLETE] manual forced (progress missing) id=" + pid);
            return true;
        }

        completeNow(c, p);
        return true;
    }

    private void markReadyAndPopup(CountryRuntime c, Progress p) {
        if (p == null) return;

        if (!readyToComplete.add(p.projectId)) return;

        System.out.println("[NPROJECTS][READY] id=" + p.projectId
                + " cat=" + p.category
                + " country=" + ((c.getData() == null) ? "null" : c.getData().getId()));

        try {
            NationalProjectsCompletionPopup.openForProject(p.projectId);
        } catch (Throwable t) {
            System.err.println("[NPROJECTS][READY] popup failed id=" + p.projectId + " : " + t);
        }
    }

    private void completeNow(CountryRuntime c, Progress p) {
        if (p == null) return;

        synchronized (this) {
            activeByProjectId.remove(p.projectId);

            String cur = activeByCategory.get(p.category);
            if (cur != null && cur.equals(p.projectId)) {
                activeByCategory.remove(p.category);
            }

            completed.add(p.projectId);
        }

        System.out.println("[NPROJECTS][COMPLETE] id=" + p.projectId
                + " cat=" + p.category
                + " country=" + ((c.getData() == null) ? "null" : c.getData().getId()));

        try {
            NationalProjectsLoader.loadAllIfNeeded();

            String countryId = (c.getData() == null) ? null : c.getData().getId();
            List<NationalProjectsLoader.ProjectDef> defs = NationalProjectsLoader.getForCountry(countryId);
            NationalProjectsLoader.ProjectDef def = findDef(defs, p.projectId);

            if (def == null) {
                System.err.println("[NPROJECTS][EFFECTS] def not found for complete_project id=" + p.projectId);
                return;
            }

            NationalProjectsEffectBridge.executeCompleteProjectEffects(c, def);

        } catch (Throwable t) {
            System.err.println("[NPROJECTS][EFFECTS] complete_project failed id=" + p.projectId + " : " + t);
            t.printStackTrace();
        }
    }

    private static NationalProjectsLoader.ProjectDef findDef(List<NationalProjectsLoader.ProjectDef> defs, String projectId) {
        if (defs == null || projectId == null) return null;
        for (NationalProjectsLoader.ProjectDef d : defs) {
            if (d == null || d.id == null) continue;
            if (projectId.equals(d.id.trim())) return d;
        }
        return null;
    }

    private static Set<String> findOppositesBidirectional(List<NationalProjectsLoader.ProjectDef> defs, String pid) {
        Set<String> out = new LinkedHashSet<>();
        if (defs == null || pid == null) return out;

        NationalProjectsLoader.ProjectDef me = findDef(defs, pid);
        if (me != null) out.addAll(readOppositeIds(me));

        for (NationalProjectsLoader.ProjectDef d : defs) {
            if (d == null || d.id == null) continue;
            String id = d.id.trim();
            if (id.isEmpty() || id.equals(pid)) continue;

            Set<String> opp = readOppositeIds(d);
            if (opp.contains(pid)) out.add(id);
        }

        out.remove(null);
        out.remove("");
        out.remove(pid);
        return out;
    }

    private static Set<String> readOppositeIds(NationalProjectsLoader.ProjectDef d) {
        Set<String> out = new LinkedHashSet<>();
        if (d == null) return out;

        String direct = readStringField(d, "oppositeId");
        if (direct != null && !direct.isBlank()) out.add(direct.trim());

        out.addAll(readStringListField(d, "opposite"));
        out.addAll(readStringListField(d, "opposites"));
        out.addAll(readStringListField(d, "oppositeIds"));

        out.remove(null);
        out.remove("");
        return out;
    }

    private static String readStringField(Object obj, String fieldName) {
        try {
            Field f = obj.getClass().getField(fieldName);
            Object v = f.get(obj);
            if (v == null) return null;
            String s = String.valueOf(v).trim();
            return s.isEmpty() ? null : s;
        } catch (Throwable ignored) {}
        return null;
    }

    private static Set<String> readStringListField(Object obj, String fieldName) {
        Set<String> out = new LinkedHashSet<>();
        try {
            Field f = obj.getClass().getField(fieldName);
            Object v = f.get(obj);
            if (!(v instanceof List<?> list) || list.isEmpty()) return out;

            for (Object it : list) {
                if (it == null) continue;
                String s = String.valueOf(it).trim();
                if (!s.isEmpty()) out.add(s);
            }
        } catch (Throwable ignored) {}
        return out;
    }

    private static String safe(String s) {
        if (s == null) return "";
        String t = s.trim();
        return t.isEmpty() ? "" : t;
    }

    private static final class Progress {
        String projectId;
        String category;
        int totalDays;
        int remainingDays;
    }
}