package com.taskmanager.core;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * High-performance Union-Find (Disjoint Set Union) for team grouping.
 * Uses path compression and union-by-rank.
 */
public class TeamGroupingManager {

    private final Map<UUID, UUID> parent = new HashMap<>();
    private final Map<UUID, Integer> rank = new HashMap<>();

    public void addNode(UUID id) {
        if (!parent.containsKey(id)) {
            parent.put(id, id);
            rank.put(id, 0);
        }
    }

    /** Find set with path compression. */
    public UUID find(UUID id) {
        if (!parent.containsKey(id)) return null;
        if (parent.get(id).equals(id)) {
            return id;
        }
        UUID root = find(parent.get(id));
        parent.put(id, root); // Path compression
        return root;
    }

    /** Union of two sets by rank. */
    public void union(UUID id1, UUID id2) {
        UUID root1 = find(id1);
        UUID root2 = find(id2);

        if (root1 != null && root2 != null && !root1.equals(root2)) {
            int r1 = rank.get(root1);
            int r2 = rank.get(root2);

            if (r1 < r2) {
                parent.put(root1, root2);
            } else if (r1 > r2) {
                parent.put(root2, root1);
            } else {
                parent.put(root2, root1);
                rank.put(root1, r1 + 1);
            }
        }
    }

    public boolean isSameTeam(UUID id1, UUID id2) {
        UUID r1 = find(id1);
        UUID r2 = find(id2);
        return r1 != null && r2 != null && r1.equals(r2);
    }
}
