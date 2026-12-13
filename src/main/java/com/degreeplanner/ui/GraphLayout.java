package com.degreeplanner.ui;

import com.degreeplanner.domain.PrerequisiteGraph;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Where each course goes on the Map screen: a column per layer (its earliest semester), and a row inside the column.
 *
 * <p>Inside a column, the rows are chosen to reduce crossing lines, with the barycenter method of layered graph
 * drawing: each course moves towards the average row of its prerequisites in the columns before it, then each course
 * towards the average row of what it unlocks after it, a few times. Ties keep the alphabetical order, so the same
 * graph always gives the same picture. No JavaFX here: it is unit-tested without a window ({@code GraphLayoutTest}).
 */
public final class GraphLayout {

    /** Down and up passes; enough for curricula of a few dozen courses. */
    private static final int SWEEPS = 4;

    /**
     * The place of one course.
     *
     * @param layer the column, from 1
     * @param row   the row inside the column, from 0
     */
    public record Place(int layer, int row) {
    }

    /** Private: every method is static. */
    private GraphLayout() {
    }

    /**
     * @param graph  the courses and their requirements
     * @param layers course code -> its column, from 1; a course missing from the map goes in column 1
     * @return course code -> its place
     */
    public static Map<String, Place> layout(PrerequisiteGraph graph, Map<String, Integer> layers) {
        Map<Integer, List<String>> columns = new TreeMap<>();
        for (String course : new TreeSet<>(graph.getCourses())) {
            columns.computeIfAbsent(layers.getOrDefault(course, 1), layer -> new ArrayList<>()).add(course);
        }
        Map<String, Integer> rows = new HashMap<>();
        columns.values().forEach(column -> number(column, rows));

        List<Integer> order = new ArrayList<>(columns.keySet());
        for (int sweep = 0; sweep < SWEEPS; sweep++) {
            for (int i = 1; i < order.size(); i++) {           // down: follow the prerequisites
                reorder(columns.get(order.get(i)), rows, graph::getPrerequisites);
            }
            for (int i = order.size() - 2; i >= 0; i--) {      // up: follow what each course unlocks
                reorder(columns.get(order.get(i)), rows, graph::getDependents);
            }
        }

        Map<String, Place> places = new TreeMap<>();
        columns.forEach((layer, column) -> column.forEach(course -> places.put(course, new Place(layer, rows.get(course)))));
        return places;
    }

    /** Sorts a column by the average row of the given neighbours; a course without any keeps its row. */
    private static void reorder(List<String> column, Map<String, Integer> rows,
                                java.util.function.Function<String, java.util.Set<String>> neighbours) {
        Map<String, Double> weight = new HashMap<>();
        for (String course : column) {
            double sum = 0;
            int count = 0;
            for (String neighbour : neighbours.apply(course)) {
                Integer row = rows.get(neighbour);
                if (row != null) {
                    sum += row;
                    count++;
                }
            }
            weight.put(course, count == 0 ? rows.get(course) : sum / count);
        }
        column.sort(Comparator.<String>comparingDouble(weight::get).thenComparing(Comparator.naturalOrder()));
        number(column, rows);
    }

    private static void number(List<String> column, Map<String, Integer> rows) {
        for (int i = 0; i < column.size(); i++) {
            rows.put(column.get(i), i);
        }
    }
}
