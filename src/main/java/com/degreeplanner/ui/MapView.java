package com.degreeplanner.ui;

import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.PrerequisiteGraph;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.CubicCurve;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;

/**
 * The Map screen: the prerequisite graph drawn like a transit map. One column per semester (the earliest each course
 * can be taken), the courses as stations, a line for every requirement: dashed when one course of a group is enough,
 * thick and orange along the critical path. Hovering a course shows everything it depends on and dims the rest.
 *
 * <p>The places come from {@link GraphLayout}; this class only draws. {@link MapController} loads the data.
 */
public class MapView {

    private static final double LEFT = 32;
    private static final double TOP = 64;
    private static final double COLUMN_WIDTH = 210;
    private static final double ROW_HEIGHT = 62;
    private static final double STATION_WIDTH = 132;
    private static final double STATION_HEIGHT = 30;

    /** One drawn requirement line, from a prerequisite to the course that needs it. */
    private record Edge(String from, String to, CubicCurve curve, Polygon arrow) {
    }

    private final Pane canvas = new Pane();
    private final Label summary = new Label();
    private final BorderPane root = new BorderPane();
    private final Map<String, Node> stations = new HashMap<>();
    private final List<Edge> edges = new ArrayList<>();
    private PrerequisiteGraph graph = new PrerequisiteGraph();

    public MapView() {
        canvas.getStyleClass().add("map-canvas");
        summary.getStyleClass().add("summary");
        summary.setWrapText(true);
        HBox legend = new HBox(18, legendItem(sampleLine("critical"), "Critical path"),
                legendItem(sampleLine("one-of"), "One of several courses is enough"),
                legendItem(sampleLine(null), "Prerequisite"));
        legend.setAlignment(Pos.CENTER_LEFT);
        VBox header = new VBox(8, Visuals.screenTitle("Map"), summary, legend,
                Visuals.hint("Each column is the earliest semester a course can be taken in. "
                        + "Hover a course to see everything it depends on."));
        header.getStyleClass().add("screen");
        ScrollPane scroll = new ScrollPane(canvas);
        scroll.getStyleClass().add("plan-scroll");
        root.setTop(header);
        root.setCenter(scroll);
        canvas.setId("mapCanvas");
    }

    /** The root node of this screen, placed in a tab by {@link MainView}. */
    public Parent getRoot() {
        return root;
    }

    /**
     * Draws the map.
     *
     * @param graph        the courses and their requirement groups
     * @param places       where each course goes
     * @param courses      course code -> course, for its terms, name and credits
     * @param slack        course code -> how many semesters it can be postponed
     * @param criticalPath the critical path, in order
     */
    public void showMap(PrerequisiteGraph graph, Map<String, GraphLayout.Place> places, Map<String, Course> courses,
                        Map<String, Integer> slack, List<String> criticalPath) {
        this.graph = graph;
        canvas.getChildren().clear();
        stations.clear();
        edges.clear();
        if (places.isEmpty()) {
            summary.setText("No course yet: add courses and their prerequisites, and the map draws itself.");
            return;
        }
        summary.setText("At least " + criticalPath.size() + (criticalPath.size() == 1 ? " semester" : " semesters")
                + " to graduate. The orange line is the critical path: " + String.join(" → ", criticalPath)
                + ". Delaying any of its courses delays graduation.");

        int layers = places.values().stream().mapToInt(GraphLayout.Place::layer).max().orElse(1);
        int rows = places.values().stream().mapToInt(GraphLayout.Place::row).max().orElse(0) + 1;
        for (int layer = 1; layer <= layers; layer++) {
            Label title = new Label("Semester " + layer);
            title.getStyleClass().add("map-layer-title");
            title.relocate(LEFT + (layer - 1) * COLUMN_WIDTH, 22);
            canvas.getChildren().add(title);
        }

        Set<String> criticalLinks = new HashSet<>();
        for (int i = 1; i < criticalPath.size(); i++) {
            criticalLinks.add(criticalPath.get(i - 1) + ">" + criticalPath.get(i));
        }
        List<Edge> ordinary = new ArrayList<>();
        List<Edge> critical = new ArrayList<>();
        for (String course : graph.getCourses()) {
            for (Set<String> group : graph.getRequirementGroups(course)) {
                for (String prerequisite : group) {
                    boolean isCritical = criticalLinks.contains(prerequisite + ">" + course);
                    Edge edge = edge(prerequisite, course, places, group.size() > 1, isCritical);
                    (isCritical ? critical : ordinary).add(edge);
                }
            }
        }
        for (Edge edge : ordinary) {
            canvas.getChildren().addAll(edge.curve(), edge.arrow());
        }
        for (Edge edge : critical) {   // drawn last: on top of the others
            canvas.getChildren().addAll(edge.curve(), edge.arrow());
        }
        edges.addAll(ordinary);
        edges.addAll(critical);

        Set<String> onPath = new HashSet<>(criticalPath);
        places.forEach((code, place) -> {
            Course course = courses.get(code);
            Node station = Visuals.station(code, course.getOfferedIn());
            ((HBox) station).setMinWidth(STATION_WIDTH);
            ((HBox) station).setPrefWidth(STATION_WIDTH);
            ((HBox) station).setMaxWidth(STATION_WIDTH);
            if (onPath.contains(code)) {
                station.getStyleClass().add("critical");
            }
            int canWait = slack.getOrDefault(code, 0);
            Tooltip.install(station, new Tooltip(course.getName() + ", " + course.getCredits() + " credits\n"
                    + (canWait == 0 ? "Critical: delaying it delays graduation."
                    : "Can wait " + canWait + (canWait == 1 ? " semester" : " semesters") + " without delaying graduation.")));
            station.relocate(x(place), y(place));
            station.setOnMouseEntered(event -> highlightRequirementsOf(code));
            station.setOnMouseExited(event -> clearHighlight());
            station.setId("station-" + code);
            stations.put(code, station);
            canvas.getChildren().add(station);
        });
        canvas.setPrefSize(LEFT * 2 + (layers - 1) * COLUMN_WIDTH + STATION_WIDTH, TOP + rows * ROW_HEIGHT);
    }

