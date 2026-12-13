package com.degreeplanner.ui;

import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.PrerequisiteGraph;
import com.degreeplanner.service.PlannerService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Connects {@link MapView} to {@link PlannerService}: loads the graph, the earliest semesters, the slack and the
 * critical path in the background, computes the places with {@link GraphLayout}, and lets the view draw.
 */
public class MapController {

    /** Everything the map needs, computed together on the background thread. */
    private record Snapshot(PrerequisiteGraph graph, Map<String, GraphLayout.Place> places, Map<String, Course> courses,
                            Map<String, Integer> slack, List<String> criticalPath) {
    }

    private final MapView view;
    private final PlannerService service;
    private final TaskRunner tasks;

    public MapController(MapView view, PlannerService service, TaskRunner tasks) {
        this.view = view;
        this.service = service;
        this.tasks = tasks;
    }

    /** Draws the map once. */
    public void initialize() {
        refresh();
    }

    /** Reloads the curriculum and redraws the map. */
    public void refresh() {
        tasks.run(() -> {
            PrerequisiteGraph graph = service.loadGraph();
            Map<String, Course> courses = new HashMap<>();
            service.findAllCourses().forEach(course -> courses.put(course.getCode(), course));
            return new Snapshot(graph, GraphLayout.layout(graph, service.earliestSemesters()), courses,
                    service.slack(), service.criticalPath());
        }, snapshot -> view.showMap(snapshot.graph(), snapshot.places(), snapshot.courses(), snapshot.slack(),
                snapshot.criticalPath()),
                error -> Dialogs.showError("Map not drawn", ErrorMessages.of(error)));
    }
}
