// file: src/main/java/fr/example/army/ArmyPathfinder.java
package fr.example.army;

import fr.example.army.map.ArmyCanton;
import fr.example.army.map.ArmyCantonProvider;

import java.util.*;

public class ArmyPathfinder {

    public static List<Integer> findPath(
            int start,
            int goal,
            String owner,
            ArmyCantonProvider provider
    ) {
        ArmyCanton startC = provider == null ? null : provider.get(start);
        ArmyCanton goalC  = provider == null ? null : provider.get(goal);

        if (provider == null) {
            System.out.println("[ARMY][PATH] provider=null");
            return null;
        }

        if (startC == null) {
            System.out.println("[ARMY][PATH] start canton missing id=" + start);
            return null;
        }

        if (goalC == null) {
            System.out.println("[ARMY][PATH] goal canton missing id=" + goal);
            return null;
        }

        System.out.println("[ARMY][PATH] findPath start=" + start
                + " goal=" + goal
                + " owner=" + owner
                + " startNeighbors=" + startC.getNeighbors().size()
                + " goalNeighbors=" + goalC.getNeighbors().size());

        Queue<Integer> open = new ArrayDeque<>();
        Map<Integer, Integer> cameFrom = new HashMap<>();

        open.add(start);
        cameFrom.put(start, null);

        int visited = 0;
        int missingNeighbor = 0;
        int blockedAccess = 0;

        while (!open.isEmpty()) {
            int current = open.poll();
            visited++;

            if (current == goal) break;

            ArmyCanton canton = provider.get(current);
            if (canton == null) continue;

            for (int n : canton.getNeighbors()) {

                ArmyCanton neighbor = provider.get(n);
                if (neighbor == null) {
                    missingNeighbor++;
                    continue;
                }

                // 🔴 NOUVELLE RÈGLE DE PASSAGE
                if (!ArmyAccessService.canEnter(owner, current, n, provider)) {
                    blockedAccess++;
                    continue;
                }

                if (!cameFrom.containsKey(n)) {
                    open.add(n);
                    cameFrom.put(n, current);
                }
            }
        }

        if (!cameFrom.containsKey(goal)) {
            System.out.println("[ARMY][PATH] NO_PATH start=" + start
                    + " goal=" + goal
                    + " visited=" + visited
                    + " blockedAccess=" + blockedAccess
                    + " missingNeighbor=" + missingNeighbor);
            return null;
        }

        List<Integer> path = new ArrayList<>();
        Integer step = goal;
        while (step != null) {
            path.add(step);
            step = cameFrom.get(step);
        }

        Collections.reverse(path);

        System.out.println("[ARMY][PATH] OK len=" + path.size() + " path=" + path);
        return path;
    }
}