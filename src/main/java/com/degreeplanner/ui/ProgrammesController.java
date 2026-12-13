package com.degreeplanner.ui;

import com.degreeplanner.domain.Course;
import com.degreeplanner.domain.Programme;
import com.degreeplanner.service.PlannerService;
import com.degreeplanner.service.ProgrammeService;

import java.util.List;
import java.util.Optional;

/**
 * Connects {@link ProgrammesView} to {@link ProgrammeService}: reads the form, saves or deletes a programme, and
 * reloads the programmes and the catalogue. Service calls run through {@link TaskRunner}.
 */
public class ProgrammesController {

    /** Sizes of the columns programme.code and programme.name (migration V3). */
    private static final int CODE_LENGTH = 20;
    private static final int NAME_LENGTH = 200;

    /** What the screen shows, read together on the background thread. */
    private record Snapshot(List<Programme> programmes, List<Course> courses) {
    }

    private final ProgrammesView view;
    private final ProgrammeService programmes;
    private final PlannerService planner;
    private final TaskRunner tasks;

    public ProgrammesController(ProgrammesView view, ProgrammeService programmes, PlannerService planner,
                                TaskRunner tasks) {
        this.view = view;
        this.programmes = programmes;
        this.planner = planner;
        this.tasks = tasks;
    }

    /** Connects the buttons and loads the screen once. */
    public void initialize() {
        view.setOnSave(this::saveProgramme);
        view.setOnDelete(this::deleteSelectedProgramme);
        refresh();
    }

    /** Reloads the programmes and the catalogue. */
    public void refresh() {
        tasks.run(this::load, this::show, error -> showError("Programmes not loaded", error));
    }

    /** Saves the programme of the form: a new code adds it, an existing code replaces its name and courses. */
    public void saveProgramme() {
        Programme programme;
        try {
            programme = new Programme(Inputs.requiredText(view.enteredCode(), "Code", CODE_LENGTH),
                    Inputs.requiredText(view.enteredName(), "Name", NAME_LENGTH), view.tickedCourses());
        } catch (IllegalArgumentException e) {
            showError("Programme not saved", e);
            return;
        }
        tasks.run(() -> {
            programmes.save(programme);
            return load();
        }, this::show, error -> showError("Programme not saved", error));
    }

    /** Deletes the selected programme after confirmation; refused while students follow it. */
    public void deleteSelectedProgramme() {
        Optional<Programme> selected = view.selectedProgramme();
        if (selected.isEmpty()) {
            Dialogs.showError("No programme selected", "Select a programme on the left first.");
            return;
        }
        String code = selected.get().code();
        if (!Dialogs.confirm("Delete " + code, "Delete programme " + code + "? Its courses stay in the catalogue.")) {
            return;
        }
        tasks.run(() -> {
            programmes.delete(code);
            return load();
        }, snapshot -> {
            show(snapshot);
            view.clearForm();
        }, error -> {
            if (ErrorMessages.isStillInUse(error)) {
                Dialogs.showError("Programme not deleted", "Students follow " + code
                        + ". Move them to another programme in the Students tab, then delete it.");
            } else {
                showError("Programme not deleted", error);
            }
        });
    }

    private Snapshot load() {
        return new Snapshot(programmes.findAll(), planner.findAllCourses());
    }

    private void show(Snapshot snapshot) {
        view.showCatalogue(snapshot.courses());
        view.showProgrammes(snapshot.programmes());
    }

    private static void showError(String title, Throwable error) {
        Dialogs.showError(title, ErrorMessages.of(error));
    }
}
