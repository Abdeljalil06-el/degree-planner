package com.degreeplanner.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.degreeplanner.domain.PrerequisiteGraph;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

/** Specification of {@link GraphLayout}: where each course goes on the map. No window needed. */
class GraphLayoutTest {

    @Test
    void everyCourseIsInTheColumnOfItsLayer() {
        PrerequisiteGraph graph = graph("A", "B", "C");
        graph.addPrerequisite("B", "A");

        Map<String, GraphLayout.Place> places = GraphLayout.layout(graph, Map.of("A", 1, "B", 2, "C", 1));

        assertEquals(1, places.get("A").layer());
        assertEquals(2, places.get("B").layer());
        assertEquals(1, places.get("C").layer());
    }

    @Test
    void rowsOfALayerAreNumberedFromZeroWithoutGaps() {
        PrerequisiteGraph graph = graph("A", "B", "C", "D");

        Map<String, GraphLayout.Place> places = GraphLayout.layout(graph, Map.of("A", 1, "B", 1, "C", 1, "D", 2));

        assertEquals(List.of(0, 1, 2), List.of(places.get("A").row(), places.get("B").row(), places.get("C").row()));
        assertEquals(0, places.get("D").row());
    }

    @Test
    void courseIsPlacedInFrontOfItsPrerequisitesToAvoidCrossings() {
        // Alphabetical order would give X above Y, so X -> B and Y -> A would cross.
        PrerequisiteGraph graph = graph("A", "B", "X", "Y");
        graph.addPrerequisite("X", "B");
        graph.addPrerequisite("Y", "A");

        Map<String, GraphLayout.Place> places = GraphLayout.layout(graph, Map.of("A", 1, "B", 1, "X", 2, "Y", 2));

        assertEquals(0, places.get("Y").row(), "Y in front of A");
        assertEquals(1, places.get("X").row(), "X in front of B");
    }

    @Test
    void sameGraphAlwaysGivesTheSameLayout() {
        PrerequisiteGraph graph = graph("A", "B", "C", "D", "E");
        graph.addPrerequisite("D", "C");
        graph.addOneOf("E", Set.of("A", "B"));
        Map<String, Integer> layers = Map.of("A", 1, "B", 1, "C", 1, "D", 2, "E", 2);

        assertEquals(GraphLayout.layout(graph, layers), GraphLayout.layout(graph, layers));
    }

    @Test
    void courseWithoutLayerGoesInTheFirstColumn() {
        Map<String, GraphLayout.Place> places = GraphLayout.layout(graph("A"), Map.of());

        assertEquals(new GraphLayout.Place(1, 0), places.get("A"));
    }

    private static PrerequisiteGraph graph(String... codes) {
        PrerequisiteGraph graph = new PrerequisiteGraph();
        for (String code : codes) {
            graph.addCourse(code);
        }
        return graph;
    }
}
