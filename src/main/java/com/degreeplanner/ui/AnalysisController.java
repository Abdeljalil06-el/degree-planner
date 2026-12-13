package com.degreeplanner.ui;

import com.degreeplanner.service.PlannerService;

import java.util.List;
import java.util.Map;

/**
 * Connects {@link AnalysisView} to {@link PlannerService}: asks for the course order (FR4), the critical path and the
 * slack (FR5), in the background, and shows them. Step 10 of the build order.
 */
public class AnalysisController {

    /** The three results, computed together on the background thread. */
    private record Analysis(List<String> order, List<String> criticalPath, Map<String, Integer> slack) {
    }

    private final AnalysisView view;
    private final PlannerService service;
    private final TaskRunner tasks;

    public AnalysisController(AnalysisView view, PlannerService service, TaskRunner tasks) {
        this.view = view;
        this.service = service;
        this.tasks = tasks;
    }

    /** Loads the analysis once. */
    public void initialize() {
        refresh();
    }

    /** Recomputes the analysis from the current curriculum. */
    public void refresh() {
        tasks.run(() -> new Analysis(service.courseOrder(), service.criticalPath(), service.slack()),
                analysis -> view.showAnalysis(analysis.order(), analysis.criticalPath(), analysis.slack()),
                error -> Dialogs.showError("Analysis not available", ErrorMessages.of(error)));
    }
}
