package com.degreeplanner.algorithm;

import com.degreeplanner.domain.PrerequisiteGraph;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;

/**
 * Finds a cycle in a {@link PrerequisiteGraph} with a depth-first search (DFS) that uses three colours.
 *
 * <p>Idea: start from a course and walk forward along the arrows (prerequisite to the course it unlocks),
 * going as deep as possible before coming back. Every course has a colour:
 * <ul>
 *   <li>WHITE: not visited yet;</li>
 *   <li>GRAY: visit started but not finished, so the course is on the current path;</li>
 *   <li>BLACK: finished; everything reachable from it was explored and no cycle was found there.</li>
 * </ul>
 * Reaching a GRAY course means we came back to a course on the current path: that is a cycle.
 * Reaching a BLACK course is harmless: it is only a second road to a course we already explored.
 *
 * <p>Courses are always tried in alphabetical order, so the same graph always gives the same answer.
 * The search itself is O(V + E); sorting for the alphabetical order adds a log factor.
 * The idea is explained in docs/guide.pdf, section 2.1; this code and its tests in docs/cycle-detector.pdf.
 */
public class CycleDetector {

    /** The three states of a course during the search. */
    private enum Colour { WHITE, GRAY, BLACK }

    /** The graph being searched. */
    private final PrerequisiteGraph graph;

    /** The current colour of every course. */
    private final Map<String, Colour> colour = new HashMap<>();

    /** The courses on the current walk, in the order we entered them (exactly the GRAY courses). */
    private final List<String> path = new ArrayList<>();

    /** Private: other classes call {@link #findCycle(PrerequisiteGraph)}. One object = one search. */
    private CycleDetector(PrerequisiteGraph graph) {
        this.graph = graph;
    }

    /**
     * Looks for a cycle in the graph.
     *
     * @param graph the prerequisite graph to check
     * @return the cycle as course codes, starting and ending with the same course
     *         (for example [ALGO, PROG1, PROG2, ALGO]), or an empty Optional if there is no cycle
     */
    public static Optional<List<String>> findCycle(PrerequisiteGraph graph) {
        return new CycleDetector(graph).search();
    }

    /** Tries every course as a starting point. Pseudocode "findCycle" in guide section 2.1. */
    private Optional<List<String>> search() {
        TreeSet<String> courses = new TreeSet<>(graph.getCourses());   // a sorted copy: alphabetical order

        // (1) before the search, every course is WHITE
        for (String course : courses) {
            colour.put(course, Colour.WHITE);
        }

        // (2) start a visit from every course that is still WHITE
        //     (a course that is already BLACK was explored by an earlier visit: skip it)
        for (String course : courses) {
            if (colour.get(course) == Colour.WHITE) {
                Optional<List<String>> cycle = visit(course);
                if (cycle.isPresent()) {
                    return cycle;
                }
            }
        }

        return Optional.empty();   // every course was explored and no cycle was found
    }

    /**
     * Visits one course, then recursively everything it unlocks.
     * Pseudocode "visit" in guide section 2.1.
     *
     * @param course the course we are entering
     * @return the cycle if one is found from this course, otherwise an empty Optional
     */
    private Optional<List<String>> visit(String course) {
        // (3) entering the course: it is now on the current path
        colour.put(course, Colour.GRAY);
        path.add(course);

        for (String next : new TreeSet<>(graph.getDependents(course))) {   // alphabetical order

            // (4) 'next' is GRAY: we came back to a course that is on the current path
            if (colour.get(next) == Colour.GRAY) {
                return Optional.of(cycleEndingAt(next));
            }

            // (5) 'next' is WHITE: never visited, so go deeper (recursion) and pass a cycle back up
            if (colour.get(next) == Colour.WHITE) {
                Optional<List<String>> cycle = visit(next);
                if (cycle.isPresent()) {
                    return cycle;
                }
            }

            // Otherwise 'next' is BLACK: already fully explored, nothing to do.
        }

        // (6) leaving the course: everything reachable from it was explored, no cycle
        colour.put(course, Colour.BLACK);
        path.remove(path.size() - 1);

        return Optional.empty();
    }

    /**
     * Builds the cycle when the search reaches 'next', a GRAY course that is already on the path.
     * Example: path = [A, X, Y] and next = X  gives  [X, Y, X].
     * A is not included: it only leads into the cycle.
     */
    private List<String> cycleEndingAt(String next) {
        List<String> cycle = new ArrayList<>(path.subList(path.indexOf(next), path.size()));
        cycle.add(next);   // close the loop: the cycle starts and ends with the same course
        return cycle;
    }
}
