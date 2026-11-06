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
 * Time O(V + E), memory O(V). Explained step by step in docs/guide.pdf, section 2.1.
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

        // TODO BLANK 1 - before the search, every course is WHITE.
        //   Loop over 'courses' and put each course into the 'colour' map with the value Colour.WHITE.

        // TODO BLANK 2 - start a visit from every course that is still WHITE.
        //   Loop over 'courses' again. For each course:
        //     - if its colour is WHITE, call visit(course) and keep the result in a variable;
        //     - if that result contains a cycle (hint: isPresent()), return it immediately.
        //   (A course that is already BLACK was explored by an earlier visit: skip it.)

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
        // TODO BLANK 3 - entering the course: it is now on the current path.
        //   Set its colour to GRAY, then add it at the end of 'path'.

        for (String next : new TreeSet<>(graph.getDependents(course))) {   // alphabetical order

            // TODO BLANK 4 - 'next' is GRAY: we came back to a course that is on the current path.
            //   If the colour of 'next' is GRAY, return Optional.of(cycleEndingAt(next)).

            // TODO BLANK 5 - 'next' is WHITE: never visited, so go deeper. This is the recursion.
            //   If the colour of 'next' is WHITE, call visit(next) and keep the result;
            //   if that result contains a cycle, return it immediately (pass it back up).

            // Otherwise 'next' is BLACK: already fully explored, nothing to do.
        }

        // TODO BLANK 6 - leaving the course: everything reachable from it was explored, no cycle.
        //   Set its colour to BLACK, then remove the LAST element of 'path'
        //   (hint: path.remove(index) with the index of the last element).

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
