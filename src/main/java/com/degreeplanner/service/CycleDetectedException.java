package com.degreeplanner.service;

import java.util.List;

/**
 * Thrown by {@link PlannerService#addPrerequisite} when the new link would close a cycle. Nothing has been saved.
 *
 * <p>It carries the cycle found by {@code CycleDetector}, so the UI can show which courses form it, for example
 * "Cycle: ALGO -> PROG1 -> PROG2 -> ALGO". Unchecked, like {@code IllegalArgumentException}: it reports invalid
 * input from the user. Step 9 of the build order.
 */
public class CycleDetectedException extends RuntimeException {

    private final List<String> cycle;

    /**
     * @param cycle the cycle as returned by {@code CycleDetector.findCycle}: first and last course are the same
     */
    public CycleDetectedException(List<String> cycle) {
        throw new UnsupportedOperationException("Not implemented yet (step 9)");
    }

    /** The courses that form the cycle, first and last course being the same. */
    public List<String> getCycle() {
        return cycle;
    }
}
