package za.co.neroland.nerologistics.storage;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Finds read-through sources that are windows onto the same goods. Some blocks are doors onto one shared
 * store rather than inventories of their own (every box of a colony shows the colony's one stock, for
 * example), and two such doors on one network would otherwise be counted, simulated and offered twice.
 *
 * <p>Two independent inventories never hold the same stack <em>instance</em>, so sources that report a
 * shared instance belong to one group. Pure: it compares object identity only, so it works for any stack
 * type and is testable without a game. Allocation is one identity map per call and never kept.</p>
 */
public final class SharedBacking {

    private SharedBacking() {
    }

    /**
     * For each source (the non-empty stacks it holds, in any order), the index of the first source of its
     * group: {@code result[i] == i} for a source that shares nothing, or for the first of a group.
     */
    public static int[] primaries(List<? extends List<?>> stacksPerSource) {
        int n = stacksPerSource.size();
        int[] parent = new int[n];
        for (int i = 0; i < n; i++) {
            parent[i] = i;
        }
        Map<Object, Integer> firstSeen = new IdentityHashMap<>();
        for (int i = 0; i < n; i++) {
            for (Object stack : stacksPerSource.get(i)) {
                Integer earlier = firstSeen.putIfAbsent(stack, i);
                if (earlier != null && earlier.intValue() != i) {
                    union(parent, earlier.intValue(), i);
                }
            }
        }
        int[] out = new int[n];
        for (int i = 0; i < n; i++) {
            out[i] = find(parent, i);
        }
        return out;
    }

    private static int find(int[] parent, int i) {
        int root = i;
        while (parent[root] != root) {
            root = parent[root];
        }
        int at = i;
        while (parent[at] != root) {
            int next = parent[at];
            parent[at] = root;
            at = next;
        }
        return root;
    }

    /** Joins two groups under the lower index, so the first source in endpoint order leads. */
    private static void union(int[] parent, int a, int b) {
        int ra = find(parent, a);
        int rb = find(parent, b);
        if (ra == rb) {
            return;
        }
        if (ra < rb) {
            parent[rb] = ra;
        } else {
            parent[ra] = rb;
        }
    }
}