    /** Darkens the course and everything it depends on, directly or not, and dims the rest. */
    void highlightRequirementsOf(String course) {
        Set<String> needed = requirementsOf(course);
        needed.add(course);
        stations.forEach((code, station) -> setStyle(station, "dimmed", !needed.contains(code)));
        for (Edge edge : edges) {
            boolean inside = needed.contains(edge.from()) && needed.contains(edge.to());
            setStyle(edge.curve(), "highlighted", inside);
            setStyle(edge.arrow(), "highlighted", inside);
            setStyle(edge.curve(), "dimmed", !inside);
            setStyle(edge.arrow(), "dimmed", !inside);
        }
    }

    void clearHighlight() {
        stations.values().forEach(station -> station.getStyleClass().remove("dimmed"));
        for (Edge edge : edges) {
            edge.curve().getStyleClass().removeAll("dimmed", "highlighted");
            edge.arrow().getStyleClass().removeAll("dimmed", "highlighted");
        }
    }

    private Set<String> requirementsOf(String course) {
        Set<String> found = new HashSet<>();
        Deque<String> toVisit = new ArrayDeque<>(List.of(course));
        while (!toVisit.isEmpty()) {
            for (String prerequisite : graph.getPrerequisites(toVisit.poll())) {
                if (found.add(prerequisite)) {
                    toVisit.add(prerequisite);
                }
            }
        }
        return found;
    }

    private Edge edge(String from, String to, Map<String, GraphLayout.Place> places, boolean oneOf,
                      boolean critical) {
        double startX = x(places.get(from)) + STATION_WIDTH;
        double startY = y(places.get(from)) + STATION_HEIGHT / 2;
        double endX = x(places.get(to)) - 7;
        double endY = y(places.get(to)) + STATION_HEIGHT / 2;
        double bend = Math.max(45, Math.abs(endX - startX) / 2);
        CubicCurve curve = new CubicCurve(startX, startY, startX + bend, startY, endX - bend, endY, endX, endY);
        if (places.get(to).layer() - places.get(from).layer() > 1) {
            // The line skips a column: arc it through the gap above the rows, so it never runs behind a station
            // of the columns in between.
            double over = Math.min(startY, endY) - ROW_HEIGHT * 0.62;
            curve.setControlY1(over);
            curve.setControlY2(over);
        }
        curve.getStyleClass().add("map-edge");
        if (oneOf) {
            curve.getStyleClass().add("one-of");
        }
        double angle = Math.atan2(endY - curve.getControlY2(), endX - curve.getControlX2());
        double size = critical ? 11 : 8;
        Polygon arrow = new Polygon(
                endX + 7 * Math.cos(angle), endY + 7 * Math.sin(angle),
                endX - size * Math.cos(angle - 0.45), endY - size * Math.sin(angle - 0.45),
                endX - size * Math.cos(angle + 0.45), endY - size * Math.sin(angle + 0.45));
        arrow.getStyleClass().add("map-arrow");
        if (critical) {
            curve.getStyleClass().add("critical");
            arrow.getStyleClass().add("critical");
        }
        return new Edge(from, to, curve, arrow);
    }

    private static double x(GraphLayout.Place place) {
        return LEFT + (place.layer() - 1) * COLUMN_WIDTH;
    }

    private static double y(GraphLayout.Place place) {
        return TOP + place.row() * ROW_HEIGHT;
    }

    private static void setStyle(Node node, String styleClass, boolean on) {
        node.getStyleClass().remove(styleClass);
        if (on) {
            node.getStyleClass().add(styleClass);
        }
    }

    private static Node sampleLine(String styleClass) {
        Line line = new Line(0, 0, 34, 0);
        line.getStyleClass().add("map-edge");
        if (styleClass != null) {
            line.getStyleClass().add(styleClass);
        }
        return line;
    }

    private static HBox legendItem(Node sample, String text) {
        HBox item = new HBox(8, sample, Visuals.hint(text));
        item.setAlignment(Pos.CENTER_LEFT);
        return item;
    }
}
