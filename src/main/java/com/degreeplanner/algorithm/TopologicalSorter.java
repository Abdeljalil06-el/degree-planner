package com.degreeplanner.algorithm;

import com.degreeplanner.domain.PrerequisiteGraph;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Puts the courses of a {@link PrerequisiteGraph} in an order where every course comes after all of its
 * prerequisites (a topological order), with Kahn's algorithm.
 *
 * <p>Idea: work the way a student does. For every course, count how many of its prerequisites are still
 * missing. A course with 0 missing is <i>ready</i>: it can be taken now. Take a ready course, add it to the
 * order, and decrease the count of every course it unlocks; a course whose count reaches 0 becomes ready.
 * Repeat until no course is ready.
 *
 * <p>When several courses are ready at the same time, the alphabetically first one is taken: the ready courses
 * wait in a {@link PriorityQueue}, which always gives back its smallest element first. So the same graph always
 * gives the same order.
 *
 * <p>If some courses never become ready, they are on a cycle, or behind one: the graph is not a DAG and no order
 * exists. Time O(V log V + E), memory O(V). Explained step by step in docs/guide.pdf, section 2.2.
 */
public class TopologicalSorter {

    /** Private: other classes call {@link #sort(PrerequisiteGraph)}. There is nothing to create. */
    private TopologicalSorter() {
    }

    /**
     * Puts the courses in an order that respects every prerequisite.
     *
     * @param graph the prerequisite graph to sort
     * @return every course exactly once, each one after all of its prerequisites, ties broken alphabetically
     *         (for the guide example: [ENG, MATH1, MATH2, PROG1, DB, PROG2, ALGO, PROJ])
     * @throws IllegalStateException if the graph contains a cycle, so that no such order exists
     */
    public static List<String> sort(PrerequisiteGraph graph) {
        Map<String, Integer> missing = new HashMap<>();        // course -> prerequisites not yet in the order
        PriorityQueue<String> ready = new PriorityQueue<>();   // courses with 0 missing, smallest code first
        List<String> order = new ArrayList<>();                // the result, built from left to right

        // TODO BLANK 1 - before anything is taken, count what is missing.
        //   Loop over graph.getCourses(). For each course, put into 'missing' the number of its prerequisites
        //   (hint: graph.getPrerequisites(course).size()).

        // TODO BLANK 2 - the courses with nothing missing can be taken immediately.
        //   Loop over graph.getCourses() again. If the count of a course in 'missing' is 0, add it to 'ready'.

        while (!ready.isEmpty()) {
            String course = ready.poll();   // removes and returns the alphabetically first ready course

            // TODO BLANK 3 - take the course: add it at the end of 'order'.

            // TODO BLANK 4 - every course it unlocks now misses one prerequisite less.
            //   Loop over graph.getDependents(course). For each 'next':
            //     - put missing.get(next) - 1 back into 'missing' for 'next';
            //     - if the new count is 0, 'next' is ready: add it to 'ready'.
        }

        // TODO BLANK 5 - some courses never became ready: they are on a cycle, or behind one.
        //   If 'order' has fewer courses than the graph (hint: graph.getCourses().size()),
        //   throw a new IllegalStateException whose message contains the word "cycle".

        return order;
    }
}
