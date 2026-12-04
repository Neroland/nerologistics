package za.co.neroland.nerologistics.storage;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * {@link SharedBacking} groups read-through sources that report the same stack instances (two windows onto
 * one store), so the storage index counts their goods once. Plain objects stand in for stacks: only identity
 * matters, never equality.
 */
class SharedBackingTest {

    @Test
    @DisplayName("sources holding different instances stay apart, even when the instances are equal")
    void independentSourcesStayApart() {
        String a = new String("iron");
        String b = new String("iron");
        assertArrayEquals(new int[] {0, 1, 2}, SharedBacking.primaries(List.of(List.of(a), List.of(b), List.of())));
    }

    @Test
    @DisplayName("two windows onto one store join under the first, and a third joins through either")
    void sharedWindowsJoinUnderTheFirst() {
        Object cobble = new Object();
        Object iron = new Object();
        Object chest = new Object();
        // 0 and 2 share cobble, 2 and 3 share iron, 1 is an ordinary chest.
        int[] primaries = SharedBacking.primaries(List.of(
                List.of(cobble), List.of(chest), List.of(cobble, iron), List.of(iron)));
        assertArrayEquals(new int[] {0, 1, 0, 0}, primaries);
    }

    @Test
    @DisplayName("the group's leader is its lowest index even when the link is found from the back")
    void leaderIsLowestIndex() {
        Object shared = new Object();
        Object other = new Object();
        int[] primaries = SharedBacking.primaries(List.of(
                List.of(other), List.of(new Object()), List.of(shared), List.of(other, shared)));
        assertArrayEquals(new int[] {0, 1, 0, 0}, primaries);
    }

    @Test
    @DisplayName("no sources, no groups")
    void empty() {
        assertArrayEquals(new int[0], SharedBacking.primaries(List.of()));
    }
}
